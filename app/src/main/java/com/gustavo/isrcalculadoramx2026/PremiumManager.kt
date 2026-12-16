package com.gustavo.isrcalculadoramx2026

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

/**
 * Punto unico para saber si el usuario tiene Premium.
 * Hoy: las compilaciones de prueba (debug) tienen Premium para poder probar todo;
 * las versiones de tienda arrancan sin Premium hasta que Google Play Billing lo confirme.
 */
object PremiumManager {

    private const val PREFS = "isr_premium"
    private const val CLAVE = "premium_confirmado"

    /**
     * Precio que se muestra en la barra de herramientas Premium (por ejemplo: "\$49 al mes").
     * Vacio = no se muestra precio. Cuando exista Play Billing, aqui debe ir el precio que devuelve Google.
     */
    const val PRECIO_TEXTO = ""

    fun textoBarra(): String =
        if (PRECIO_TEXTO.isBlank()) "HERRAMIENTAS PREMIUM" else "HERRAMIENTAS PREMIUM  |  " + PRECIO_TEXTO

    fun esPremium(context: Context): Boolean {
        val depurable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (depurable) return true
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(CLAVE, false)
    }

    /** Solo debe llamarse cuando Google Play Billing confirme (o cancele) la suscripcion. */
    fun guardarEstado(context: Context, activo: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(CLAVE, activo)
            .apply()
    }

    fun mostrarInvitacion(activity: AppCompatActivity) {
        AlertDialog.Builder(activity)
            .setTitle("Herramienta Premium")
            .setMessage(
                "Esta herramienta forma parte de Premium: RESICO, devolución anual, aguinaldo, " +
                    "prima vacacional, finiquito, exportación a PDF y más. " +
                    "La suscripción estará disponible muy pronto desde Google Play."
            )
            .setPositiveButton("Entendido", null)
            .show()
    }
}
