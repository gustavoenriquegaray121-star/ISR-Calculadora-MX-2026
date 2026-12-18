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
import java.util.Calendar
import java.util.Locale

/**
 * Convertidor entre pesos, UMA y salario minimo (general y frontera norte).
 * Pantalla completa sin necesidad de registrar otra actividad.
 */
object ConversorUmaSm {

    private const val PESOS = 0
    private const val UMA = 1
    private const val SM_GENERAL = 2
    private const val SM_FRONTERA = 3

    fun mostrar(act: Activity) {
        val dens = act.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * dens).toInt()

        val dorado = Color.parseColor("#D4AF37")
        val doradoTexto = Color.parseColor("#FFD700")
        val verdeOscuro = Color.parseColor("#0B3D30")
        val tintaTitulo = Color.parseColor("#8A6D12")
        val tintaNota = Color.parseColor("#6B5A1E")
        val texto = Color.parseColor("#F5F5F5")
        val gris = Color.parseColor("#B9CBC4")

        val uma = MotorFiscal.ACTUAL.umaDiaria
        val smg = SalarioMinimo.general()
        val smf = SalarioMinimo.frontera()
        val factores = doubleArrayOf(1.0, uma, smg, smf)
        val etiquetasChip = arrayOf("PESOS", "UMA", "SM GENERAL", "SM FRONTERA")
        val etiquetasResultado = arrayOf(
            "En pesos",
            "En UMA diarias",
            "En salarios mínimos generales",
            "En salarios mínimos de la frontera norte"
        )

        val cal = Calendar.getInstance()
        val anio = cal.get(Calendar.YEAR)
        val mes = cal.get(Calendar.MONTH)
        val umaVigente = anio <= 2026 || (anio == 2027 && mes == Calendar.JANUARY)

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
        t1.text = "Convertidor UMA y salario mínimo"
        t1.textSize = 22f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(act)
        t2.text = "Pesos, UMA y salario mínimo en un solo lugar"
        t2.textSize = 14f
        t2.setTextColor(texto)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        // Valores que usa
        val vals = TextView(act)
        vals.text = "UMA diaria: " + mx(uma) +
            (if (umaVigente) " (vigente hasta el 31 de enero de 2027)" else " (valor 2026)") +
            "\nSalario mínimo general $anio: " + mx(smg) +
            "\nSalario mínimo frontera norte $anio: " + mx(smf)
        vals.textSize = 15f
        vals.setTextColor(texto)
        vals.setLineSpacing(0f, 1.2f)
        vals.setPadding(dp(2), dp(16), 0, 0)
        col.addView(vals)

        if (!umaVigente) {
            val aviso = TextView(act)
            aviso.text = "La UMA nueva aún no está cargada en la app. Confírmala en inegi.org.mx; " +
                "mientras tanto el convertidor usa la UMA 2026."
            aviso.textSize = 13f
            aviso.setTextColor(doradoTexto)
            aviso.setPadding(dp(2), dp(8), 0, 0)
            col.addView(aviso)
        }

        // Selector de unidad de origen
        val lblUnidad = TextView(act)
        lblUnidad.text = "Tengo una cantidad en:"
        lblUnidad.textSize = 14f
        lblUnidad.setTextColor(texto)
        lblUnidad.setPadding(dp(2), dp(18), 0, dp(6))
        col.addView(lblUnidad)

        val chips = ArrayList<AppCompatButton>()
        var origen = PESOS

        val panel = LinearLayout(act)
        val et = EditText(act)

        fun pintarChips() {
            for (i in chips.indices) {
                val b = chips[i]
                if (i == origen) {
                    b.setBackgroundResource(R.drawable.btn_dorado)
                    b.setTextColor(Color.BLACK)
                } else {
                    b.setBackgroundResource(R.drawable.btn_herramienta)
                    b.setTextColor(dorado)
                }
            }
        }

        fun fila(etiqueta: String, valor: String, negrita: Boolean) {
            val f = LinearLayout(act)
            f.orientation = LinearLayout.VERTICAL
            f.setPadding(0, dp(6), 0, dp(6))
            val a = TextView(act)
            a.text = etiqueta
            a.textSize = 14f
            a.setTextColor(tintaNota)
            val b = TextView(act)
            b.text = valor
            b.textSize = 22f
            b.typeface = serif(negrita)
            b.setTextColor(verdeOscuro)
            f.addView(a)
            f.addView(b)
            panel.addView(f)
        }

        fun actualizar() {
            panel.removeAllViews()
            val cantidad = FormatoMiles.valor(et)
            if (cantidad <= 0.0) {
                val h = TextView(act)
                h.text = "Escribe una cantidad para ver las equivalencias."
                h.textSize = 15f
                h.setTextColor(verdeOscuro)
                panel.addView(h)
                return
            }
            val enPesos = cantidad * factores[origen]
            for (i in 0..3) {
                if (i == origen) continue
                val v = enPesos / factores[i]
                val s = if (i == PESOS) mx(v) else String.format(Locale.US, "%,.4f", v)
                fila(etiquetasResultado[i], s, true)
            }
        }

        fun fila2(a: Int, b: Int) {
            val f = LinearLayout(act)
            f.orientation = LinearLayout.HORIZONTAL
            for (idx in intArrayOf(a, b)) {
                val btn = AppCompatButton(act)
                btn.text = etiquetasChip[idx]
                btn.isAllCaps = false
                btn.textSize = 14f
                btn.setTypeface(null, Typeface.BOLD)
                val p = LinearLayout.LayoutParams(0, dp(50), 1f)
                if (idx == a) p.marginEnd = dp(5) else p.marginStart = dp(5)
                btn.layoutParams = p
                btn.setOnClickListener {
                    origen = idx
                    pintarChips()
                    actualizar()
                }
                chips.add(btn)
                f.addView(btn)
            }
            val pf = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            pf.bottomMargin = dp(8)
            col.addView(f, pf)
        }
        fila2(PESOS, UMA)
        fila2(SM_GENERAL, SM_FRONTERA)
        pintarChips()

        // Cantidad
        val lblCant = TextView(act)
        lblCant.text = "Cantidad a convertir"
        lblCant.textSize = 14f
        lblCant.setTextColor(texto)
        lblCant.setPadding(dp(2), dp(10), 0, dp(6))
        col.addView(lblCant)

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
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                actualizar()
            }
        })

        // Resultados
        panel.orientation = LinearLayout.VERTICAL
        panel.background = ContextCompat.getDrawable(act, R.drawable.card_premium)
        panel.setPadding(dp(18), dp(14), dp(18), dp(14))
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pp.topMargin = dp(18)
        col.addView(panel, pp)
        actualizar()

        val nota = TextView(act)
        nota.text = "Herramienta informativa. La UMA se actualiza cada año el 1 de febrero (INEGI) y " +
            "el salario mínimo cada 1 de enero (CONASAMI)."
        nota.textSize = 12f
        nota.setTextColor(gris)
        nota.setPadding(0, dp(14), 0, 0)
        col.addView(nota)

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
