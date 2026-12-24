package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Punto unico para saber si el usuario tiene Premium.
 * Hoy: las compilaciones de prueba (debug) tienen Premium para poder probar todo;
 * las versiones de tienda arrancan sin Premium hasta que Google Play Billing lo confirme.
 */
object PremiumManager {

    private const val PREFS = "isr_premium"
    private const val CLAVE = "premium_confirmado"

    /** Cambiar a true SOLO para ver la pantalla Premium en una compilacion de prueba. Dejar en false. */
    private const val VER_INVITACION_EN_PRUEBA = true

    const val PRECIO_MES = "\$139"
    const val PRECIO_ANIO = "\$1,499"

    /**
     * Precio que se muestra en la barra de herramientas Premium.
     * Vacio = no se muestra precio. Cuando exista Play Billing, aqui debe ir el precio que devuelve Google.
     */
    const val PRECIO_TEXTO = "\$139 al mes o \$1,499 al año"

    fun textoBarra(): String =
        if (PRECIO_TEXTO.isBlank()) "HERRAMIENTAS PREMIUM" else "HERRAMIENTAS PREMIUM\n" + PRECIO_TEXTO

    fun esPremium(context: Context): Boolean {
        val depurable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (depurable && !VER_INVITACION_EN_PRUEBA) return true
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(CLAVE, false)
    }

    /** Solo debe llamarse cuando Google Play Billing confirme (o cancele) la suscripcion. */
    fun guardarEstado(context: Context, activo: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(CLAVE, activo)
            .apply()
    }

    private fun tarjetaPlan(
        act: AppCompatActivity, d: Float, precio: String, periodo: String,
        nota: String, destacado: Boolean
    ): LinearLayout {
        val c = LinearLayout(act)
        c.orientation = LinearLayout.VERTICAL
        c.gravity = Gravity.CENTER_HORIZONTAL
        c.setPadding((8 * d).toInt(), (14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt())
        val f = GradientDrawable()
        f.cornerRadius = 18 * d
        if (destacado) {
            f.setColor(Color.parseColor("#163F38"))
            f.setStroke((3 * d).toInt(), Color.parseColor("#FFD700"))
        } else {
            f.setColor(Color.parseColor("#12332E"))
            f.setStroke((1 * d).toInt(), Color.parseColor("#4F7F73"))
        }
        c.background = f

        if (destacado) {
            val badge = TextView(act)
            badge.text = "MEJOR PRECIO"
            badge.textSize = 10f
            badge.setTypeface(null, Typeface.BOLD)
            badge.setTextColor(Color.BLACK)
            badge.gravity = Gravity.CENTER
            badge.setPadding((10 * d).toInt(), (3 * d).toInt(), (10 * d).toInt(), (3 * d).toInt())
            val bf = GradientDrawable()
            bf.setColor(Color.parseColor("#FFD700"))
            bf.cornerRadius = 10 * d
            badge.background = bf
            c.addView(badge)
        }

        val p = TextView(act)
        p.text = precio
        p.textSize = 30f
        p.setTypeface(Typeface.SERIF, Typeface.BOLD)
        p.setTextColor(Color.parseColor("#FFD700"))
        p.gravity = Gravity.CENTER
        p.setPadding(0, (6 * d).toInt(), 0, 0)
        c.addView(p)

        val per = TextView(act)
        per.text = periodo
        per.textSize = 15f
        per.setTextColor(Color.WHITE)
        per.gravity = Gravity.CENTER
        c.addView(per)

        val n = TextView(act)
        n.text = nota
        n.textSize = 12f
        n.setTextColor(Color.parseColor("#B9CBC4"))
        n.gravity = Gravity.CENTER
        n.setPadding(0, (6 * d).toInt(), 0, 0)
        c.addView(n)
        return c
    }

    private const val URL_CODIGO = "https://isr-asistente.chisetoapp.workers.dev/codigo"

    /** Pide el codigo al usuario y lo valida en el Worker. Si es bueno, activa Premium. */
    fun mostrarCodigo(activity: AppCompatActivity) {
        val d = activity.resources.displayMetrics.density
        val dialog = android.app.Dialog(activity)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val caja = LinearLayout(activity)
        caja.orientation = LinearLayout.VERTICAL
        val pad = (22 * d).toInt()
        caja.setPadding(pad, pad, pad, (16 * d).toInt())
        val fondo = GradientDrawable()
        fondo.setColor(Color.parseColor("#0E2A26"))
        fondo.cornerRadius = 24 * d
        fondo.setStroke((2 * d).toInt(), Color.parseColor("#FFD700"))
        caja.background = fondo

        val titulo = TextView(activity)
        titulo.text = "Tengo un código"
        titulo.textSize = 24f
        titulo.setTypeface(Typeface.SERIF, Typeface.BOLD)
        titulo.setTextColor(Color.parseColor("#FFD700"))
        titulo.gravity = Gravity.CENTER
        caja.addView(titulo)

        val sub = TextView(activity)
        sub.text = "Si recibiste un código de Premium, escríbelo aquí."
        sub.textSize = 15f
        sub.setTextColor(Color.parseColor("#B9CBC4"))
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, (8 * d).toInt(), 0, (14 * d).toInt())
        caja.addView(sub)

        val campo = EditText(activity)
        campo.hint = "Escribe tu código"
        campo.setHintTextColor(Color.parseColor("#7FA095"))
        campo.setTextColor(Color.WHITE)
        campo.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        campo.textSize = 20f
        campo.gravity = Gravity.CENTER
        campo.setPadding((16 * d).toInt(), (14 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
        val cf = GradientDrawable()
        cf.setColor(Color.parseColor("#12332E"))
        cf.cornerRadius = 16 * d
        cf.setStroke((2 * d).toInt(), Color.parseColor("#FFD700"))
        campo.background = cf
        caja.addView(campo)

        val estado = TextView(activity)
        estado.textSize = 15f
        estado.gravity = Gravity.CENTER
        estado.setTextColor(Color.parseColor("#FFB4A8"))
        estado.setPadding(0, (10 * d).toInt(), 0, 0)
        estado.visibility = android.view.View.GONE
        caja.addView(estado)

        val btn = AppCompatButton(activity)
        btn.text = "ACTIVAR"
        btn.isAllCaps = false
        btn.textSize = 16f
        btn.setTypeface(null, Typeface.BOLD)
        btn.setTextColor(Color.BLACK)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val lpb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (54 * d).toInt())
        lpb.topMargin = (16 * d).toInt()
        btn.layoutParams = lpb
        caja.addView(btn)

        val cancelar = TextView(activity)
        cancelar.text = "Cancelar"
        cancelar.textSize = 15f
        cancelar.setTextColor(Color.parseColor("#B9CBC4"))
        cancelar.gravity = Gravity.CENTER
        cancelar.setPadding(0, (12 * d).toInt(), 0, (6 * d).toInt())
        cancelar.setOnClickListener { dialog.dismiss() }
        caja.addView(cancelar)

        btn.setOnClickListener {
            val codigo = campo.text.toString().trim()
            if (codigo.isEmpty()) {
                estado.text = "Escribe tu código"
                estado.visibility = android.view.View.VISIBLE
                return@setOnClickListener
            }
            btn.isEnabled = false
            estado.setTextColor(Color.parseColor("#B9CBC4"))
            estado.text = "Verificando..."
            estado.visibility = android.view.View.VISIBLE
            Thread {
                var ok = false
                var mensaje = "Sin conexión. Inténtalo de nuevo."
                try {
                    val cuerpo = JSONObject()
                    cuerpo.put("dispositivo", AsistenteFiscal.idDispositivo(activity))
                    cuerpo.put("codigo", codigo)
                    val con = URL(URL_CODIGO).openConnection() as HttpURLConnection
                    con.requestMethod = "POST"
                    con.connectTimeout = 20000
                    con.readTimeout = 20000
                    con.doOutput = true
                    con.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    con.outputStream.use { it.write(cuerpo.toString().toByteArray(Charsets.UTF_8)) }
                    val flujo = if (con.responseCode in 200..299) con.inputStream else con.errorStream
                    val crudo = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                    con.disconnect()
                    val j = JSONObject(crudo)
                    ok = j.optBoolean("ok", false)
                    mensaje = j.optString("mensaje", mensaje)
                } catch (e: Exception) {
                }
                activity.runOnUiThread {
                    if (ok) {
                        guardarEstado(activity, true)
                        Toast.makeText(activity, mensaje, Toast.LENGTH_LONG).show()
                        dialog.dismiss()
                        activity.recreate()
                    } else {
                        estado.setTextColor(Color.parseColor("#FFB4A8"))
                        estado.text = mensaje
                        btn.isEnabled = true
                    }
                }
            }.start()
        }

        val scroll = ScrollView(activity)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(caja)
        dialog.setContentView(scroll)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.show()
        dialog.window?.setLayout(
            (activity.resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    fun mostrarInvitacion(activity: AppCompatActivity) {
        val d = activity.resources.displayMetrics.density
        val dialog = android.app.Dialog(activity)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val caja = LinearLayout(activity)
        caja.orientation = LinearLayout.VERTICAL
        val pad = (22 * d).toInt()
        caja.setPadding(pad, pad, pad, (16 * d).toInt())
        val fondo = GradientDrawable()
        fondo.setColor(Color.parseColor("#0E2A26"))
        fondo.cornerRadius = 24 * d
        fondo.setStroke((2 * d).toInt(), Color.parseColor("#FFD700"))
        caja.background = fondo

        val titulo = TextView(activity)
        titulo.text = "ISR Calculadora MX\nPremium"
        titulo.textSize = 24f
        titulo.setTypeface(Typeface.SERIF, Typeface.BOLD)
        titulo.setTextColor(Color.parseColor("#FFD700"))
        titulo.gravity = Gravity.CENTER
        caja.addView(titulo)

        val sub = TextView(activity)
        sub.text = "Tu despacho fiscal y laboral en el bolsillo"
        sub.textSize = 14f
        sub.setTextColor(Color.parseColor("#B9CBC4"))
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, (6 * d).toInt(), 0, (12 * d).toInt())
        caja.addView(sub)

        val beneficios = listOf(
            "RESICO con las tasas vigentes",
            "Devolución anual de impuestos",
            "Aguinaldo y prima vacacional",
            "Finiquito, liquidación y despido",
            "Exportar reportes a PDF",
            "Asistente Fiscal/Laboral: 25 consultas al día",
            "Sin publicidad"
        )
        for (b in beneficios) {
            val t = TextView(activity)
            t.text = "✔  " + b
            t.textSize = 15.5f
            t.setTextColor(Color.WHITE)
            t.setPadding(0, (4 * d).toInt(), 0, (4 * d).toInt())
            caja.addView(t)
        }

        val planes = LinearLayout(activity)
        planes.orientation = LinearLayout.HORIZONTAL
        val lpPlanes = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lpPlanes.topMargin = (16 * d).toInt()
        planes.layoutParams = lpPlanes

        val mensual = tarjetaPlan(activity, d, PRECIO_MES, "al mes", "Cancela cuando quieras", false)
        val anual = tarjetaPlan(activity, d, PRECIO_ANIO, "al año", "Ahorras \$169 al año", true)
        val lp1 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        lp1.rightMargin = (6 * d).toInt()
        val lp2 = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        lp2.leftMargin = (6 * d).toInt()
        planes.addView(mensual, lp1)
        planes.addView(anual, lp2)
        caja.addView(planes)

        val aviso = TextView(activity)
        aviso.text = "La suscripción estará disponible muy pronto en Google Play."
        aviso.textSize = 13f
        aviso.setTextColor(Color.parseColor("#B9CBC4"))
        aviso.gravity = Gravity.CENTER
        aviso.setPadding(0, (14 * d).toInt(), 0, (4 * d).toInt())
        caja.addView(aviso)

                val tengo = TextView(activity)
        tengo.text = "¿Tienes un código? Ingrésalo"
        tengo.textSize = 15f
        tengo.setTextColor(Color.parseColor("#FFD700"))
        tengo.paintFlags = tengo.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
        tengo.gravity = Gravity.CENTER
        tengo.setPadding(0, (12 * d).toInt(), 0, (8 * d).toInt())
        tengo.setOnClickListener { dialog.dismiss(); mostrarCodigo(activity) }
        caja.addView(tengo)

        val btn = AppCompatButton(activity)
        btn.text = "ENTENDIDO"
        btn.isAllCaps = false
        btn.textSize = 16f
        btn.setTypeface(null, Typeface.BOLD)
        btn.setTextColor(Color.BLACK)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val lpb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (54 * d).toInt())
        lpb.topMargin = (10 * d).toInt()
        btn.layoutParams = lpb
        btn.setOnClickListener { dialog.dismiss() }
        caja.addView(btn)

        val scroll = ScrollView(activity)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(caja)

        dialog.setContentView(scroll)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        dialog.window?.setLayout(
            (activity.resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    /** Pantalla que ve quien ya es Premium al tocar "PREMIUM ACTIVO". Tarjeta marfil con dorado. */
    fun mostrarSuscripcionActiva(activity: AppCompatActivity) {
        val d = activity.resources.displayMetrics.density
        val dialog = android.app.Dialog(activity)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val caja = LinearLayout(activity)
        caja.orientation = LinearLayout.VERTICAL
        caja.gravity = Gravity.CENTER_HORIZONTAL
        val pad = (24 * d).toInt()
        caja.setPadding(pad, pad, pad, (16 * d).toInt())
        val fondo = GradientDrawable()
        fondo.setColor(Color.parseColor("#FBF6E6"))
        fondo.cornerRadius = 24 * d
        fondo.setStroke((3 * d).toInt(), Color.parseColor("#D4AF37"))
        caja.background = fondo

        val insignia = TextView(activity)
        insignia.text = "✔  PREMIUM ACTIVO"
        insignia.textSize = 12f
        insignia.setTypeface(null, Typeface.BOLD)
        insignia.setTextColor(Color.parseColor("#FFD700"))
        insignia.gravity = Gravity.CENTER
        insignia.setPadding((14 * d).toInt(), (5 * d).toInt(), (14 * d).toInt(), (5 * d).toInt())
        val bf = GradientDrawable()
        bf.setColor(Color.parseColor("#0E3B2E"))
        bf.cornerRadius = 16 * d
        insignia.background = bf
        caja.addView(insignia)

        val titulo = TextView(activity)
        titulo.text = "Tu suscripción Premium"
        titulo.textSize = 23f
        titulo.setTypeface(Typeface.SERIF, Typeface.BOLD)
        titulo.setTextColor(Color.parseColor("#0E3B2E"))
        titulo.gravity = Gravity.CENTER
        titulo.setPadding(0, (14 * d).toInt(), 0, (10 * d).toInt())
        caja.addView(titulo)

        val planes = LinearLayout(activity)
        planes.orientation = LinearLayout.HORIZONTAL
        val dorado = Color.parseColor("#9A7410")
        val textos = listOf(Pair(PRECIO_MES, "al mes"), Pair(PRECIO_ANIO, "al año"))
        for (i in textos.indices) {
            val col = LinearLayout(activity)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL
            val p = TextView(activity)
            p.text = textos[i].first
            p.textSize = 30f
            p.setTypeface(Typeface.SERIF, Typeface.BOLD)
            p.setTextColor(dorado)
            p.gravity = Gravity.CENTER
            col.addView(p)
            val per = TextView(activity)
            per.text = textos[i].second
            per.textSize = 15f
            per.setTextColor(Color.parseColor("#0E3B2E"))
            per.gravity = Gravity.CENTER
            col.addView(per)
            planes.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        caja.addView(planes)

        val nota = TextView(activity)
        nota.text = "Administra, cambia o cancela tu suscripción cuando quieras desde Google Play."
        nota.textSize = 14f
        nota.setTextColor(Color.parseColor("#3C4A45"))
        nota.gravity = Gravity.CENTER
        nota.setPadding(0, (14 * d).toInt(), 0, (4 * d).toInt())
        caja.addView(nota)

        val admin = AppCompatButton(activity)
        admin.text = "ADMINISTRAR EN GOOGLE PLAY"
        admin.isAllCaps = false
        admin.textSize = 15f
        admin.setTypeface(null, Typeface.BOLD)
        admin.setTextColor(Color.BLACK)
        admin.setBackgroundResource(R.drawable.btn_dorado)
        val lpb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (54 * d).toInt())
        lpb.topMargin = (10 * d).toInt()
        admin.layoutParams = lpb
        admin.setOnClickListener {
            try {
                activity.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions"))
                )
            } catch (e: Exception) {
                Toast.makeText(activity, "No se pudo abrir Google Play", Toast.LENGTH_SHORT).show()
            }
        }
        caja.addView(admin)

        val cerrar = TextView(activity)
        cerrar.text = "Cerrar"
        cerrar.textSize = 15f
        cerrar.setTextColor(Color.parseColor("#3C4A45"))
        cerrar.gravity = Gravity.CENTER
        cerrar.setPadding(0, (14 * d).toInt(), 0, (8 * d).toInt())
        cerrar.setOnClickListener { dialog.dismiss() }
        caja.addView(cerrar)

        dialog.setContentView(caja)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        dialog.window?.setLayout(
            (activity.resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
