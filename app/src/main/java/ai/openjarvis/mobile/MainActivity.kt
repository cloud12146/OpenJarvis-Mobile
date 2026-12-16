package ai.openjarvis.mobile

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private lateinit var prefs: SharedPreferences
    private lateinit var endpoint: EditText
    private lateinit var apiKey: EditText
    private lateinit var status: TextView
    private lateinit var transcript: LinearLayout
    private lateinit var input: EditText
    private lateinit var sendButton: Button
    private lateinit var micButton: Button
    private lateinit var modelLabel: TextView
    private var model = "openai/gpt-oss-20b"
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private val messages = JSONArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("openjarvis_mobile", MODE_PRIVATE)
        tts = TextToSpeech(this, this)
        buildUi()
        endpoint.setText(prefs.getString("endpoint", "https://api.groq.com/openai/v1"))
        apiKey.setText(prefs.getString("api_key", ""))
        addBubble("OpenJarvis Mobile ready. Add your Groq API key, then tap SAVE & CONNECT.", false)
        messages.put(JSONObject().put("role", "system").put("content", "You are OpenJarvis, a helpful personal AI assistant. Reply naturally in the language used by the user, especially Hindi and Hinglish. Keep answers clear and practical."))
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 12)
            setBackgroundColor(0xFFF7F8FC.toInt())
        }
        val title = TextView(this).apply {
            text = "OpenJarvis"
            textSize = 26f
            setTextColor(0xFF17213B.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        root.addView(title)
        root.addView(TextView(this).apply {
            text = "Personal AI • Android companion"
            textSize = 13f
            setTextColor(0xFF69738A.toInt())
        })
        status = TextView(this).apply {
            text = "● Not connected"
            textSize = 13f
            setPadding(0, 12, 0, 8)
            setTextColor(0xFFB05B24.toInt())
        }
        root.addView(status)

        endpoint = EditText(this).apply {
            hint = "OpenJarvis server URL (e.g. https://your-server)"
            textSize = 14f
            isSingleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        root.addView(endpoint, matchWidth())
        apiKey = EditText(this).apply {
            hint = "API key (optional)"
            textSize = 14f
            isSingleLine = true
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        root.addView(apiKey, matchWidth())
        val connect = Button(this).apply {
            text = "SAVE & CONNECT"
            setOnClickListener { connectServer() }
        }
        root.addView(connect, matchWidth())
        modelLabel = TextView(this).apply {
            text = "Model: not loaded"
            textSize = 12f
            setTextColor(0xFF69738A.toInt())
            setPadding(0, 4, 0, 8)
        }
        root.addView(modelLabel)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(0xFFFFFFFF.toInt())
            setPadding(12, 10, 12, 10)
        }
        transcript = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val composer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        input = EditText(this).apply {
            hint = "Message OpenJarvis…"
            textSize = 15f
            maxLines = 4
            imeOptions = EditorInfo.IME_ACTION_SEND
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_SEND) { sendMessage(); true } else false
            }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        micButton = Button(this).apply {
            text = "🎙"
            setOnClickListener { startVoiceInput() }
        }
        composer.addView(micButton)
        sendButton = Button(this).apply {
            text = "Send"
            setOnClickListener { sendMessage() }
        }
        composer.addView(sendButton)
        root.addView(composer)
        setContentView(root)
    }

    private fun matchWidth() = LinearLayout.LayoutParams(-1, -2)

    private fun addBubble(text: String, user: Boolean) {
        val bubble = TextView(this).apply {
            this.text = (if (user) "YOU\n" else "OPENJARVIS\n") + text
            textSize = 15f
            setTextColor(if (user) 0xFFFFFFFF.toInt() else 0xFF202A40.toInt())
            setPadding(14, 12, 14, 12)
            setBackgroundColor(if (user) 0xFF3157D5.toInt() else 0xFFF0F2F8.toInt())
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(0, 6, 0, 8)
        }
        transcript.addView(bubble, lp)
    }

    private fun baseUrl(): String = endpoint.text.toString().trim().trimEnd('/')

    private fun authBuilder(url: String): Request.Builder {
        val b = Request.Builder().url(url)
        val key = apiKey.text.toString().trim()
        if (key.isNotEmpty()) b.header("Authorization", "Bearer $key")
        return b
    }

    private fun connectServer() {
        val base = baseUrl()
        if (!base.startsWith("https://")) {
            status.text = "● Use a secure HTTPS API URL"; return
        }
        if (apiKey.text.toString().trim().isEmpty()) {
            status.text = "● Enter your Groq API key"; return
        }
        prefs.edit().putString("endpoint", base).apply()
        status.text = "● Checking Groq API…"
        val req = authBuilder("$base/models").get().build()
        http.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = runOnUiThread {
                status.text = "● Connection failed: ${e.localizedMessage}"
            }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val responseText = it.body?.string().orEmpty()
                    runOnUiThread {
                        if (it.isSuccessful) {
                            try {
                                val data = JSONObject(responseText).optJSONArray("data")
                                val ids = mutableListOf<String>()
                                if (data != null) {
                                    for (i in 0 until data.length()) {
                                        val id = data.getJSONObject(i).optString("id")
                                        if (id.isNotBlank()) ids.add(id)
                                    }
                                }
                                model = if (ids.contains("openai/gpt-oss-20b")) "openai/gpt-oss-20b"
                                        else ids.firstOrNull() ?: "openai/gpt-oss-20b"
                                modelLabel.text = "Model: $model"
                                status.text = "● Connected to online AI"
                                status.setTextColor(0xFF16845D.toInt())
                            } catch (_: Exception) {
                                status.text = "● Connected, but model list could not be read"
                            }
                        } else {
                            status.text = when (it.code) {
                                401, 403 -> "● API key invalid or access denied"
                                429 -> "● Free API limit reached. Try again later."
                                else -> "● API error HTTP ${it.code}"
                            }
                        }
                    }
                }
            }
        })
    }

    private fun loadModels() {
        val req = authBuilder("${baseUrl()}/v1/models").get().build()
        http.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!it.isSuccessful) return
                    val body = it.body?.string() ?: return
                    val data = JSONObject(body).optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        model = data.getJSONObject(0).optString("id", "default")
                        runOnUiThread { modelLabel.text = "Model: $model" }
                    }
                }
            }
        })
    }

    private fun sendMessage() {
        val prompt = input.text.toString().trim()
        if (prompt.isEmpty()) return
        input.setText("")
        addBubble(prompt, true)
        messages.put(JSONObject().put("role", "user").put("content", prompt))
        sendButton.isEnabled = false
        status.text = "● Thinking…"
        val body = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.7)
            .put("max_tokens", 700)
            .put("stream", false)
            .toString()
            .toRequestBody(jsonType)
        val req = authBuilder("${baseUrl()}/v1/chat/completions")
            .post(body).build()
        http.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = runOnUiThread {
                sendButton.isEnabled = true
                status.text = "● Request failed: ${e.localizedMessage}"
                addBubble("Could not reach the server. Check the URL and connection.", false)
                messages.remove(messages.length() - 1)
            }
            override fun onResponse(call: Call, response: Response) {
                response.use {
                    val text = it.body?.string().orEmpty()
                    runOnUiThread {
                        sendButton.isEnabled = true
                        if (!it.isSuccessful) {
                            status.text = "● API error HTTP ${it.code}"
                            addBubble("Server error (${it.code}). Check server logs and API configuration.", false)
                            messages.remove(messages.length() - 1)
                        } else {
                            val answer = try {
                                JSONObject(text).getJSONArray("choices")
                                    .getJSONObject(0).getJSONObject("message").optString("content")
                            } catch (_: Exception) { "The server returned an unreadable response." }
                            addBubble(answer, false)
                            messages.put(JSONObject().put("role", "assistant").put("content", answer))
                            status.text = "● Connected"
                            speak(answer)
                        }
                    }
                }
            }
        })
    }

    private fun startVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition is not available on this device.", Toast.LENGTH_LONG).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 41)
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { runOnUiThread { status.text = "● Listening…" } }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) { runOnUiThread { status.text = "● Voice input stopped ($error)" } }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    runOnUiThread { if (!spoken.isNullOrBlank()) { input.setText(spoken); sendMessage() } }
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "बोलिए…")
            }
            sr.startListening(intent)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) startVoiceInput()
    }

    private fun speak(text: String) {
        if (text.isNotBlank()) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "openjarvis-reply")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            tts?.language = Locale("hi", "IN")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
