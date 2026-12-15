package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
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
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Locale

class IvaActivity : AppCompatActivity() {

    private val verde = Color.parseColor("#004D39")
    private val dorado = Color.parseColor("#D4AF37")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")

    private lateinit var etMonto: EditText
    private lateinit var etTasa: EditText
    private lateinit var grupo: RadioGroup
    private lateinit var panel: LinearLayout
    private lateinit var btnCompartir: AppCompatButton
    private var textoParaCompartir = ""

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun mx(v: Double): String = "\$" + String.format(Locale.US, "%,.2f", v)

    private fun fondo(color: Int, borde: Boolean): GradientDrawable {
        val g = GradientDrawable()
        g.cornerRadius = dp(10).toFloat()
        g.setColor(color)
        if (borde) g.setStroke(dp(2), Color.parseColor("#D4AF37"))
        return g
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.background = ContextCompat.getDrawable(this, R.drawable.fondo_marmol)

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
        t1.text = "Desglose de IVA"
        t1.textSize = 20f
        t1.setTypeface(null, Typeface.BOLD)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        t2.text = "Separa el IVA de un total o agrégalo a un subtotal"
        t2.textSize = 13f
        t2.setTextColor(Color.WHITE)
        t2.setPadding(0, dp(4), 0, 0)
        cab.addView(t1)
        cab.addView(t2)
        col.addView(cab)

        grupo = RadioGroup(this)
        grupo.orientation = RadioGroup.VERTICAL
        grupo.setPadding(0, dp(14), 0, 0)
        val rb1 = RadioButton(this)
        rb1.id = 8101
        rb1.text = "Tengo el total (con IVA) y quiero desglosarlo"
        rb1.setTextColor(texto)
        rb1.textSize = 15f
        rb1.buttonTintList = ColorStateList.valueOf(dorado)
        val rb2 = RadioButton(this)
        rb2.id = 8102
        rb2.text = "Tengo el subtotal y quiero agregar el IVA"
        rb2.setTextColor(texto)
        rb2.textSize = 15f
        rb2.buttonTintList = ColorStateList.valueOf(dorado)
        grupo.addView(rb1)
        grupo.addView(rb2)
        grupo.check(8101)
        col.addView(grupo)

        etMonto = campo(col, 8103, "Monto (MXN)", "")
        etTasa = campo(col, 8104, "Tasa de IVA (%)", "16")

        val btn = AppCompatButton(this)
        btn.text = "Calcular"
        btn.setTextColor(Color.BLACK)
        btn.isAllCaps = false
        btn.textSize = 16f
        btn.background = fondo(dorado, false)
        val pb = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        pb.topMargin = dp(20)
        btn.layoutParams = pb
        btn.setOnClickListener { calcular() }
        col.addView(btn)

        panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(dp(16), dp(12), dp(16), dp(12))
        panel.background = fondo(Color.parseColor("#0B3D30"), true)
        val pp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        pp.topMargin = dp(16)
        panel.layoutParams = pp
        panel.visibility = View.GONE
        col.addView(panel)

        btnCompartir = AppCompatButton(this)
        btnCompartir.text = "Compartir resultado"
        btnCompartir.isAllCaps = false
        btnCompartir.setTextColor(dorado)
        btnCompartir.background = fondo(Color.parseColor("#0B3D30"), true)
        val ps = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))
        ps.topMargin = dp(12)
        btnCompartir.layoutParams = ps
        btnCompartir.visibility = View.GONE
        btnCompartir.setOnClickListener { compartir() }
        col.addView(btnCompartir)

        val volver = AppCompatButton(this)
        volver.text = "Volver"
        volver.isAllCaps = false
        volver.setTextColor(dorado)
        volver.background = fondo(Color.parseColor("#0B3D30"), true)
        val pv = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))
        pv.topMargin = dp(12)
        volver.layoutParams = pv
        volver.setOnClickListener { finish() }
        col.addView(volver)

        val aviso = TextView(this)
        aviso.text = "Cálculo informativo. La tasa general del IVA es 16%; en la región fronteriza puede ser 8% " +
            "si cumples los requisitos. No sustituye la asesoría de un contador."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        setContentView(scroll)
    }

    private fun campo(contenedor: LinearLayout, id: Int, etiqueta: String, inicial: String): EditText {
        val tv = TextView(this)
        tv.text = etiqueta
        tv.textSize = 14f
        tv.setTextColor(texto)
        tv.setPadding(dp(2), dp(16), 0, dp(6))
        contenedor.addView(tv)

        val et = EditText(this)
        et.id = id
        et.setText(inicial)
        et.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        et.textSize = 18f
        et.setTextColor(texto)
        et.setPadding(dp(14), dp(12), dp(14), dp(12))
        et.background = fondo(Color.parseColor("#0B3D30"), true)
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
        tv.textSize = 15f
        tv.setTypeface(null, Typeface.BOLD)
        tv.setTextColor(dorado)
        tv.setPadding(0, dp(8), 0, dp(4))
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

    private fun nota(t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 12f
        tv.setTextColor(gris)
        tv.setPadding(0, dp(6), 0, dp(2))
        panel.addView(tv)
    }

    private fun calcular() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let { imm.hideSoftInputFromWindow(it.windowToken, 0) }

        val monto = leer(etMonto)
        val tasaPct = leer(etTasa)

        if (monto <= 0.0) {
            Toast.makeText(this, "Ingresa un monto válido", Toast.LENGTH_SHORT).show()
            return
        }
        if (tasaPct < 0.0 || tasaPct > 100.0) {
            Toast.makeText(this, "La tasa de IVA debe estar entre 0 y 100", Toast.LENGTH_SHORT).show()
            return
        }

        val tasa = tasaPct / 100.0
        val desdeTotal = grupo.checkedRadioButtonId == 8101
        val subtotal: Double
        val iva: Double
        val total: Double
        if (desdeTotal) {
            total = MotorFiscal.redondea(monto)
            subtotal = MotorFiscal.redondea(monto / (1.0 + tasa))
            iva = MotorFiscal.redondea(total - subtotal)
        } else {
            subtotal = MotorFiscal.redondea(monto)
            iva = MotorFiscal.redondea(monto * tasa)
            total = MotorFiscal.redondea(subtotal + iva)
        }

        val tasaTxt = String.format(Locale.US, "%.2f", tasaPct).removeSuffix("0").removeSuffix(".0")

        panel.removeAllViews()
        titulo("Resultado")
        fila("Subtotal (sin IVA)", mx(subtotal), true)
        fila("IVA ($tasaTxt%)", mx(iva), true)
        fila("Total (con IVA)", mx(total), true)

        if (PremiumManager.esPremium(this)) {
            val r = MotorFiscal.isrResico(subtotal)
            titulo("ISR estimado de este subtotal")
            if (r.fueraDeResico) {
                nota("Con ese monto mensual rebasarías el límite del RESICO.")
            } else {
                fila("ISR en RESICO (" + String.format(Locale.US, "%.2f", r.tasa * 100.0) + "%)", mx(r.isr), true)
                fila("Te quedan, antes de gastos", mx(subtotal - r.isr))
                nota("Estimación tomando este subtotal como tu ingreso del mes. Si tienes más ingresos ese mes, la tasa puede cambiar.")
            }
        } else {
            nota("El ISR estimado de este subtotal está disponible en Premium.")
        }

        textoParaCompartir = "Subtotal: " + mx(subtotal) + "\nIVA (" + tasaTxt + "%): " + mx(iva) +
            "\nTotal: " + mx(total) + "\n\nCalculado con ISR Calculadora MX"

        panel.visibility = View.VISIBLE
        btnCompartir.visibility = View.VISIBLE
    }

    private fun compartir() {
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, textoParaCompartir)
        startActivity(Intent.createChooser(intent, "Compartir resultado"))
    }
}
