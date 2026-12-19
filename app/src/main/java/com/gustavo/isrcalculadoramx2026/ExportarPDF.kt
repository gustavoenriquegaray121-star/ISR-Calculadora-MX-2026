package com.gustavo.isrcalculadoramx2026

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.FileProvider

/**
 * Boton "EXPORTAR PDF" compartido por las pantallas de herramientas.
 * Cada pantalla guarda su resultado en SesionCalculos y este objeto arma el PDF de ese bloque.
 */
object ExportarPDF {

    const val SUELDO = "sueldo"
    const val RESICO = "resico"
    const val PRESTACIONES = "prestaciones"
    const val FINIQUITO = "finiquito"
    const val LIQUIDACION = "liquidacion"
    const val DEVOLUCION = "devolucion"

    /** Crea el boton (oculto). La pantalla lo muestra despues de calcular. */
    fun crearBoton(act: AppCompatActivity, clave: () -> String): AppCompatButton {
        val d = act.resources.displayMetrics.density
        val btn = AppCompatButton(act)
        btn.text = "EXPORTAR PDF"
        btn.isAllCaps = false
        btn.textSize = 16f
        btn.setTypeface(null, Typeface.BOLD)
        btn.setTextColor(Color.BLACK)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (54 * d).toInt())
        lp.topMargin = (14 * d).toInt()
        btn.layoutParams = lp
        btn.visibility = View.GONE
        btn.setOnClickListener { preguntar(act, clave()) }
        return btn
    }

    private fun boton(act: AppCompatActivity, texto: String, dorado: Boolean, d: Float): AppCompatButton {
        val b = AppCompatButton(act)
        b.text = texto
        b.isAllCaps = false
        b.textSize = 16f
        b.setTypeface(null, Typeface.BOLD)
        if (dorado) {
            b.setTextColor(Color.BLACK)
            b.setBackgroundResource(R.drawable.btn_dorado)
        } else {
            b.setTextColor(Color.parseColor("#FFD700"))
            b.setBackgroundResource(R.drawable.btn_herramienta)
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (54 * d).toInt())
        lp.topMargin = (12 * d).toInt()
        b.layoutParams = lp
        return b
    }

    fun preguntar(act: AppCompatActivity, clave: String?) {
        if (!PremiumManager.esPremium(act)) {
            PremiumManager.mostrarInvitacion(act)
            return
        }
        val d = act.resources.displayMetrics.density
        val dialog = android.app.Dialog(act)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val caja = LinearLayout(act)
        caja.orientation = LinearLayout.VERTICAL
        caja.gravity = Gravity.CENTER_HORIZONTAL
        val pad = (22 * d).toInt()
        caja.setPadding(pad, (14 * d).toInt(), pad, (16 * d).toInt())
        val fondo = GradientDrawable()
        fondo.orientation = GradientDrawable.Orientation.TOP_BOTTOM
        fondo.colors = intArrayOf(Color.parseColor("#126148"), Color.parseColor("#06301F"))
        fondo.cornerRadius = 24 * d
        fondo.setStroke((2 * d).toInt(), Color.parseColor("#D4AF37"))
        caja.background = fondo

        val logo = ImageView(act)
        logo.setImageResource(R.drawable.logo_app)
        logo.scaleType = ImageView.ScaleType.FIT_CENTER
        caja.addView(logo, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (150 * d).toInt()))

        val titulo = TextView(act)
        titulo.text = "Reporte ejecutivo"
        titulo.textSize = 22f
        titulo.setTypeface(Typeface.SERIF, Typeface.BOLD)
        titulo.setTextColor(Color.parseColor("#FFD700"))
        titulo.gravity = Gravity.CENTER
        caja.addView(titulo)

        val sub = TextView(act)
        sub.text = "Elige cómo quieres entregar tu reporte en PDF"
        sub.textSize = 14f
        sub.setTextColor(Color.parseColor("#E8F0EC"))
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, (6 * d).toInt(), 0, (6 * d).toInt())
        caja.addView(sub)

        val whatsapp = boton(act, "ENVIAR POR WHATSAPP", true, d)
        whatsapp.setOnClickListener {
            generar(act, clave, true)
            dialog.dismiss()
        }
        caja.addView(whatsapp)

        val guardar = boton(act, "GUARDAR EN EL TELÉFONO", false, d)
        guardar.setOnClickListener {
            generar(act, clave, false)
            dialog.dismiss()
        }
        caja.addView(guardar)

        val cancelar = TextView(act)
        cancelar.text = "Cancelar"
        cancelar.textSize = 15f
        cancelar.setTextColor(Color.parseColor("#B9CBC4"))
        cancelar.gravity = Gravity.CENTER
        cancelar.setPadding(0, (14 * d).toInt(), 0, (6 * d).toInt())
        cancelar.setOnClickListener { dialog.dismiss() }
        caja.addView(cancelar)

        dialog.setContentView(caja)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.show()
        dialog.window?.setLayout(
            (act.resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    fun generar(act: AppCompatActivity, clave: String?, compartir: Boolean) {
        try {
            val archivo = ReportePDF(
                act, SesionCalculos.titular, SesionCalculos.despacho, if (clave == null) null else setOf(clave)
            ).generar()
            val uri = FileProvider.getUriForFile(act, act.packageName + ".provider", archivo)
            if (compartir) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    intent.setPackage("com.whatsapp")
                    act.startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    intent.setPackage(null)
                    act.startActivity(Intent.createChooser(intent, "Compartir reporte fiscal"))
                }
            } else {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                act.startActivity(intent)
                Toast.makeText(act, "Reporte PDF guardado", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(act, "No se pudo generar el PDF: " + e.message, Toast.LENGTH_LONG).show()
        }
    }
}
