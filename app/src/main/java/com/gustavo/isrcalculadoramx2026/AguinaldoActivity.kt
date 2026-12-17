package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.widget.AppCompatButton
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.max

class AguinaldoActivity : AppCompatActivity() {

    private val verde = Color.parseColor("#004D39")
    private val verdeOscuro = Color.parseColor("#0B3D30")
    private val dorado = Color.parseColor("#D4AF37")
    private val doradoTexto = Color.parseColor("#FFD700")
    private val tintaTitulo = Color.parseColor("#8A6D12")
    private val tintaNota = Color.parseColor("#6B5A1E")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")

    private lateinit var scroll: ScrollView
    private lateinit var etSueldo: EditText
    private lateinit var etDiasAguinaldo: EditText
    private lateinit var etDiasTrabajados: EditText
    private lateinit var etDiasVacaciones: EditText
    private lateinit var etPorcentajePrima: EditText
    private lateinit var panel: LinearLayout
    private lateinit var btnPdf: AppCompatButton

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun mx(v: Double): String = "\$" + String.format(Locale.US, "%,.2f", v)

    private fun serif(negrita: Boolean): Typeface =
        Typeface.create("serif", if (negrita) Typeface.BOLD else Typeface.NORMAL)

    private fun fondo(color: Int, borde: Boolean): GradientDrawable {
        val g = GradientDrawable()
        g.cornerRadius = dp(10).toFloat()
        g.setColor(color)
        if (borde) g.setStroke(dp(2), Color.parseColor("#D4AF37"))
        return g
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        scroll = ScrollView(this)
        scroll.background = ContextCompat.getDrawable(this, R.drawable.fondo_verde)

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(16), dp(16), dp(24))
        scroll.addView(
            col,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        // Encabezado
        val cab = LinearLayout(this)
        cab.orientation = LinearLayout.VERTICAL
        cab.setPadding(dp(18), dp(18), dp(18), dp(18))
        cab.background = fondo(verde, true)
        val t1 = TextView(this)
        t1.text = "Aguinaldo y prima vacacional"
        t1.textSize = 21f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        t2.text = "Estimación de ISR con la tarifa mensual vigente"
        t2.textSize = 13f
        t2.setTextColor(Color.WHITE)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        etSueldo = campo(col, "Sueldo mensual bruto (MXN)", "")
        etDiasAguinaldo = campo(col, "Días de aguinaldo (mínimo legal: 15)", "15")
        etDiasTrabajados = campo(col, "Días trabajados en el año (365 si fue el año completo)", "365")
        etDiasVacaciones = campo(col, "Días de vacaciones (para la prima vacacional)", "12")
        etPorcentajePrima = campo(col, "Porcentaje de prima vacacional (mínimo legal: 25)", "25")

        val btn = AppCompatButton(this)
        btn.text = "Calcular"
        btn.setTextColor(Color.BLACK)
        btn.isAllCaps = false
        btn.textSize = 17f
        btn.typeface = serif(true)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val pb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54))
        pb.topMargin = dp(20)
        btn.layoutParams = pb
        btn.setOnClickListener { calcular() }
        col.addView(btn)

        panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.background = ContextCompat.getDrawable(this, R.drawable.card_premium)
        panel.setPadding(dp(18), dp(14), dp(18), dp(14))
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pp.topMargin = dp(16)
        panel.layoutParams = pp
        panel.visibility = android.view.View.GONE
        col.addView(panel)

        btnPdf = ExportarPDF.crearBoton(this) { ExportarPDF.PRESTACIONES }
        col.addView(btnPdf)

        val volver = AppCompatButton(this)
        volver.text = "Volver"
        volver.isAllCaps = false
        volver.typeface = serif(true)
        volver.setTextColor(doradoTexto)
        volver.setBackgroundResource(R.drawable.btn_herramienta)
        val pv = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50))
        pv.topMargin = dp(12)
        volver.layoutParams = pv
        volver.setOnClickListener { finish() }
        col.addView(volver)

        val aviso = TextView(this)
        aviso.text = "Cálculo estimado con fines informativos. Cada prestación se calcula por separado y " +
            "la retención real puede variar según tu nómina. No sustituye la asesoría de un contador."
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
        et.setPadding(dp(14), dp(12), dp(14), dp(12))
        et.background = fondo(verdeOscuro, true)
        contenedor.addView(
            et,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        FormatoMiles.aplicar(et)
        return et
    }

    private fun leer(et: EditText): Double {
        val s = et.text.toString().replace(",", "").trim()
        return s.toDoubleOrNull() ?: 0.0
    }

    private fun titulo(texto: String) {
        val tv = TextView(this)
        tv.text = texto
        tv.textSize = 16f
        tv.typeface = serif(true)
        tv.setTextColor(tintaTitulo)
        tv.setPadding(0, dp(10), 0, dp(4))
        panel.addView(tv)
    }

    private fun fila(etiqueta: String, valor: String, negrita: Boolean = false) {
        val f = LinearLayout(this)
        f.orientation = LinearLayout.HORIZONTAL
        f.setPadding(0, dp(5), 0, dp(5))
        val a = TextView(this)
        a.text = etiqueta
        a.textSize = 15f
        a.setTextColor(verdeOscuro)
        a.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val b = TextView(this)
        b.text = valor
        b.textSize = 15f
        b.gravity = Gravity.END
        b.setPadding(dp(12), 0, 0, 0)
        b.setTextColor(verdeOscuro)
        if (negrita) b.setTypeface(null, Typeface.BOLD)
        f.addView(a)
        f.addView(b)
        panel.addView(f)
    }

    private fun bloque(nombre: String, r: ResultadoPrestacion, umas: Int) {
        titulo(nombre)
        fila("Monto bruto", mx(r.monto))
        fila("Parte exenta (hasta $umas UMA)", mx(r.exento))
        fila("Parte gravada", mx(r.gravado))
        fila("ISR estimado", mx(r.isr), true)
        fila("Neto a recibir", mx(r.neto), true)
        if (r.gravado <= 0.0) {
            val ok = TextView(this)
            ok.text = "Este monto queda libre de ISR."
            ok.textSize = 12f
            ok.setTextColor(tintaTitulo)
            panel.addView(ok)
        }
    }

    private fun calcular() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }

        val sueldo = leer(etSueldo)
        val diasAg = leer(etDiasAguinaldo)
        val diasTr = leer(etDiasTrabajados)
        val diasVac = leer(etDiasVacaciones)
        val pct = leer(etPorcentajePrima)

        if (sueldo <= 0.0) {
            Toast.makeText(this, "Ingresa un sueldo mensual bruto válido", Toast.LENGTH_SHORT).show()
            return
        }
        if (diasTr <= 0.0) {
            Toast.makeText(this, "Ingresa los días trabajados en el año", Toast.LENGTH_SHORT).show()
            return
        }

        val ag = MotorFiscal.aguinaldo(sueldo, diasAg, diasTr)
        val pr = MotorFiscal.primaVacacional(sueldo, diasVac, pct / 100.0)

        panel.removeAllViews()
        bloque("Aguinaldo", ag, 30)
        bloque("Prima vacacional", pr, 15)

        titulo("Total")
        fila("ISR total estimado", mx(ag.isr + pr.isr), true)
        fila("Neto total a recibir", mx(ag.neto + pr.neto), true)

        if (ag.subsidioPosible || pr.subsidioPosible) {
            val nota = TextView(this)
            nota.text = "Con tu nivel de ingreso podría aplicar el subsidio para el empleo; " +
                "el ISR real podría ser menor al estimado."
            nota.textSize = 12f
            nota.setTextColor(tintaNota)
            nota.setPadding(0, dp(8), 0, 0)
            panel.addView(nota)
        }
        SesionCalculos.prestaciones = DatosPrestaciones(sueldo, diasAg, diasTr, diasVac, pct, ag, pr)

        panel.visibility = android.view.View.VISIBLE
        btnPdf.visibility = android.view.View.VISIBLE
        scroll.post { scroll.smoothScrollTo(0, max(0, panel.top - dp(12))) }
    }
}
