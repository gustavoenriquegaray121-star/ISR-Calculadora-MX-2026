package com.gustavo.isrcalculadoramx2026

import android.Manifest
import android.app.Activity
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.text.InputFilter
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID

/**
 * Asistente fiscal y laboral. Habla con el Worker de Cloudflare (la llave de Gemini vive alla,
 * nunca en la app). La conversacion y la libreta de memoria se guardan SOLO en el telefono.
 * Cada respuesta tiene el enlace REPORTAR (exigido por Google Play para apps con IA).
 */
object AsistenteFiscal {

    private const val URL_CHAT = "https://isr-asistente.chisetoapp.workers.dev/chat"
    private const val URL_REPORTE = "https://isr-asistente.chisetoapp.workers.dev/reportar"
    private const val PREFS = "asistente_fiscal"
    private const val CLAVE_ID = "dispositivo"
    private const val CLAVE_HIST = "historial_json"
    private const val CLAVE_LIBRETA = "libreta"
    private const val MAX_GUARDADOS = 40
    private const val MAX_MENSAJE = 600
    private const val CODIGO_VOZ = 4711
    private var alOirVoz: ((String) -> Unit)? = null
    private const val SIN_CONEXION = "No pude conectarme. Revisa tu internet e inténtalo de nuevo."

    // Iconos dibujados con trazos vectoriales (viewport 24x24), asi no hace falta agregar archivos.
    private const val RUTA_MIC =
        "M12,14c1.66,0 2.99,-1.34 2.99,-3L15,5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3z" +
            "M17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11L5,11c0,3.41 2.72,6.23 6,6.72L11,21h2v-3.28" +
            "c3.28,-0.48 6,-3.3 6,-6.72h-1.7z"
    private const val RUTA_VOZ_SI =
        "M3,9v6h4l5,5V4L7,9H3z" +
            "M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05c1.48,-0.73 2.5,-2.25 2.5,-4.02z" +
            "M14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77" +
            "s-2.99,-7.86 -7,-8.77z"
    private const val RUTA_VOZ_NO =
        "M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v2.21l2.45,2.45c0.03,-0.2 0.05,-0.41 0.05,-0.63z" +
            "M19,12c0,0.94 -0.2,1.82 -0.54,2.64l1.51,1.51C20.63,14.91 21,13.5 21,12c0,-4.28 -2.99,-7.86 -7,-8.77" +
            "v2.06c2.89,0.86 5,3.54 5,6.71z" +
            "M4.27,3L3,4.27 7.73,9L3,9v6h4l5,5v-6.73l4.25,4.25c-0.67,0.52 -1.42,0.93 -2.25,1.18v2.06" +
            "c1.38,-0.31 2.63,-0.95 3.69,-1.81L19.73,21 21,19.73l-9,-9L4.27,3z" +
            "M12,4L9.91,6.09 12,8.18L12,4z"

    private class IconoVector(datos: String, color: Int) : Drawable() {
        private val ruta: Path = PathParser.createPathFromPathData(datos)
        private val pincel = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            pincel.color = color
            pincel.style = Paint.Style.FILL
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            val escala = Math.min(b.width(), b.height()) / 24f
            canvas.save()
            canvas.translate(
                b.left + (b.width() - 24f * escala) / 2f,
                b.top + (b.height() - 24f * escala) / 2f
            )
            canvas.scale(escala, escala)
            canvas.drawPath(ruta, pincel)
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) {
            pincel.alpha = alpha
        }

        override fun setColorFilter(filtro: ColorFilter?) {
            pincel.colorFilter = filtro
        }

        @Suppress("OVERRIDE_DEPRECATION")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class Respuesta(
        val ok: Boolean,
        val texto: String,
        val restantes: Int,
        val limite: Int,
        val premium: Boolean,
        val libreta: String?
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
        pantalla: String,
        libreta: String,
        datosApp: String
    ): Respuesta {
        // Con internet lento se reintenta una vez antes de rendirse.
        val r = consultarUnaVez(id, mensaje, historial, pantalla, libreta, datosApp)
        if (!r.ok && r.texto == SIN_CONEXION) {
            try { Thread.sleep(2000) } catch (e: InterruptedException) { }
            return consultarUnaVez(id, mensaje, historial, pantalla, libreta, datosApp)
        }
        return r
    }

    private fun consultarUnaVez(
        id: String,
        mensaje: String,
        historial: List<Pair<String, String>>,
        pantalla: String,
        libreta: String,
        datosApp: String
    ): Respuesta {
        return try {
            val cuerpo = JSONObject()
            cuerpo.put("dispositivo", id)
            cuerpo.put("mensaje", mensaje)
            cuerpo.put("pantalla", pantalla)
            cuerpo.put("libreta", libreta)
            cuerpo.put("datosApp", datosApp)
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
            con.connectTimeout = 30000
            con.readTimeout = 90000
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
                    j.optBoolean("premium", false),
                    if (j.has("libreta")) j.optString("libreta", "") else null
                )
            } else {
                Respuesta(false, j.optString("mensaje", SIN_CONEXION), -1, -1, false, null)
            }
        } catch (e: Exception) {
            Respuesta(false, SIN_CONEXION, -1, -1, false, null)
        }
    }

    /** Envia al Worker el reporte de una respuesta (incorrecta, ofensiva u otro). Devuelve el mensaje para el usuario. */
    private fun enviarReporte(id: String, motivo: String, pregunta: String, respuesta: String): String {
        return try {
            val cuerpo = JSONObject()
            cuerpo.put("dispositivo", id)
            cuerpo.put("motivo", motivo)
            cuerpo.put("pregunta", pregunta)
            cuerpo.put("respuesta", respuesta)
            val con = URL(URL_REPORTE).openConnection() as HttpURLConnection
            con.requestMethod = "POST"
            con.connectTimeout = 20000
            con.readTimeout = 30000
            con.doOutput = true
            con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            con.outputStream.use { it.write(cuerpo.toString().toByteArray(Charsets.UTF_8)) }
            val codigo = con.responseCode
            val flujo = if (codigo in 200..299) con.inputStream else con.errorStream
            val crudo = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            con.disconnect()
            JSONObject(crudo).optString("mensaje", SIN_CONEXION)
        } catch (e: Exception) {
            SIN_CONEXION
        }
    }

    private fun leerHistorial(ctx: Context): ArrayList<Pair<String, String>> {
        val lista = ArrayList<Pair<String, String>>()
        try {
            val txt = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(CLAVE_HIST, null)
            if (txt != null) {
                val arr = JSONArray(txt)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    lista.add(Pair(o.optString("rol"), o.optString("texto")))
                }
            }
        } catch (e: Exception) {
            lista.clear()
        }
        return lista
    }

    private fun guardarHistorial(ctx: Context, lista: List<Pair<String, String>>) {
        val arr = JSONArray()
        for (h in lista.takeLast(MAX_GUARDADOS)) {
            val o = JSONObject()
            o.put("rol", h.first)
            o.put("texto", h.second)
            arr.put(o)
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(CLAVE_HIST, arr.toString()).apply()
    }

    private fun resumenCalculos(): String {
        val d = SesionCalculos.sueldo ?: return ""
        fun m(v: Double): String = String.format(Locale.US, "%,.2f", v)
        return "Sueldo mensual bruto \$" + m(d.bruto) + ", deducciones \$" + m(d.deducciones) +
            ", IMSS \$" + m(d.imss) + ", ISR \$" + m(d.isr) + ", neto \$" + m(d.neto) + "."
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
        val prefs = act.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val historial = leerHistorial(act)
        var libreta = prefs.getString(CLAVE_LIBRETA, "") ?: ""
        val manejador = Handler(Looper.getMainLooper())
        var animando: Runnable? = null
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

        fun limpiar(s: String): String = s.replace("#", "").trim()

        fun plano(s: String): String = s.replace("*", "").replace("#", "").trim()

        // Texto entre ** ** se muestra en negritas (las cantidades resaltan)
        fun formatear(s: String): CharSequence {
            val sb = SpannableStringBuilder()
            val partes = s.replace("#", "").split("**")
            for ((i, p) in partes.withIndex()) {
                val limpio = p.replace("*", "")
                val ini = sb.length
                sb.append(limpio)
                if (i % 2 == 1 && limpio.isNotEmpty()) {
                    sb.setSpan(StyleSpan(Typeface.BOLD), ini, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
            return sb
        }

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
        t1.text = "Asistente Fiscal/Laboral"
        t1.textSize = 16f
        t1.maxLines = 1
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        t1.setOnLongClickListener {
            val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("id", id))
            Toast.makeText(act, "ID copiado", Toast.LENGTH_SHORT).show()
            true
        }
        val t2 = TextView(act)
        t2.text = "ISR, IVA, aguinaldo, finiquito, despido y más"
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

        // Preguntas frecuentes (se llenan al tocar; el usuario decide cuando enviar)
        val chipsScroll = HorizontalScrollView(act)
        chipsScroll.isHorizontalScrollBarEnabled = false
        val chipsFila = LinearLayout(act)
        chipsFila.orientation = LinearLayout.HORIZONTAL
        chipsFila.setPadding(0, dp(8), 0, dp(4))
        chipsScroll.addView(chipsFila)
        raiz.addView(
            chipsScroll,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        val preguntasFrecuentes = listOf(
            "¿Cuánto es mi aguinaldo exento de ISR?",
            "¿Cómo se calcula mi finiquito?",
            "¿Qué me corresponde si me despiden?",
            "¿Qué gastos puedo deducir en mi anual?",
            "¿Qué es RESICO y me conviene?",
            "¿Cuánto es la UMA y el salario mínimo?"
        )
        val chipsVistas = ArrayList<TextView>()
        for (q in preguntasFrecuentes) {
            val chip = TextView(act)
            chip.text = q
            chip.textSize = 14f
            chip.setTextColor(doradoTexto)
            chip.setPadding(dp(14), dp(8), dp(14), dp(8))
            val gc = GradientDrawable()
            gc.cornerRadius = dp(20).toFloat()
            gc.setColor(verdeOscuro)
            gc.setStroke(dp(1), dorado)
            chip.background = gc
            val pc = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            pc.setMargins(0, 0, dp(8), 0)
            chipsFila.addView(chip, pc)
            chipsVistas.add(chip)
        }

        // Conversacion (con el escudo como marca de agua)
        val marco = FrameLayout(act)
        val marca = ImageView(act)
        marca.setImageResource(R.drawable.ic_asistente)
        marca.alpha = 0.07f
        marca.scaleType = ImageView.ScaleType.FIT_CENTER
        marco.addView(marca, FrameLayout.LayoutParams(dp(240), dp(240), Gravity.CENTER))
        val scroll = ScrollView(act)
        val lista = LinearLayout(act)
        lista.orientation = LinearLayout.VERTICAL
        lista.setPadding(dp(2), dp(8), dp(2), dp(8))
        scroll.addView(
            lista,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        marco.addView(
            scroll,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        raiz.addView(marco, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        fun burbuja(mensaje: String, usuario: Boolean): TextView {
            val tv = TextView(act)
            tv.text = formatear(mensaje)
            tv.textSize = 17f
            tv.setPadding(dp(16), dp(12), dp(16), dp(12))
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
            p.setMargins(if (usuario) dp(48) else 0, dp(8), if (usuario) 0 else dp(8), dp(8))
            p.gravity = if (usuario) Gravity.END else Gravity.START
            lista.addView(tv, p)
            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
            return tv
        }

        fun acciones(mensaje: String, pregunta: String) {
            val fila2 = LinearLayout(act)
            fila2.orientation = LinearLayout.HORIZONTAL
            fun enlace(t: String, alTocar: () -> Unit): TextView {
                val v = TextView(act)
                v.text = t
                v.textSize = 13f
                v.setTypeface(null, Typeface.BOLD)
                v.setTextColor(doradoTexto)
                v.setPadding(dp(10), dp(6), dp(14), dp(6))
                v.setOnClickListener { alTocar() }
                return v
            }
            fila2.addView(enlace("COPIAR") {
                val cm = act.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("respuesta", plano(mensaje)))
                Toast.makeText(act, "Respuesta copiada", Toast.LENGTH_SHORT).show()
            })
            fila2.addView(enlace("COMPARTIR") {
                val envio = Intent(Intent.ACTION_SEND)
                envio.type = "text/plain"
                envio.putExtra(Intent.EXTRA_TEXT, plano(mensaje) + "\n\n— Asistente fiscal y laboral, ISR Calculadora MX")
                act.startActivity(Intent.createChooser(envio, "Compartir respuesta"))
            })
            fila2.addView(enlace("REPORTAR") {
                val motivos = arrayOf("Es incorrecta", "Es ofensiva o inapropiada", "Otro problema")
                val claves = arrayOf("incorrecta", "ofensiva", "otro")
                val d = Dialog(act)
                d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
                val tarjeta = LinearLayout(act)
                tarjeta.orientation = LinearLayout.VERTICAL
                tarjeta.setPadding(dp(20), dp(20), dp(20), dp(16))
                tarjeta.background = caja(verdeOscuro)

                val titulo = TextView(act)
                titulo.text = "Reportar esta respuesta"
                titulo.textSize = 20f
                titulo.typeface = serif(true)
                titulo.setTextColor(dorado)
                titulo.gravity = Gravity.CENTER
                tarjeta.addView(titulo)

                val rayita = View(act)
                rayita.setBackgroundColor(dorado)
                val pRayita = LinearLayout.LayoutParams(dp(64), dp(2))
                pRayita.gravity = Gravity.CENTER_HORIZONTAL
                pRayita.setMargins(0, dp(10), 0, dp(10))
                tarjeta.addView(rayita, pRayita)

                val pregunta2 = TextView(act)
                pregunta2.text = "¿Qué pasó con esta respuesta?"
                pregunta2.textSize = 15f
                pregunta2.setTextColor(texto)
                pregunta2.gravity = Gravity.CENTER
                tarjeta.addView(pregunta2)

                for (i in motivos.indices) {
                    val b = AppCompatButton(act)
                    b.text = motivos[i]
                    b.textSize = 15f
                    b.setTypeface(null, Typeface.BOLD)
                    b.setTextColor(doradoTexto)
                    b.setBackgroundResource(R.drawable.btn_herramienta)
                    b.isAllCaps = false
                    b.setOnClickListener {
                        d.dismiss()
                        Toast.makeText(act, "Enviando reporte...", Toast.LENGTH_SHORT).show()
                        Thread {
                            val resultado = enviarReporte(id, claves[i], pregunta, plano(mensaje))
                            act.runOnUiThread { Toast.makeText(act, resultado, Toast.LENGTH_LONG).show() }
                        }.start()
                    }
                    val pb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
                    pb.setMargins(0, dp(10), 0, 0)
                    tarjeta.addView(b, pb)
                }

                val cancelar = TextView(act)
                cancelar.text = "CANCELAR"
                cancelar.textSize = 14f
                cancelar.setTypeface(null, Typeface.BOLD)
                cancelar.setTextColor(gris)
                cancelar.gravity = Gravity.CENTER
                cancelar.setPadding(dp(12), dp(14), dp(12), dp(6))
                cancelar.setOnClickListener { d.dismiss() }
                tarjeta.addView(
                    cancelar,
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                )

                d.setContentView(tarjeta)
                d.window?.setBackgroundDrawableResource(android.R.color.transparent)
                d.window?.setLayout(
                    (act.resources.displayMetrics.widthPixels * 0.9).toInt(),
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                d.show()
            })
            val pa = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            pa.gravity = Gravity.START
            lista.addView(fila2, pa)
        }

        fun saludo() {
            burbuja(
                "Hola, soy tu asistente fiscal y laboral. Pregúntame sobre ISR, IVA, aguinaldo, " +
                    "finiquito, despido, RESICO, devolución anual, UMA o salario mínimo.",
                false
            )
        }

        if (historial.isEmpty()) {
            saludo()
        } else {
            var ultimaPregunta = ""
            for (h in historial) {
                val esUsuario = h.first == "usuario"
                burbuja(h.second, esUsuario)
                if (esUsuario) ultimaPregunta = h.second else acciones(h.second, ultimaPregunta)
            }
        }

        val tvRestantes = TextView(act)
        tvRestantes.text = "Consulta gratis: 1 al día. Con Premium tienes más."
        tvRestantes.textSize = 13f
        tvRestantes.setTextColor(doradoTexto)
        tvRestantes.gravity = Gravity.CENTER
        tvRestantes.setPadding(0, dp(2), 0, dp(4))
        raiz.addView(
            tvRestantes,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Entrada: caja de texto + microfono compacto + ENVIAR
        val fila = LinearLayout(act)
        fila.orientation = LinearLayout.HORIZONTAL
        fila.gravity = Gravity.CENTER_VERTICAL

        val et = EditText(act)
        val pistaNormal = "Escribe o dicta tu pregunta"
        et.hint = pistaNormal
        et.setHintTextColor(gris)
        et.setTextColor(Color.WHITE)
        et.textSize = 16f
        et.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE
        et.maxLines = 4
        et.minHeight = dp(48)
        et.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(MAX_MENSAJE))
        et.setBackgroundResource(R.drawable.edittext_gold_glow)
        et.setPadding(dp(12), dp(6), dp(12), dp(6))
        fila.addView(et, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val colorMic = Color.parseColor("#0B2E22")
        val colorMicEscuchando = Color.parseColor("#C62828")
        val btnMic = ImageView(act)
        btnMic.setBackgroundResource(R.drawable.btn_dorado)
        btnMic.setImageDrawable(IconoVector(RUTA_MIC, colorMic))
        btnMic.scaleType = ImageView.ScaleType.FIT_CENTER
        btnMic.setPadding(dp(11), dp(11), dp(11), dp(11))
        btnMic.isClickable = true
        btnMic.contentDescription = "Hablar para dictar la pregunta"
        val pMic = LinearLayout.LayoutParams(dp(48), dp(48))
        pMic.setMargins(dp(8), 0, 0, 0)
        fila.addView(btnMic, pMic)

        val btnEnviar = AppCompatButton(act)
        btnEnviar.text = "ENVIAR"
        btnEnviar.textSize = 14f
        btnEnviar.setTypeface(null, Typeface.BOLD)
        btnEnviar.setTextColor(Color.BLACK)
        btnEnviar.setBackgroundResource(R.drawable.btn_dorado)
        val pEnviar = LinearLayout.LayoutParams(dp(92), dp(48))
        pEnviar.setMargins(dp(8), 0, 0, 0)
        fila.addView(btnEnviar, pEnviar)
        raiz.addView(
            fila,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Los dos permisos/resultados se registran en la pantalla, asi funciona en cualquier pantalla.
        val registro = (act as? ComponentActivity)?.activityResultRegistry
        val lanzadorVoz = registro?.register(
            "voz_asistente_" + System.nanoTime(),
            ActivityResultContracts.StartActivityForResult()
        ) { res -> alRecibirVoz(CODIGO_VOZ, res.resultCode, res.data) }
        var alConcederMicrofono: (Boolean) -> Unit = { }
        val lanzadorPermiso = registro?.register(
            "permiso_mic_" + System.nanoTime(),
            ActivityResultContracts.RequestPermission()
        ) { concedido -> alConcederMicrofono(concedido) }

        // Botones de abajo: bocina compacta, BORRAR MEMORIA y VOLVER
        val filaBotones = LinearLayout(act)
        filaBotones.orientation = LinearLayout.HORIZONTAL
        filaBotones.gravity = Gravity.CENTER_VERTICAL

        val azulVoz = Color.parseColor("#38BDF8")
        val grisVoz = Color.parseColor("#9E9E9E")
        val btnVoz = ImageView(act)
        btnVoz.setBackgroundResource(R.drawable.btn_herramienta)
        btnVoz.setImageDrawable(IconoVector(RUTA_VOZ_SI, azulVoz))
        btnVoz.scaleType = ImageView.ScaleType.FIT_CENTER
        btnVoz.setPadding(dp(10), dp(10), dp(10), dp(10))
        btnVoz.isClickable = true
        btnVoz.contentDescription = "Activar o silenciar la voz"

        val btnBorrar = AppCompatButton(act)
        btnBorrar.text = "BORRAR MEMORIA"
        btnBorrar.textSize = 13f
        btnBorrar.setTypeface(null, Typeface.BOLD)
        btnBorrar.setTextColor(dorado)
        btnBorrar.setBackgroundResource(R.drawable.btn_herramienta)
        val btnVolver = AppCompatButton(act)
        btnVolver.text = "VOLVER"
        btnVolver.textSize = 14f
        btnVolver.setTypeface(null, Typeface.BOLD)
        btnVolver.setTextColor(dorado)
        btnVolver.setBackgroundResource(R.drawable.btn_herramienta)
        filaBotones.addView(btnVoz, LinearLayout.LayoutParams(dp(48), dp(44)))
        val pBorrar = LinearLayout.LayoutParams(0, dp(44), 1f)
        pBorrar.setMargins(dp(10), 0, dp(10), 0)
        filaBotones.addView(btnBorrar, pBorrar)
        filaBotones.addView(btnVolver, LinearLayout.LayoutParams(dp(112), dp(44)))
        val pFilaBot = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        pFilaBot.setMargins(0, dp(10), 0, 0)
        raiz.addView(filaBotones, pFilaBot)

        val aviso = TextView(act)
        aviso.text = "Es informativo y no sustituye a un contador ni a un abogado. No escribas RFC, CURP " +
            "ni datos personales. Tu conversación se guarda solo en tu teléfono; puedes borrarla " +
            "con BORRAR MEMORIA."
        aviso.textSize = 11f
        aviso.setTextColor(gris)
        aviso.gravity = Gravity.CENTER
        aviso.setPadding(0, dp(8), 0, 0)
        raiz.addView(
            aviso,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        val enlacePolitica = TextView(act)
        val textoPolitica = android.text.SpannableString("Política de privacidad")
        textoPolitica.setSpan(android.text.style.UnderlineSpan(), 0, textoPolitica.length, 0)
        enlacePolitica.text = textoPolitica
        enlacePolitica.textSize = 13f
        enlacePolitica.setTextColor(doradoTexto)
        enlacePolitica.gravity = Gravity.CENTER
        enlacePolitica.setPadding(0, dp(6), 0, dp(6))
        enlacePolitica.setOnClickListener {
            try {
                act.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/isr-calculadora-mx-privacidad")))
            } catch (e: Exception) {
                Toast.makeText(act, "No se pudo abrir el navegador.", Toast.LENGTH_SHORT).show()
            }
        }
        raiz.addView(
            enlacePolitica,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Para la voz: el signo $ se lee como dolares, asi que se dice en pesos.
        fun paraVoz(mensaje: String): String {
            var t = plano(mensaje)
            t = Regex("[$]\\s?[\\d,]+(?:\\.\\d+)?\\s*\\(([^)]*peso[^)]*)\\)").replace(t) { it.groupValues[1] }
            t = Regex("[$]\\s?([\\d,]+(?:\\.\\d+)?)").replace(t) { it.groupValues[1].replace(",", "") + " pesos" }
            return t.replace("$", "")
        }

        fun hablar(mensaje: String) {
            if (vozActiva && ttsListo) {
                tts?.speak(paraVoz(mensaje), TextToSpeech.QUEUE_FLUSH, null, "asistente")
            }
        }

        for (c in chipsVistas) {
            c.setOnClickListener {
                et.setText(c.text)
                et.setSelection(et.text.length)
                et.requestFocus()
            }
        }

        btnBorrar.setOnClickListener {
            DialogoMarca.mostrar(
                act,
                "Borrar memoria",
                "Se borrarán esta conversación y lo que el asistente recuerda de ti. " +
                    "Todo esto solo está guardado en tu teléfono.",
                "Borrar",
                {
                    historial.clear()
                    libreta = ""
                    prefs.edit().remove(CLAVE_HIST).remove(CLAVE_LIBRETA).apply()
                    lista.removeAllViews()
                    saludo()
                    Toast.makeText(act, "Memoria borrada", Toast.LENGTH_SHORT).show()
                },
                "Cancelar"
            )
        }

        btnVoz.setOnClickListener {
            vozActiva = !vozActiva
            if (vozActiva) {
                btnVoz.setImageDrawable(IconoVector(RUTA_VOZ_SI, azulVoz))
                btnVoz.alpha = 1f
                Toast.makeText(act, "Voz activada", Toast.LENGTH_SHORT).show()
            } else {
                btnVoz.setImageDrawable(IconoVector(RUTA_VOZ_NO, grisVoz))
                btnVoz.alpha = 0.8f
                tts?.stop()
                Toast.makeText(act, "Voz silenciada", Toast.LENGTH_SHORT).show()
            }
        }

        fun enviar() {
            if (esperando) return
            val m = et.text.toString().trim()
            if (m.isEmpty()) return
            esperando = true
            et.setText("")
            burbuja(m, true)
            val ondas = arrayOf("●○○○", "○●○○", "○○●○", "○○○●", "○○●○", "○●○○")
            val pensando = burbuja("Pensando  " + ondas[0], false)
            var fase = 0
            val ciclo = object : Runnable {
                override fun run() {
                    fase = (fase + 1) % ondas.size
                    pensando.text = "Pensando  " + ondas[fase]
                    manejador.postDelayed(this, 200)
                }
            }
            animando = ciclo
            manejador.postDelayed(ciclo, 200)
            btnEnviar.isEnabled = false
            tts?.stop()
            val copia = ArrayList(historial)
            val notas = libreta
            val datos = resumenCalculos()
            Thread {
                val r = consultar(id, m, copia, pantalla, notas, datos)
                act.runOnUiThread {
                    manejador.removeCallbacks(ciclo)
                    animando = null
                    esperando = false
                    btnEnviar.isEnabled = true
                    if (!dialogo.isShowing) return@runOnUiThread
                    val t = limpiar(r.texto)
                    pensando.text = formatear(if (t.isEmpty()) SIN_CONEXION else t)
                    if (r.ok && t.isNotEmpty()) {
                        historial.add(Pair("usuario", m))
                        historial.add(Pair("asistente", t))
                        guardarHistorial(act, historial)
                        if (r.libreta != null) {
                            libreta = r.libreta
                            prefs.edit().putString(CLAVE_LIBRETA, libreta).apply()
                        }
                        acciones(t, m)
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
        // Plan B: la ventanita de voz de Google (si el telefono no deja escuchar dentro de la app).
        fun usarVentanaDeVoz() {
            val intento = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intento.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            intento.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
            intento.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora")
            try {
                lanzadorVoz?.launch(intento)
            } catch (e: Exception) {
                Toast.makeText(
                    act,
                    "Tu teléfono no tiene dictado por voz. Usa el micrófono de tu teclado.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        var reconocedor: SpeechRecognizer? = null
        var escuchando = false

        fun terminarEscucha() {
            escuchando = false
            btnMic.setImageDrawable(IconoVector(RUTA_MIC, colorMic))
            et.hint = pistaNormal
            try { reconocedor?.destroy() } catch (e: Exception) { }
            reconocedor = null
        }

        fun escuchar() {
            if (!SpeechRecognizer.isRecognitionAvailable(act)) {
                usarVentanaDeVoz()
                return
            }
            tts?.stop()
            try {
                val rec = SpeechRecognizer.createSpeechRecognizer(act)
                reconocedor = rec
                rec.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        et.hint = "Te escucho... habla ahora"
                    }
                    override fun onBeginningOfSpeech() { }
                    override fun onRmsChanged(rmsdB: Float) { }
                    override fun onBufferReceived(buffer: ByteArray?) { }
                    override fun onEndOfSpeech() { }
                    override fun onEvent(eventType: Int, params: Bundle?) { }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val lista2 = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val dicho = if (lista2 != null && lista2.isNotEmpty()) lista2[0] else ""
                        if (dicho.isNotBlank()) {
                            et.setText(dicho)
                            et.setSelection(et.text.length)
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        val lista2 = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val dicho = if (lista2 != null && lista2.isNotEmpty()) lista2[0] else ""
                        if (dicho.isNotBlank()) {
                            et.setText(dicho)
                            et.setSelection(et.text.length)
                        }
                        terminarEscucha()
                    }
                    override fun onError(error: Int) {
                        terminarEscucha()
                        when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                Toast.makeText(act, "No te escuché. Toca el micrófono e inténtalo de nuevo.", Toast.LENGTH_SHORT).show()
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> usarVentanaDeVoz()
                            SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                Toast.makeText(act, "Sin internet para el dictado.", Toast.LENGTH_SHORT).show()
                            else -> usarVentanaDeVoz()
                        }
                    }
                })
                val intento = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                intento.putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                intento.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-MX")
                intento.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                intento.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, act.packageName)
                escuchando = true
                btnMic.setImageDrawable(IconoVector(RUTA_MIC, colorMicEscuchando))
                rec.startListening(intento)
            } catch (e: Exception) {
                terminarEscucha()
                usarVentanaDeVoz()
            }
        }

        alConcederMicrofono = { concedido ->
            if (concedido) escuchar() else usarVentanaDeVoz()
        }

        btnMic.setOnClickListener {
            if (escuchando) {
                // Segundo toque: termina de escuchar y muestra lo que dijiste.
                try { reconocedor?.stopListening() } catch (e: Exception) { }
            } else if (ContextCompat.checkSelfPermission(act, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                escuchar()
            } else if (lanzadorPermiso != null) {
                lanzadorPermiso.launch(Manifest.permission.RECORD_AUDIO)
            } else {
                usarVentanaDeVoz()
            }
        }
        btnVolver.setOnClickListener { dialogo.dismiss() }
        dialogo.setOnDismissListener {
            alOirVoz = null
            lanzadorVoz?.unregister()
            animando?.let { manejador.removeCallbacks(it) }
            lanzadorPermiso?.unregister()
            try { reconocedor?.destroy() } catch (e: Exception) { }
            reconocedor = null
            tts?.stop()
            tts?.shutdown()
        }

        dialogo.setContentView(raiz)
        dialogo.show()
    }
}
