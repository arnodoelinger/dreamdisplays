@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticEnvironment
import com.dreamdisplays.core.audio.AcousticProbePort
import com.dreamdisplays.core.audio.AcousticProbeTuning
import com.dreamdisplays.api.media.audio.AcousticMaterial
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourcePlane
import net.minecraft.client.Minecraft
import net.minecraft.tags.BlockTags
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.Entity
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
//? if >=26.4 {
import net.minecraft.resources.ResourceKey
import net.minecraft.world.level.block.sounds.BlockSoundSet
import net.minecraft.world.level.block.sounds.BlockSoundSets as SoundType
//?} else
/*import net.minecraft.world.level.block.SoundType*/
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

//? if >=26.4 {
private typealias SoundKey = ResourceKey<BlockSoundSet>
//?} else
/*private typealias SoundKey = SoundType*/

/** Platform-side voxel raytracer that turns blocks around a display into an AcousticEnvironment with occlusion and reverb. */
class VoxelAcousticsProbe(private val tuning: AcousticProbeTuning) : AcousticProbePort {
    private val TRANSPARENT_TAGS: Set<TagKey<Block>> = [BlockTags.LEAVES]

    private fun isTransparent(state: BlockState): Boolean = TRANSPARENT_TAGS.any { state.`is`(it) }

    private val RAY_DIRECTIONS: Array<Vec3> = run {
        val golden = PI * (3.0 - sqrt(5.0)) // = 2.399963... rad
        Array(tuning.reverbRays) { i ->
            val y = 1.0 - (i + 0.5) / tuning.reverbRays * 2.0
            val r = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val theta = golden * i
            Vec3(cos(theta) * r, y, sin(theta) * r)
        }
    }

    private val MATERIALS: Map<SoundKey, AcousticMaterial> = buildMaterialTable()

    fun probe(plane: SourcePlane, listener: ListenerPose): AcousticEnvironment =
        probeReverb(plane).copy(occlusion = probeOcclusion(plane, listener))

    override fun probeOcclusion(plane: SourcePlane, listener: ListenerPose): Float = runCatching {
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return 0f
        val entity = mc.player ?: return 0f
        val center = Vec3(plane.centerX, plane.centerY, plane.centerZ)
        val ear = Vec3(listener.x, listener.y, listener.z)
        traceOcclusion(level, entity, ear, plane, center)
    }.getOrDefault(0f)

    override fun probeReverb(plane: SourcePlane): AcousticEnvironment = runCatching {
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return AcousticEnvironment.OPEN_AIR
        val entity = mc.player ?: return AcousticEnvironment.OPEN_AIR
        val (decay, wet, damping) = traceReverb(level, entity, Vec3(plane.centerX, plane.centerY, plane.centerZ))
        AcousticEnvironment(0f, decay, wet, damping)
    }.getOrDefault(AcousticEnvironment.OPEN_AIR)

    private fun traceOcclusion(level: Level, entity: Entity, ear: Vec3, plane: SourcePlane, center: Vec3): Float {
        val u = Vec3(plane.uAxisX, plane.uAxisY, plane.uAxisZ).scale(plane.width * tuning.occlusionSampleInset)
        val v = Vec3(plane.vAxisX, plane.vAxisY, plane.vAxisZ).scale(plane.height * tuning.occlusionSampleInset)
        val targets = arrayOf(center, center.add(u), center.subtract(u), center.add(v), center.subtract(v))
        var sum = 0f
        for (target in targets) sum += occlusionAlong(level, entity, ear, target)
        return (sum / targets.size / tuning.maxOcclusion).coerceIn(0f, 1f)
    }

    private fun occlusionAlong(level: Level, entity: Entity, ear: Vec3, target: Vec3): Float {
        var start = ear
        var accum = 0f
        for (step in 0 until tuning.maxOcclusionSteps) {
            val hit = level.clip(ClipContext(start, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity))
            if (hit.type != HitResult.Type.BLOCK) break // Reached the screen unobstructed from here
            val at = hit.location
            if (at.distanceTo(target) < 0.6) break // The hit is the screen's own block; nothing between us
            val hitState = level.getBlockState(hit.blockPos)
            if (!isTransparent(hitState)) {
                accum += materialFor(hitState).occlusion
                if (accum >= tuning.maxOcclusion) return tuning.maxOcclusion
            }
            val dir = target.subtract(start).normalize()
            start = at.add(dir.scale(tuning.occlusionStepEpsilon)) // Step just past this wall and look for the next
        }
        return accum
    }

    private fun traceReverb(level: Level, entity: Entity, center: Vec3): Triple<Float, Float, Float> {
        var hits = 0
        var pathSum = 0.0
        var reflSum = 0.0
        for (dir in RAY_DIRECTIONS) {
            val result = castReverbRay(level, entity, center, dir)
            if (result != null) {
                hits++
                pathSum += result.first
                reflSum += result.second
            } else {
                pathSum += tuning.reverbMaxDistance
            }
        }
        if (hits == 0) return Triple(0f, 0f, 0f)

        val enclosure = (hits.toFloat() / tuning.reverbRays)
        val meanFreePath = (pathSum / tuning.reverbRays).toFloat()
        val reflNorm = (reflSum / hits / tuning.maxReflectivity).toFloat().coerceIn(0f, 1f)
        val size = (meanFreePath / tuning.reverbMaxDistance.toFloat()).coerceIn(0f, 1f)

        val decay = ((0.25f + 2.5f * size) * (0.35f + 0.65f * reflNorm))
        val wet = (enclosure * (0.3f + 0.7f * reflNorm) * 0.6f).coerceIn(0f, 1f)
        val damping = 1f - reflNorm
        return Triple(decay, wet, damping)
    }

    private fun castReverbRay(level: Level, entity: Entity, origin: Vec3, dir: Vec3): Pair<Double, Float>? {
        var start = origin
        var traveled = 0.0
        for (step in 0 until tuning.reverbMaxPierceSteps) {
            val remaining = tuning.reverbMaxDistance - traveled
            if (remaining <= 0.0) return null
            val end = start.add(dir.scale(remaining))
            val hit = level.clip(ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity))
            if (hit.type != HitResult.Type.BLOCK) return null
            val segment = hit.location.distanceTo(start)
            val hitState = level.getBlockState(hit.blockPos)
            if (isTransparent(hitState)) {
                traveled += segment + tuning.occlusionStepEpsilon
                start = hit.location.add(dir.scale(tuning.occlusionStepEpsilon))
                continue
            }
            return (traveled + segment) to materialFor(hitState).reflectivity
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun materialFor(state: BlockState): AcousticMaterial {
        //? if >=26.4 {
        val soundType = state.getSounds().orElse(null) ?: return AcousticMaterial.DEFAULT
        //?} else
        /*val soundType = runCatching { state.soundType }.getOrNull() ?: return AcousticMaterial.DEFAULT // TODO: replace soundType in future*/
        return MATERIALS[soundType] ?: AcousticMaterial.DEFAULT
    }

    private fun buildMaterialTable(): Map<SoundKey, AcousticMaterial> {
        fun m(reflectivity: Float, occlusion: Float = 1.0f) = AcousticMaterial(reflectivity, occlusion)
        val map = HashMap<SoundKey, AcousticMaterial>()
        fun put(type: SoundKey?, material: AcousticMaterial) {
            if (type != null) map[type] = material
        }

        val stone = m(1.5f)

        put(SoundType.STONE, stone); put(SoundType.DEEPSLATE, stone); put(SoundType.TUFF, stone)
        put(SoundType.CALCITE, stone); put(SoundType.BASALT, stone)
        //? if >=26.4 {
        put(SoundType.AMETHYST_BLOCK, stone)
        //?} else
        /*put(SoundType.AMETHYST, stone)*/
        put(SoundType.BONE_BLOCK, stone); put(SoundType.NETHER_BRICKS, stone); put(SoundType.NETHERITE_BLOCK, stone)
        put(SoundType.METAL, m(1.25f)); put(SoundType.COPPER, m(1.25f))
        put(SoundType.NETHERRACK, m(1.1f))
        put(SoundType.GLASS, m(0.75f, 0.1f))
        put(SoundType.WOOD, m(0.4f)); put(SoundType.STEM, m(0.4f))
        put(SoundType.GRAVEL, m(0.3f)); put(SoundType.GRASS, m(0.3f))
        put(SoundType.SAND, m(0.2f)); put(SoundType.SOUL_SAND, m(0.2f))
        put(SoundType.SOUL_SOIL, m(0.2f)); put(SoundType.CORAL_BLOCK, m(0.2f))
        put(SoundType.SNOW, m(0.15f, 0.1f)); put(SoundType.POWDER_SNOW, m(0.15f, 0.1f))
        put(SoundType.WOOL, m(0.1f, 1.5f)); put(SoundType.HONEY_BLOCK, m(0.1f, 0.5f))
        put(SoundType.MOSS, m(0.1f, 0.75f)); put(SoundType.WET_GRASS, m(0.2f, 0.1f))

        return map
    }
}
