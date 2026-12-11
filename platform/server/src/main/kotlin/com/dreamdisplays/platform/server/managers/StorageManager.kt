package com.dreamdisplays.platform.server.managers

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.shared.policy.MediaUrlPolicy
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.core.server.storage.CustomDataCodec
import com.dreamdisplays.core.server.storage.QueueCodec
import com.dreamdisplays.platform.server.storage.IsolatedSqliteDataSource
import com.dreamdisplays.core.server.storage.StorageBackend
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.DIRECTION_TO_ORDINAL
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.ORDINAL_TO_DIRECTION
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.packFacing
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.packInts
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.packPos
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.toBytes
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.toUUID
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.toUUIDOrNull
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.unpackConforming
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.unpackFacingOrdinal
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.unpackInts
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.unpackPos
import com.dreamdisplays.platform.server.utils.StoragePackingUtil.unpackRotation
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.github.arnodoelinger.platformweaver.PaperOnly
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.block.BlockFace
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.replace
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils
import org.jspecify.annotations.NullMarked
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.io.File
import java.util.*
import kotlin.time.Instant

/**
 * Exposed table definition for persistent display rows. Positions and dimensions are packed to keep
 * the schema compact across both `Paper` and `Fabric` server variants.
 */
class DisplaysTable(prefix: String = "") : Table("${prefix}displays") {
    /**
     * Unique identifier for the display.
     */
    val id = binary("id", 16)

    /**
     * Unique identifier for the owner of the display.
     */
    val ownerId = binary("ownerId", 16)

    /**
     * Video code or URL associated with the display.
     */
    val videoCode = varchar("videoCode", MediaUrlPolicy.MAX_URL_LENGTH).default("")

    /**
     * Name of the world where the display is located.
     */
    val world = varchar("world", 255)

    /**
     * Packed long representing the first corner of the display area.
     */
    val pos1 = long("pos1")

    /**
     * Packed long representing the opposite corner of the display area.
     */
    val pos2 = long("pos2")

    /**
     * Packed long representing the width and height of the display.
     */
    val size = long("size")

    /**
     * Integer representing the facing direction and rotation of the display.
     */
    val facing = integer("facing")

    /**
     * Boolean indicating whether the display is synchronized across clients.
     */
    val isSync = bool("isSync")

    /**
     * Nullable long representing the duration of the video associated with the display.
     */
    val duration = long("duration").nullable()

    /**
     * String representing the language code of the video associated with the display.
     */
    val lang = varchar("lang", 255).default("")

    /**
     * Legacy locked flag, still written so a downgrade keeps working. Superseded by [access], which
     * distinguishes the region level the boolean could not express.
     */
    val isLocked = bool("isLocked").default(true)

    /**
     * Wire ordinal of the display's [com.dreamdisplays.api.playback.model.DisplayAccess]. Nullable so
     * rows written before this column existed are recognisable and fall back to [isLocked] on load,
     * instead of every one of them reading as the column default.
     */
    val access = integer("access").nullable()

    /**
     * Whether the display replays its video from the start instead of stopping at the end.
     * Defaulted `true` so existing rows (written before this column existed) keep today's behavior.
     */
    val loop = bool("loop").default(true)

    /**
     * Whether the display is turned on. Defaulted `true` so existing rows (written before this
     * column existed) keep showing their video, exactly like [loop] above.
     */
    val powered = bool("powered").default(true)
    val audioRange = integer("audioRange").nullable()
    val linkedTo = binary("linkedTo", 16).nullable()
    val queue = text("queue").nullable()

    /**
     * Integer representing the playback mode of the display.
     */
    val mode = integer("mode").default(PlaybackMode.LOCAL.wire)

    /**
     * Optional, space-free alias usable anywhere a display id is accepted; unique across displays.
     */
    val name = varchar("name", 32).nullable()

    /**
     * Data addons keep on the display.
     */
    val customData = text("customData").nullable()

    /**
     * Epoch millis of a pending scheduled-playback start, or null when no schedule is set.
     */
    val scheduledStart = long("scheduledStart").nullable()

    /**
     * Wire ordinal of the [com.dreamdisplays.api.playback.model.PlaybackAction] [scheduledStart] will apply, or null.
     */
    val scheduledAction = integer("scheduledAction").nullable()

    override val primaryKey = PrimaryKey(id)
}

/**
 * `SQL`-backed display storage adapter. Loads persisted rows into platform-specific [DisplayData]
 * objects and writes updates from managers back to `SQLite` or `MySQL` through `Exposed` / `Hikari`.
 */
@NullMarked
class StorageManager(
    backend: StorageBackend,
    dataDir: File,
    tablePrefix: String = "",
    host: String = "",
    port: String = "",
    database: String = "",
    username: String = "",
    password: String = "",
    useSSL: Boolean = false,
) {
    private val logger: Logger = LoggerFactory.getLogger(javaClass)
    private val table = DisplaysTable(tablePrefix)

    private val jdbcUrl = when (backend) {
        StorageBackend.SQLITE -> "jdbc:sqlite:${File(dataDir, "dreamdisplays.db").absolutePath}"
        StorageBackend.MYSQL -> "jdbc:mysql://$host:$port/$database?autoReconnect=true&useSSL=$useSSL&useInformationSchema=false"
    }

    private val isolatedSqlite =
        if (backend == StorageBackend.SQLITE) IsolatedSqliteDataSource.createOrNull(jdbcUrl) else null

    private val dataSource = HikariDataSource(HikariConfig().apply {
        if (isolatedSqlite != null) dataSource = isolatedSqlite else jdbcUrl = this@StorageManager.jdbcUrl
        if (backend != StorageBackend.SQLITE) {
            this.username = username
            this.password = password
        }
        // Read more why SQLite should use a single connection:
        // https://github.com/brettwooldridge/HikariCP/wiki/About-Pool-Sizing
        maximumPoolSize = if (backend == StorageBackend.SQLITE) 1 else 3
        isAutoCommit = false
    })

    private val db = Database.connect(dataSource)

    /**
     * Creates the displays table if missing and applies in-place column migrations (`lang`, `isLocked`, `videoCode`
     * widening). Drop-column statements are filtered out.
     */
    fun createSchema() {
        transaction(db) {
            MigrationUtils.statementsRequiredForDatabaseMigration(table)
                .filterNot { it.contains("DROP COLUMN", ignoreCase = true) }
                .forEach { stmt -> exec(stmt) }
        }
    }

    /**
     * Persists all in-memory displays and closes the database connection on plugin shutdown.
     */
    fun disconnect() {
        dataSource.close()
        isolatedSqlite?.close()
    }

    /**
     * Load all displays from the database, returning a list of [DisplayData] objects.
     */
    @PaperOnly
    fun loadAllPaperDisplays(): List<PaperDisplayData> = transaction(db) {
        table.selectAll().mapNotNull(::rowToPaper)
    }

    /**
     * Upserts the full row for [data] into the displays table.
     */
    @PaperOnly
    fun saveDisplay(data: PaperDisplayData) {
        val worldName = data.pos1.world?.name ?: run {
            logger.error("Cannot save display ${data.id}: world is null.")
            return
        }
        upsert(
            data, worldName,
            packPos(data.pos1.blockX, data.pos1.blockY, data.pos1.blockZ),
            packPos(data.pos2.blockX, data.pos2.blockY, data.pos2.blockZ),
            packFacing(data.facing.ordinal, data.rotation, data.conforming)
        )
    }

    /**
     * Deletes the display with the given [data] from the displays table.
     */
    fun deleteDisplay(data: DisplayData) = delete(data.id)

    @PaperOnly
    private fun rowToPaper(row: ResultRow): PaperDisplayData? {
        val id = row[table.id].toUUID()
        val worldName = row[table.world]
        val world = Bukkit.getWorld(worldName)
            ?: runCatching { UUID.fromString(worldName) }.getOrNull()?.let { Bukkit.getWorld(it) }
        if (world == null) {
            logger.warn("Skipping display $id: world '$worldName' not found.")
            return null
        }
        val (x1, y1, z1) = unpackPos(row[table.pos1])
        val (x2, y2, z2) = unpackPos(row[table.pos2])
        val (w, h) = unpackInts(row[table.size])
        val facing = BlockFace.entries.getOrNull(unpackFacingOrdinal(row[table.facing])) ?: BlockFace.NORTH
        val rotation = unpackRotation(row[table.facing])

        return PaperDisplayData(
            id, row[table.ownerId].toUUID(),
            Location(world, x1.toDouble(), y1.toDouble(), z1.toDouble()),
            Location(world, x2.toDouble(), y2.toDouble(), z2.toDouble()),
            w, h, facing, rotation,
            conforming = unpackConforming(row[table.facing]),
        ).applyCommon(row)
    }

    /**
     * Load all displays from the database, returning a list of [VanillaDisplayData] objects.
     */
    fun loadAllVanillaDisplays(): List<VanillaDisplayData> = transaction(db) {
        table.selectAll().mapNotNull(::rowToVanilla)
    }

    /**
     * Upserts the full row for [data] into the displays table.
     */
    fun saveDisplay(data: VanillaDisplayData) {
        upsert(
            data, data.worldKey,
            packPos(data.pos1.x, data.pos1.y, data.pos1.z),
            packPos(data.pos2.x, data.pos2.y, data.pos2.z),
            packFacing(DIRECTION_TO_ORDINAL.getValue(data.facing), data.rotation, data.conforming)
        )
    }

    private fun rowToVanilla(row: ResultRow): VanillaDisplayData {
        val (x1, y1, z1) = unpackPos(row[table.pos1])
        val (x2, y2, z2) = unpackPos(row[table.pos2])
        val (w, h) = unpackInts(row[table.size])
        val facing = ORDINAL_TO_DIRECTION.getOrDefault(unpackFacingOrdinal(row[table.facing]), Direction.NORTH)
        val rotation = unpackRotation(row[table.facing])

        return VanillaDisplayData(
            row[table.id].toUUID(), row[table.ownerId].toUUID(),
            row[table.world],
            BlockPos(x1, y1, z1), BlockPos(x2, y2, z2),
            w, h, facing, rotation,
            conforming = unpackConforming(row[table.facing]),
        ).applyCommon(row)
    }

    private fun upsert(data: DisplayData, worldName: String, p1: Long, p2: Long, facingOrd: Int) {
        transaction(db) {
            table.replace {
                it[id] = data.id.toBytes()
                it[ownerId] = data.ownerId.toBytes()
                it[videoCode] = data.url
                it[world] = worldName
                it[pos1] = p1
                it[pos2] = p2
                it[size] = packInts(data.width, data.height)
                it[facing] = facingOrd
                it[isSync] = data.isSync
                it[duration] = data.duration
                it[lang] = data.lang
                it[isLocked] = data.isLocked
                it[access] = data.access.wire
                it[loop] = data.loop
                it[powered] = data.powered
                it[audioRange] = data.audioRange
                it[linkedTo] = data.linkedTo?.toBytes()
                it[queue] = QueueCodec.encode(data.queue)
                it[mode] = data.mode.wire
                it[name] = data.name
                it[scheduledStart] = data.scheduledStart?.toEpochMilliseconds()
                it[scheduledAction] = data.scheduledAction?.wire
                it[customData] = CustomDataCodec.encode(data.customData)
            }
        }
    }

    private fun delete(displayId: UUID) {
        transaction(db) { table.deleteWhere { id eq displayId.toBytes() } }
    }

    private fun <T : DisplayData> T.applyCommon(row: ResultRow): T = apply {
        url = row[table.videoCode]
        val stored = PlaybackMode.fromWire(row[table.mode])
        mode = if (stored != PlaybackMode.LOCAL) stored
        else if (row[table.isSync]) PlaybackMode.SYNCED else PlaybackMode.LOCAL
        duration = row[table.duration]
        lang = row[table.lang]
        // Rows predating the access column carry only the old boolean; map it onto a level.
        access = row[table.access]?.let(DisplayAccess::fromWire)
            ?: DisplayAccess.fromLegacyLocked(row[table.isLocked])
        loop = row[table.loop]
        powered = row[table.powered]
        audioRange = row[table.audioRange]
        linkedTo = row[table.linkedTo]?.toUUIDOrNull()
        queue.addAll(QueueCodec.decode(row[table.queue]))
        name = row[table.name]
        scheduledStart = row[table.scheduledStart]?.let(Instant::fromEpochMilliseconds)
        scheduledAction = row[table.scheduledAction]?.let(PlaybackAction::fromWire)
        customData.putAll(CustomDataCodec.decode(row[table.customData]))
    }
}
