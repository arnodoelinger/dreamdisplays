package com.dreamdisplays.platform.client.capabilities

import com.sun.management.OperatingSystemMXBean
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11
import java.lang.management.ManagementFactory
import com.dreamdisplays.core.capabilities.ClientMemoryInfo

/** Best-effort RAM / VRAM probe. VRAM is 0 when the driver does not expose the NVIDIA GL memory extension. */
object ClientMemoryProbe {
    private const val GL_NVX_TOTAL_AVAILABLE_KB = 0x9048

    /** Cached probe results. */
    val detected: ClientMemoryInfo by lazy {
        ClientMemoryInfo(
            systemRamBytes = runCatching {
                (ManagementFactory.getOperatingSystemMXBean() as OperatingSystemMXBean).totalMemorySize
            }.getOrDefault(0L),
            maxJvmMemoryBytes = Runtime.getRuntime().maxMemory().takeIf { it != Long.MAX_VALUE } ?: 0L,
            dedicatedVramBytes = runCatching {
                if (GL.getCapabilities().GL_NVX_gpu_memory_info)
                    GL11.glGetInteger(GL_NVX_TOTAL_AVAILABLE_KB).toLong() * 1024L else 0L
            }.getOrDefault(0L).coerceAtLeast(0L),
        )
    }
}
