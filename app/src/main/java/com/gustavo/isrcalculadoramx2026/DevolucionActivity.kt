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

class DevolucionActivity : AppCompatActivity() {

    private val dorado = Color.parseColor("#D4AF37")
    private val doradoTexto = Color.parseColor("#FFD700")
    private val verdeOscuro = Color.parseColor("#0B3D30")
    private val tintaTitulo = Color.parseColor("#8A6D12")
    private val tintaNota = Color.parseColor("#6B5A1E")
    private val panelColor = Color.parseColor("#0B3D30")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")

    private lateinit var scroll: ScrollView
    private val campos = LinkedHashMap<String, EditText>()
    private lateinit var panel: LinearLayout
    private lateinit var btnPdf: AppCompatButton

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
        t1.text = "Devolución anual estimada"
        t1.textSize = 22f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        t2.text = "Declaración anual de sueldos. " +
            "Los datos salen de tu constancia de sueldos y de tus facturas. Todos los montos son del año completo."
        t2.textSize = 14f
        t2.setTextColor(texto)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        seccion(col, "TUS INGRESOS (de la constancia de sueldos)")
        campo(col, "ing", "Ingresos gravados del año (MXN)")
        campo(col, "exe", "Ingresos exentos del año, como aguinaldo exento (MXN)")
        campo(col, "ret", "ISR retenido en el año (MXN)")
        campo(col, "ant", "Ingresos del año anterior (opcional, para el tope de donativos)")

        seccion(col, "DEDUCCIONES CON TOPE GLOBAL (el menor entre 15% de tus ingresos o 5 UMA anuales)")
        campo(col, "med", "Honorarios médicos, dentales, psicólogos, nutriólogos y hospitales")
        campo(col, "fun", "Gastos funerarios (tope: 1 UMA anual)")
        campo(col, "don", "Donativos a instituciones autorizadas (tope: 7% de ingresos del año anterior)")
        campo(col, "hip", "Intereses reales de crédito hipotecario")
        campo(col, "seg", "Primas de seguro de gastos médicos")
        campo(col, "tra", "Transporte escolar obligatorio")

        seccion(col, "DEDUCCIONES FUERA DEL TOPE GLOBAL")
        campo(col, "dis", "Gastos por discapacidad (50% o más) con factura")
        campo(col, "afo", "Aportaciones voluntarias de retiro: AFORE o plan personal (tope: 10% de ingresos y 5 UMA)")
        campo(col, "c1", "Colegiaturas preescolar (tope por alumno: \$14,200)")
        campo(col, "c2", "Colegiaturas primaria (tope por alumno: \$12,900)")
        campo(col, "c3", "Colegiaturas secundaria (tope por alumno: \$19,900)")
        campo(col, "c4", "Colegiaturas profesional técnico (tope por alumno: \$17,100)")
        campo(col, "c5", "Colegiaturas bachillerato (tope por alumno: \$24,500)")

        val btn = AppCompatButton(this)
        btn.text = "Calcular devolución"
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

        btnPdf = ExportarPDF.crearBoton(this) { ExportarPDF.DEVOLUCION }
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
        aviso.text = "Estimación con fines informativos para personas con ingresos por sueldos. " +
            "Usa la tarifa anual del art. 152 LISR y los límites del art. 151. " +
            "No considera el subsidio para el empleo, otros ingresos, ni requisitos de forma de pago " +
            "(las deducciones deben pagarse con medios electrónicos y contar con factura). " +
            "El resultado real lo determina el SAT al presentar tu declaración. " +
            "No sustituye la asesoría de un contador."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        setContentView(scroll)
    }

    private fun seccion(contenedor: LinearLayout, t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 15f
        tv.typeface = serif(true)
        tv.setTextColor(doradoTexto)
        tv.setPadding(dp(2), dp(24), 0, dp(2))
        contenedor.addView(tv)
    }

    private fun campo(contenedor: LinearLayout, clave: String, etiqueta: String) {
        val tv = TextView(this)
        tv.text = etiqueta
        tv.textSize = 14f
        tv.setTextColor(texto)
        tv.setPadding(dp(2), dp(14), 0, dp(6))
        contenedor.addView(tv)

        val et = EditText(this)
        et.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        et.textSize = 18f
        et.setTextColor(texto)
        et.setPadding(dp(14), dp(12), dp(14), dp(12))
        et.background = caja(Color.parseColor("#082F25"))
        contenedor.addView(
            et,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        FormatoMiles.aplicar(et)
        campos[clave] = et
    }

    private fun v(clave: String): Double {
        val s = campos[clave]?.text?.toString()?.replace(",", "")?.trim() ?: ""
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

    private fun calcular() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }

        if (v("ing") <= 0.0) {
            Toast.makeText(this, "Ingresa tus ingresos gravados del año", Toast.LENGTH_SHORT).show()
            return
        }

        val d = DatosDevolucion(
            v("ing"), v("exe"), v("ret"), v("ant"),
            v("med"), v("fun"), v("don"), v("hip"), v("seg"), v("tra"),
            v("dis"), v("afo"),
            v("c1"), v("c2"), v("c3"), v("c4"), v("c5")
        )
        val r = MotorDevolucion.calcular(d)
        SesionCalculos.devolucion = DatosDevolucionPdf(r, v("ing"), v("exe"))

        panel.removeAllViews()

        titulo("Ingresos y tope")
        fila("Ingresos gravados", mx(v("ing")))
        fila("Ingresos exentos (no entran a la base)", mx(v("exe")))
        fila("Ingresos totales (solo para el tope)", mx(r.ingresosTotales))
        fila("Tope global de deducciones", mx(r.topeGlobal))

        titulo("Deducciones aplicadas")
        fila("Con tope global (capturado ${mx(r.sujetasCapturadas)})", mx(r.sujetasAplicadas))
        fila("Aportaciones de retiro", mx(r.retiroAplicado))
        fila("Gastos por discapacidad", mx(r.discapacidadAplicada))
        fila("Colegiaturas", mx(r.colegiaturasAplicadas))
        fila("Total de deducciones", mx(r.totalDeducciones), true)
        if (r.deduccionNoAprovechada > 0.0) {
            val nota = TextView(this)
            nota.text = "Capturaste ${mx(r.deduccionNoAprovechada)} que no se pueden aprovechar por los topes de ley."
            nota.textSize = 12f
            nota.setTextColor(tintaNota)
            panel.addView(nota)
        }

        titulo("Impuesto del año")
        fila("Base gravable", mx(r.baseGravable))
        fila("ISR anual calculado", mx(r.isrAnual))
        fila("ISR que ya te retuvieron", mx(r.isrRetenido))

        titulo(if (r.saldo >= 0.0) "SALDO A TU FAVOR (estimado)" else "IMPUESTO A PAGAR (estimado)")
        val grande = TextView(this)
        grande.text = mx(Math.abs(r.saldo))
        grande.textSize = 28f
        grande.typeface = serif(true)
        grande.setTextColor(if (r.saldo >= 0.0) Color.parseColor("#0B6B3A") else Color.parseColor("#A63D2F"))
        grande.setPadding(0, dp(4), 0, dp(4))
        panel.addView(grande)

        panel.visibility = View.VISIBLE
        btnPdf.visibility = View.VISIBLE
        scroll.post { scroll.smoothScrollTo(0, max(0, panel.top - dp(12))) }
    }
}
