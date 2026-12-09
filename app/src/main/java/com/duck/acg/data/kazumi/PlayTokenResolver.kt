package com.duck.acg.data.kazumi

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

// Nivii 当前 jiong_play 的播放 token 解析器（x-sign1 / x-sign2 协议）。
object PlayTokenResolver {

    private const val DEFAULT_PARSER = "http://yh.jx.hzhcbkj.cn/vo1v03.php?url="
    private const val DEFAULT_KEY = "rdcibneoapyspqlt"
    private const val DEFAULT_IV = "fyoofrebaxjwioxn"
    private const val CLIENT = "1.5.8.0"
    private const val AGENT = "Dart/3.6 (dart:io)"
    private val salts = listOf("kvdenozcjy", "wkxndoedos", "kfvhbmzlgl")
    private val allowedOrigins = setOf(
        "http://yh.jx.hzhcbkj.cn", "https://yh.jx.hzhcbkj.cn",
        "http://yh.jx.xajtl.com", "https://yh.jx.xajtl.com"
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(true)
            .build()
    }

    @Volatile
    private var cachedSalt = ""

    private data class ParserOptions(val url: String, val key: String, val iv: String, val salt: String)

    fun resolve(token: String, descriptor: String): List<Pair<String, String>> {
        if (token.isBlank()) return emptyList()
        val options = parserOptions(descriptor)
        val candidates = (listOf(cachedSalt, options.salt) + salts).filter { it.isNotBlank() }.distinct()
        for (salt in candidates) {
            val response = request(options, token, salt) ?: continue
            val result = streams(response)
            if (result.isNotEmpty()) {
                cachedSalt = salt
                return result
            }
        }
        return emptyList()
    }

    private fun parserOptions(descriptor: String): ParserOptions {
        val candidate = field(
            descriptor,
            Regex("parsers\\s*=\\s*\\{\\s*\\\"(https?://[^\\\"]+)\\\""),
            DEFAULT_PARSER
        )
        val parser = candidate.takeIf { allowedParser(it) } ?: DEFAULT_PARSER
        return ParserOptions(
            url = parser,
            key = field(descriptor, Regex("aes_key\\s*=\\s*\\\"([^\\\"]+)\\\""), DEFAULT_KEY),
            iv = field(descriptor, Regex("aes_iv\\s*=\\s*\\\"([^\\\"]+)\\\""), DEFAULT_IV),
            salt = field(
                descriptor,
                Regex("utils\\.md5\\([^,)]*?\\.\\.\\s*\\\"([^\\\"]+)\\\"\\s*\\.\\."),
                salts[0]
            )
        )
    }

    private fun field(text: String, pattern: Regex, fallback: String): String =
        pattern.find(text)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() } ?: fallback

    private fun allowedParser(url: String): Boolean {
        if (!Regex("[?&]url=$").containsMatchIn(url)) return false
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val origin = "${uri.scheme}://${uri.host}"
        return origin in allowedOrigins && uri.port == -1
    }

    private fun request(options: ParserOptions, token: String, salt: String): JsonObject? {
        val timestamp = System.currentTimeMillis().toString()
        fun signature(value: String) = md5Hex(value + salt + timestamp)
        val encoded = URLEncoder.encode(token, "UTF-8").replace("+", "%20")
        val request = Request.Builder()
            .url(options.url + encoded + "&t=" + timestamp)
            .header("x-time", timestamp)
            .header("x-form", "Android")
            .header("x-sign1", signature(CLIENT))
            .header("x-sign2", signature(token))
            .header("User-Agent", AGENT)
            .get()
            .build()
        val content = runCatching {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null

        runCatching { json.parseToJsonElement(content).jsonObject }.getOrNull()?.let { return it }
        val decrypted = aesDecryptBase64(content.trim(), options.key, options.iv) ?: return null
        return runCatching { json.parseToJsonElement(decrypted).jsonObject }.getOrNull()
    }

    private fun streams(root: JsonObject): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>()

        fun add(item: JsonObject, rawUrl: String, index: Int) {
            val url = rawUrl.trim()
            if (!Regex("^https?://\\S+$", RegexOption.IGNORE_CASE).matches(url)) return
            if (out.any { it.second == url }) return
            out.add(quality(item, url, index) to url)
        }

        add(root, root["url"]?.jsonPrimitive?.contentOrNull.orEmpty(), 0)
        val variants = (root["data"] as? JsonObject)?.get("playAddr") as? JsonArray
        variants?.forEachIndexed { index, element ->
            val item = element as? JsonObject ?: return@forEachIndexed
            val address = item["addr"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val domain = item["m3u8FileDomain"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (address.startsWith("http://", true) || address.startsWith("https://", true)) {
                add(item, address, index)
            } else if (domain.isNotBlank() && address.isNotBlank()) {
                add(item, domain.trimEnd('/') + "/" + address.trimStart('/'), index)
            }
        }
        return out
    }

    private fun quality(item: JsonObject, url: String, index: Int): String {
        val fields = listOf("desc", "quality_name", "quality", "resolution", "clarity", "label", "name", "title", "type")
        for (name in fields) {
            val label = item[name]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
            if (label.isBlank() || label.startsWith("http", true)) continue
            return when {
                Regex("2160|4K", RegexOption.IGNORE_CASE).containsMatchIn(label) -> "4K"
                label.contains("1080") || label.contains("蓝光") -> "蓝光"
                label.contains("720") -> "高清"
                else -> label
            }
        }
        return when {
            Regex("2160|4k", RegexOption.IGNORE_CASE).containsMatchIn(url) -> "4K"
            url.contains("1080") -> "蓝光"
            url.contains("720") -> "高清"
            index == 0 -> "蓝光"
            index == 1 -> "4K"
            else -> "清晰度 ${index + 1}"
        }
    }

    private fun md5Hex(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun aesDecryptBase64(value: String, key: String, iv: String): String? = runCatching {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key.toByteArray(Charsets.UTF_8), "AES"),
            IvParameterSpec(iv.toByteArray(Charsets.UTF_8))
        )
        String(
            cipher.doFinal(android.util.Base64.decode(value, android.util.Base64.DEFAULT)),
            Charsets.UTF_8
        )
    }.getOrNull()
}
