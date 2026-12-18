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
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.max

class FiniquitoActivity : AppCompatActivity() {

    private val dorado = Color.parseColor("#D4AF37")
    private val doradoTexto = Color.parseColor("#FFD700")
    private val verdeOscuro = Color.parseColor("#0B3D30")
    private val tintaTitulo = Color.parseColor("#8A6D12")
    private val tintaNota = Color.parseColor("#6B5A1E")
    private val panelColor = Color.parseColor("#0B3D30")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")

    private lateinit var scroll: ScrollView
    private lateinit var etSueldo: EditText
    private lateinit var etAnios: EditText
    private lateinit var etDiasAniv: EditText
    private lateinit var etVacTomadas: EditText
    private lateinit var etDiasAnio: EditText
    private lateinit var etDiasAguinaldo: EditText
    private lateinit var etDiasPend: EditText
    private lateinit var etAniosServ: EditText
    private lateinit var etDiarioInt: EditText
    private lateinit var etSmg: EditText
    private lateinit var etOtros: EditText
    private lateinit var grupoRenuncia: LinearLayout
    private lateinit var grupoDespido: LinearLayout
    private lateinit var btnRenuncia: AppCompatButton
    private lateinit var btnDespido: AppCompatButton
    private lateinit var tvSubtitulo: TextView
    private lateinit var btnCalcular: AppCompatButton
    private var modoDespido = false
    private var con20Dias = true
    private lateinit var btn20Con: AppCompatButton
    private lateinit var btn20Sin: AppCompatButton
    private lateinit var btnPdf: AppCompatButton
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

    private fun serif(negrita: Boolean): Typeface =
        Typeface.create("serif", if (negrita) Typeface.BOLD else Typeface.NORMAL)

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
        cab.background = caja(panelColor)
        val t1 = TextView(this)
        t1.text = "Finiquito y liquidación"
        t1.textSize = 22f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        tvSubtitulo = t2
        t2.text = "Estimación de ISR"
        t2.textSize = 14f
        t2.setTextColor(texto)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        val filaModo = LinearLayout(this)
        filaModo.orientation = LinearLayout.HORIZONTAL
        val pf = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pf.topMargin = dp(18)
        filaModo.layoutParams = pf
        btnRenuncia = AppCompatButton(this)
        btnRenuncia.text = "RENUNCIA"
        btnRenuncia.isAllCaps = false
        btnRenuncia.textSize = 15f
        btnRenuncia.setTypeface(null, Typeface.BOLD)
        val p1 = LinearLayout.LayoutParams(0, dp(52), 1f)
        p1.marginEnd = dp(6)
        btnRenuncia.layoutParams = p1
        btnRenuncia.setOnClickListener { cambiarModo(false) }
        btnDespido = AppCompatButton(this)
        btnDespido.text = "DESPIDO"
        btnDespido.isAllCaps = false
        btnDespido.textSize = 15f
        btnDespido.setTypeface(null, Typeface.BOLD)
        val p2 = LinearLayout.LayoutParams(0, dp(52), 1f)
        p2.marginStart = dp(6)
        btnDespido.layoutParams = p2
        btnDespido.setOnClickListener { cambiarModo(true) }
        filaModo.addView(btnRenuncia)
        filaModo.addView(btnDespido)
        col.addView(filaModo)

        etSueldo = campo(col, "Sueldo mensual bruto (MXN)", "")

        grupoRenuncia = LinearLayout(this)
        grupoRenuncia.orientation = LinearLayout.VERTICAL
        col.addView(grupoRenuncia)
        etAnios = campo(grupoRenuncia, "Años completos de antigüedad (0 si aún no cumples 1 año)", "0")
        etDiasAniv = campo(grupoRenuncia, "Días trabajados desde tu último aniversario (o desde que entraste)", "")
        etVacTomadas = campo(grupoRenuncia, "Días de vacaciones que ya disfrutaste en este año de servicio", "0")
        etDiasAnio = campo(grupoRenuncia, "Días trabajados en este año calendario (para el aguinaldo)", "")
        etDiasAguinaldo = campo(grupoRenuncia, "Días de aguinaldo al año (mínimo legal: 15)", "15")
        etDiasPend = campo(grupoRenuncia, "Días de sueldo que te deben (sin pagar)", "0")

        grupoDespido = LinearLayout(this)
        grupoDespido.orientation = LinearLayout.VERTICAL
        col.addView(grupoDespido)
        etAniosServ = campo(grupoDespido, "Años de servicio con decimales (5.5 = 5 años y 6 meses; si pasan de 6 meses, la fracción cuenta como un año más para la exención)", "")
        etDiarioInt = campo(grupoDespido, "Salario diario integrado (opcional; si lo dejas vacío se usa sueldo mensual entre 30)", "")
        etSmg = campo(
            grupoDespido,
            "Salario mínimo diario de tu zona (general: ${SalarioMinimo.general()}; frontera norte: ${SalarioMinimo.frontera()})",
            SalarioMinimo.general().toString()
        )
        etOtros = campo(grupoDespido, "Otros ingresos gravados que tuviste este año, incluido el finiquito (MXN)", "0")

        val tv20 = TextView(this)
        tv20.text = "20 días por año de servicio (aplican cuando el patrón no te reinstala y tu contrato es por tiempo indeterminado)"
        tv20.textSize = 14f
        tv20.setTextColor(texto)
        tv20.setPadding(dp(2), dp(16), 0, dp(6))
        grupoDespido.addView(tv20)
        val fila20 = LinearLayout(this)
        fila20.orientation = LinearLayout.HORIZONTAL
        btn20Con = AppCompatButton(this)
        btn20Con.text = "CON 20 DÍAS"
        btn20Con.isAllCaps = false
        btn20Con.textSize = 15f
        btn20Con.setTypeface(null, Typeface.BOLD)
        val q1 = LinearLayout.LayoutParams(0, dp(52), 1f)
        q1.marginEnd = dp(6)
        btn20Con.layoutParams = q1
        btn20Con.setOnClickListener { con20Dias = true; pintar20() }
        btn20Sin = AppCompatButton(this)
        btn20Sin.text = "SIN 20 DÍAS"
        btn20Sin.isAllCaps = false
        btn20Sin.textSize = 15f
        btn20Sin.setTypeface(null, Typeface.BOLD)
        val q2 = LinearLayout.LayoutParams(0, dp(52), 1f)
        q2.marginStart = dp(6)
        btn20Sin.layoutParams = q2
        btn20Sin.setOnClickListener { con20Dias = false; pintar20() }
        fila20.addView(btn20Con)
        fila20.addView(btn20Sin)
        grupoDespido.addView(fila20)
        pintar20()

        val btn = AppCompatButton(this)
        btnCalcular = btn
        btn.text = "Calcular finiquito"
        btn.setTextColor(Color.BLACK)
        btn.isAllCaps = false
        btn.textSize = 18f
        btn.typeface = serif(true)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val pb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(58))
        pb.topMargin = dp(22)
        btn.layoutParams = pb
        btn.setOnClickListener { calcular() }
        col.addView(btn)

        panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.background = ContextCompat.getDrawable(this, R.drawable.card_premium)
        panel.setPadding(dp(18), dp(14), dp(18), dp(14))
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pp.topMargin = dp(18)
        panel.layoutParams = pp
        panel.visibility = View.GONE
        col.addView(panel)

        btnPdf = ExportarPDF.crearBoton(this) {
            if (modoDespido) ExportarPDF.LIQUIDACION else ExportarPDF.FINIQUITO
        }
        col.addView(btnPdf)

        val volver = AppCompatButton(this)
        volver.text = "Volver"
        volver.isAllCaps = false
        volver.textSize = 16f
        volver.typeface = serif(true)
        volver.setTextColor(doradoTexto)
        volver.setBackgroundResource(R.drawable.btn_herramienta)
        val pv = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        pv.topMargin = dp(14)
        volver.layoutParams = pv
        volver.setOnClickListener { finish() }
        col.addView(volver)

        val aviso = TextView(this)
        aviso.text = "Cálculo estimado con fines informativos. Renuncia: sueldo pendiente y vacaciones se gravan como " +
            "ingreso ordinario; aguinaldo y prima vacacional con sus exenciones de ley. Despido: 3 meses, 20 días por año (opcional) " +
            "y prima de antigüedad, con exención de 90 UMA por año de servicio y el método del art. 95 LISR. " +
            "No considera subsidio al empleo, convenios ni pagos extra de tu contrato. " +
            "No sustituye la asesoría de un contador o abogado laboral."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        setContentView(scroll)
        cambiarModo(false)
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
        tv.textSize = 17f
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

    private fun pintar20() {
        pintarPildora(btn20Con, con20Dias)
        pintarPildora(btn20Sin, !con20Dias)
    }

    private fun cambiarModo(despido: Boolean) {
        modoDespido = despido
        grupoRenuncia.visibility = if (despido) View.GONE else View.VISIBLE
        grupoDespido.visibility = if (despido) View.VISIBLE else View.GONE
        pintarPildora(btnRenuncia, !despido)
        pintarPildora(btnDespido, despido)
        btnCalcular.text = if (despido) "Calcular liquidación" else "Calcular finiquito"
        tvSubtitulo.text = if (despido)
            "Despido injustificado. Estimación de ISR"
        else
            "Renuncia voluntaria. Estimación de ISR"
        panel.visibility = View.GONE
        btnPdf.visibility = View.GONE
    }

    private fun pintarPildora(b: AppCompatButton, activo: Boolean) {
        if (activo) {
            b.setBackgroundResource(R.drawable.btn_dorado)
            b.setTextColor(Color.BLACK)
        } else {
            b.setBackgroundResource(R.drawable.btn_herramienta)
            b.setTextColor(dorado)
        }
    }

    private fun calcular() {
        if (modoDespido) calcularDespido() else calcularRenuncia()
    }

    private fun calcularDespido() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }

        val sueldo = leer(etSueldo)
        val anios = leer(etAniosServ)
        if (sueldo <= 0.0) {
            Toast.makeText(this, "Ingresa un sueldo mensual bruto válido", Toast.LENGTH_SHORT).show()
            return
        }
        if (anios <= 0.0) {
            Toast.makeText(this, "Ingresa tus años de servicio", Toast.LENGTH_SHORT).show()
            return
        }

        val otros = leer(etOtros)
        val r = MotorLiquidacion.liquidacion(
            sueldo, anios, leer(etDiarioInt), leer(etSmg), otros, con20Dias
        )
        SesionCalculos.liquidacion = DatosLiquidacionPdf(sueldo, con20Dias, otros, r)

        panel.removeAllViews()

        titulo("Indemnización")
        fila("Salario diario usado", mx(r.salarioDiario))
        fila("3 meses de salario", mx(r.tresMeses))
        if (con20Dias) fila("20 días por año de servicio", mx(r.veinteDias)) else fila("20 días por año de servicio", "No incluidos")
        fila("Prima de antigüedad (12 días por año)", mx(r.primaAntiguedad))
        val diarioPrima = if (r.aniosServicio > 0.0) r.primaAntiguedad / (12.0 * r.aniosServicio) else r.salarioDiario
        val notaPrima = TextView(this)
        notaPrima.text = if (r.salarioDiario - diarioPrima > 0.01)
            "Prima topada a 2 veces el salario mínimo (" + mx(diarioPrima) + " diarios)."
        else
            "Prima con tu salario diario; no rebasa el tope de 2 veces el salario mínimo."
        notaPrima.textSize = 12f
        notaPrima.setTextColor(tintaNota)
        notaPrima.setPadding(0, 0, 0, dp(4))
        panel.addView(notaPrima)
        fila("Total de la liquidación", mx(r.total), true)

        titulo("Impuesto")
        fila("Años para la exención (${r.aniosParaExencion} x 90 UMA)", mx(r.exento))
        fila("Parte gravada", mx(r.gravado))
        fila("Retención al momento de pagarte", mx(r.retencionAlPagar))
        fila("ISR anual estimado (art. 95 LISR)", mx(r.isrAnualEstimado), true)

        titulo("NETO ESTIMADO DE LA LIQUIDACIÓN")
        val grande = TextView(this)
        grande.text = mx(r.neto)
        grande.textSize = 28f
        grande.typeface = serif(true)
        grande.setTextColor(verdeOscuro)
        grande.setPadding(0, dp(4), 0, dp(4))
        panel.addView(grande)

        val nota = TextView(this)
        nota.text = "La empresa te retiene al pagar (tasa de tu último sueldo mensual sobre la parte gravada). " +
            "El impuesto definitivo se ajusta en tu declaración anual, y la diferencia puede regresarte. " +
            "El finiquito (aguinaldo, vacaciones) se calcula aparte en la opción RENUNCIA; suma ambos para el total."
        nota.textSize = 12f
        nota.setTextColor(tintaNota)
        nota.setPadding(0, dp(8), 0, 0)
        panel.addView(nota)

        panel.visibility = View.VISIBLE
        btnPdf.visibility = View.VISIBLE
        scroll.post { scroll.smoothScrollTo(0, max(0, panel.top - dp(12))) }
    }

    private fun calcularRenuncia() {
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
        SesionCalculos.finiquito = DatosFiniquitoPdf(sueldo, r)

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
        btnPdf.visibility = View.VISIBLE
        scroll.post { scroll.smoothScrollTo(0, max(0, panel.top - dp(12))) }
    }
}
