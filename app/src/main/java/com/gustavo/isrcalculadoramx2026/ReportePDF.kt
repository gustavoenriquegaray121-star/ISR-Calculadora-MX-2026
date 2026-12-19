package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Environment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Genera el reporte PDF completo con los calculos hechos en la sesion:
 * sueldo/ISR/IMSS, RESICO con comparativo, y aguinaldo con prima vacacional.
 */
class ReportePDF(
    private val ctx: Context,
    private val titular: String,
    private val despacho: String,
    private val bloques: Set<String>? = null
) {

    private val verde = Color.parseColor("#004D39")
    private val oscuro = Color.parseColor("#001F18")
    private val dorado = Color.parseColor("#D4AF37")
    private val texto = Color.parseColor("#222222")
    private val gris = Color.parseColor("#666666")
    private val franja = Color.parseColor("#F1F5F3")
    private val fondoBarra = Color.parseColor("#E3E8E5")

    private val doc = PdfDocument()
    private var pagina: PdfDocument.Page? = null
    private var canvas: Canvas = Canvas()
    private var numero = 0
    private var y = 0f
    private var contadorFila = 0
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val margen = 40f
    private val derecha = 555f
    private val limite = 785f
    private val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
    private val logo: Bitmap? = cargarLogo()
    private var seccionN = 0
    private var compacto = false

    private fun cargarLogo(): Bitmap? {
        return try {
            val o = BitmapFactory.Options()
            o.inJustDecodeBounds = true
            BitmapFactory.decodeResource(ctx.resources, R.drawable.logo_app, o)
            var s = 1
            while (o.outWidth / s > 600) s *= 2
            val o2 = BitmapFactory.Options()
            o2.inSampleSize = s
            BitmapFactory.decodeResource(ctx.resources, R.drawable.logo_app, o2)
        } catch (e: Exception) {
            null
        }
    }

    private fun mx(v: Double): String = "\$" + String.format(Locale.US, "%,.2f", v)

    private fun pct(v: Double): String = String.format(Locale.US, "%.2f%%", v * 100.0)

    // ---------- Paginas ----------

    private fun nuevaPagina() {
        cerrarPagina()
        numero++
        val info = PdfDocument.PageInfo.Builder(595, 842, numero).create()
        val pg = doc.startPage(info)
        pagina = pg
        canvas = pg.canvas
        contadorFila = 0
        if (numero == 1) encabezadoCompleto() else encabezadoCorto()
    }

    private fun cerrarPagina() {
        val pg = pagina ?: return
        pie()
        doc.finishPage(pg)
        pagina = null
    }

    private fun encabezadoCompleto() {
        p.style = Paint.Style.FILL
        p.color = oscuro
        canvas.drawRect(0f, 0f, 595f, 135f, p)
        p.color = dorado
        canvas.drawRect(0f, 131f, 595f, 137f, p)

        val lg = logo
        if (lg != null) {
            canvas.drawBitmap(lg, null, RectF(28f, 20f, 112f, 104f), p)
        }

        p.color = dorado
        p.textSize = 21f
        p.isFakeBoldText = true
        canvas.drawText("REPORTE DE CÁLCULO FISCAL", 126f, 46f, p)

        p.color = Color.WHITE
        p.textSize = 11f
        p.isFakeBoldText = false
        canvas.drawText("ISR Calculadora MX  •  Cálculo de impuestos en minutos", 126f, 66f, p)
        canvas.drawText("Fecha de generación: " + fecha, 126f, 82f, p)
        var yy = 98f
        if (titular.isNotBlank()) {
            canvas.drawText("Titular de la consulta: " + titular, 126f, yy, p)
            yy += 15f
        }
        if (despacho.isNotBlank()) {
            p.color = dorado
            p.isFakeBoldText = true
            canvas.drawText("Preparado por: " + despacho, 126f, yy, p)
            p.isFakeBoldText = false
        }

        y = 160f
    }

    private fun encabezadoCorto() {
        p.style = Paint.Style.FILL
        p.color = oscuro
        canvas.drawRect(0f, 0f, 595f, 42f, p)
        p.color = dorado
        canvas.drawRect(0f, 40f, 595f, 44f, p)
        p.textSize = 12f
        p.isFakeBoldText = true
        canvas.drawText("ISR Calculadora MX  •  Reporte de cálculo fiscal", margen, 26f, p)
        p.isFakeBoldText = false
        y = 68f
    }

    private fun pie() {
        p.style = Paint.Style.FILL
        p.color = oscuro
        canvas.drawRect(0f, 800f, 595f, 842f, p)
        p.color = dorado
        canvas.drawRect(0f, 797f, 595f, 801f, p)
        p.color = Color.WHITE
        p.textSize = 8.5f
        p.isFakeBoldText = false
        canvas.drawText(
            "Cálculo informativo y estimado. No sustituye la asesoría contable ni los criterios oficiales del SAT.",
            margen, 817f, p
        )
        canvas.drawText(
            "ISR Calculadora MX  •  Página " + numero,
            margen, 831f, p
        )
    }

    private fun asegurar(alto: Float) {
        if (y + alto > limite) nuevaPagina()
    }

    // ---------- Elementos ----------

    /** minimo: espacio libre que debe haber en la pagina; si no cabe, la seccion empieza en pagina nueva. */
    private fun seccion(titulo: String, minimo: Float = 170f) {
        asegurar(minimo)
        seccionN++
        p.style = Paint.Style.FILL
        p.color = verde
        canvas.drawRoundRect(RectF(margen, y, derecha, y + 26f), 8f, 8f, p)
        p.color = dorado
        p.textSize = 13f
        p.isFakeBoldText = true
        canvas.drawText(seccionN.toString() + ".  " + titulo, margen + 12f, y + 18f, p)
        p.isFakeBoldText = false
        y += 40f
        contadorFila = 0
    }

    private fun subtitulo(t: String) {
        asegurar(50f)
        p.style = Paint.Style.FILL
        p.color = verde
        p.textSize = 12f
        p.isFakeBoldText = true
        canvas.drawText(t, margen, y + 10f, p)
        p.isFakeBoldText = false
        p.color = dorado
        canvas.drawRect(margen, y + 15f, derecha, y + 16.5f, p)
        y += if (compacto) 26f else 28f
        contadorFila = 0
    }

    private fun fila(etiqueta: String, valor: String, negrita: Boolean = false) {
        val paso = if (compacto) 18f else 20f
        asegurar(22f)
        p.style = Paint.Style.FILL
        if (contadorFila % 2 == 0) {
            p.color = franja
            canvas.drawRect(margen, y - 2f, derecha, y + paso - 2f, p)
        }
        contadorFila++
        p.color = texto
        p.textSize = 11.5f
        p.isFakeBoldText = negrita
        canvas.drawText(etiqueta, margen + 8f, y + 12f, p)
        p.textAlign = Paint.Align.RIGHT
        canvas.drawText(valor, derecha - 8f, y + 12f, p)
        p.textAlign = Paint.Align.LEFT
        p.isFakeBoldText = false
        y += paso
    }

    private fun destacado(etiqueta: String, valor: String) {
        asegurar(66f)
        y += 6f
        p.style = Paint.Style.FILL
        p.color = verde
        canvas.drawRoundRect(RectF(margen, y, derecha, y + 48f), 10f, 10f, p)
        p.color = dorado
        canvas.drawRoundRect(RectF(margen, y, margen + 6f, y + 48f), 3f, 3f, p)
        p.textSize = 12f
        p.isFakeBoldText = true
        canvas.drawText(etiqueta, margen + 20f, y + 29f, p)
        p.textSize = 17f
        p.textAlign = Paint.Align.RIGHT
        canvas.drawText(valor, derecha - 16f, y + 30f, p)
        p.textAlign = Paint.Align.LEFT
        p.isFakeBoldText = false
        y += 64f
    }

    private fun barra(etiqueta: String, valor: Double, base: Double, color: Int) {
        if (compacto) return
        asegurar(26f)
        val fraccion = if (base > 0.0) min(1.0, max(0.0, valor / base)) else 0.0
        val x0 = 190f
        val x1 = 410f
        p.style = Paint.Style.FILL
        p.color = texto
        p.textSize = 11f
        p.isFakeBoldText = false
        canvas.drawText(etiqueta, margen + 8f, y + 12f, p)
        p.color = fondoBarra
        canvas.drawRoundRect(RectF(x0, y + 2f, x1, y + 14f), 5f, 5f, p)
        if (fraccion > 0.0) {
            p.color = color
            val fin = max(x0 + 6f, x0 + (x1 - x0) * fraccion.toFloat())
            canvas.drawRoundRect(RectF(x0, y + 2f, fin, y + 14f), 5f, 5f, p)
        }
        p.color = texto
        p.textSize = 10.5f
        canvas.drawText(mx(valor), 418f, y + 12f, p)
        p.color = gris
        p.textAlign = Paint.Align.RIGHT
        canvas.drawText(String.format(Locale.US, "%.1f%%", fraccion * 100.0), derecha - 4f, y + 12f, p)
        p.textAlign = Paint.Align.LEFT
        y += 24f
    }

    private fun partir(t: String, ancho: Float): List<String> {
        val res = ArrayList<String>()
        var actual = ""
        for (w in t.split(" ")) {
            val prueba = if (actual.isEmpty()) w else actual + " " + w
            if (p.measureText(prueba) <= ancho) {
                actual = prueba
            } else {
                if (actual.isNotEmpty()) res.add(actual)
                actual = w
            }
        }
        if (actual.isNotEmpty()) res.add(actual)
        return res
    }

    private fun nota(t: String) {
        p.style = Paint.Style.FILL
        p.textSize = 9.5f
        p.isFakeBoldText = false
        val lineas = partir(t, derecha - margen - 16f)
        asegurar(lineas.size * 12.5f + 8f)
        p.color = gris
        for (l in lineas) {
            canvas.drawText(l, margen + 8f, y + 10f, p)
            y += 12.5f
        }
        y += 8f
    }

    // ---------- Bloques ----------

    private fun bloqueSueldo(d: DatosSueldo) {
        seccion("Sueldo, ISR e IMSS")
        fila("Sueldo bruto mensual", mx(d.bruto))
        fila("Deducciones manuales", mx(d.deducciones))
        fila("Cuota IMSS obrera (estimada, 2.375%)", mx(d.imss))
        fila("ISR según la tarifa mensual", mx(d.isrAntesSubsidio))
        if (d.subsidio > 0.0) {
            fila("Subsidio para el empleo aplicado", "-" + mx(d.subsidio))
        }
        fila("ISR a retener", mx(d.isr), true)
        destacado("SUELDO NETO ESTIMADO", mx(d.neto))
        subtitulo("Distribución de tu sueldo bruto")
        if (d.deducciones > 0.0) barra("Deducciones", d.deducciones, d.bruto, Color.parseColor("#7B4FA3"))
        barra("ISR", d.isr, d.bruto, Color.parseColor("#C8A000"))
        if (d.imss > 0.0) barra("IMSS", d.imss, d.bruto, Color.parseColor("#E07000"))
        barra("Sueldo neto", d.neto, d.bruto, Color.parseColor("#007A3D"))
        nota("El IMSS obrero es una estimación y no se resta de la base del ISR. La retención real depende de tu nómina.")
    }

    private fun bloqueResico(d: DatosResico) {
        val r = d.resultado
        seccion("RESICO y comparativo de regímenes")
        if (r.fueraDeResico) {
            nota("Con el ingreso mensual capturado se rebasaría el límite de ingresos anual del régimen (" +
                mx(MotorFiscal.ACTUAL.resicoTope) + ").")
        } else {
            fila("Ingresos cobrados del mes (sin IVA)", mx(d.ingresos))
            if (d.cobradoPersonasMorales > 0.0) {
                fila("Cobrado a personas morales", mx(d.cobradoPersonasMorales))
                fila("Retención de personas morales (1.25%)", mx(r.retencion))
            }
            fila("Tasa aplicable", pct(r.tasa))
            fila("ISR del mes", mx(r.isr), true)
            if (r.saldoAFavor > 0.0) {
                fila("Saldo a favor", mx(r.saldoAFavor), true)
            } else {
                fila("ISR a pagar", mx(r.aPagar), true)
            }
            nota("Fecha límite de pago: a más tardar el día 17 del mes siguiente. La tasa se aplica a todo el " +
                "ingreso cobrado del mes.")
        }

        subtitulo("Comparativo con el mismo ingreso mensual")
        val base = d.ingresos
        barra("Sueldo (nómina)", d.isrSueldo, base, Color.parseColor("#2E7D6B"))
        if (!r.fueraDeResico) {
            barra("RESICO", r.isr, base, Color.parseColor("#C8A000"))
        }
        barra("Honorarios (general)", d.isrHonorarios, base, Color.parseColor("#7B4FA3"))
        val menor = if (r.fueraDeResico) min(d.isrSueldo, d.isrHonorarios) else minOf(d.isrSueldo, r.isr, d.isrHonorarios)
        val nombre = when {
            !r.fueraDeResico && menor == r.isr -> "RESICO"
            menor == d.isrHonorarios -> "honorarios en régimen general"
            else -> "sueldo"
        }
        nota("Con estos datos, el menor ISR del mes sale en: " + nombre + ". Los regímenes son distintos: " +
            "en sueldo hay prestaciones y IMSS patronal; en RESICO no hay deducciones; en honorarios se restan " +
            "los gastos que indicaste (" + mx(d.gastos) + ").")
    }

    private fun bloquePrestacion(nombre: String, r: ResultadoPrestacion, umas: Int) {
        subtitulo(nombre)
        fila("Monto bruto", mx(r.monto))
        fila("Parte exenta (hasta $umas UMA)", mx(r.exento))
        fila("Parte gravada", mx(r.gravado))
        fila("ISR estimado", mx(r.isr), true)
        fila("Neto a recibir", mx(r.neto), true)
        barra("Exento", r.exento, r.monto, Color.parseColor("#007A3D"))
        barra("Gravado", r.gravado, r.monto, Color.parseColor("#C8A000"))
        barra("ISR", r.isr, r.monto, Color.parseColor("#E07000"))
    }

    private fun bloquePrestaciones(d: DatosPrestaciones) {
        val c = MotorFiscal.ACTUAL
        seccion("Aguinaldo y prima vacacional")
        fila("Sueldo mensual bruto", mx(d.sueldo))
        fila("Días de aguinaldo / trabajados en el año",
            String.format(Locale.US, "%.0f / %.0f", d.diasAguinaldo, d.diasTrabajados))
        fila("Días de vacaciones / porcentaje de prima",
            String.format(Locale.US, "%.0f / %.0f%%", d.diasVacaciones, d.porcentajePrima))
        bloquePrestacion("Aguinaldo", d.aguinaldo, 30)
        bloquePrestacion("Prima vacacional", d.prima, 15)
        destacado("NETO TOTAL A RECIBIR", mx(d.aguinaldo.neto + d.prima.neto))
        fila("ISR total estimado de ambas prestaciones", mx(d.aguinaldo.isr + d.prima.isr), true)
        nota("UMA diaria vigente: " + mx(c.umaDiaria) + ". Exención del aguinaldo: 30 UMA (" +
            mx(30.0 * c.umaDiaria) + "). Exención de la prima vacacional: 15 UMA (" + mx(15.0 * c.umaDiaria) +
            "). Cada prestación se calcula por separado; la retención real puede variar según tu nómina.")
    }

    private fun bloqueFiniquito(d: DatosFiniquitoPdf) {
        compacto = true
        val r = d.resultado
        seccion("Finiquito por renuncia voluntaria", 470f)
        fila("Sueldo mensual bruto", mx(d.sueldoMensual))
        subtitulo("Sueldo pendiente y vacaciones")
        fila("Días de sueldo pendientes", String.format(Locale.US, "%.0f", r.diasSueldoPendiente))
        fila("Importe de sueldo pendiente", mx(r.sueldoPendiente))
        fila("Días de vacaciones que te corresponden al año", String.format(Locale.US, "%.0f", r.diasVacacionesCorresponden))
        fila("Días de vacaciones proporcionales a pagar", String.format(Locale.US, "%.2f", r.diasVacacionesPagar))
        fila("Importe de vacaciones", mx(r.vacaciones))
        fila("ISR de sueldo pendiente y vacaciones", mx(r.isrOrdinario), true)
        bloquePrestacion("Prima vacacional", r.primaVacacional, 15)
        bloquePrestacion("Aguinaldo proporcional", r.aguinaldo, 30)
        destacado("NETO DEL FINIQUITO", mx(r.neto))
        fila("Total bruto del finiquito", mx(r.totalBruto))
        fila("ISR total estimado", mx(r.isrTotal), true)
        nota("Estimación para renuncia voluntaria. Sueldo pendiente y vacaciones se gravan como ingreso ordinario; " +
            "aguinaldo y prima vacacional con sus exenciones de ley. No considera subsidio al empleo ni pagos " +
            "adicionales de tu contrato.")
        compacto = false
    }

    private fun bloqueLiquidacion(d: DatosLiquidacionPdf) {
        val r = d.resultado
        seccion("Liquidación por despido injustificado", 520f)
        fila("Sueldo mensual bruto", mx(d.sueldoMensual))
        fila("Años de servicio", String.format(Locale.US, "%.2f", r.aniosServicio))
        fila("Salario diario usado", mx(r.salarioDiario))
        subtitulo("Indemnización")
        fila("3 meses de salario", mx(r.tresMeses))
        if (d.con20Dias) {
            fila("20 días por año de servicio", mx(r.veinteDias))
        } else {
            fila("20 días por año de servicio", "No incluidos")
        }
        fila("Prima de antigüedad (12 días por año)", mx(r.primaAntiguedad))
        val diarioPrima = if (r.aniosServicio > 0.0) r.primaAntiguedad / (12.0 * r.aniosServicio) else r.salarioDiario
        if (r.salarioDiario - diarioPrima > 0.01) {
            nota("Prima topada a 2 veces el salario mínimo (" + mx(diarioPrima) + " diarios).")
        }
        fila("Total de la liquidación", mx(r.total), true)
        subtitulo("Impuesto sobre la liquidación")
        fila("Años para la exención (" + r.aniosParaExencion + " x 90 UMA)", mx(r.exento))
        fila("Parte gravada", mx(r.gravado))
        fila("Retención al momento del pago", mx(r.retencionAlPagar))
        fila("ISR anual estimado (art. 95 LISR)", mx(r.isrAnualEstimado), true)
        destacado("NETO ESTIMADO DE LA LIQUIDACIÓN", mx(r.neto))
        barra("Exento", r.exento, r.total, Color.parseColor("#007A3D"))
        barra("Gravado", r.gravado, r.total, Color.parseColor("#C8A000"))
        barra("ISR anual estimado", r.isrAnualEstimado, r.total, Color.parseColor("#E07000"))
        nota("Otros ingresos gravados del año considerados: " + mx(d.otrosIngresos) + ". La empresa retiene al pagar con la " +
            "tasa de tu último sueldo mensual; el impuesto definitivo se ajusta en la declaración anual. " +
            "Fracciones de más de seis meses cuentan como un año completo para la exención.")
    }

    private fun bloqueDevolucion(d: DatosDevolucionPdf) {
        val r = d.resultado
        seccion("Devolución anual estimada", 500f)
        fila("Ingresos gravados del año", mx(d.gravados))
        fila("Ingresos exentos (no entran a la base gravable)", mx(d.exentos))
        fila("Ingresos totales (solo para calcular el tope)", mx(r.ingresosTotales))
        fila("Tope global de deducciones personales", mx(r.topeGlobal))
        subtitulo("Deducciones")
        fila("Capturadas con tope global", mx(r.sujetasCapturadas))
        fila("Aplicadas con tope global", mx(r.sujetasAplicadas))
        fila("Aportaciones voluntarias de retiro", mx(r.retiroAplicado))
        fila("Gastos por discapacidad", mx(r.discapacidadAplicada))
        fila("Colegiaturas", mx(r.colegiaturasAplicadas))
        fila("Total de deducciones", mx(r.totalDeducciones), true)
        subtitulo("Impuesto del año")
        fila("Base gravable", mx(r.baseGravable))
        fila("ISR anual calculado", mx(r.isrAnual))
        fila("ISR retenido durante el año", mx(r.isrRetenido))
        if (r.saldo >= 0.0) {
            destacado("SALDO A FAVOR ESTIMADO", mx(r.saldo))
        } else {
            destacado("IMPUESTO A PAGAR ESTIMADO", mx(-r.saldo))
        }
        if (r.deduccionNoAprovechada > 0.0) {
            nota("Capturaste " + mx(r.deduccionNoAprovechada) + " que no se pueden aprovechar por los topes de ley.")
        }
        nota("Estimación para personas con ingresos por sueldos, con la tarifa anual del art. 152 LISR y los límites " +
            "del art. 151. No considera el subsidio para el empleo ni requisitos de forma de pago. " +
            "El resultado real lo determina el SAT al presentar la declaración.")
    }

    // ---------- Salida ----------

    private fun incluye(clave: String): Boolean = bloques == null || bloques.contains(clave)

    fun generar(): File {
        nuevaPagina()
        val s = SesionCalculos
        if (incluye("sueldo")) s.sueldo?.let { bloqueSueldo(it) }
        if (incluye("resico")) s.resico?.let { bloqueResico(it) }
        if (incluye("prestaciones")) s.prestaciones?.let { bloquePrestaciones(it) }
        if (incluye("finiquito")) s.finiquito?.let { bloqueFiniquito(it) }
        if (incluye("liquidacion")) s.liquidacion?.let { bloqueLiquidacion(it) }
        if (incluye("devolucion")) s.devolucion?.let { bloqueDevolucion(it) }

        if (bloques == null) {
            asegurar(40f)
            nota("Este reporte incluye los cálculos que hiciste en esta sesión. Para agregar otros, " +
                "calcúlalos en su pantalla y exporta de nuevo.")
        }
        cerrarPagina()

        val dir = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        val limpio = titular.trim().replace(Regex("[^A-Za-z0-9]+"), "_").trim('_')
        val sufijo = if (bloques != null && bloques.size == 1) "_" + bloques.first() else ""
        val nombre = if (limpio.isNotEmpty())
            "Reporte_Fiscal" + sufijo + "_" + limpio + ".pdf"
        else
            "Reporte_Fiscal" + sufijo + ".pdf"
        val archivo = File(dir, nombre)
        FileOutputStream(archivo).use { doc.writeTo(it) }
        doc.close()
        return archivo
    }
}
