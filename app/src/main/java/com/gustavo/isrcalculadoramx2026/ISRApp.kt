package com.gustavo.isrcalculadoramx2026

import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Application
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ScrollView

/** Arranca la app y pone la burbuja del asistente en las pantallas de herramientas. */
class ISRApp : Application() {
    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(BurbujaAsistente)
    }
}

/**
 * Burbuja flotante del asistente fiscal y laboral para las pantallas de herramientas.
 * La pantalla principal (MainActivity) tiene la suya propia.
 */
object BurbujaAsistente : Application.ActivityLifecycleCallbacks {

    private const val ETIQUETA = "burbuja_asistente_flotante"

    private val pantallas = mapOf(
        "AguinaldoActivity" to "Aguinaldo y prima vacacional",
        "FiniquitoActivity" to "Finiquito y liquidación",
        "DevolucionActivity" to "Devolución anual",
        "ResicoActivity" to "RESICO y comparativo",
        "IvaActivity" to "Calculadora de IVA"
    )

    private val animadores = HashMap<Activity, ObjectAnimator>()

    private fun primerScroll(v: View): ScrollView? {
        if (v is ScrollView) return v
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) {
                val r = primerScroll(v.getChildAt(i))
                if (r != null) return r
            }
        }
        return null
    }

    private fun latido(vista: View): ObjectAnimator {
        fun claves(): Array<Keyframe> = arrayOf(
            Keyframe.ofFloat(0f, 1f),
            Keyframe.ofFloat(0.11f, 1.05f),
            Keyframe.ofFloat(0.22f, 1.01f),
            Keyframe.ofFloat(0.34f, 1.04f),
            Keyframe.ofFloat(0.48f, 1f),
            Keyframe.ofFloat(1f, 1f)
        )
        val a = ObjectAnimator.ofPropertyValuesHolder(
            vista,
            PropertyValuesHolder.ofKeyframe(View.SCALE_X, *claves()),
            PropertyValuesHolder.ofKeyframe(View.SCALE_Y, *claves())
        )
        a.duration = 1600
        a.repeatCount = ValueAnimator.INFINITE
        return a
    }

    override fun onActivityResumed(activity: Activity) {
        val nombre = activity.javaClass.simpleName
        val pantalla = pantallas[nombre] ?: return
        val raiz = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val d = activity.resources.displayMetrics.density

        var burbuja = raiz.findViewWithTag<View>(ETIQUETA)
        if (burbuja == null) {
            val img = ImageView(activity)
            img.tag = ETIQUETA
            img.setImageResource(R.drawable.ic_asistente)
            img.scaleType = ImageView.ScaleType.FIT_CENTER
            val p = (12 * d).toInt()
            img.setPadding(p, p, p, p)
            val circulo = GradientDrawable()
            circulo.shape = GradientDrawable.OVAL
            circulo.setColor(Color.parseColor("#FFFDF5"))
            circulo.setStroke((3 * d).toInt(), Color.parseColor("#D4AF37"))
            img.background = circulo
            img.elevation = 8 * d
            img.contentDescription = "Asistente fiscal y laboral"
            img.setOnClickListener {
                AsistenteFiscal.mostrar(activity, "Pantalla: " + pantalla)
            }
            val lp = FrameLayout.LayoutParams(
                (64 * d).toInt(), (64 * d).toInt(), Gravity.BOTTOM or Gravity.END
            )
            lp.setMargins(0, 0, (16 * d).toInt(), (20 * d).toInt())
            raiz.addView(img, lp)
            burbuja = img

            // Espacio extra al final del scroll para que la burbuja no tape los botones
            val scroll = primerScroll(raiz)
            if (scroll != null) {
                scroll.clipToPadding = false
                scroll.setPadding(
                    scroll.paddingLeft, scroll.paddingTop,
                    scroll.paddingRight, scroll.paddingBottom + (90 * d).toInt()
                )
            }

            // Se esconde cuando el teclado esta visible
            val decor = activity.window.decorView
            decor.viewTreeObserver.addOnGlobalLayoutListener {
                val r = Rect()
                decor.getWindowVisibleDisplayFrame(r)
                val alto = decor.rootView.height
                val tecladoVisible = alto - r.height() > alto * 0.25
                img.visibility = if (tecladoVisible) View.GONE else View.VISIBLE
            }
        }

        animadores[activity]?.cancel()
        val escala = Settings.Global.getFloat(
            activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
        )
        if (escala != 0f) {
            val a = latido(burbuja)
            animadores[activity] = a
            a.start()
        }
    }

    override fun onActivityPaused(activity: Activity) {
        animadores.remove(activity)?.cancel()
    }

    override fun onActivityDestroyed(activity: Activity) {
        animadores.remove(activity)?.cancel()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
}
