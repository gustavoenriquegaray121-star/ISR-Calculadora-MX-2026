package com.gustavo.isrcalculadoramx2026

import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

/**
 * Asistente fiscal y laboral. Habla con el Worker de Cloudflare (la llave de Gemini vive alla,
 * nunca en la app). No guarda conversaciones: solo manda las ultimas preguntas para dar contexto.
 */
object AsistenteFiscal {

    private const val URL_CHAT = "https://isr-asistente.chisetoapp.workers.dev/chat"
    private const val PREFS = "asistente_fiscal"
    private const val CLAVE_ID = "dispositivo"
    private const val MAX_MENSAJE = 600
    private const val CODIGO_VOZ = 4711
    private var alOirVoz: ((String) -> Unit)? = null
    private const val SIN_CONEXION = "No pude conectarme. Revisa tu internet e inténtalo de nuevo."

    private class Respuesta(
        val ok: Boolean,
        val texto: String,
        val restantes: Int,
        val limite: Int,
        val premium: Boolean
    )

    /** La llama MainActivity cuando el dictado por voz termina. */
    fun alRecibirVoz(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != CODIGO_VOZ || resultCode != Activity.RESULT_OK) return
        val frases = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val dicho = if (frases != null && frases.isNotEmpty()) frases[0] else ""
        if (dicho.isNotBlank()) alOirVoz?.invoke(dicho)
    }

    private fun idDispositivo(ctx: Context): String {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var id = p.getString(CLAVE_ID, null)
        if (id == null || id.length < 16) {
            id = UUID.randomUUID().toString()
            p.edit().putString(CLAVE_ID, id).apply()
        }
        return id
    }

    private fun consultar(
        id: String,
        mensaje: String,
        historial: List<Pair<String, String>>,
        pantalla: String
    ): Respuesta {
        return try {
            val cuerpo = JSONObject()
            cuerpo.put("dispositivo", id)
            cuerpo.put("mensaje", mensaje)
            cuerpo.put("pantalla", pantalla)
            val arr = JSONArray()
            for (h in historial.takeLast(6)) {
                val o = JSONObject()
                o.put("rol", h.first)
                o.put("texto", h.second)
                arr.put(o)
            }
            cuerpo.put("historial", arr)

            val con = URL(URL_CHAT).openConnection() as HttpURLConnection
            con.requestMethod = "POST"
            con.connectTimeout = 15000
            con.readTimeout = 40000
            con.doOutput = true
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            con.outputStream.use { it.write(cuerpo.toString().toByteArray(Charsets.UTF_8)) }
            val codigo = con.responseCode
            val flujo = if (codigo in 200..299) con.inputStream else con.errorStream
            val crudo = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            con.disconnect()

            val j = JSONObject(crudo)
            if (j.optBoolean("ok", false)) {
                Respuesta(
                    true,
                    j.optString("respuesta", ""),
                    j.optInt("restantes", -1),
                    j.optInt("limite", -1),
                    j.optBoolean("premium", false)
                )
            } else {
                Respuesta(false, j.optString("mensaje", SIN_CONEXION), -1, -1, false)
            }
        } catch (e: Exception) {
            Respuesta(false, SIN_CONEXION, -1, -1, false)
        }
    }

    fun mostrar(act: Activity, pantalla: String) {
        val dens = act.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * dens).toInt()

        val dorado = Color.parseColor("#D4AF37")
        val doradoTexto = Color.parseColor("#FFD700")
        val verdeOscuro = Color.parseColor("#0B3D30")
        val marfil = Color.parseColor("#FCF8EC")
        val texto = Color.parseColor("#F5F5F5")
        val gris = Color.parseColor("#B9CBC4")

        val id = idDispositivo(act)
        val historial = ArrayList<Pair<String, String>>()
        var esperando = false
        var vozActiva = true
        var ttsListo = false
        var tts: TextToSpeech? = null
        tts = TextToSpeech(act) { estado ->
            if (estado == TextToSpeech.SUCCESS) {
                tts?.language = Locale("es", "MX")
                ttsListo = true
            }
        }

        fun serif(negrita: Boolean): Typeface =
            Typeface.create("serif", if (negrita) Typeface.BOLD else Typeface.NORMAL)

        fun caja(color: Int): GradientDrawable {
            val g = GradientDrawable()
            g.cornerRadius = dp(12).toFloat()
            g.setColor(color)
            g.setStroke(dp(2), dorado)
            return g
        }

        fun limpiar(s: String): String = s.replace("*", "").replace("#", "").trim()

        val dialogo = Dialog(act, android.R.style.Theme_Black_NoTitleBar)
        dialogo.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val raiz = LinearLayout(act)
        raiz.orientation = LinearLayout.VERTICAL
        raiz.background = ContextCompat.getDrawable(act, R.drawable.fondo_verde)
        raiz.setPadding(dp(12), dp(12), dp(12), dp(12))

        // Encabezado con el icono del asistente
        val cab = LinearLayout(act)
        cab.orientation = LinearLayout.HORIZONTAL
        cab.gravity = Gravity.CENTER_VERTICAL
        cab.setPadding(dp(12), dp(10), dp(12), dp(10))
        cab.background = caja(verdeOscuro)

        val icono = ImageView(act)
        icono.setImageResource(R.drawable.ic_asistente)
        icono.scaleType = ImageView.ScaleType.FIT_CENTER
        icono.setPadding(dp(8), dp(8), dp(8), dp(8))
        val circulo = GradientDrawable()
        circulo.shape = GradientDrawable.OVAL
        circulo.setColor(marfil)
        circulo.setStroke(dp(3), dorado)
        icono.background = circulo
        cab.addView(icono, LinearLayout.LayoutParams(dp(64), dp(64)))

        val bloqueTitulo = LinearLayout(act)
        bloqueTitulo.orientation = LinearLayout.VERTICAL
        bloqueTitulo.setPadding(dp(12), 0, 0, 0)
        val t1 = TextView(act)
        t1.text = "Asistente fiscal"
        t1.textSize = 22f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        t1.setOnLongClickListener {
            val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("id", id))
            Toast.makeText(act, "ID copiado", Toast.LENGTH_SHORT).show()
            true
        }
        val t2 = TextView(act)
        t2.text = "ISR, IVA, aguinaldo, finiquito y más"
        t2.textSize = 14f
        t2.setTextColor(texto)
        bloqueTitulo.addView(t1)
        bloqueTitulo.addView(t2)
        cab.addView(
            bloqueTitulo,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        raiz.addView(
            cab,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Conversacion
        val scroll = ScrollView(act)
        val lista = LinearLayout(act)
        lista.orientation = LinearLayout.VERTICAL
        lista.setPadding(dp(2), dp(8), dp(2), dp(8))
        scroll.addView(
            lista,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        raiz.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        fun burbuja(mensaje: String, usuario: Boolean): TextView {
            val tv = TextView(act)
            tv.text = mensaje
            tv.textSize = 17f
            tv.setPadding(dp(14), dp(10), dp(14), dp(10))
            val g = GradientDrawable()
            g.cornerRadius = dp(16).toFloat()
            if (usuario) {
                g.setColor(dorado)
                tv.setTextColor(Color.BLACK)
            } else {
                g.setColor(marfil)
                g.setStroke(dp(2), dorado)
                tv.setTextColor(verdeOscuro)
                tv.typeface = serif(false)
            }
            tv.background = g
            val p = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            p.setMargins(if (usuario) dp(48) else 0, dp(6), if (usuario) 0 else dp(48), dp(6))
            p.gravity = if (usuario) Gravity.END else Gravity.START
            lista.addView(tv, p)
            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
            return tv
        }

        burbuja(
            "Hola, soy tu asistente fiscal y laboral. Pregúntame sobre ISR, IVA, aguinaldo, " +
                "finiquito, RESICO, devolución anual, UMA o salario mínimo.",
            false
        )

        val tvRestantes = TextView(act)
        tvRestantes.text = "Tienes 1 consulta gratis al día. Con Premium tienes más."
        tvRestantes.textSize = 14f
        tvRestantes.setTextColor(doradoTexto)
        tvRestantes.gravity = Gravity.CENTER
        tvRestantes.setPadding(0, dp(4), 0, dp(6))
        raiz.addView(
            tvRestantes,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Entrada
        val fila = LinearLayout(act)
        fila.orientation = LinearLayout.HORIZONTAL
        fila.gravity = Gravity.CENTER_VERTICAL

        val et = EditText(act)
        et.hint = "Escribe o dicta tu pregunta"
        et.setHintTextColor(gris)
        et.setTextColor(Color.WHITE)
        et.textSize = 17f
        et.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        et.maxLines = 4
        et.minHeight = dp(52)
        et.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(MAX_MENSAJE))
        et.setBackgroundResource(R.drawable.edittext_gold_glow)
        et.setPadding(dp(12), dp(8), dp(12), dp(8))
        fila.addView(et, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val btnEnviar = AppCompatButton(act)
        btnEnviar.text = "ENVIAR"
        btnEnviar.textSize = 16f
        btnEnviar.setTypeface(null, Typeface.BOLD)
        btnEnviar.setTextColor(Color.BLACK)
        btnEnviar.setBackgroundResource(R.drawable.btn_dorado)
        val pEnviar = LinearLayout.LayoutParams(dp(104), dp(52))
        pEnviar.setMargins(dp(8), 0, 0, 0)
        fila.addView(btnEnviar, pEnviar)
        raiz.addView(
            fila,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Boton grande para hablar
        val btnHablar = AppCompatButton(act)
        btnHablar.text = "\uD83C\uDFA4  HABLAR"
        btnHablar.textSize = 18f
        btnHablar.setTypeface(null, Typeface.BOLD)
        btnHablar.setTextColor(Color.BLACK)
        btnHablar.setBackgroundResource(R.drawable.btn_dorado)
        val pHablar = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
        pHablar.setMargins(0, dp(8), 0, 0)
        raiz.addView(btnHablar, pHablar)

        // Botones de abajo
        val filaBotones = LinearLayout(act)
        filaBotones.orientation = LinearLayout.HORIZONTAL
        val btnVoz = AppCompatButton(act)
        btnVoz.text = "VOZ: SÍ"
        btnVoz.textSize = 15f
        btnVoz.setTypeface(null, Typeface.BOLD)
        btnVoz.setTextColor(dorado)
        btnVoz.setBackgroundResource(R.drawable.btn_herramienta)
        val btnVolver = AppCompatButton(act)
        btnVolver.text = "VOLVER"
        btnVolver.textSize = 15f
        btnVolver.setTypeface(null, Typeface.BOLD)
        btnVolver.setTextColor(dorado)
        btnVolver.setBackgroundResource(R.drawable.btn_herramienta)
        val pVoz = LinearLayout.LayoutParams(0, dp(48), 1f)
        pVoz.setMargins(0, 0, dp(6), 0)
        val pVolver = LinearLayout.LayoutParams(0, dp(48), 1f)
        pVolver.setMargins(dp(6), 0, 0, 0)
        filaBotones.addView(btnVoz, pVoz)
        filaBotones.addView(btnVolver, pVolver)
        val pFilaBot = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        pFilaBot.setMargins(0, dp(8), 0, 0)
        raiz.addView(filaBotones, pFilaBot)

        val aviso = TextView(act)
        aviso.text = "Es informativo y no sustituye a un contador. No escribas RFC, CURP ni datos " +
            "personales. No se guardan tus conversaciones."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.gravity = Gravity.CENTER
        aviso.setPadding(0, dp(8), 0, 0)
        raiz.addView(
            aviso,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        fun hablar(mensaje: String) {
            if (vozActiva && ttsListo) {
                tts?.speak(mensaje, TextToSpeech.QUEUE_FLUSH, null, "asistente")
            }
        }

        btnVoz.setOnClickListener {
            vozActiva = !vozActiva
            btnVoz.text = if (vozActiva) "VOZ: SÍ" else "VOZ: NO"
            if (!vozActiva) tts?.stop()
        }

        fun enviar() {
            if (esperando) return
            val m = et.text.toString().trim()
            if (m.isEmpty()) return
            esperando = true
            et.setText("")
            burbuja(m, true)
            val pensando = burbuja("Pensando…", false)
            btnEnviar.isEnabled = false
            tts?.stop()
            val copia = ArrayList(historial)
            Thread {
                val r = consultar(id, m, copia, pantalla)
                act.runOnUiThread {
                    esperando = false
                    btnEnviar.isEnabled = true
                    if (!dialogo.isShowing) return@runOnUiThread
                    val t = limpiar(r.texto)
                    pensando.text = if (t.isEmpty()) SIN_CONEXION else t
                    if (r.ok && t.isNotEmpty()) {
                        historial.add(Pair("usuario", m))
                        historial.add(Pair("asistente", t))
                        hablar(t)
                        if (r.restantes >= 0) {
                            tvRestantes.text = if (r.restantes == 0) {
                                "Ya no te quedan consultas hoy. Mañana se renuevan."
                            } else {
                                "Consultas que te quedan hoy: " + r.restantes
                            }
                        }
                    } else {
                        et.setText(m)
                        et.setSelection(et.text.length)
                    }
                    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                }
            }.start()
        }

        btnEnviar.setOnClickListener { enviar() }
        alOirVoz = { dicho ->
            et.setText(dicho)
            et.setSelection(et.text.length)
        }
        btnHablar.setOnClickListener {
            tts?.stop()
            val intento = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intento.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            intento.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            intento.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora")
            try {
                act.startActivityForResult(intento, CODIGO_VOZ)
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(
                    act,
                    "Tu teléfono no tiene dictado por voz. Usa el micrófono de tu teclado.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        btnVolver.setOnClickListener { dialogo.dismiss() }
        dialogo.setOnDismissListener {
            alOirVoz = null
            tts?.stop()
            tts?.shutdown()
        }

        dialogo.setContentView(raiz)
        dialogo.show()
    }
}
