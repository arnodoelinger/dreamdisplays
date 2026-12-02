package com.dreamdisplays.media.player.pipeline

import org.slf4j.LoggerFactory
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.Mixer
import javax.sound.sampled.SourceDataLine

internal object AudioOutputDevice {
    private val logger = LoggerFactory.getLogger(javaClass)

    private val SINK_HOLES = ["loopback", "aloop", "dummy", "null"]
    private val isLinux = System.getProperty("os.name").orEmpty().lowercase().contains("linux")

    @Volatile
    private var lastLogged: String? = null

    private const val DEVICE_PROPERTY = "dreamdisplays.audio.device"

    fun open(info: DataLine.Info, fmt: AudioFormat, bufferBytes: Int): SourceDataLine {
        for (mixerInfo in candidates(info)) {
            val line = try {
                AudioSystem.getMixer(mixerInfo).getLine(info) as SourceDataLine
            } catch (e: Exception) {
                logger.debug("Audio mixer {} gave no line: {}.", mixerInfo.label(), e.message)
                continue
            }
            try {
                line.open(fmt, bufferBytes)
                logChoice(mixerInfo)
                return line
            } catch (e: Exception) {
                logger.debug("Audio mixer {} failed to open: {}.", mixerInfo.label(), e.message)
                runCatching { line.close() }
            }
        }
        return (AudioSystem.getLine(info) as SourceDataLine).also { it.open(fmt, bufferBytes) }
    }

    private fun candidates(info: DataLine.Info): List<Mixer.Info> {
        val all = runCatching { AudioSystem.getMixerInfo().toList() }.getOrDefault([])
        val supporting = all.filter { mi ->
            runCatching { AudioSystem.getMixer(mi).isLineSupported(info) }.getOrDefault(false)
        }
        if (supporting.isEmpty()) return []

        System.getProperty(DEVICE_PROPERTY)?.trim()?.takeIf { it.isNotEmpty() }?.let { wanted ->
            val forced = supporting.filter { it.label().contains(wanted, ignoreCase = true) }
            if (forced.isNotEmpty()) return forced
            logger.warn("Audio device '{}' not found; available: {}.", wanted, supporting.joinToString { it.label() })
        }

        if (!isLinux) return []
        val (holes, real) = supporting.partition { mi -> SINK_HOLES.any { mi.label().contains(it, ignoreCase = true) } }
        // PipeWire/PulseAudio
        val (defaults, hardware) = real.partition { it.name.equals("default", ignoreCase = true) || it.name.startsWith("default ") }
        return buildList {
            addAll(defaults)
            addAll(hardware)
            addAll(holes)
        }
    }

    private fun logChoice(mixerInfo: Mixer.Info) {
        val label = mixerInfo.label()
        if (lastLogged == label) return
        lastLogged = label
        logger.info("Audio output device: {}.", label)
    }

    private fun Mixer.Info.label() = "$name — $description"
}
