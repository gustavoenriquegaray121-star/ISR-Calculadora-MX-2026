package com.gustavo.isrcalculadoramx2026

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.animation.DecelerateInterpolator
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

class GraficaDona @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    // El ultimo segmento de la lista es el que se muestra en el centro (el neto).
    class Segmento(val nombre: String, val monto: Double, val color: Int)

    private var segmentos: List<Segmento> = emptyList()
    private var progreso = 1f
    private var animador: ValueAnimator? = null

    private val d = resources.displayMetrics.density
    private val escala = 0.55f

    private val trazoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val sombraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 0, 0, 0)
        maskFilter = BlurMaskFilter(16f * d, BlurMaskFilter.Blur.NORMAL)
    }
    private val textoPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ovalo = RectF()
    private val ovaloSombra = RectF()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    private fun sp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private fun oscurecer(c: Int, f: Float): Int =
        Color.rgb((Color.red(c) * f).toInt(), (Color.green(c) * f).toInt(), (Color.blue(c) * f).toInt())

    private fun aclarar(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * f).toInt(),
        (Color.green(c) + (255 - Color.green(c)) * f).toInt(),
        (Color.blue(c) + (255 - Color.blue(c)) * f).toInt()
    )

    fun mostrar(nuevos: List<Segmento>, animar: Boolean = true) {
        segmentos = nuevos.filter { it.monto > 0.0 }
        val pcts = porcentajes()
        contentDescription = segmentos.indices.joinToString(", ") {
            segmentos[it].nombre + " " + String.format(Locale.US, "%.1f%%", pcts[it])
        }
        animador?.cancel()
        requestLayout()
        if (animar) {
            progreso = 0f
            animador = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 900
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    progreso = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            progreso = 1f
            invalidate()
        }
    }

    // Porcentajes con un decimal, ajustados para sumar exactamente 100.0
    fun porcentajes(): List<Double> {
        val total = segmentos.sumOf { it.monto }
        if (total <= 0.0) return segmentos.map { 0.0 }
        val redondeados = segmentos.map { round(it.monto / total * 1000.0) / 10.0 }.toMutableList()
        val diferencia = round((100.0 - redondeados.sum()) * 10.0) / 10.0
        if (diferencia != 0.0 && redondeados.isNotEmpty()) {
            var mayor = 0
            for (i in segmentos.indices) {
                if (segmentos[i].monto > segmentos[mayor].monto) mayor = i
            }
            redondeados[mayor] = round((redondeados[mayor] + diferencia) * 10.0) / 10.0
        }
        return redondeados
    }

    private fun radioExterno(w: Float): Float = min((w - 32f * d) / 2f, 128f * d)

    private fun profundidad(): Float = 20f * d

    private fun altoDona(w: Float): Float =
        14f * d + 2f * radioExterno(w) * escala + profundidad() + 18f * d

    private fun altoFila(): Float = max(30f * d, sp(15f) * 2f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val alto = if (segmentos.isEmpty()) 0f
        else altoDona(w.toFloat()) + segmentos.size * altoFila() + 8f * d
        setMeasuredDimension(w, alto.toInt())
    }

    private fun arcos(
        canvas: Canvas,
        inicio0: Float,
        barridos: List<Float>,
        pintar: (Segmento) -> Unit
    ) {
        val limite = 360f * progreso
        var inicio = inicio0
        var acumulado = 0f
        for (i in segmentos.indices) {
            val barrido = barridos[i]
            val visible = min(barrido, max(0f, limite - acumulado))
            if (visible > 0f) {
                val aire = if (barrido > 2.5f) 2.5f else 0f
                pintar(segmentos[i])
                canvas.drawArc(ovalo, inicio + aire / 2f, max(0f, visible - aire), false, trazoPaint)
            }
            inicio += barrido
            acumulado += barrido
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val total = segmentos.sumOf { it.monto }
        if (segmentos.isEmpty() || total <= 0.0) return

        val w = width.toFloat()
        val rExt = radioExterno(w)
        val trazo = rExt * 0.42f
        val r = rExt - trazo / 2f
        val cx = w / 2f
        val cy = 14f * d + rExt * escala
        val prof = profundidad()

        val barridos = segmentos.map { (it.monto / total * 360.0).toFloat() }
        val inicio0 = if (segmentos.size > 1) 90f - (360f - barridos.last()) / 2f else -90f

        // Sombra en el piso
        ovaloSombra.set(
            cx - rExt * 0.98f,
            cy + prof + 6f * d - rExt * escala * 0.9f,
            cx + rExt * 0.98f,
            cy + prof + 6f * d + rExt * escala * 0.9f
        )
        canvas.drawOval(ovaloSombra, sombraPaint)

        // Grosor: capas oscuras desplazadas hacia abajo
        ovalo.set(cx - r, cy - r, cx + r, cy + r)
        trazoPaint.strokeWidth = trazo
        val capas = prof.toInt()
        for (i in capas downTo 1) {
            val f = 0.38f + 0.28f * (1f - i.toFloat() / capas.toFloat())
            canvas.save()
            canvas.translate(0f, i.toFloat())
            canvas.scale(1f, escala, cx, cy)
            arcos(canvas, inicio0, barridos) { s ->
                trazoPaint.shader = null
                trazoPaint.color = oscurecer(s.color, f)
            }
            canvas.restore()
        }

        // Cara superior con degradado
        canvas.save()
        canvas.scale(1f, escala, cx, cy)
        arcos(canvas, inicio0, barridos) { s ->
            trazoPaint.shader = LinearGradient(
                cx, cy - rExt, cx, cy + rExt,
                aclarar(s.color, 0.30f), s.color, Shader.TileMode.CLAMP
            )
        }
        trazoPaint.shader = null
        if (progreso >= 0.99f) {
            trazoPaint.strokeWidth = 2f * d
            trazoPaint.color = Color.argb(70, 255, 255, 255)
            val rr = rExt - 1.5f * d
            ovalo.set(cx - rr, cy - rr, cx + rr, cy + rr)
            canvas.drawOval(ovalo, trazoPaint)
        }
        canvas.restore()

        // Texto del centro: el ultimo segmento (neto)
        val pcts = porcentajes()
        val centroY = cy + prof / 2f
        textoPaint.shader = null
        textoPaint.textAlign = Paint.Align.CENTER
        textoPaint.typeface = Typeface.create("serif", Typeface.BOLD)
        textoPaint.color = Color.parseColor("#FFD700")
        textoPaint.textSize = sp(11f)
        canvas.drawText(segmentos.last().nombre.uppercase(), cx, centroY - 8f * d, textoPaint)
        textoPaint.color = Color.WHITE
        textoPaint.textSize = sp(22f)
        canvas.drawText(String.format(Locale.US, "%.1f%%", pcts.last()), cx, centroY + 16f * d, textoPaint)

        // Leyenda: de mayor a menor
        val top = altoDona(w)
        val fila = altoFila()
        textoPaint.typeface = Typeface.DEFAULT
        textoPaint.textSize = sp(15f)
        val desp = textoPaint.textSize * 0.35f
        val anchoPct = textoPaint.measureText("100.0%") + 16f * d
        val orden = segmentos.indices.sortedByDescending { segmentos[it].monto }
        for (n in orden.indices) {
            val idx = orden[n]
            val s = segmentos[idx]
            val y = top + n * fila + fila / 2f
            textoPaint.color = s.color
            canvas.drawCircle(24f * d, y, 6f * d, textoPaint)
            textoPaint.color = Color.WHITE
            textoPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(s.nombre, 40f * d, y + desp, textoPaint)
            textoPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
                "$" + String.format(Locale.US, "%,.2f", s.monto),
                w - 24f * d - anchoPct, y + desp, textoPaint
            )
            textoPaint.color = Color.parseColor("#B9CBC4")
            canvas.drawText(String.format(Locale.US, "%.1f%%", pcts[idx]), w - 24f * d, y + desp, textoPaint)
        }
    }

    override fun onDetachedFromWindow() {
        animador?.cancel()
        super.onDetachedFromWindow()
    }
}
