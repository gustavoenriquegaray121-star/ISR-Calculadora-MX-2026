package com.gustavo.isrcalculadoramx2026

import kotlin.math.max
import kotlin.math.min

/** Resultado del finiquito por renuncia voluntaria (estimacion). */
data class ResultadoFiniquito(
    val diasSueldoPendiente: Double,
    val sueldoPendiente: Double,
    val diasVacacionesCorresponden: Double,
    val diasVacacionesPagar: Double,
    val vacaciones: Double,
    val aguinaldo: ResultadoPrestacion,
    val primaVacacional: ResultadoPrestacion,
    val isrOrdinario: Double,
    val totalBruto: Double,
    val isrTotal: Double,
    val neto: Double
)

object MotorFiniquito {

    /** Dias de vacaciones por ano de servicio (art. 76 LFT, reforma 2023). */
    fun diasVacacionesAnio(anioDeServicio: Int): Int {
        return when {
            anioDeServicio <= 1 -> 12
            anioDeServicio == 2 -> 14
            anioDeServicio == 3 -> 16
            anioDeServicio == 4 -> 18
            anioDeServicio == 5 -> 20
            anioDeServicio <= 10 -> 22
            anioDeServicio <= 15 -> 24
            anioDeServicio <= 20 -> 26
            anioDeServicio <= 25 -> 28
            anioDeServicio <= 30 -> 30
            else -> 32
        }
    }

    /**
     * Finiquito por renuncia voluntaria (sin indemnizacion).
     * aniosCompletos: anos de servicio ya cumplidos.
     * diasDesdeAniversario: dias trabajados desde el ultimo aniversario.
     * vacacionesTomadas: dias ya disfrutados en el ano de servicio en curso.
     * diasTrabajadosAnio: dias trabajados en el ano calendario (para aguinaldo).
     */
    fun finiquito(
        sueldoMensual: Double,
        aniosCompletos: Int,
        diasDesdeAniversario: Int,
        vacacionesTomadas: Double,
        diasTrabajadosAnio: Int,
        diasAguinaldo: Double,
        diasSueldoPendiente: Double,
        porcentajePrima: Double = 0.25,
        c: ConstantesFiscales = MotorFiscal.ACTUAL
    ): ResultadoFiniquito {
        val diario = sueldoMensual / 30.0
        val sueldoPend = MotorFiscal.redondea(diario * max(0.0, diasSueldoPendiente))

        val corresponden = diasVacacionesAnio(aniosCompletos + 1).toDouble()
        val proporcional = corresponden * min(diasDesdeAniversario, 365) / 365.0
        val aPagar = max(0.0, proporcional - max(0.0, vacacionesTomadas))
        val vacaciones = MotorFiscal.redondea(diario * aPagar)

        val aguinaldo = MotorFiscal.aguinaldo(
            sueldoMensual, diasAguinaldo, min(diasTrabajadosAnio, 365).toDouble(), c
        )
        val prima = MotorFiscal.primaVacacional(sueldoMensual, aPagar, porcentajePrima, c)

        // Sueldo pendiente + vacaciones se gravan como ingreso ordinario (0 UMA exentas).
        val ordinario = MotorFiscal.redondea(sueldoPend + vacaciones)
        val isrOrd = if (ordinario > 0.0)
            MotorFiscal.isrPrestacion(sueldoMensual, ordinario, 0.0, c).isr else 0.0

        val totalBruto = MotorFiscal.redondea(ordinario + aguinaldo.monto + prima.monto)
        val isrTotal = MotorFiscal.redondea(isrOrd + aguinaldo.isr + prima.isr)
        return ResultadoFiniquito(
            diasSueldoPendiente, sueldoPend, corresponden, aPagar, vacaciones,
            aguinaldo, prima, isrOrd, totalBruto, isrTotal,
            MotorFiscal.redondea(totalBruto - isrTotal)
        )
    }
}
