package com.gustavo.isrcalculadoramx2026

/**
 * Guarda en memoria los ultimos calculos hechos en esta sesion para armar el reporte PDF.
 * No se guarda nada en disco ni se envia a ningun servidor.
 */
data class DatosSueldo(
    val bruto: Double,
    val deducciones: Double,
    val imss: Double,
    val isrAntesSubsidio: Double,
    val subsidio: Double,
    val isr: Double,
    val neto: Double
)

data class DatosResico(
    val resultado: ResultadoResico,
    val ingresos: Double,
    val cobradoPersonasMorales: Double,
    val gastos: Double,
    val isrSueldo: Double,
    val isrHonorarios: Double
)

data class DatosPrestaciones(
    val sueldo: Double,
    val diasAguinaldo: Double,
    val diasTrabajados: Double,
    val diasVacaciones: Double,
    val porcentajePrima: Double,
    val aguinaldo: ResultadoPrestacion,
    val prima: ResultadoPrestacion
)

data class DatosFiniquitoPdf(
    val sueldoMensual: Double,
    val resultado: ResultadoFiniquito
)

data class DatosLiquidacionPdf(
    val sueldoMensual: Double,
    val con20Dias: Boolean,
    val otrosIngresos: Double,
    val resultado: ResultadoLiquidacion
)

data class DatosDevolucionPdf(
    val resultado: ResultadoDevolucion,
    val gravados: Double = 0.0,
    val exentos: Double = 0.0
)

object SesionCalculos {
    var sueldo: DatosSueldo? = null
    var resico: DatosResico? = null
    var prestaciones: DatosPrestaciones? = null
    var finiquito: DatosFiniquitoPdf? = null
    var liquidacion: DatosLiquidacionPdf? = null
    var devolucion: DatosDevolucionPdf? = null

    /** Datos de portada del reporte, capturados en la pantalla principal. */
    var titular: String = ""
    var despacho: String = ""

    fun hayAlgo(): Boolean =
        sueldo != null || resico != null || prestaciones != null ||
            finiquito != null || liquidacion != null || devolucion != null
}
