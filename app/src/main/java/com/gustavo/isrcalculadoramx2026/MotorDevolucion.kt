package com.gustavo.isrcalculadoramx2026

import kotlin.math.max
import kotlin.math.min

/** Constantes de la declaracion anual (tarifa art. 152 LISR, Anexo 8 RMF). */
data class ConstantesAnuales(
    val anio: Int,
    val umaAnual: Double,
    val tarifaAnual: List<TramoTarifa>
)

val ANUAL_2026 = ConstantesAnuales(
    anio = 2026,
    umaAnual = 42794.64,
    tarifaAnual = listOf(
        TramoTarifa(0.01, 10135.11, 0.00, 0.0192),
        TramoTarifa(10135.12, 86022.11, 194.59, 0.0640),
        TramoTarifa(86022.12, 151176.19, 5051.37, 0.1088),
        TramoTarifa(151176.20, 175735.66, 12140.13, 0.1600),
        TramoTarifa(175735.67, 210403.69, 16069.64, 0.1792),
        TramoTarifa(210403.70, 424353.97, 22282.14, 0.2136),
        TramoTarifa(424353.98, 668840.14, 67981.92, 0.2352),
        TramoTarifa(668840.15, 1276925.98, 125485.07, 0.3000),
        TramoTarifa(1276925.99, 1702567.97, 307910.81, 0.3200),
        TramoTarifa(1702567.98, 5107703.92, 444116.23, 0.3400),
        TramoTarifa(5107703.93, Double.MAX_VALUE, 1601862.46, 0.3500)
    )
)

/** Datos capturados por el usuario (montos anuales en MXN). */
data class DatosDevolucion(
    val ingresosGravados: Double,
    val ingresosExentos: Double,
    val isrRetenido: Double,
    val ingresosAnioAnterior: Double,
    val medicos: Double,
    val funerarios: Double,
    val donativos: Double,
    val hipotecarios: Double,
    val segurosMedicos: Double,
    val transporteEscolar: Double,
    val discapacidad: Double,
    val retiro: Double,
    val colPreescolar: Double,
    val colPrimaria: Double,
    val colSecundaria: Double,
    val colTecnico: Double,
    val colBachillerato: Double
)

data class ResultadoDevolucion(
    val ingresosTotales: Double,
    val topeGlobal: Double,
    val sujetasCapturadas: Double,
    val sujetasAplicadas: Double,
    val retiroAplicado: Double,
    val discapacidadAplicada: Double,
    val colegiaturasAplicadas: Double,
    val totalDeducciones: Double,
    val baseGravable: Double,
    val isrAnual: Double,
    val isrRetenido: Double,
    val saldo: Double,
    val deduccionNoAprovechada: Double
)

object MotorDevolucion {

    var ACTUAL: ConstantesAnuales = ANUAL_2026

    private fun r(x: Double): Double = MotorFiscal.redondea(x)

    /** ISR anual con la tarifa del art. 152 LISR (sin subsidio). */
    fun isrAnual(base: Double, c: ConstantesAnuales = ACTUAL): Double {
        if (base <= 0.0) return 0.0
        for (t in c.tarifaAnual) {
            if (base <= t.limSup) return r(t.cuota + (base - t.limInf) * t.tasa)
        }
        return 0.0
    }

    /**
     * Estimacion de la declaracion anual de sueldos.
     * Tope global (art. 151): el menor de 15% del ingreso total (incluye exentos) o 5 UMA anuales.
     * Fuera del tope global: aportaciones de retiro (10% de ingresos acumulables, max 5 UMA anuales),
     * gastos por discapacidad y colegiaturas (estimulo por nivel educativo).
     */
    fun calcular(d: DatosDevolucion, c: ConstantesAnuales = ACTUAL): ResultadoDevolucion {
        val gravados = max(0.0, d.ingresosGravados)
        val totales = gravados + max(0.0, d.ingresosExentos)
        val tope = min(0.15 * totales, 5.0 * c.umaAnual)

        val baseDonativos = if (d.ingresosAnioAnterior > 0.0) d.ingresosAnioAnterior else gravados
        val funerarios = min(max(0.0, d.funerarios), c.umaAnual)
        val donativos = min(max(0.0, d.donativos), 0.07 * baseDonativos)

        val capturadas = max(0.0, d.medicos) + max(0.0, d.funerarios) + max(0.0, d.donativos) +
            max(0.0, d.hipotecarios) + max(0.0, d.segurosMedicos) + max(0.0, d.transporteEscolar)
        val sujetas = max(0.0, d.medicos) + funerarios + donativos +
            max(0.0, d.hipotecarios) + max(0.0, d.segurosMedicos) + max(0.0, d.transporteEscolar)
        val sujetasAplicadas = min(sujetas, tope)

        val retiro = min(max(0.0, d.retiro), min(0.10 * gravados, 5.0 * c.umaAnual))
        val discapacidad = max(0.0, d.discapacidad)
        val colegiaturas = min(max(0.0, d.colPreescolar), 14200.0) +
            min(max(0.0, d.colPrimaria), 12900.0) +
            min(max(0.0, d.colSecundaria), 19900.0) +
            min(max(0.0, d.colTecnico), 17100.0) +
            min(max(0.0, d.colBachillerato), 24500.0)

        val capturadasTotal = capturadas + max(0.0, d.retiro) + discapacidad +
            max(0.0, d.colPreescolar) + max(0.0, d.colPrimaria) + max(0.0, d.colSecundaria) +
            max(0.0, d.colTecnico) + max(0.0, d.colBachillerato)

        val totalDed = r(sujetasAplicadas + retiro + discapacidad + colegiaturas)
        val base = max(0.0, r(gravados - totalDed))
        val isr = isrAnual(base, c)
        val saldo = r(d.isrRetenido - isr)
        return ResultadoDevolucion(
            r(totales), r(tope), r(capturadas), r(sujetasAplicadas), r(retiro),
            r(discapacidad), r(colegiaturas), totalDed, base, isr, r(d.isrRetenido), saldo,
            r(max(0.0, capturadasTotal - totalDed))
        )
    }
}
