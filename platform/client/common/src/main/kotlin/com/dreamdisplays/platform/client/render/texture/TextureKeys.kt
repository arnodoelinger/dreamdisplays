package com.dreamdisplays.platform.client.render.texture

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.HexFormat

/**
 * @return the SHA-1 hash of [text] as a lowercase hex string.
 */
internal fun sha1Hex(text: String): String = try {
    val md = MessageDigest.getInstance("SHA-1")
    HexFormat.of().formatHex(md.digest(text.toByteArray(StandardCharsets.UTF_8)))
} catch (_: NoSuchAlgorithmException) {
    Integer.toHexString(text.hashCode())
}
