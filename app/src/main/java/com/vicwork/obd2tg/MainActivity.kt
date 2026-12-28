package com.vicwork.obd2tg

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class MainActivity : Activity() {

    private val REQ_TREE = 101

    private lateinit var token: EditText
    private lateinit var chat: EditText
    private lateinit var folder: TextView
    private lateinit var status: TextView
    private lateinit var enabled: Switch

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        token = findViewById(R.id.token)
        chat = findViewById(R.id.chat)
        folder = findViewById(R.id.folder)
        status = findViewById(R.id.status)
        enabled = findViewById(R.id.enabled)

        token.setText(Store.token(this))
        chat.setText(Store.chatId(this))
        enabled.isChecked = Store.enabled(this)
        showFolder()

        findViewById<Button>(R.id.save).setOnClickListener {
            Store.setToken(this, token.text.toString())
            Store.setChatId(this, chat.text.toString())
            toast("Сохранено")
        }

        findViewById<Button>(R.id.pick).setOnClickListener {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            startActivityForResult(i, REQ_TREE)
        }

        enabled.setOnCheckedChangeListener { _, isOn ->
            Store.setEnabled(this, isOn)
            if (isOn) { UploadWorker.schedule(this); toast("Автоотправка включена") }
            else { UploadWorker.cancel(this); toast("Автоотправка выключена") }
        }

        findViewById<Button>(R.id.sendNow).setOnClickListener {
            Store.setToken(this, token.text.toString())
            Store.setChatId(this, chat.text.toString())
            WorkManager.getInstance(this)
                .enqueue(OneTimeWorkRequestBuilder<UploadWorker>().build())
            status.text = "Запущена отправка новых логов…"
        }

        findViewById<Button>(R.id.test).setOnClickListener {
            val t = token.text.toString().trim(); val ch = chat.text.toString().trim()
            if (t.isEmpty() || ch.isEmpty()) { toast("Заполни токен и Chat ID"); return@setOnClickListener }
            status.text = "Отправляю тест…"
            Thread {
                val ok = Tg.sendMessage(t, ch, "✅ ОБД→Телеграм: связь работает.")
                runOnUiThread { status.text = if (ok) "Тест отправлен (проверь чат)" else "Ошибка: проверь токен/Chat ID/интернет" }
            }.start()
        }

        if (Store.enabled(this)) UploadWorker.schedule(this)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_TREE && resultCode == RESULT_OK) {
            val uri: Uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            Store.setFolder(this, uri.toString())
            showFolder()
            toast("Папка выбрана")
        }
    }

    private fun showFolder() {
        val f = Store.folder(this)
        folder.text = if (f.isEmpty()) "Папка не выбрана"
        else "Папка: " + Uri.parse(f).lastPathSegment
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
}
