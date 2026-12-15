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

object SesionCalculos {
    var sueldo: DatosSueldo? = null
    var resico: DatosResico? = null
    var prestaciones: DatosPrestaciones? = null
}
