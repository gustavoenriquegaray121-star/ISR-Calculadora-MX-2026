package com.gustavo.isrcalculadoramx2026

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.abs

/** Resultado del comparativo entre el IVA normal y la opcion del 7%. */
data class ResultadoIva7(
    val ivaTrasladado: Double,
    val ivaNormalAPagar: Double,
    val iva7APagar: Double,
    val ahorro: Double,
    val umbralAcreditable: Double,
    val conviene: Boolean
)

/**
 * Comparador del IVA normal contra la opcion del 7% para RESICO
 * (Ley de Ingresos de la Federacion 2027, art. 25, fraccion XVIII).
 * Con la opcion se paga el 7% de lo efectivamente cobrado (sin IVA), pago mensual definitivo,
 * sin acreditar el IVA de gastos; solo se resta el IVA que te hayan retenido.
 */
object ComparadorIva7 {

    const val TASA_OPCION = 0.07

    fun calcular(cobrado: Double, acreditable: Double, retenido: Double, tasaZona: Double): ResultadoIva7 {
        val trasladado = MotorFiscal.redondea(cobrado * tasaZona)
        val normal = MotorFiscal.redondea(trasladado - acreditable - retenido)
        val opcion = MotorFiscal.redondea(cobrado * TASA_OPCION - retenido)
        val ahorro = MotorFiscal.redondea(normal - opcion)
        val umbral = MotorFiscal.redondea(cobrado * (tasaZona - TASA_OPCION))
        return ResultadoIva7(trasladado, normal, opcion, ahorro, umbral, ahorro > 0.0)
    }

    fun mostrar(act: Activity) {
        val dens = act.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * dens).toInt()

        val dorado = Color.parseColor("#D4AF37")
        val doradoTexto = Color.parseColor("#FFD700")
        val verdeOscuro = Color.parseColor("#0B3D30")
        val tintaNota = Color.parseColor("#6B5A1E")
        val texto = Color.parseColor("#F5F5F5")
        val gris = Color.parseColor("#B9CBC4")

        val zonaNombres = arrayOf("GENERAL 16%", "FRONTERA 8%")
        val zonaTasas = doubleArrayOf(0.16, 0.08)
        var zona = 0

        fun mx(v: Double): String = "\$" + String.format(Locale.US, "%,.2f", v)

        fun caja(color: Int): GradientDrawable {
            val g = GradientDrawable()
            g.cornerRadius = dp(12).toFloat()
            g.setColor(color)
            g.setStroke(dp(2), dorado)
            return g
        }

        fun serif(negrita: Boolean): Typeface =
            Typeface.create("serif", if (negrita) Typeface.BOLD else Typeface.NORMAL)

        val dialogo = Dialog(act, android.R.style.Theme_Black_NoTitleBar)
        dialogo.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val scroll = ScrollView(act)
        scroll.background = ContextCompat.getDrawable(act, R.drawable.fondo_verde)

        val col = LinearLayout(act)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(16), dp(16), dp(24))
        scroll.addView(
            col,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Encabezado
        val cab = LinearLayout(act)
        cab.orientation = LinearLayout.VERTICAL
        cab.setPadding(dp(18), dp(18), dp(18), dp(18))
        cab.background = caja(verdeOscuro)
        val t1 = TextView(act)
        t1.text = "IVA normal o IVA al 7%"
        t1.textSize = 22f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(act)
        t2.text = "Opción para RESICO: pagas el 7% de lo que cobras sin IVA, sin acreditar el IVA de tus gastos"
        t2.textSize = 14f
        t2.setTextColor(texto)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        if (Vigencia.anioHoy() < 2027) {
            val aviso = TextView(act)
            aviso.text = "Todavía no aplica: la opción empieza el 1 de enero de 2027."
            aviso.textSize = 14f
            aviso.setTextColor(doradoTexto)
            aviso.setPadding(dp(2), dp(12), 0, 0)
            col.addView(aviso)
        }

        // Zona
        val lblZona = TextView(act)
        lblZona.text = "Tu zona (tasa de IVA que cobras)"
        lblZona.textSize = 14f
        lblZona.setTextColor(texto)
        lblZona.setPadding(dp(2), dp(18), 0, dp(6))
        col.addView(lblZona)

        val chips = ArrayList<AppCompatButton>()
        val panel = LinearLayout(act)

        fun pintarChips() {
            for (i in chips.indices) {
                val b = chips[i]
                if (i == zona) {
                    b.setBackgroundResource(R.drawable.btn_dorado)
                    b.setTextColor(Color.BLACK)
                } else {
                    b.setBackgroundResource(R.drawable.btn_herramienta)
                    b.setTextColor(dorado)
                }
            }
        }

        fun campo(etiqueta: String): EditText {
            val tv = TextView(act)
            tv.text = etiqueta
            tv.textSize = 14f
            tv.setTextColor(texto)
            tv.setPadding(dp(2), dp(16), 0, dp(6))
            col.addView(tv)
            val et = EditText(act)
            et.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            et.textSize = 20f
            et.setTextColor(texto)
            et.setHintTextColor(gris)
            et.hint = "0"
            et.setPadding(dp(14), dp(12), dp(14), dp(12))
            et.background = caja(Color.parseColor("#082F25"))
            col.addView(
                et,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            FormatoMiles.aplicar(et)
            return et
        }

        val filaZona = LinearLayout(act)
        filaZona.orientation = LinearLayout.HORIZONTAL
        for (i in 0..1) {
            val btn = AppCompatButton(act)
            btn.text = zonaNombres[i]
            btn.isAllCaps = false
            btn.textSize = 14f
            btn.setTypeface(null, Typeface.BOLD)
            val p = LinearLayout.LayoutParams(0, dp(50), 1f)
            if (i == 0) p.marginEnd = dp(5) else p.marginStart = dp(5)
            btn.layoutParams = p
            chips.add(btn)
            filaZona.addView(btn)
        }
        col.addView(filaZona)
        pintarChips()

        val etCobrado = campo("Cobrado en el mes, sin IVA (MXN)")
        val etAcreditable = campo("IVA que pagaste en tus gastos del mes (MXN)")
        val etRetenido = campo("IVA que te retuvieron tus clientes, si hubo (MXN)")

        fun fila(etiqueta: String, valor: String, grande: Boolean) {
            val f = LinearLayout(act)
            f.orientation = LinearLayout.VERTICAL
            f.setPadding(0, dp(6), 0, dp(6))
            val a = TextView(act)
            a.text = etiqueta
            a.textSize = 14f
            a.setTextColor(tintaNota)
            val b = TextView(act)
            b.text = valor
            b.textSize = if (grande) 22f else 18f
            b.typeface = serif(true)
            b.setTextColor(verdeOscuro)
            f.addView(a)
            f.addView(b)
            panel.addView(f)
        }

        fun nota(t: String, color: Int, tam: Float) {
            val n = TextView(act)
            n.text = t
            n.textSize = tam
            n.setTextColor(color)
            n.setPadding(0, dp(8), 0, 0)
            panel.addView(n)
        }

        fun valorIva(v: Double): String =
            if (v < 0.0) "Saldo a favor " + mx(abs(v)) else mx(v)

        fun actualizar() {
            panel.removeAllViews()
            val cobrado = FormatoMiles.valor(etCobrado)
            if (cobrado <= 0.0) {
                nota("Escribe lo que cobraste en el mes para comparar.", verdeOscuro, 15f)
                return
            }
            val acreditable = FormatoMiles.valor(etAcreditable)
            val retenido = FormatoMiles.valor(etRetenido)
            val r = calcular(cobrado, acreditable, retenido, zonaTasas[zona])

            fila("IVA normal a pagar al SAT", valorIva(r.ivaNormalAPagar), false)
            fila("IVA con la opción del 7%", valorIva(r.iva7APagar), false)

            val veredicto = when {
                r.ahorro > 0.0 -> "Conviene la opción del 7%: pagas " + mx(r.ahorro) + " menos"
                r.ahorro < 0.0 -> "Conviene el IVA normal: pagas " + mx(abs(r.ahorro)) + " menos"
                else -> "Pagas lo mismo con las dos opciones"
            }
            val v = TextView(act)
            v.text = veredicto
            v.textSize = 19f
            v.typeface = serif(true)
            v.setTextColor(verdeOscuro)
            v.setPadding(0, dp(10), 0, dp(2))
            panel.addView(v)

            nota(
                "Punto de equilibrio: con tu nivel de cobro, la opción del 7% conviene solo si el IVA de tus " +
                    "gastos del mes es menor a " + mx(r.umbralAcreditable) + ".",
                tintaNota, 13f
            )
            if (r.iva7APagar < 0.0) {
                nota(
                    "Tus retenciones rebasan el pago del 7%. El SAT aún no define cómo se trata el excedente.",
                    tintaNota, 13f
                )
            }
        }

        for (i in 0..1) {
            chips[i].setOnClickListener {
                zona = i
                pintarChips()
                actualizar()
            }
        }

        val observador = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                actualizar()
            }
        }
        etCobrado.addTextChangedListener(observador)
        etAcreditable.addTextChangedListener(observador)
        etRetenido.addTextChangedListener(observador)

        // Resultados
        panel.orientation = LinearLayout.VERTICAL
        panel.background = ContextCompat.getDrawable(act, R.drawable.card_premium)
        panel.setPadding(dp(18), dp(14), dp(18), dp(14))
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pp.topMargin = dp(18)
        col.addView(panel, pp)
        actualizar()

        val aviso = TextView(act)
        aviso.text = "Base: Ley de Ingresos de la Federación 2027, art. 25, fracción XVIII, vigente desde el 1 de enero de 2027. " +
            "Se elige con un aviso al SAT dentro de los 30 días siguientes al primer cobro del año y no se puede cambiar " +
            "durante el año. Con la opción no se acredita el IVA de gastos ni de importaciones; solo se resta el IVA que te " +
            "retuvieron. Sigues cobrando a tu cliente el IVA completo y la diferencia que te quedas no es ingreso para ISR. " +
            "Este cálculo supone el 7% en ambas zonas, no considera operaciones al 0% ni exentas, y las reglas del aviso " +
            "aún no se publican. Estimación informativa: confírmala con tu contador."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        val volver = AppCompatButton(act)
        volver.text = "Volver"
        volver.isAllCaps = false
        volver.textSize = 16f
        volver.typeface = serif(true)
        volver.setTextColor(doradoTexto)
        volver.setBackgroundResource(R.drawable.btn_herramienta)
        val pv = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        pv.topMargin = dp(16)
        volver.layoutParams = pv
        volver.setOnClickListener { dialogo.dismiss() }
        col.addView(volver)

        dialogo.setContentView(scroll)
        dialogo.show()
    }
}
