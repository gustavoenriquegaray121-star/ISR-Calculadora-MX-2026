package com.gustavo.isrcalculadoramx2026

import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.text.method.NumberKeyListener
import android.widget.EditText

/**
 * Pone comas de miles mientras el usuario escribe (420000 -> 420,000)
 * y lee el valor numerico sin las comas.
 */
object FormatoMiles {

    /** Teclado numerico decimal que ademas acepta la coma de miles. */
    private class TeclaNumerica : NumberKeyListener() {
        override fun getAcceptedChars(): CharArray =
            charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '.', ',')

        override fun getInputType(): Int =
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    }

    fun aplicar(et: EditText) {
        et.keyListener = TeclaNumerica()
        val inicial = et.text.toString()
        if (inicial.isNotEmpty()) {
            et.setText(formatear(inicial.replace(",", "")))
        }
        et.addTextChangedListener(object : TextWatcher {
            private var ocupado = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (ocupado || s == null) return
                ocupado = true
                try {
                    val original = s.toString()
                    var cursor = et.selectionStart
                    if (cursor < 0 || cursor > original.length) cursor = original.length
                    var simbolosAntes = 0
                    for (i in 0 until cursor) {
                        if (original[i] != ',') simbolosAntes++
                    }
                    val nuevo = formatear(original.replace(",", ""))
                    if (nuevo != original) {
                        s.replace(0, s.length, nuevo)
                        var pos = 0
                        var cuenta = 0
                        while (pos < nuevo.length && cuenta < simbolosAntes) {
                            if (nuevo[pos] != ',') cuenta++
                            pos++
                        }
                        et.setSelection(minOf(pos, s.length))
                    }
                } finally {
                    ocupado = false
                }
            }
        })
    }

    fun valor(et: EditText): Double {
        val s = et.text.toString().replace(",", "").trim()
        return s.toDoubleOrNull() ?: 0.0
    }

    private fun formatear(t: String): String {
        val punto = t.indexOf('.')
        val enteraCruda = if (punto >= 0) t.substring(0, punto) else t
        val decimalCruda = if (punto >= 0) t.substring(punto + 1) else ""
        val entera = enteraCruda.filter { it.isDigit() }
        val decimales = decimalCruda.filter { it.isDigit() }.take(2)
        val sb = StringBuilder()
        for (i in entera.indices) {
            if (i > 0 && (entera.length - i) % 3 == 0) sb.append(',')
            sb.append(entera[i])
        }
        if (punto >= 0) {
            sb.append('.')
            sb.append(decimales)
        }
        return sb.toString()
    }
}
