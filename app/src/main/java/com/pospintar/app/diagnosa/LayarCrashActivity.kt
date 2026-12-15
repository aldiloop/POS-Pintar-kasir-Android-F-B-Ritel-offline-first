package com.pospintar.app.diagnosa

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.pospintar.app.R

/**
 * Layar penuh berisi jejak crash supaya pengguna bisa memotretnya tanpa ADB.
 *
 * Sengaja memakai widget framework dan tema jendela aplikasi (bukan Compose) agar tetap bisa
 * tergambar walau crash berasal dari lapisan Compose. Teks bisa dipilih dan disalin.
 */
class LayarCrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val teks = intent.getStringExtra(EXTRA_TEKS).orEmpty()
        setContentView(susunTampilan(teks))
    }

    private fun susunTampilan(teks: String): ViewGroup {
        val latar = warnaAtribut(android.R.attr.colorBackground, Color.WHITE)
        val depan = warnaAtribut(android.R.attr.textColorPrimary, Color.BLACK)
        val sp = { nilai: Float -> TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, nilai, resources.displayMetrics) }

        val akar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(latar)
            setPadding(sp(20f).toInt(), sp(32f).toInt(), sp(20f).toInt(), sp(20f).toInt())
        }

        val judul = TextView(this).apply {
            text = getString(R.string.crash_judul)
            setTextColor(depan)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(typeface, Typeface.BOLD)
        }
        akar.addView(judul)

        val petunjuk = TextView(this).apply {
            text = getString(R.string.crash_petunjuk)
            setTextColor(depan)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, sp(8f).toInt(), 0, sp(12f).toInt())
        }
        akar.addView(petunjuk)

        val jejak = TextView(this).apply {
            text = teks
            setTextColor(depan)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setHorizontallyScrolling(true)
            setPadding(sp(8f).toInt(), sp(8f).toInt(), sp(8f).toInt(), sp(8f).toInt())
        }
        akar.addView(
            ScrollView(this).apply {
                addView(jejak)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            },
        )

        val tombol = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, sp(12f).toInt(), 0, 0)
        }
        tombol.addView(
            Button(this).apply {
                text = getString(R.string.crash_salin)
                setOnClickListener {
                    val papan = getSystemService(ClipboardManager::class.java)
                    papan?.setPrimaryClip(ClipData.newPlainText(getString(R.string.crash_judul), teks))
                    Toast.makeText(this@LayarCrashActivity, R.string.crash_tersalin, Toast.LENGTH_SHORT).show()
                }
            },
        )
        tombol.addView(
            Button(this).apply {
                text = getString(R.string.crash_tutup)
                setOnClickListener { finishAffinity() }
            },
        )
        akar.addView(tombol)
        return akar
    }

    private fun warnaAtribut(atribut: Int, cadangan: Int): Int {
        val nilai = TypedValue()
        if (!theme.resolveAttribute(atribut, nilai, true)) return cadangan
        return if (nilai.resourceId != 0) getColor(nilai.resourceId) else nilai.data
    }

    companion object {
        const val EXTRA_TEKS = "jejak"

        /** Buka layar crash. `false` bila Activity tidak bisa dibuka (pemanggil memakai handler lama). */
        fun buka(context: Context, teks: String): Boolean = runCatching {
            val niat = Intent(context, LayarCrashActivity::class.java).apply {
                putExtra(EXTRA_TEKS, teks)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS,
                )
            }
            context.startActivity(niat)
            true
        }.getOrDefault(false)
    }
}
