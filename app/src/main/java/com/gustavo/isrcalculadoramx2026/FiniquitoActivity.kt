package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import java.util.Locale

class FiniquitoActivity : AppCompatActivity() {

    private val dorado = Color.parseColor("#D4AF37")
    private val panelColor = Color.parseColor("#0B3D30")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")

    private lateinit var etSueldo: EditText
    private lateinit var etAnios: EditText
    private lateinit var etDiasAniv: EditText
    private lateinit var etVacTomadas: EditText
    private lateinit var etDiasAnio: EditText
    private lateinit var etDiasAguinaldo: EditText
    private lateinit var etDiasPend: EditText
    private lateinit var panel: LinearLayout

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun mx(v: Double): String = "\$" + String.format(Locale.US, "%,.2f", v)

    private fun caja(color: Int): GradientDrawable {
        val g = GradientDrawable()
        g.cornerRadius = dp(12).toFloat()
        g.setColor(color)
        g.setStroke(dp(2), dorado)
        return g
    }

    private fun fondoPantalla(): GradientDrawable {
        val g = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#0D3B2E"), Color.parseColor("#07261D"), Color.parseColor("#041712"))
        )
        return g
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.background = fondoPantalla()

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(16), dp(16), dp(24))
        scroll.addView(
            col,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        val cab = LinearLayout(this)
        cab.orientation = LinearLayout.VERTICAL
        cab.setPadding(dp(18), dp(18), dp(18), dp(18))
        cab.background = caja(panelColor)
        val t1 = TextView(this)
        t1.text = "Finiquito por renuncia"
        t1.textSize = 22f
        t1.setTypeface(null, Typeface.BOLD)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        t2.text = "Estimación con la tarifa mensual ISR ${MotorFiscal.ACTUAL.anio}"
        t2.textSize = 14f
        t2.setTextColor(texto)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        etSueldo = campo(col, "Sueldo mensual bruto (MXN)", "")
        etAnios = campo(col, "Años completos de antigüedad (0 si aún no cumples 1 año)", "0")
        etDiasAniv = campo(col, "Días trabajados desde tu último aniversario (o desde que entraste)", "")
        etVacTomadas = campo(col, "Días de vacaciones que ya disfrutaste en este año de servicio", "0")
        etDiasAnio = campo(col, "Días trabajados en este año calendario (para el aguinaldo)", "")
        etDiasAguinaldo = campo(col, "Días de aguinaldo al año (mínimo legal: 15)", "15")
        etDiasPend = campo(col, "Días de sueldo que te deben (sin pagar)", "0")

        val btn = AppCompatButton(this)
        btn.text = "Calcular finiquito"
        btn.setTextColor(Color.BLACK)
        btn.isAllCaps = false
        btn.textSize = 18f
        btn.setTypeface(null, Typeface.BOLD)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val pb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58))
        pb.topMargin = dp(22)
        btn.layoutParams = pb
        btn.setOnClickListener { calcular() }
        col.addView(btn)

        panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(dp(16), dp(12), dp(16), dp(14))
        panel.background = caja(panelColor)
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pp.topMargin = dp(18)
        panel.layoutParams = pp
        panel.visibility = View.GONE
        col.addView(panel)

        val volver = AppCompatButton(this)
        volver.text = "Volver"
        volver.isAllCaps = false
        volver.textSize = 16f
        volver.setTextColor(dorado)
        volver.setBackgroundResource(R.drawable.btn_herramienta)
        val pv = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        pv.topMargin = dp(14)
        volver.layoutParams = pv
        volver.setOnClickListener { finish() }
        col.addView(volver)

        val aviso = TextView(this)
        aviso.text = "Cálculo estimado de finiquito por renuncia voluntaria (no incluye indemnización por despido). " +
            "Sueldo pendiente y vacaciones se gravan como ingreso ordinario; aguinaldo y prima vacacional con sus " +
            "exenciones de ley. No considera subsidio al empleo ni pagos extra de tu contrato. " +
            "No sustituye la asesoría de un contador o abogado laboral."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        setContentView(scroll)
    }

    private fun campo(contenedor: LinearLayout, etiqueta: String, inicial: String): EditText {
        val tv = TextView(this)
        tv.text = etiqueta
        tv.textSize = 14f
        tv.setTextColor(texto)
        tv.setPadding(dp(2), dp(16), 0, dp(6))
        contenedor.addView(tv)

        val et = EditText(this)
        et.setText(inicial)
        et.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        et.textSize = 18f
        et.setTextColor(texto)
        et.setHintTextColor(gris)
        et.setPadding(dp(14), dp(12), dp(14), dp(12))
        et.background = caja(Color.parseColor("#082F25"))
        contenedor.addView(
            et,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        return et
    }

    private fun leer(et: EditText): Double {
        val s = et.text.toString().replace(",", "").trim()
        return s.toDoubleOrNull() ?: 0.0
    }

    private fun titulo(t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 17f
        tv.setTypeface(null, Typeface.BOLD)
        tv.setTextColor(dorado)
        tv.setPadding(0, dp(12), 0, dp(4))
        panel.addView(tv)
    }

    private fun fila(etiqueta: String, valor: String, negrita: Boolean = false) {
        val f = LinearLayout(this)
        f.orientation = LinearLayout.HORIZONTAL
        f.setPadding(0, dp(5), 0, dp(5))
        val a = TextView(this)
        a.text = etiqueta
        a.textSize = 15f
        a.setTextColor(texto)
        a.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val b = TextView(this)
        b.text = valor
        b.textSize = 15f
        b.gravity = Gravity.END
        b.setTextColor(texto)
        if (negrita) b.setTypeface(null, Typeface.BOLD)
        f.addView(a)
        f.addView(b)
        panel.addView(f)
    }

    private fun calcular() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }

        val sueldo = leer(etSueldo)
        val anios = leer(etAnios).toInt()
        val diasAniv = leer(etDiasAniv).toInt()
        val vacTom = leer(etVacTomadas)
        val diasAnio = leer(etDiasAnio).toInt()
        val diasAg = leer(etDiasAguinaldo)
        val diasPend = leer(etDiasPend)

        if (sueldo <= 0.0) {
            Toast.makeText(this, "Ingresa un sueldo mensual bruto válido", Toast.LENGTH_SHORT).show()
            return
        }
        if (diasAniv < 0 || diasAniv > 365) {
            Toast.makeText(this, "Los días desde tu aniversario deben ser de 0 a 365", Toast.LENGTH_SHORT).show()
            return
        }
        if (diasAnio <= 0 || diasAnio > 365) {
            Toast.makeText(this, "Los días trabajados en el año deben ser de 1 a 365", Toast.LENGTH_SHORT).show()
            return
        }

        val r = MotorFiniquito.finiquito(
            sueldo, anios, diasAniv, vacTom, diasAnio, diasAg, diasPend
        )

        panel.removeAllViews()

        titulo("Sueldo pendiente")
        fila("Días que te deben", String.format(Locale.US, "%.0f", r.diasSueldoPendiente))
        fila("Importe", mx(r.sueldoPendiente), true)

        titulo("Vacaciones proporcionales")
        fila("Días que te corresponden al año", String.format(Locale.US, "%.0f", r.diasVacacionesCorresponden))
        fila("Días proporcionales a pagar", String.format(Locale.US, "%.2f", r.diasVacacionesPagar))
        fila("Importe", mx(r.vacaciones), true)

        titulo("Prima vacacional (25%)")
        fila("Monto bruto", mx(r.primaVacacional.monto))
        fila("Parte exenta (15 UMA)", mx(r.primaVacacional.exento))
        fila("Parte gravada", mx(r.primaVacacional.gravado))
        fila("ISR estimado", mx(r.primaVacacional.isr), true)

        titulo("Aguinaldo proporcional")
        fila("Monto bruto", mx(r.aguinaldo.monto))
        fila("Parte exenta (30 UMA)", mx(r.aguinaldo.exento))
        fila("Parte gravada", mx(r.aguinaldo.gravado))
        fila("ISR estimado", mx(r.aguinaldo.isr), true)

        titulo("TOTAL DEL FINIQUITO")
        fila("Total bruto", mx(r.totalBruto), true)
        fila("ISR total estimado", mx(r.isrTotal), true)
        fila("Neto a recibir", mx(r.neto), true)

        panel.visibility = View.VISIBLE
    }
}
