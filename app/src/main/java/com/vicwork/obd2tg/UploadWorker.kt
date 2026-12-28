package com.vicwork.obd2tg

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Scans the user-picked folder for new *.csv files and uploads each new one
 * to Telegram via the Bot API. Tracks already-sent files by "name|size".
 */
class UploadWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val c = applicationContext
        if (!Store.enabled(c)) return Result.success()
        val token = Store.token(c); val chat = Store.chatId(c); val folder = Store.folder(c)
        if (token.isEmpty() || chat.isEmpty() || folder.isEmpty()) return Result.success()

        val tree = try { DocumentFile.fromTreeUri(c, Uri.parse(folder)) } catch (e: Exception) { null }
            ?: return Result.success()

        val sent = Store.sentKeys(c)
        val justSent = HashSet<String>()
        try {
            for (f in tree.listFiles()) {
                val name = f.name ?: continue
                if (!name.lowercase().endsWith(".csv")) continue
                val key = name + "|" + f.length()
                if (sent.contains(key)) continue
                val bytes = c.contentResolver.openInputStream(f.uri)?.use { it.readBytes() } ?: continue
                val ok = Tg.sendDocument(token, chat, name, bytes, "Новый OBD-лог Car Scanner: $name")
                if (ok) justSent.add(key)
            }
        } catch (e: Exception) {
            return Result.retry()
        }
        if (justSent.isNotEmpty()) Store.markSent(c, justSent)
        return Result.success()
    }

    companion object {
        private const val NAME = "obd2tg-scan"

        /** (Re)schedule the periodic scan (min interval on Android is 15 min). */
        fun schedule(c: Context) {
            val req = PeriodicWorkRequestBuilder<UploadWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(c)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }

        fun cancel(c: Context) {
            WorkManager.getInstance(c).cancelUniqueWork(NAME)
        }
    }
}
