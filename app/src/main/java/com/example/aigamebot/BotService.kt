package com.example.aigamebot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

class BotService : AccessibilityService() {

    companion object {
        var apiKey: String = ""
        var currentTask: String = "Зайди в Яндекс Игры и нажми играть"
    }

    private val client = OkHttpClient()
    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        handler.postDelayed(loopRunnable, 2000)
    }

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            if (apiKey.isNotEmpty()) {
                captureAndThink()
            }
            handler.postDelayed(this, 2500)
        }
    }

    private fun captureAndThink() {
        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            mainExecutor,
            object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    val hardwareBitmap = Bitmap.wrapHardwareBuffer(
                        screenshot.hardwareBuffer,
                        screenshot.colorSpace
                    )
                    val softwareBitmap = hardwareBitmap?.copy(Bitmap.Config.ARGB_8888, false)
                    screenshot.hardwareBuffer.close()
                    softwareBitmap?.let { sendToGemini(it) }
                }

                override fun onFailure(errorCode: Int) {}
            }
        )
    }

    private fun sendToGemini(bitmap: Bitmap) {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 50, stream)
        val base64Image = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)

        val prompt = "Ты ИИ-агент управления телефоном. Задача: '$currentTask'. " +
                "Посмотри на скриншот (${bitmap.width}x${bitmap.height}) и верни ТОЛЬКО JSON: " +
                "{\"x\": число, \"y\": число} куда нажать, или {\"x\": -1, \"y\": -1} если ждать."

        val jsonBody = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().put("text", prompt))
                    put(JSONObject().put("inline_data", JSONObject().apply {
                        put("mime_type", "image/jpeg")
                        put("data", base64Image)
                    }))
                })
            }))
        }

        val url = "https://googleapis.com"
        val request = Request.Builder()
            .url(url)
            .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: return
                try {
                    val text = JSONObject(body)
                        .getJSONArray("candidates").getJSONObject(0)
                        .getJSONObject("content").getJSONArray("parts")
                        .getJSONObject(0).getString("text")
                    val cleanJson = text.substringAfter("{").substringBefore("}")
                    val coords = JSONObject("{$cleanJson}")
                    val x = coords.getInt("x")
                    val y = coords.getInt("y")
                    if (x > 0 && y > 0) {
                        performTap(x.toFloat(), y.toFloat())
                    }
                } catch (_: Exception) {}
            }
        })
    }

    private fun performTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { isRunning = false }
    override fun onDestroy() { isRunning = false; super.onDestroy() }
}
