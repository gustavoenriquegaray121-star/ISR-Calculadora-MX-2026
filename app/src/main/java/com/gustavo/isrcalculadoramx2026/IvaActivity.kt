package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.SwitchCompat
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
    private val verdeOscuro = Color.parseColor("#0B3D30")
    private val dorado = Color.parseColor("#D4AF37")
    private val doradoTexto = Color.parseColor("#FFD700")
    private val texto = Color.parseColor("#F5F5F5")
    private val gris = Color.parseColor("#B9CBC4")
    private val tintaTitulo = Color.parseColor("#8A6D12")
    private val tintaNota = Color.parseColor("#6B5A1E")

    private lateinit var scroll: ScrollView
    private lateinit var etMonto: EditText
    private lateinit var etTasa: EditText
    private lateinit var tvEtiquetaMonto: TextView
    private lateinit var grupo: RadioGroup
    private lateinit var swHonorarios: SwitchCompat
    private lateinit var bloqueHonorarios: LinearLayout
    private lateinit var btnGeneral: AppCompatButton
    private lateinit var btnResico: AppCompatButton
    private lateinit var btnTengoSubtotal: AppCompatButton
    private lateinit var btnQuieroNeto: AppCompatButton
    private lateinit var btnZonaGeneral: AppCompatButton
    private lateinit var btnZonaFrontera: AppCompatButton
    private lateinit var panel: LinearLayout
    private lateinit var btnCompartir: AppCompatButton
    private var textoParaCompartir = ""
    private var esResico = false
    private var modoNeto = false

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

        val cab = LinearLayout(this)
        cab.orientation = LinearLayout.VERTICAL
        cab.setPadding(dp(18), dp(18), dp(18), dp(18))
        cab.background = fondo(verde, true)
        val t1 = TextView(this)
        t1.text = "Desglose de IVA"
        t1.textSize = 22f
        t1.typeface = serif(true)
        t1.setTextColor(dorado)
        val t2 = TextView(this)
        t2.text = "Separa el IVA, o calcula tu factura de honorarios con retenciones"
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

        swHonorarios = SwitchCompat(this)
        swHonorarios.text = "Es factura de honorarios a persona moral"
        swHonorarios.textSize = 15f
        swHonorarios.setTextColor(doradoTexto)
        val estados = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        swHonorarios.thumbTintList = ColorStateList(estados, intArrayOf(dorado, Color.parseColor("#9DB3AB")))
        swHonorarios.trackTintList = ColorStateList(estados, intArrayOf(Color.parseColor("#8A7420"), Color.parseColor("#33564B")))
        swHonorarios.setPadding(dp(4), dp(8), dp(4), dp(8))
        val psw = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        psw.topMargin = dp(10)
        swHonorarios.layoutParams = psw
        col.addView(swHonorarios)

        bloqueHonorarios = LinearLayout(this)
        bloqueHonorarios.orientation = LinearLayout.VERTICAL
        bloqueHonorarios.visibility = View.GONE
        col.addView(bloqueHonorarios)

        val l1 = TextView(this)
        l1.text = "Régimen de quien cobra"
        l1.textSize = 14f
        l1.setTextColor(texto)
        l1.setPadding(dp(2), dp(6), 0, dp(6))
        bloqueHonorarios.addView(l1)
        val fila1 = LinearLayout(this)
        fila1.orientation = LinearLayout.HORIZONTAL
        btnGeneral = segmento("GENERAL (10%)", true)
        btnResico = segmento("RESICO (1.25%)", false)
        fila1.addView(btnGeneral)
        fila1.addView(btnResico)
        bloqueHonorarios.addView(fila1)

        val l2 = TextView(this)
        l2.text = "¿Qué dato tienes?"
        l2.textSize = 14f
        l2.setTextColor(texto)
        l2.setPadding(dp(2), dp(14), 0, dp(6))
        bloqueHonorarios.addView(l2)
        val fila2 = LinearLayout(this)
        fila2.orientation = LinearLayout.HORIZONTAL
        btnTengoSubtotal = segmento("TENGO EL SUBTOTAL", true)
        btnQuieroNeto = segmento("QUIERO RECIBIR NETO", false)
        fila2.addView(btnTengoSubtotal)
        fila2.addView(btnQuieroNeto)
        bloqueHonorarios.addView(fila2)

        btnGeneral.setOnClickListener { esResico = false; pintarSegmentos() }
        btnResico.setOnClickListener { esResico = true; pintarSegmentos() }
        btnTengoSubtotal.setOnClickListener { modoNeto = false; pintarSegmentos() }
        btnQuieroNeto.setOnClickListener { modoNeto = true; pintarSegmentos() }
        swHonorarios.setOnCheckedChangeListener { _, _ ->
            panel.visibility = View.GONE
            btnCompartir.visibility = View.GONE
            actualizarModo()
        }

        etMonto = campo(col, 8103, "Monto (MXN)", "")
        val lz = TextView(this)
        lz.text = "Zona (tasa de IVA que cobras)"
        lz.textSize = 14f
        lz.setTextColor(texto)
        lz.setPadding(dp(2), dp(16), 0, dp(6))
        col.addView(lz)
        val filaZona = LinearLayout(this)
        filaZona.orientation = LinearLayout.HORIZONTAL
        btnZonaGeneral = segmento("GENERAL 16%", true)
        btnZonaFrontera = segmento("FRONTERA 8%", false)
        filaZona.addView(btnZonaGeneral)
        filaZona.addView(btnZonaFrontera)
        col.addView(filaZona)

        etTasa = campo(col, 8104, "Tasa de IVA (%)", "16")
        btnZonaGeneral.setOnClickListener { etTasa.setText("16") }
        btnZonaFrontera.setOnClickListener { etTasa.setText("8") }
        etTasa.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                pintarZona()
            }
        })
        pintarZona()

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

        btnCompartir = AppCompatButton(this)
        btnCompartir.text = "Compartir resultado"
        btnCompartir.isAllCaps = false
        btnCompartir.typeface = serif(true)
        btnCompartir.setTextColor(doradoTexto)
        btnCompartir.setBackgroundResource(R.drawable.btn_herramienta)
        val ps = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50))
        ps.topMargin = dp(12)
        btnCompartir.layoutParams = ps
        btnCompartir.visibility = View.GONE
        btnCompartir.setOnClickListener { compartir() }
        col.addView(btnCompartir)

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
        aviso.text = "Cálculo informativo. La tasa general del IVA es 16%; en la región fronteriza puede ser 8% " +
            "si cumples los requisitos. No sustituye la asesoría de un contador."
        aviso.textSize = 12f
        aviso.setTextColor(gris)
        aviso.setPadding(0, dp(14), 0, 0)
        col.addView(aviso)

        val legal = TextView(this)
        legal.text = "ISR Calculadora MX es una herramienta informativa independiente. No representa, no está " +
            "afiliada ni es operada por el SAT ni por ninguna entidad gubernamental. Los resultados son estimaciones."
        legal.textSize = 11f
        legal.setTextColor(gris)
        legal.setPadding(0, dp(10), 0, 0)
        col.addView(legal)

        pintarSegmentos()
        actualizarModo()
        setContentView(scroll)
    }

    private fun segmento(t: String, activo: Boolean): AppCompatButton {
        val b = AppCompatButton(this)
        b.text = t
        b.isAllCaps = true
        b.textSize = 12f
        b.setTypeface(null, Typeface.BOLD)
        val p = LinearLayout.LayoutParams(0, dp(48), 1f)
        p.leftMargin = dp(3)
        p.rightMargin = dp(3)
        b.layoutParams = p
        return b
    }

    private fun pintar(on: AppCompatButton, off: AppCompatButton) {
        on.setBackgroundResource(R.drawable.btn_dorado)
        on.setTextColor(Color.BLACK)
        off.setBackgroundResource(R.drawable.btn_herramienta)
        off.setTextColor(doradoTexto)
    }

    private fun pintarZona() {
        val t = leer(etTasa)
        if (t == 16.0) {
            pintar(btnZonaGeneral, btnZonaFrontera)
        } else if (t == 8.0) {
            pintar(btnZonaFrontera, btnZonaGeneral)
        } else {
            btnZonaGeneral.setBackgroundResource(R.drawable.btn_herramienta)
            btnZonaGeneral.setTextColor(doradoTexto)
            btnZonaFrontera.setBackgroundResource(R.drawable.btn_herramienta)
            btnZonaFrontera.setTextColor(doradoTexto)
        }
    }

    private fun pintarSegmentos() {
        if (esResico) pintar(btnResico, btnGeneral) else pintar(btnGeneral, btnResico)
        if (modoNeto) pintar(btnQuieroNeto, btnTengoSubtotal) else pintar(btnTengoSubtotal, btnQuieroNeto)
        actualizarModo()
    }

    private fun actualizarModo() {
        val honor = swHonorarios.isChecked
        grupo.visibility = if (honor) View.GONE else View.VISIBLE
        bloqueHonorarios.visibility = if (honor) View.VISIBLE else View.GONE
        tvEtiquetaMonto.text = when {
            !honor -> "Monto (MXN)"
            modoNeto -> "Neto que quieres recibir (MXN)"
            else -> "Subtotal de la factura (MXN)"
        }
    }

    private fun campo(contenedor: LinearLayout, id: Int, etiqueta: String, inicial: String): EditText {
        val tv = TextView(this)
        tv.text = etiqueta
        tv.textSize = 14f
        tv.setTextColor(texto)
        tv.setPadding(dp(2), dp(16), 0, dp(6))
        contenedor.addView(tv)
        if (id == 8103) tvEtiquetaMonto = tv

        val et = EditText(this)
        et.id = id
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

    private fun titulo(t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 16f
        tv.typeface = serif(true)
        tv.setTextColor(tintaTitulo)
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
        a.setTextColor(verdeOscuro)
        a.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        val b = TextView(this)
        b.text = valor
        b.textSize = 15f
        b.gravity = Gravity.END
        b.setTextColor(verdeOscuro)
        b.setPadding(dp(12), 0, 0, 0)
        if (negrita) b.setTypeface(null, Typeface.BOLD)
        f.addView(a)
        f.addView(b)
        panel.addView(f)
    }

    private fun grande(etiqueta: String, valor: String) {
        val raya = View(this)
        raya.setBackgroundColor(Color.parseColor("#B8962E"))
        val pr = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        pr.topMargin = dp(8)
        raya.layoutParams = pr
        panel.addView(raya)
        val a = TextView(this)
        a.text = etiqueta
        a.textSize = 14f
        a.typeface = serif(true)
        a.setTextColor(tintaTitulo)
        a.setPadding(0, dp(10), 0, 0)
        panel.addView(a)
        val b = TextView(this)
        b.text = valor
        b.textSize = 28f
        b.typeface = serif(true)
        b.setTextColor(verdeOscuro)
        panel.addView(b)
    }

    private fun nota(t: String) {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = 12f
        tv.setTextColor(tintaNota)
        tv.setPadding(0, dp(8), 0, dp(2))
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
        val tasaTxt = String.format(Locale.US, "%.2f", tasaPct).removeSuffix("0").removeSuffix(".0")

        if (swHonorarios.isChecked) {
            calcularHonorarios(monto, tasa, tasaTxt)
        } else {
            calcularDesglose(monto, tasa, tasaTxt)
        }

        panel.visibility = View.VISIBLE
        btnCompartir.visibility = View.VISIBLE
        scroll.post { scroll.smoothScrollTo(0, maxOf(0, panel.top - dp(12))) }
    }

    private fun calcularHonorarios(monto: Double, tasa: Double, tasaTxt: String) {
        val tasaIsr = if (esResico) 0.0125 else 0.10
        val factor = 1.0 + tasa - tasaIsr - tasa * 2.0 / 3.0
        val subtotal = if (modoNeto) MotorFiscal.redondea(monto / factor) else MotorFiscal.redondea(monto)
        val iva = MotorFiscal.redondea(subtotal * tasa)
        val retIsr = MotorFiscal.redondea(subtotal * tasaIsr)
        val retIva = MotorFiscal.redondea(subtotal * tasa * 2.0 / 3.0)
        val total = MotorFiscal.redondea(subtotal + iva - retIsr - retIva)
        val isrTxt = if (esResico) "1.25%" else "10%"

        panel.removeAllViews()
        titulo("Factura de honorarios")
        fila("Subtotal", mx(subtotal), true)
        fila("+ IVA ($tasaTxt%)", mx(iva), true)
        fila("− Retención de ISR ($isrTxt)", mx(retIsr), true)
        fila("− Retención de IVA (2/3 del IVA)", mx(retIva), true)
        if (modoNeto) {
            grande("FACTURA ESTE SUBTOTAL", mx(subtotal))
            fila("Recibirás en tu cuenta", mx(total), true)
        } else {
            grande("TOTAL A COBRAR", mx(total))
        }
        nota(
            "Retenciones que aplica la persona moral que te paga. La de ISR es pago provisional acreditable " +
                "(arts. 106 y 113-J LISR; art. 1o.-A LIVA). Si tu cliente es persona física, no aplican."
        )

        val regimen = if (esResico) "RESICO" else "régimen general"
        textoParaCompartir = "Factura de honorarios ($regimen)\n\nSubtotal: " + mx(subtotal) +
            "\nIVA (" + tasaTxt + "%): " + mx(iva) +
            "\nRetención de ISR (" + isrTxt + "): " + mx(retIsr) +
            "\nRetención de IVA (2/3): " + mx(retIva) +
            "\nTotal a cobrar: " + mx(total) +
            "\n\nCalculado con ISR Calculadora MX"
    }

    private fun calcularDesglose(monto: Double, tasa: Double, tasaTxt: String) {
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
    }

    private fun compartir() {
        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, textoParaCompartir)
        startActivity(Intent.createChooser(intent, "Compartir resultado"))
    }
}
