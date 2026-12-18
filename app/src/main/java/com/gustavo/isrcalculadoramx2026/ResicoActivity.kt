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
import kotlin.math.min

class ResicoActivity : AppCompatActivity() {

    private val verde = Color.parseColor("#004D39")
    private val verdeOscuro = Color.parseColor("#0B3D30")
    private val dorado = Color.parseColor("#D4AF37")
    private val doradoTexto = Color.parseColor("#FFD700")
    private val tintaTitulo = Color.parseColor("#8A6D12")
    private val tintaNota = Color.parseColor("#6B5A1E")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")

    private lateinit var scroll: ScrollView
    private lateinit var etIngresos: EditText
    private lateinit var etPersonasMorales: EditText
    private lateinit var etGastos: EditText
    private lateinit var panel: LinearLayout
    private lateinit var btnPdf: AppCompatButton

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun mx(v: Double): String = "\$" + String.format(Locale.US, "%,.2f", v)

    private fun pct(v: Double): String = String.format(Locale.US, "%.2f%%", v * 100.0)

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

        val cab = LinearLayout(this)
        cab.orientation = LinearLayout.VERTICAL
        cab.setPadding(dp(18), dp(18), dp(18), dp(18))
        cab.background = fondo(verde, true)
        val t1 = TextView(this)
        t1.text = "RESICO y comparativo de regímenes"
        t1.textSize = 21f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        t2.text = "Persona física: ISR mensual sobre ingresos cobrados"
        t2.textSize = 13f
        t2.setTextColor(Color.WHITE)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        etIngresos = campo(col, 8001, "Ingresos cobrados en el mes, sin IVA (MXN)")
        etPersonasMorales = campo(col, 8002, "De ese monto, cobrado a personas morales (opcional)")
        etGastos = campo(col, 8003, "Gastos deducibles del mes, solo para el comparativo con honorarios (opcional)")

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
        panel.visibility = View.GONE
        col.addView(panel)

        btnPdf = ExportarPDF.crearBoton(this) { ExportarPDF.RESICO }
        col.addView(btnPdf)

        val btnIva7 = AppCompatButton(this)
        btnIva7.text = "Comparador de IVA al 7%"
        btnIva7.isAllCaps = false
        btnIva7.textSize = 16f
        btnIva7.typeface = serif(true)
        btnIva7.setTextColor(doradoTexto)
        btnIva7.setBackgroundResource(R.drawable.btn_herramienta)
        val pi = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54))
        pi.topMargin = dp(12)
        btnIva7.layoutParams = pi
        btnIva7.setOnClickListener { ComparadorIva7.mostrar(this) }
        col.addView(btnIva7)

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
        aviso.text = "Cálculo estimado con fines informativos. Los regímenes fiscales son distintos y " +
            "la mejor opción depende de tu situación. No sustituye la asesoría de un contador."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        setContentView(scroll)
    }

    private fun campo(contenedor: LinearLayout, id: Int, etiqueta: String): EditText {
        val tv = TextView(this)
        tv.text = etiqueta
        tv.textSize = 14f
        tv.setTextColor(texto)
        tv.setPadding(dp(2), dp(16), 0, dp(6))
        contenedor.addView(tv)

        val et = EditText(this)
        et.id = id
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

    private fun titulo(t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 16f
        tv.typeface = serif(true)
        tv.setTextColor(tintaTitulo)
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

    private fun nota(t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 12f
        tv.setTextColor(tintaNota)
        tv.setPadding(0, dp(6), 0, dp(2))
        panel.addView(tv)
    }

    private fun calcular() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }

        val c = MotorFiscal.ACTUAL
        val ingresos = leer(etIngresos)
        val moral = leer(etPersonasMorales)
        val gastos = leer(etGastos)

        if (ingresos <= 0.0) {
            Toast.makeText(this, "Ingresa tus ingresos cobrados del mes", Toast.LENGTH_SHORT).show()
            return
        }
        if (moral > ingresos) {
            Toast.makeText(this, "Lo cobrado a personas morales no puede ser mayor al ingreso del mes", Toast.LENGTH_LONG).show()
            return
        }
        if (gastos > ingresos) {
            Toast.makeText(this, "Los gastos no pueden ser mayores al ingreso del mes", Toast.LENGTH_LONG).show()
            return
        }

        val r = MotorFiscal.isrResico(ingresos, moral, c)

        panel.removeAllViews()

        titulo("RESICO persona física")
        if (r.fueraDeResico) {
            nota("Con ese ingreso mensual rebasarías el límite de " + mx(c.resicoTope) + " del régimen.")
        } else {
            fila("Ingresos cobrados del mes", mx(ingresos))
            fila("Tasa aplicable", pct(r.tasa))
            fila("ISR del mes", mx(r.isr), true)
            if (moral > 0.0) {
                fila("Retención de personas morales (1.25%)", mx(r.retencion))
            }
            if (r.saldoAFavor > 0.0) {
                fila("Saldo a favor", mx(r.saldoAFavor), true)
                nota("La retención que te hicieron supera el ISR de este mes, por eso no pagas y te queda saldo a favor.")
            } else {
                fila("ISR a pagar", mx(r.aPagar), true)
            }
            if (r.faltaParaSiguienteTasa <= 0.0) {
                nota("Estás justo en el límite de este renglón: con un peso más pasas a la siguiente tasa, " +
                    "que se aplica a todo tu ingreso del mes.")
            } else if (r.faltaParaSiguienteTasa <= 5000.0) {
                nota("Te faltan " + mx(r.faltaParaSiguienteTasa) + " para pasar a la siguiente tasa, " +
                    "que se aplicaría a todo tu ingreso del mes.")
            }
            nota("El pago se presenta a más tardar el día 17 del mes siguiente. El límite de ingresos " +
                "del régimen es de " + mx(c.resicoTope) + " al año.")
        }

        // Comparativo con el mismo ingreso mensual
        val isrSueldoBruto = MotorFiscal.isrTarifa(ingresos, c)
        val subsidio = if (ingresos <= c.subsidioLimite) min(isrSueldoBruto, c.subsidioMensual) else 0.0
        val isrSueldo = max(0.0, MotorFiscal.redondea(isrSueldoBruto - subsidio))
        val isrHonorarios = MotorFiscal.isrTarifa(max(0.0, ingresos - gastos), c)
        val isrResico = if (r.fueraDeResico) Double.MAX_VALUE else r.isr

        titulo("Comparativo con el mismo ingreso")
        fila("Sueldo (retención de nómina)", mx(isrSueldo) + "  (" + pct(isrSueldo / ingresos) + ")")
        if (r.fueraDeResico) {
            fila("RESICO", "No aplica")
        } else {
            fila("RESICO", mx(isrResico) + "  (" + pct(isrResico / ingresos) + ")")
        }
        fila("Honorarios, régimen general", mx(isrHonorarios) + "  (" + pct(isrHonorarios / ingresos) + ")")

        val menor = minOf(isrSueldo, isrResico, isrHonorarios)
        val nombreMenor = when (menor) {
            isrResico -> "RESICO"
            isrHonorarios -> "honorarios en régimen general"
            else -> "sueldo"
        }
        nota("Con estos datos, el menor ISR del mes sale en: " + nombreMenor + ".")
        nota("Son regímenes distintos. En sueldo hay prestaciones y la empresa paga el IMSS patronal; " +
            "en RESICO no hay deducciones; en honorarios se restan los gastos autorizados (aquí, los que indicaste) " +
            "y los pagos provisionales reales se acumulan durante el año, por lo que este dato es aproximado.")

        SesionCalculos.resico = DatosResico(r, ingresos, moral, gastos, isrSueldo, isrHonorarios)

        panel.visibility = View.VISIBLE
        btnPdf.visibility = View.VISIBLE
        scroll.post { scroll.smoothScrollTo(0, max(0, panel.top - dp(12))) }
    }
}
