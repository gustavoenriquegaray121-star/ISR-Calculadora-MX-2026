package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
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
    private var anunciosCargados = false
    private var ultimoISR = 0.0
    private var ultimoIMSS = 0.0
    private var ultimoNeto = 0.0
    private var ultimoSubsidioAplicado = false
    private var ultimoSubsidioMonto = 0.0
    private var bruto = 0.0
    private var deduccionesManual = 0.0
    private var conImss = true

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

        MobileAds.initialize(this) {}

        binding.tvEmote.alpha = 0f
        binding.tvResultado.text = ""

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
        binding.btnResico.setOnClickListener { abrirPremium(ResicoActivity::class.java) }
        binding.btnAguinaldo.setOnClickListener { abrirPremium(AguinaldoActivity::class.java) }
        binding.btnFiniquito.setOnClickListener { abrirPremium(FiniquitoActivity::class.java) }
        binding.btnDevolucion.setOnClickListener { abrirPremium(DevolucionActivity::class.java) }

        binding.btnExportarPDF.setOnClickListener {
            if (!PremiumManager.esPremium(this)) {
                PremiumManager.mostrarInvitacion(this)
            } else if (SesionCalculos.sueldo != null || SesionCalculos.resico != null ||
                SesionCalculos.prestaciones != null) {
                mostrarDialogPDF()
            } else {
                Toast.makeText(this, "Primero haz un cálculo para incluirlo en el reporte", Toast.LENGTH_LONG).show()
            }
        }

        binding.btnUpgradePremium.setOnClickListener {
            PremiumManager.mostrarInvitacion(this)
        }

        aplicarEstadoPremium()
    }

    override fun onResume() {
        super.onResume()
        aplicarEstadoPremium()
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
        binding.cardPremium.visibility = if (premium) View.GONE else View.VISIBLE
        binding.etNombre.visibility = if (premium) View.VISIBLE else View.GONE
        binding.etDespacho.visibility = if (premium) View.VISIBLE else View.GONE
        if (premium) {
            binding.adView.visibility = View.GONE
        } else {
            binding.adView.visibility = View.VISIBLE
            if (!anunciosCargados) {
                binding.adView.loadAd(AdRequest.Builder().build())
                anunciosCargados = true
            }
            binding.chartGrafica.visibility = View.GONE
        }
    }

    private fun cerrarTeclado() {
        currentFocus?.let { view ->
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.hideSoftInputFromWindow(view.windowToken, 0)
            view.clearFocus()
        }
    }

    private fun mostrarDialogPDF() {
        val dialog = android.app.Dialog(this)
        dialog.setContentView(R.layout.dialog_premium)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        val btnShare = dialog.findViewById<Button>(R.id.btn_share_pdf)
        val btnSave = dialog.findViewById<Button>(R.id.btn_save_pdf)
        btnShare.setOnClickListener {
            generarReporte(true)
            dialog.dismiss()
        }
        btnSave.setOnClickListener {
            generarReporte(false)
            dialog.dismiss()
        }
        dialog.show()
    }

    private fun calcularISR() {
        cerrarTeclado()
        bruto = binding.etSueldoBruto.text.toString().toDoubleOrNull() ?: 0.0
        deduccionesManual = binding.etDeducciones.text.toString().toDoubleOrNull() ?: 0.0

        if (bruto <= 0) {
            Toast.makeText(this, "Ingresa un sueldo bruto válido", Toast.LENGTH_SHORT).show()
            return
        }

        val imss = if (conImss) bruto * 0.02375 else 0.0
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
            IMSS (2.375%): ${String.format("%,.2f", imss)} MXN
            Deducciones: ${String.format("%,.2f", deduccionesManual)} MXN

            Estimación con la tarifa mensual ISR ${MotorFiscal.ACTUAL.anio}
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
        val entries = mutableListOf<PieEntry>()
        if (deduccionesManual > 0) entries.add(PieEntry(deduccionesManual.toFloat(), "Deducido"))
        if (isr > 0) entries.add(PieEntry(isr.toFloat(), "ISR"))
        if (imss > 0) entries.add(PieEntry(imss.toFloat(), "IMSS"))
        entries.add(PieEntry(neto.toFloat(), "Neto"))

        val colors = mutableListOf<Int>()
        if (deduccionesManual > 0) colors.add(Color.parseColor("#9C27B0"))
        if (isr > 0) colors.add(Color.parseColor("#FFD700"))
        if (imss > 0) colors.add(Color.parseColor("#FF8F00"))
        colors.add(Color.parseColor("#00C853"))

        val dataSet = PieDataSet(entries, "")
        dataSet.colors = colors
        dataSet.valueTextColor = Color.WHITE
        dataSet.valueTextSize = 13f
        dataSet.sliceSpace = 4f
        dataSet.selectionShift = 8f
        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
        dataSet.xValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE
        dataSet.valueLinePart1OffsetPercentage = 80f
        dataSet.valueLinePart1Length = 0.4f
        dataSet.valueLinePart2Length = 0.5f
        dataSet.valueLineColor = Color.WHITE

        binding.chartGrafica.data = PieData(dataSet)
        binding.chartGrafica.setUsePercentValues(true)
        binding.chartGrafica.setDrawHoleEnabled(false)
        binding.chartGrafica.setEntryLabelColor(Color.WHITE)
        binding.chartGrafica.setEntryLabelTextSize(11f)
        binding.chartGrafica.description.isEnabled = false
        binding.chartGrafica.legend.textColor = Color.WHITE
        binding.chartGrafica.legend.textSize = 12f
        binding.chartGrafica.setExtraOffsets(24f, 24f, 24f, 24f)
        binding.chartGrafica.invalidate()
    }

    private fun generarReporte(compartir: Boolean) {
        try {
            val titular = binding.etNombre.text.toString().trim()
            val despacho = binding.etDespacho.text.toString().trim()
            val archivo = ReportePDF(this, titular, despacho).generar()
            val uri = FileProvider.getUriForFile(this, "${packageName}.provider", archivo)
            if (compartir) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "Compartir reporte fiscal"))
            } else {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(intent)
                Toast.makeText(this, "Reporte PDF guardado", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo generar el PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
