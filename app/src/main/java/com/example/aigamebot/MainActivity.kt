package com.example.aigamebot

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 80, 50, 50)
        }

        val info = TextView(this).apply {
            text = "1. Впиши свой API-ключ Google AI Studio\n2. Напиши задачу для бота\n3. Включи бота в Спец. возможностях"
            textSize = 16f
        }

        val apiKeyInput = EditText(this).apply {
            hint = "Вставь API ключ (AIza...)"
            setText(BotService.apiKey)
        }

        val taskInput = EditText(this).apply {
            hint = "Задача (напр. Открой Яндекс Игры)"
            setText(BotService.currentTask)
        }

        val saveBtn = Button(this).apply {
            text = "Сохранить настройки"
            setOnClickListener {
                BotService.apiKey = apiKeyInput.text.toString().trim()
                BotService.currentTask = taskInput.text.toString().trim()
                Toast.makeText(this@MainActivity, "Сохранено!", Toast.LENGTH_SHORT).show()
            }
        }

        val accessBtn = Button(this).apply {
            text = "Открыть Спец. возможности (Включить бота)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        layout.addView(info)
        layout.addView(apiKeyInput)
        layout.addView(taskInput)
        layout.addView(saveBtn)
        layout.addView(accessBtn)
        setContentView(layout)
    }
}
