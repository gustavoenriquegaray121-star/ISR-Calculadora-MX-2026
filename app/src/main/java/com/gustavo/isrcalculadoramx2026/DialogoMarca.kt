package com.gustavo.isrcalculadoramx2026

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton

/**
 * Ventana de aviso con la imagen de la app: fondo verde, borde dorado y letras grandes.
 * Sustituye a las ventanas blancas del sistema.
 */
object DialogoMarca {

    fun mostrar(
        actividad: Activity,
        titulo: String,
        mensaje: String,
        botonPrincipal: String,
        accionPrincipal: (() -> Unit)? = null,
        botonSecundario: String? = null
    ) {
        val d = actividad.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        val dorado = Color.parseColor("#D4AF37")
        val doradoTexto = Color.parseColor("#FFD700")

        val dialogo = Dialog(actividad)
        dialogo.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val caja = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#146050"), Color.parseColor("#0A3A2E"), Color.parseColor("#02100C"))
        )
        caja.cornerRadius = dp(20).toFloat()
        caja.setStroke(dp(2), dorado)

        val col = LinearLayout(actividad)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(22), dp(24), dp(22), dp(22))

        val tvTitulo = TextView(actividad)
        tvTitulo.text = titulo
        tvTitulo.textSize = 22f
        tvTitulo.typeface = Typeface.create("serif", Typeface.BOLD)
        tvTitulo.setTextColor(doradoTexto)
        tvTitulo.gravity = Gravity.CENTER
        col.addView(tvTitulo)

        val raya = View(actividad)
        raya.setBackgroundColor(dorado)
        val pr = LinearLayout.LayoutParams(dp(64), dp(2))
        pr.gravity = Gravity.CENTER_HORIZONTAL
        pr.topMargin = dp(12)
        pr.bottomMargin = dp(14)
        raya.layoutParams = pr
        col.addView(raya)

        val tvMensaje = TextView(actividad)
        tvMensaje.text = mensaje
        tvMensaje.textSize = 17f
        tvMensaje.setTextColor(Color.parseColor("#F5F5F5"))
        tvMensaje.gravity = Gravity.CENTER
        tvMensaje.setLineSpacing(0f, 1.15f)
        col.addView(tvMensaje)

        val principal = AppCompatButton(actividad)
        principal.text = botonPrincipal
        principal.isAllCaps = false
        principal.textSize = 16f
        principal.typeface = Typeface.create("serif", Typeface.BOLD)
        principal.setTextColor(Color.BLACK)
        principal.setBackgroundResource(R.drawable.btn_dorado)
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        pp.topMargin = dp(22)
        principal.layoutParams = pp
        principal.setOnClickListener {
            dialogo.dismiss()
            accionPrincipal?.invoke()
        }
        col.addView(principal)

        if (botonSecundario != null) {
            val secundario = AppCompatButton(actividad)
            secundario.text = botonSecundario
            secundario.isAllCaps = false
            secundario.textSize = 16f
            secundario.typeface = Typeface.create("serif", Typeface.BOLD)
            secundario.setTextColor(doradoTexto)
            secundario.setBackgroundResource(R.drawable.btn_herramienta)
            val ps = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
            ps.topMargin = dp(10)
            secundario.layoutParams = ps
            secundario.setOnClickListener { dialogo.dismiss() }
            col.addView(secundario)
        }

        val scroll = ScrollView(actividad)
        scroll.background = caja
        scroll.addView(
            col,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        dialogo.setContentView(scroll)
        dialogo.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialogo.show()
        dialogo.window?.setLayout(
            (actividad.resources.displayMetrics.widthPixels * 0.9f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
