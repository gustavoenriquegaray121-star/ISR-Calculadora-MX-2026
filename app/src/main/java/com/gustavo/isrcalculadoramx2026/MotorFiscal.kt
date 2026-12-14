package com.gustavo.isrcalculadoramx2026

import kotlin.math.max
import kotlin.math.min

/**
 * Motor fiscal de ISR Calculadora MX.
 * Todas las cifras viven en ConstantesFiscales: para un año nuevo
 * solo se agrega un bloque nuevo (ver FISCAL_2026) y se cambia ACTUAL.
 */

data class TramoTarifa(
    val limInf: Double,
    val limSup: Double,
    val cuota: Double,
    val tasa: Double
)

data class TramoResico(val hasta: Double, val tasa: Double)

data class ConstantesFiscales(
    val anio: Int,
    val umaDiaria: Double,
    val tarifaMensual: List<TramoTarifa>,
    val subsidioMensual: Double,
    val subsidioLimite: Double,
    val resicoMensual: List<TramoResico>,
    val resicoTope: Double,
    val retencionPersonaMoral: Double
)

data class ResultadoPrestacion(
    val monto: Double,
    val exento: Double,
    val gravado: Double,
    val isr: Double,
    val neto: Double,
    val isrMetodoDirecto: Double,
    val subsidioPosible: Boolean
)

data class ResultadoResico(
    val ingresosMes: Double,
    val tasa: Double,
    val isr: Double,
    val retencion: Double,
    val aPagar: Double,
    val saldoAFavor: Double,
    val fueraDeResico: Boolean,
    val faltaParaSiguienteTasa: Double
)

val FISCAL_2026 = ConstantesFiscales(
    anio = 2026,
    umaDiaria = 117.31,
    tarifaMensual = listOf(
        TramoTarifa(0.01, 844.59, 0.00, 0.0192),
        TramoTarifa(844.60, 7168.51, 16.22, 0.0640),
        TramoTarifa(7168.52, 12598.02, 420.95, 0.1088),
        TramoTarifa(12598.03, 14644.64, 1011.68, 0.1600),
        TramoTarifa(14644.65, 17533.64, 1339.14, 0.1792),
        TramoTarifa(17533.65, 35362.83, 1856.84, 0.2136),
        TramoTarifa(35362.84, 55736.68, 5665.16, 0.2352),
        TramoTarifa(55736.69, 106410.50, 10457.09, 0.3000),
        TramoTarifa(106410.51, 141880.66, 25659.23, 0.3200),
        TramoTarifa(141880.67, 425641.99, 37009.69, 0.3400),
        TramoTarifa(425642.00, Double.MAX_VALUE, 133488.54, 0.3500)
    ),
    subsidioMensual = 535.65,
    subsidioLimite = 11492.66,
    resicoMensual = listOf(
        TramoResico(25000.00, 0.0100),
        TramoResico(50000.00, 0.0110),
        TramoResico(83333.33, 0.0150),
        TramoResico(208333.33, 0.0200),
        TramoResico(3500000.00, 0.0250)
    ),
    resicoTope = 3500000.00,
    retencionPersonaMoral = 0.0125
)

object MotorFiscal {

    var ACTUAL: ConstantesFiscales = FISCAL_2026

    fun redondea(x: Double): Double = Math.round(x * 100.0) / 100.0

    fun isrTarifa(base: Double, c: ConstantesFiscales = ACTUAL): Double {
        if (base <= 0.0) return 0.0
        for (t in c.tarifaMensual) {
            if (base <= t.limSup) {
                return redondea(t.cuota + (base - t.limInf) * t.tasa)
            }
        }
        return 0.0
    }

    fun isrPrestacion(
        sueldoMensual: Double,
        monto: Double,
        umasExentas: Double,
        c: ConstantesFiscales = ACTUAL
    ): ResultadoPrestacion {
        val exento = min(monto, umasExentas * c.umaDiaria)
        val gravado = redondea(monto - exento)
        if (gravado <= 0.0) {
            return ResultadoPrestacion(monto, exento, 0.0, 0.0, monto, 0.0, false)
        }
        val directo = redondea(isrTarifa(sueldoMensual + gravado, c) - isrTarifa(sueldoMensual, c))
        val mensualizado = gravado / 365.0 * 30.4
        val diferencia = isrTarifa(sueldoMensual + mensualizado, c) - isrTarifa(sueldoMensual, c)
        val tasa = diferencia / mensualizado
        val isr = redondea(gravado * tasa)
        val subsidio = sueldoMensual + gravado <= c.subsidioLimite
        return ResultadoPrestacion(monto, exento, gravado, isr, redondea(monto - isr), directo, subsidio)
    }

    fun aguinaldo(
        sueldoMensual: Double,
        diasAguinaldo: Double,
        diasTrabajados: Double = 365.0,
        c: ConstantesFiscales = ACTUAL
    ): ResultadoPrestacion {
        val monto = redondea(sueldoMensual / 30.0 * diasAguinaldo * (min(diasTrabajados, 365.0) / 365.0))
        return isrPrestacion(sueldoMensual, monto, 30.0, c)
    }

    fun primaVacacional(
        sueldoMensual: Double,
        diasVacaciones: Double,
        porcentaje: Double = 0.25,
        c: ConstantesFiscales = ACTUAL
    ): ResultadoPrestacion {
        val monto = redondea(sueldoMensual / 30.0 * diasVacaciones * porcentaje)
        return isrPrestacion(sueldoMensual, monto, 15.0, c)
    }

    fun ptu(
        sueldoMensual: Double,
        montoPtu: Double,
        c: ConstantesFiscales = ACTUAL
    ): ResultadoPrestacion = isrPrestacion(sueldoMensual, montoPtu, 15.0, c)

    fun isrResico(
        ingresosMes: Double,
        cobradoPersonasMorales: Double = 0.0,
        c: ConstantesFiscales = ACTUAL
    ): ResultadoResico {
        if (ingresosMes <= 0.0) {
            return ResultadoResico(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, false, 0.0)
        }
        var tasa = 0.0
        var tope = 0.0
        var encontrado = false
        for (t in c.resicoMensual) {
            if (ingresosMes <= t.hasta) {
                tasa = t.tasa
                tope = t.hasta
                encontrado = true
                break
            }
        }
        if (!encontrado || ingresosMes > c.resicoTope) {
            return ResultadoResico(ingresosMes, 0.0, 0.0, 0.0, 0.0, 0.0, true, 0.0)
        }
        val isr = redondea(ingresosMes * tasa)
        val retencion = redondea(cobradoPersonasMorales * c.retencionPersonaMoral)
        return ResultadoResico(
            ingresosMes, tasa, isr, retencion,
            max(0.0, redondea(isr - retencion)),
            max(0.0, redondea(retencion - isr)),
            false,
            redondea(tope - ingresosMes)
        )
    }
}
