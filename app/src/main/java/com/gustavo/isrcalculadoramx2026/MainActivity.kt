package com.gustavo.isrcalculadoramx2026

import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.drawable.GradientDrawable
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.widget.TextView
import androidx.core.widget.TextViewCompat
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.gustavo.isrcalculadoramx2026.databinding.ActivityMainBinding
import kotlin.math.max
import kotlin.math.roundToInt

data class ISRDetalle(
    val isr: Double,
    val limiteInf: Double,
    val excedente: Double,
    val tasa: Double,
    val marginal: Double,
    val cuotaFija: Double
)

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var ultimoISR = 0.0
    private var ultimoIMSS = 0.0
    private var ultimoNeto = 0.0
    private var ultimoSubsidioAplicado = false
    private var ultimoSubsidioMonto = 0.0
    private var bruto = 0.0
    private var deduccionesManual = 0.0
    private var conImss = true
    private val latidos = ArrayList<ObjectAnimator>()
    private var tarjetasPrecio: View? = null

    private val listaTips = listOf(
        "Los honorarios médicos, dentales y de nutrición pagados con tarjeta son deducibles en tu declaración anual.",
        "Las colegiaturas son deducibles. Necesitas el CFDI con el nivel educativo y CURP del alumno.",
        "¿Pagando tu casa? Los intereses reales de créditos hipotecarios son deducciones personales.",
        "Las aportaciones voluntarias a tu AFORE no solo aseguran tu futuro, también reducen tu ISR.",
        "Los gastos por lentes ópticos graduados (hasta $2,500 MXN) son deducibles para ti o tu familia.",
        "Las donaciones a instituciones donatarias autorizadas son deducibles — revisa los topes anuales.",
        "Si trabajas por honorarios, tus herramientas de trabajo (computadora, software) pueden ser deducciones autorizadas.",
        "Pide siempre tu factura (CFDI) en gastos médicos, colegiaturas y otros conceptos deducibles."
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_ISRCalculadoraMX2026)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Android 15+ dibuja la app bajo las barras del sistema: se deja espacio arriba/abajo
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val b = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                androidx.core.view.WindowInsetsCompat.Type.displayCutout() or
                androidx.core.view.WindowInsetsCompat.Type.ime()
            )
            v.setPadding(b.left, b.top, b.right, b.bottom)
            insets
        }

        binding.tvEmote.alpha = 0f
        binding.tvResultado.text = ""

        FormatoMiles.aplicar(binding.etSueldoBruto)
        FormatoMiles.aplicar(binding.etDeducciones)

        binding.btnCalcular.setOnClickListener { calcularISR() }

        binding.btnImssCon.setOnClickListener {
            conImss = true
            pintarImss()
        }
        binding.btnImssSin.setOnClickListener {
            conImss = false
            pintarImss()
        }
        pintarImss()

        binding.btnIva.setOnClickListener {
            startActivity(Intent(this, IvaActivity::class.java))
        }
        binding.btnConversor.setOnClickListener { ConversorUmaSm.mostrar(this) }
        val abrirAsistente = View.OnClickListener {
            AsistenteFiscal.mostrar(this, "Pantalla principal: calculadora de ISR de sueldos")
        }
        binding.btnAsistente.setOnClickListener(abrirAsistente)
        binding.btnBurbujaAsistente.setOnClickListener(abrirAsistente)
        prepararAsistenteVisual()
        val raizVista = binding.root
        raizVista.viewTreeObserver.addOnGlobalLayoutListener {
            val r = android.graphics.Rect()
            raizVista.getWindowVisibleDisplayFrame(r)
            val tecladoVisible = raizVista.rootView.height - r.height() > raizVista.rootView.height * 0.25
            binding.btnBurbujaAsistente.visibility = if (tecladoVisible) View.GONE else View.VISIBLE
        }
        binding.btnResico.setOnClickListener { abrirPremium(ResicoActivity::class.java) }
        binding.btnAguinaldo.setOnClickListener { abrirPremium(AguinaldoActivity::class.java) }
        binding.btnFiniquito.setOnClickListener { abrirPremium(FiniquitoActivity::class.java) }
        binding.btnDevolucion.setOnClickListener { abrirPremium(DevolucionActivity::class.java) }

        // Precios: dos tarjetas lado a lado (el TextView viejo queda siempre oculto).
        val tvp = binding.tvPrecioPremium
        tvp.visibility = View.GONE
        val dens = resources.displayMetrics.density
        val fila = android.widget.LinearLayout(this)
        fila.orientation = android.widget.LinearLayout.HORIZONTAL
        val lpFila = android.widget.LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lpFila.topMargin = (14 * dens).toInt()
        fila.layoutParams = lpFila

        fun tarjetaPrecio(precio: String, periodo: String, nota: String, destacado: Boolean): android.widget.LinearLayout {
            val c = android.widget.LinearLayout(this)
            c.orientation = android.widget.LinearLayout.VERTICAL
            c.gravity = android.view.Gravity.CENTER_HORIZONTAL
            c.setPadding((6 * dens).toInt(), (12 * dens).toInt(), (6 * dens).toInt(), (12 * dens).toInt())
            val f = GradientDrawable()
            f.cornerRadius = 16f * dens
            f.orientation = GradientDrawable.Orientation.TOP_BOTTOM
            f.colors = intArrayOf(Color.parseColor("#126148"), Color.parseColor("#06301F"))
            f.setStroke(((if (destacado) 3f else 1.5f) * dens).toInt(), Color.parseColor("#D4AF37"))
            c.background = f
            if (destacado) {
                val badge = TextView(this)
                badge.text = "MEJOR PRECIO"
                badge.textSize = 10f
                badge.setTypeface(null, android.graphics.Typeface.BOLD)
                badge.setTextColor(Color.BLACK)
                badge.gravity = android.view.Gravity.CENTER
                badge.setPadding((10 * dens).toInt(), (3 * dens).toInt(), (10 * dens).toInt(), (3 * dens).toInt())
                val bf = GradientDrawable()
                bf.setColor(Color.parseColor("#FFD700"))
                bf.cornerRadius = 10f * dens
                badge.background = bf
                c.addView(badge)
            }
            val p = TextView(this)
            p.text = precio
            p.textSize = 28f
            p.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD)
            p.setTextColor(Color.parseColor("#FFD700"))
            p.gravity = android.view.Gravity.CENTER
            p.setPadding(0, (4 * dens).toInt(), 0, 0)
            c.addView(p)
            val per = TextView(this)
            per.text = periodo
            per.textSize = 15f
            per.setTextColor(Color.WHITE)
            per.gravity = android.view.Gravity.CENTER
            c.addView(per)
            val n = TextView(this)
            n.text = nota
            n.textSize = 12f
            n.setTextColor(Color.parseColor("#B9CBC4"))
            n.gravity = android.view.Gravity.CENTER
            n.setPadding(0, (4 * dens).toInt(), 0, 0)
            c.addView(n)
            return c
        }
        val lpMes = android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        lpMes.rightMargin = (6 * dens).toInt()
        val lpAnio = android.widget.LinearLayout.LayoutParams(0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        lpAnio.leftMargin = (6 * dens).toInt()
        fila.addView(tarjetaPrecio(PremiumManager.PRECIO_MES, "al mes", "Cancela cuando quieras", false), lpMes)
        fila.addView(tarjetaPrecio(PremiumManager.PRECIO_ANIO, "al año", "Ahorras \$169 al año", true), lpAnio)
        val padrePrecio = tvp.parent as android.view.ViewGroup
        padrePrecio.addView(fila, padrePrecio.indexOfChild(tvp))
        tarjetasPrecio = fila
        val insignia = GradientDrawable()
        insignia.cornerRadius = 24f * resources.displayMetrics.density
        insignia.orientation = GradientDrawable.Orientation.TOP_BOTTOM
        insignia.colors = intArrayOf(Color.parseColor("#126148"), Color.parseColor("#06301F"))
        insignia.setStroke((1.5f * resources.displayMetrics.density).toInt(), Color.parseColor("#D4AF37"))
        binding.tvPremiumActivo.background = insignia
        binding.tvPremiumActivo.text = "PREMIUM ACTIVO  ›"
        binding.tvPremiumActivo.setOnClickListener { mostrarSuscripcion() }
        binding.btnVerPremium.setOnClickListener { PremiumManager.mostrarInvitacion(this) }

        val textoPolitica = android.text.SpannableString("Política de privacidad")
        textoPolitica.setSpan(android.text.style.UnderlineSpan(), 0, textoPolitica.length, 0)
        binding.tvPoliticaPrivacidad.text = textoPolitica
        binding.tvPoliticaPrivacidad.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/isr-calculadora-mx-privacidad")))
            } catch (e: Exception) {
                Toast.makeText(this, "No se pudo abrir el navegador.", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnExportarPDF.setOnClickListener {
            if (!PremiumManager.esPremium(this)) {
                PremiumManager.mostrarInvitacion(this)
            } else if (SesionCalculos.hayAlgo()) {
                guardarPortada()
                ExportarPDF.preguntar(this, null)
            } else {
                Toast.makeText(this, "Primero haz un cálculo para incluirlo en el reporte", Toast.LENGTH_LONG).show()
            }
        }

        aplicarEstadoPremium()
    }

    override fun onResume() {
        super.onResume()
        aplicarEstadoPremium()
        iniciarLatido()
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        AsistenteFiscal.alRecibirVoz(requestCode, resultCode, data)
    }

    private fun prepararAsistenteVisual() {
        val d = resources.displayMetrics.density
        val dorado = Color.parseColor("#D4AF37")
        fun circuloMarfil(): GradientDrawable {
            val g = GradientDrawable()
            g.shape = GradientDrawable.OVAL
            g.setColor(Color.parseColor("#FFFDF5"))
            g.setStroke((3f * d).toInt(), dorado)
            return g
        }
        binding.imgEmblema.background = circuloMarfil()
        binding.btnBurbujaAsistente.background = circuloMarfil()
        val halo = GradientDrawable()
        halo.shape = GradientDrawable.OVAL
        halo.setColor(dorado)
        binding.viewHalo.background = halo
        binding.viewHalo.alpha = 0f
        val boton = GradientDrawable()
        boton.cornerRadius = 20f * d
        boton.orientation = GradientDrawable.Orientation.TOP_BOTTOM
        boton.colors = intArrayOf(Color.parseColor("#126148"), Color.parseColor("#06301F"))
        boton.setStroke((1.5f * d).toInt(), dorado)
        binding.tvPreguntar.background = boton
    }

    private fun crearLatido(vista: View, pico: Float): ObjectAnimator {
        fun claves(): Array<Keyframe> = arrayOf(
            Keyframe.ofFloat(0f, 1f),
            Keyframe.ofFloat(0.11f, pico),
            Keyframe.ofFloat(0.22f, 1.01f),
            Keyframe.ofFloat(0.34f, pico - 0.01f),
            Keyframe.ofFloat(0.48f, 1f),
            Keyframe.ofFloat(1f, 1f)
        )
        val a = ObjectAnimator.ofPropertyValuesHolder(
            vista,
            PropertyValuesHolder.ofKeyframe(View.SCALE_X, *claves()),
            PropertyValuesHolder.ofKeyframe(View.SCALE_Y, *claves())
        )
        a.duration = 1600
        a.repeatCount = ValueAnimator.INFINITE
        return a
    }

    private fun iniciarLatido() {
        detenerLatido()
        val escala = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        if (escala == 0f) return
        latidos.add(crearLatido(binding.imgEmblema, 1.06f))
        latidos.add(crearLatido(binding.btnBurbujaAsistente, 1.05f))
        val halo = ObjectAnimator.ofPropertyValuesHolder(
            binding.viewHalo,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.32f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.32f),
            PropertyValuesHolder.ofFloat(View.ALPHA, 0.35f, 0f)
        )
        halo.duration = 1600
        halo.repeatCount = ValueAnimator.INFINITE
        halo.interpolator = AccelerateDecelerateInterpolator()
        latidos.add(halo)
        for (a in latidos) a.start()
    }

    private fun detenerLatido() {
        for (a in latidos) a.cancel()
        latidos.clear()
        val vistas = listOf<View>(binding.imgEmblema, binding.btnBurbujaAsistente, binding.viewHalo)
        for (v in vistas) {
            v.scaleX = 1f
            v.scaleY = 1f
        }
        binding.viewHalo.alpha = 0f
    }

    private fun mostrarSuscripcion() {
        PremiumManager.mostrarSuscripcionActiva(this)
    }

    private fun pintarImss() {
        val activo = Color.BLACK
        val inactivo = Color.parseColor("#FFD700")
        if (conImss) {
            binding.btnImssCon.setBackgroundResource(R.drawable.btn_dorado)
            binding.btnImssCon.setTextColor(activo)
            binding.btnImssSin.setBackgroundResource(R.drawable.btn_herramienta)
            binding.btnImssSin.setTextColor(inactivo)
        } else {
            binding.btnImssSin.setBackgroundResource(R.drawable.btn_dorado)
            binding.btnImssSin.setTextColor(activo)
            binding.btnImssCon.setBackgroundResource(R.drawable.btn_herramienta)
            binding.btnImssCon.setTextColor(inactivo)
        }
    }

    private fun abrirPremium(destino: Class<*>) {
        if (PremiumManager.esPremium(this)) {
            startActivity(Intent(this, destino))
        } else {
            PremiumManager.mostrarInvitacion(this)
        }
    }

    private fun aplicarEstadoPremium() {
        val premium = PremiumManager.esPremium(this)
        binding.btnVerPremium.visibility = if (premium) View.GONE else View.VISIBLE
        tarjetasPrecio?.visibility = if (premium) View.GONE else View.VISIBLE
        binding.tvPremiumActivo.visibility = if (premium) View.VISIBLE else View.GONE
        binding.etNombre.visibility = if (premium) View.VISIBLE else View.GONE
        binding.etDespacho.visibility = if (premium) View.VISIBLE else View.GONE
        if (!premium) {
            binding.chartGrafica.visibility = View.GONE
        }
        val candado = if (premium) "" else "\uD83D\uDD12  "
        binding.btnResico.text = candado + "RESICO Y COMPARATIVO"
        binding.btnAguinaldo.text = candado + "AGUINALDO Y PRIMA"
        binding.btnFiniquito.text = candado + "FINIQUITO Y LIQUIDACIÓN"
        binding.btnDevolucion.text = candado + "DEVOLUCIÓN ANUAL"
        binding.btnExportarPDF.text = candado + "EXPORTAR PDF COMPLETO"
    }

    private fun cerrarTeclado() {
        currentFocus?.let { view ->
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun guardarPortada() {
        SesionCalculos.titular = binding.etNombre.text.toString().trim()
        SesionCalculos.despacho = binding.etDespacho.text.toString().trim()
    }

    override fun onPause() {
        super.onPause()
        guardarPortada()
        detenerLatido()
    }

    private fun calcularISR() {
        cerrarTeclado()
        bruto = FormatoMiles.valor(binding.etSueldoBruto)
        deduccionesManual = FormatoMiles.valor(binding.etDeducciones)

        if (bruto <= 0) {
            Toast.makeText(this, "Ingresa un sueldo bruto válido", Toast.LENGTH_SHORT).show()
            return
        }

        val imss = if (conImss) MotorFiscal.imss(bruto) else 0.0
        val gravable = bruto - deduccionesManual

        if (gravable <= 0) {
            Toast.makeText(this, "El ingreso gravable es 0", Toast.LENGTH_SHORT).show()
            return
        }

        val detalleAntes = calcularISRDetalle(gravable)
        val detalleDespues = aplicarSubsidio(detalleAntes, gravable)
        ultimoSubsidioAplicado = detalleDespues.isr < detalleAntes.isr
        ultimoSubsidioMonto = detalleAntes.isr - detalleDespues.isr

        val neto = bruto - detalleDespues.isr - imss - deduccionesManual
        val netoRedondeado = (neto * 100).roundToInt() / 100.0

        ultimoISR = detalleDespues.isr
        ultimoIMSS = imss
        ultimoNeto = netoRedondeado
        SesionCalculos.sueldo = DatosSueldo(
            bruto, deduccionesManual, imss,
            detalleAntes.isr, ultimoSubsidioMonto, detalleDespues.isr, netoRedondeado
        )

        binding.tvResultado.text = """
            Sueldo neto: ${String.format("%,.2f", netoRedondeado)} MXN
            ISR: ${String.format("%,.2f", detalleDespues.isr)} MXN
            IMSS (cuota obrera estimada): ${String.format("%,.2f", imss)} MXN
            Deducciones: ${String.format("%,.2f", deduccionesManual)} MXN

            Estimación con la tarifa mensual de ISR vigente
        """.trimIndent()

        binding.tvEmote.textSize = 16f
        binding.tvEmote.text = when {
            neto >= bruto * 0.85 -> "Retención baja respecto a tu ingreso."
            neto >= bruto * 0.70 -> "Retención moderada respecto a tu ingreso."
            neto >= bruto * 0.55 -> "Retención considerable respecto a tu ingreso."
            else -> "Retención alta respecto a tu ingreso."
        }

        binding.tvEmote.animate().alpha(1f).setDuration(600).start()
        mostrarTipFiscal()

        if (PremiumManager.esPremium(this)) {
            binding.chartGrafica.visibility = View.VISIBLE
            dibujarGrafica(ultimoISR, ultimoIMSS, ultimoNeto)
        }

        binding.scrollPrincipal.post {
            val y = binding.tvResultado.top - (16f * resources.displayMetrics.density).toInt()
            binding.scrollPrincipal.smoothScrollTo(0, max(0, y))
        }
    }

    private fun mostrarTipFiscal() {
        binding.cardTipFiscal.visibility = View.VISIBLE
        binding.tvTipTexto.text = listaTips.random()
    }

    private fun calcularISRDetalle(gravable: Double): ISRDetalle {
        val c = MotorFiscal.ACTUAL
        for (tramo in c.tarifaMensual) {
            if (gravable <= tramo.limSup) {
                val excedente = gravable - tramo.limInf
                val marginal = excedente * tramo.tasa
                return ISRDetalle(
                    MotorFiscal.redondea(marginal + tramo.cuota),
                    tramo.limInf, excedente, tramo.tasa * 100.0, marginal, tramo.cuota
                )
            }
        }
        return ISRDetalle(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    }

    private fun aplicarSubsidio(detalle: ISRDetalle, gravable: Double): ISRDetalle {
        val c = MotorFiscal.ACTUAL
        if (gravable > c.subsidioLimite) return detalle
        return detalle.copy(isr = max(0.0, detalle.isr - c.subsidioMensual))
    }

    private fun dibujarGrafica(isr: Double, imss: Double, neto: Double) {
        val lista = mutableListOf<GraficaDona.Segmento>()
        if (deduccionesManual > 0) lista.add(GraficaDona.Segmento("Deducido", deduccionesManual, Color.parseColor("#A8B8AE")))
        if (isr > 0) lista.add(GraficaDona.Segmento("ISR", isr, Color.parseColor("#D4AF37")))
        if (imss > 0) lista.add(GraficaDona.Segmento("IMSS", imss, Color.parseColor("#E07B39")))
        lista.add(GraficaDona.Segmento("Neto", neto, Color.parseColor("#1FA463")))
        binding.chartGrafica.mostrar(lista)
    }
}
