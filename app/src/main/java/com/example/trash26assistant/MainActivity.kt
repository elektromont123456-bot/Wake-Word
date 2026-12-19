package com.example.trash26assistant

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import android.util.Base64

class MainActivity : Activity() {
    private val requestAudioPermission = 1001
    private val prefs by lazy { getSharedPreferences("trash26_security", MODE_PRIVATE) }
    private lateinit var status: TextView
    private lateinit var start: Button
    private var pinUnlocked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pinUnlocked = false
        stopService(Intent(this, VoiceAssistantService::class.java))
        prefs.edit().putBoolean("session_unlocked", false).apply()
        buildScreen()
        if (!prefs.contains("pin_hash")) showPinSetup() else showPinUnlock()
    }

    private fun buildScreen() {
        val title = TextView(this).apply {
            text = "Треш 26 — голосовой помощник"
            textSize = 23f
            setPadding(24, 32, 24, 20)
        }
        status = TextView(this).apply {
            textSize = 16f
            setPadding(24, 8, 24, 24)
        }
        start = Button(this).apply {
            text = "Запустить прослушивание"
            isEnabled = false
            setOnClickListener { startAssistant() }
        }
        val changePin = Button(this).apply {
            text = "Изменить PIN-код"
            setOnClickListener {
                if (pinUnlocked) showChangePin()
                else Toast.makeText(this@MainActivity, "Сначала разблокируйте приложение PIN-кодом", Toast.LENGTH_SHORT).show()
            }
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 24, 16, 16)
            addView(title)
            addView(status, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            addView(start)
            addView(changePin)
        }
        setContentView(layout)
        updateStatus()
    }

    private fun updateStatus() {
        status.text = if (pinUnlocked) {
            "Доступ открыт по PIN-коду. Распознавание фразы «Треш 26» и команд работает. Проверка личности по голосу пока не подключена."
        } else {
            "Приложение заблокировано. Введите PIN-код для продолжения."
        }
        start.isEnabled = pinUnlocked
    }

    private fun showPinSetup() {
        val first = EditText(this).apply {
            hint = "Придумайте PIN (4–12 цифр)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val second = EditText(this).apply {
            hint = "Повторите PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 8, 48, 0)
            addView(first)
            addView(second)
        }
        AlertDialog.Builder(this)
            .setTitle("Первоначальная настройка")
            .setMessage("Создайте личный PIN-код. Он будет храниться в виде криптографического хеша, а не открытым текстом.")
            .setView(box)
            .setCancelable(false)
            .setPositiveButton("Сохранить", null)
            .show().also { dialog ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    val a = first.text.toString()
                    val b = second.text.toString()
                    if (!a.matches(Regex("\\d{4,12}"))) {
                        first.error = "Нужно от 4 до 12 цифр"
                    } else if (a != b) {
                        second.error = "PIN-коды не совпадают"
                    } else {
                        savePin(a)
                        dialog.dismiss()
                        showPinUnlock()
                    }
                }
            }
    }

    private fun showPinUnlock() {
        val input = EditText(this).apply {
            hint = "PIN-код"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("Разблокировка")
            .setMessage("Введите PIN-код, созданный при первом запуске.")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("Войти", null)
            .show().also { dialog ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    if (verifyPin(input.text.toString())) {
                        pinUnlocked = true
                        prefs.edit().putBoolean("session_unlocked", true).apply()
                        dialog.dismiss()
                        updateStatus()
                    } else {
                        input.error = "Неверный PIN-код"
                        input.text.clear()
                    }
                }
            }
    }

    private fun showChangePin() {
        val oldPin = EditText(this).apply {
            hint = "Текущий PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val newPin = EditText(this).apply {
            hint = "Новый PIN (4–12 цифр)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 8, 48, 0)
            addView(oldPin)
            addView(newPin)
        }
        AlertDialog.Builder(this).setTitle("Изменение PIN").setView(box)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                val value = newPin.text.toString()
                if (!verifyPin(oldPin.text.toString())) {
                    Toast.makeText(this, "Неверный текущий PIN", Toast.LENGTH_LONG).show()
                } else if (!value.matches(Regex("\\d{4,12}"))) {
                    Toast.makeText(this, "Новый PIN должен содержать 4–12 цифр", Toast.LENGTH_LONG).show()
                } else {
                    savePin(value)
                    Toast.makeText(this, "PIN-код изменён", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun savePin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        prefs.edit()
            .putString("pin_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("pin_hash", Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    private fun verifyPin(pin: String): Boolean {
        val saltText = prefs.getString("pin_salt", null) ?: return false
        val hashText = prefs.getString("pin_hash", null) ?: return false
        return try {
            val salt = Base64.decode(saltText, Base64.NO_WRAP)
            val expected = Base64.decode(hashText, Base64.NO_WRAP)
            MessageDigest.isEqual(expected, derivePinHash(pin, salt))
        } catch (_: Exception) {
            false
        }
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 120_000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun startAssistant() {
        if (!pinUnlocked || !prefs.getBoolean("session_unlocked", false)) {
            Toast.makeText(this, "Сначала введите PIN-код", Toast.LENGTH_SHORT).show()
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), requestAudioPermission)
            return
        }
        val intent = Intent(this, VoiceAssistantService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        Toast.makeText(this, "Голосовой помощник запущен", Toast.LENGTH_SHORT).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == requestAudioPermission && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startAssistant()
        } else if (requestCode == requestAudioPermission) {
            Toast.makeText(this, "Без доступа к микрофону помощник не сможет слушать команды", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            pinUnlocked = false
            prefs.edit().putBoolean("session_unlocked", false).apply()
            stopService(Intent(this, VoiceAssistantService::class.java))
        }
        super.onDestroy()
    }
}
