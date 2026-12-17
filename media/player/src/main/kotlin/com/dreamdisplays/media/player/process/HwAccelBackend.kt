package com.dreamdisplays.media.player.process

import com.dreamdisplays.util.OsInfo

/**
 * Hardware-accelerated video decoder backends supported by `FFmpeg`.
 *
 * The intent is to offload H.264 / HEVC / VP9 / AV1 decoding from
 * the CPU to the GPU's dedicated video decode block.
 */
enum class HwAccelBackend(val ffmpegName: String?, val hwOutputFormat: String?, val lavCode: Int) {
    VIDEOTOOLBOX("videotoolbox", "videotoolbox_vld", 2),
    D3D11VA("d3d11va", "d3d11", 3),
    VAAPI("vaapi", "vaapi", 4),
    CUDA("cuda", "cuda", 5),
    NONE(null, null, 0);

    companion object {
        private val HWACCEL_FAIL_MARKERS = [
            "hwaccel",
            "videotoolbox",
            "d3d11va",
            "vaapi",
            "libva",
            "implib-gen",
            "cuda",
            "cuvid",
            "nvdec",
            "hardware acceleration",
            "failed setup for format",
            "no device available",
            "device creation failed",
            "no usable hwaccel",
            "decoder does not support",
            "scale_vt",
            "hwdownload",
            "hwframe",
            "no such filter",
        ]

        fun detectDefault(): HwAccelBackend = when {
            OsInfo.isMac -> VIDEOTOOLBOX
            OsInfo.isWindows -> D3D11VA
            OsInfo.isLinux -> if (LibvaCompat.vaapiUsable) VAAPI else NONE
            else -> NONE
        }

        fun looksLikeHwAccelFailure(stderr: String): Boolean {
            if (stderr.isEmpty()) return false
            val s = stderr.lowercase()
            return HWACCEL_FAIL_MARKERS.any { s.contains(it) }
        }
    }
}
