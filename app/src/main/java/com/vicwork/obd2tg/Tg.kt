package com.vicwork.obd2tg

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

/** Telegram Bot API helpers (no external libraries). */
object Tg {

    /** Send a plain text message. Returns true on HTTP 200. */
    fun sendMessage(token: String, chatId: String, text: String): Boolean {
        return try {
            val url = URL("https://api.telegram.org/bot$token/sendMessage")
            val c = url.openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            val body = "chat_id=" + enc(chatId) + "&text=" + enc(text)
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val ok = c.responseCode == 200
            c.disconnect()
            ok
        } catch (e: Exception) { false }
    }

    /** Upload a document (file) with an optional caption. Returns true on HTTP 200. */
    fun sendDocument(token: String, chatId: String, fileName: String, bytes: ByteArray, caption: String): Boolean {
        return try {
            val boundary = "----obd2tg" + System.currentTimeMillis()
            val url = URL("https://api.telegram.org/bot$token/sendDocument")
            val c = url.openConnection() as HttpURLConnection
            c.requestMethod = "POST"
            c.doOutput = true
            c.connectTimeout = 30000
            c.readTimeout = 60000
            c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")

            val buf = ByteArrayOutputStream()
            val w = DataOutputStream(buf)
            fun field(name: String, value: String) {
                w.writeBytes("--$boundary\r\n")
                w.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
                w.write(value.toByteArray(Charsets.UTF_8)); w.writeBytes("\r\n")
            }
            field("chat_id", chatId)
            if (caption.isNotEmpty()) field("caption", caption.take(1024))
            w.writeBytes("--$boundary\r\n")
            w.writeBytes("Content-Disposition: form-data; name=\"document\"; filename=\"$fileName\"\r\n")
            w.writeBytes("Content-Type: text/csv\r\n\r\n")
            w.write(bytes); w.writeBytes("\r\n")
            w.writeBytes("--$boundary--\r\n")
            w.flush()

            c.outputStream.use { it.write(buf.toByteArray()) }
            val ok = c.responseCode == 200
            c.disconnect()
            ok
        } catch (e: Exception) { false }
    }

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
}
