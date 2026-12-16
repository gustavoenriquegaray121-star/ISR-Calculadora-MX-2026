package com.gustavo.isrcalculadoramx2026

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.content.FileProvider

/**
 * Boton "EXPORTAR PDF" compartido por las pantallas de herramientas.
 * Cada pantalla guarda su resultado en SesionCalculos y este objeto arma el PDF de ese bloque.
 */
object ExportarPDF {

    const val SUELDO = "sueldo"
    const val RESICO = "resico"
    const val PRESTACIONES = "prestaciones"
    const val FINIQUITO = "finiquito"
    const val LIQUIDACION = "liquidacion"
    const val DEVOLUCION = "devolucion"

    /** Crea el boton (oculto). La pantalla lo muestra despues de calcular. */
    fun crearBoton(act: AppCompatActivity, clave: () -> String): AppCompatButton {
        val d = act.resources.displayMetrics.density
        val btn = AppCompatButton(act)
        btn.text = "EXPORTAR PDF"
        btn.isAllCaps = false
        btn.textSize = 16f
        btn.setTypeface(null, Typeface.BOLD)
        btn.setTextColor(Color.BLACK)
        btn.setBackgroundResource(R.drawable.btn_dorado)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (54 * d).toInt())
        lp.topMargin = (14 * d).toInt()
        btn.layoutParams = lp
        btn.visibility = View.GONE
        btn.setOnClickListener { preguntar(act, clave()) }
        return btn
    }

    fun preguntar(act: AppCompatActivity, clave: String?) {
        if (!PremiumManager.esPremium(act)) {
            PremiumManager.mostrarInvitacion(act)
            return
        }
        val dialog = android.app.Dialog(act)
        dialog.setContentView(R.layout.dialog_premium)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.findViewById<View>(R.id.btn_share_pdf).setOnClickListener {
            generar(act, clave, true)
            dialog.dismiss()
        }
        dialog.findViewById<View>(R.id.btn_save_pdf).setOnClickListener {
            generar(act, clave, false)
            dialog.dismiss()
        }
        dialog.show()
    }

    fun generar(act: AppCompatActivity, clave: String?, compartir: Boolean) {
        try {
            val archivo = ReportePDF(
                act, SesionCalculos.titular, SesionCalculos.despacho, if (clave == null) null else setOf(clave)
            ).generar()
            val uri = FileProvider.getUriForFile(act, act.packageName + ".provider", archivo)
            if (compartir) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                act.startActivity(Intent.createChooser(intent, "Compartir reporte fiscal"))
            } else {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                act.startActivity(intent)
                Toast.makeText(act, "Reporte PDF guardado", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(act, "No se pudo generar el PDF: " + e.message, Toast.LENGTH_LONG).show()
        }
    }
}
