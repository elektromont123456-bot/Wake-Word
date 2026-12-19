package com.example.trash26assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val requestAudioPermission = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val title = TextView(this).apply {
            text = "Треш 26 — голосовой помощник"
            textSize = 22f
            setPadding(24, 32, 24, 24)
        }
        val info = TextView(this).apply {
            text = "Для запуска разрешите доступ к микрофону.\n\nВключите службу специальных возможностей, чтобы использовать команды управления телефоном."
            textSize = 16f
            setPadding(24, 8, 24, 24)
        }
        val start = Button(this).apply {
            text = "Запустить прослушивание"
            setOnClickListener { startAssistant() }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 24, 16, 16)
            addView(title)
            addView(info)
            addView(start)
        }
        setContentView(layout)
    }

    private fun startAssistant() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudioPermission)
            return
        }
        val intent = Intent(this, VoiceAssistantService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        Toast.makeText(this, "Помощник запущен", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestAudioPermission && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startAssistant()
        } else if (requestCode == requestAudioPermission) {
            Toast.makeText(this, "Без доступа к микрофону помощник не сможет слушать команды", Toast.LENGTH_LONG).show()
        }
    }
}
