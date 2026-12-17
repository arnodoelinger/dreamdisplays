package com.dreamdisplays.media.player.process

import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

internal object DriveConfirmPage {
    private val FORM = Regex("""<form[^>]*id="download-form"[^>]*>(.*?)</form>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val ACTION = Regex("""<form[^>]*id="download-form"[^>]*\baction="([^"]+)"""", RegexOption.IGNORE_CASE)
    private val INPUT = Regex("""<input\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val NAME = Regex("""\bname="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val VALUE = Regex("""\bvalue="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val TAGS = Regex("""<(script|style)\b.*?</\1>|<[^>]+>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

    fun confirmUrl(html: String, base: String): String? {
        val action = ACTION.find(html)?.groupValues?.get(1)?.let(::unescape) ?: return null
        val body = FORM.find(html)?.groupValues?.get(1) ?: return null
        val params = INPUT.findAll(body).mapNotNull { tag ->
            val name = NAME.find(tag.value)?.groupValues?.get(1) ?: return@mapNotNull null
            name to unescape(VALUE.find(tag.value)?.groupValues?.get(1) ?: "")
        }.toList()
        if (params.none { it.first == "id" }) return null
        val target = URI(base).resolve(action).toString().substringBefore('?')
        return target + "?" + params.joinToString("&") { (k, v) -> "${encode(k)}=${encode(v)}" }
    }

    // Visible cut
    fun summary(html: String, max: Int = 240): String =
        unescape(html.replace(TAGS, " ")).replace(Regex("""\s+"""), " ").trim().take(max)

    fun isQuotaExceeded(summary: String): Boolean =
        summary.contains("Quota exceeded", ignoreCase = true) || summary.contains("Too many users", ignoreCase = true)

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun unescape(value: String): String =
        value.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")
}
