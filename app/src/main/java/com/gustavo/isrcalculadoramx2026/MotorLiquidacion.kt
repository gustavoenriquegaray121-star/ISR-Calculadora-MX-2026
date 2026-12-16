package com.gustavo.isrcalculadoramx2026

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Resultado de la liquidacion por despido injustificado (estimacion). */
data class ResultadoLiquidacion(
    val aniosServicio: Double,
    val aniosParaExencion: Int,
    val salarioDiario: Double,
    val tresMeses: Double,
    val veinteDias: Double,
    val primaAntiguedad: Double,
    val total: Double,
    val exento: Double,
    val gravado: Double,
    val tasaRetencion: Double,
    val retencionAlPagar: Double,
    val isrAnualEstimado: Double,
    val neto: Double
)

object MotorLiquidacion {

    private fun r(x: Double): Double = MotorFiscal.redondea(x)

    /**
     * Liquidacion por despido injustificado: 3 meses (art. 48 LFT) + 20 dias por ano (art. 50)
     * + prima de antiguedad 12 dias por ano con salario tope 2 x salario minimo (art. 162).
     * Exencion: 90 UMA por ano de servicio (art. 93 fr. XIII LISR); fraccion mayor a 6 meses cuenta como ano.
     * ISR del excedente (art. 95 LISR):
     *  I. Se separa un monto igual al ultimo sueldo mensual ordinario y se suma a los demas ingresos del ano,
     *     calculando el impuesto con la tarifa anual (art. 152).
     *  II. Al resto se le aplica la tasa = impuesto de la fraccion I / base de la fraccion I.
     */
    fun liquidacion(
        sueldoMensual: Double,
        aniosServicio: Double,
        salarioDiarioIntegrado: Double,
        salarioMinimoDiario: Double,
        otrosIngresosAnuales: Double,
        incluirVeinteDias: Boolean = true,
        c: ConstantesFiscales = MotorFiscal.ACTUAL
    ): ResultadoLiquidacion {
        val anios = max(0.0, aniosServicio)
        val diario = if (salarioDiarioIntegrado > 0.0) salarioDiarioIntegrado else sueldoMensual / 30.0

        val tresMeses = r(diario * 90.0)
        val veinteDias = if (incluirVeinteDias) r(diario * 20.0 * anios) else 0.0
        val topeDiarioPrima = 2.0 * salarioMinimoDiario
        val diarioPrima = if (salarioMinimoDiario > 0.0) min(diario, topeDiarioPrima) else diario
        val prima = r(diarioPrima * 12.0 * anios)
        val total = r(tresMeses + veinteDias + prima)

        val enteros = floor(anios)
        val fraccion = anios - enteros
        val aniosExencion = enteros.toInt() + (if (fraccion > 0.5) 1 else 0)
        val exento = min(total, r(90.0 * c.umaDiaria * aniosExencion))
        val gravado = r(total - exento)

        // Retencion al pagar: tasa = ISR (tarifa mensual) del ultimo sueldo mensual / ese sueldo.
        val tasa = if (sueldoMensual > 0.0) MotorFiscal.isrTarifa(sueldoMensual, c) / sueldoMensual else 0.0
        val retencion = r(gravado * tasa)

        // ISR anual estimado (art. 95).
        val otros = max(0.0, otrosIngresosAnuales)
        val isrOtros = MotorDevolucion.isrAnual(otros)
        val isrLiq: Double
        if (gravado <= 0.0) {
            isrLiq = 0.0
        } else if (gravado <= sueldoMensual) {
            isrLiq = r(MotorDevolucion.isrAnual(otros + gravado) - isrOtros)
        } else {
            val baseI = otros + sueldoMensual
            val isrI = MotorDevolucion.isrAnual(baseI)
            val tasaII = if (baseI > 0.0) isrI / baseI else 0.0
            val resto = gravado - sueldoMensual
            isrLiq = r((isrI - isrOtros) + resto * tasaII)
        }
        return ResultadoLiquidacion(
            anios, aniosExencion, r(diario), tresMeses, veinteDias, prima, total,
            exento, gravado, tasa, retencion, isrLiq, r(total - isrLiq)
        )
    }
}
