package com.example.ioslauncher

import android.app.AlertDialog
import android.content.*
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.*
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class MainActivity : AppCompatActivity() {
    data class App(val label: String, val pkg: String, val icon: Drawable)

    private lateinit var prefs: SharedPreferences
    private lateinit var grid: GridView
    private lateinit var root: LinearLayout
    private lateinit var adapter: Adapter
    private var apps = listOf<App>()
    private var jiggle = false
    private var dark = true
    private var pendingPkg: String? = null

    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val p = pendingPkg ?: return@registerForActivityResult
        if (uri != null) {
            contentResolver.openInputStream(uri)?.use { i ->
                File(filesDir, "$p.png").outputStream().use { o -> i.copyTo(o) }
            }
            adapter.notifyDataSetChanged()
        }
    }

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = getSharedPreferences("launcher", MODE_PRIVATE)
        dark = prefs.getBoolean("dark", true)
        loadApps()

        grid = GridView(this).apply {
            numColumns = 4
            selector = android.graphics.drawable.ColorDrawable(0)
            setPadding(dp(8), dp(40), dp(8), dp(8))
        }
        adapter = Adapter()
        grid.adapter = adapter

        val bar = LinearLayout(this).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(16)) }
        val editBtn = Button(this).apply { text = "Edit"; setOnClickListener { setJiggle(!jiggle) } }
        val darkBtn = Button(this).apply { text = "Dark / Light"; setOnClickListener {
            dark = !dark; prefs.edit().putBoolean("dark", dark).apply(); applyTheme()
        } }
        bar.addView(editBtn); bar.addView(darkBtn)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(bar, LinearLayout.LayoutParams(-1, -2))
        }
        setContentView(root)
        applyTheme()
    }

    private fun applyTheme() {
        root.setBackgroundColor(if (dark) 0xFF000000.toInt() else 0xFFF2F2F7.toInt())
        adapter.notifyDataSetChanged()
    }

    private fun loadApps() {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(i, 0)
            .map { App(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.loadIcon(packageManager)) }
            .filter { it.pkg != packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun setJiggle(on: Boolean) { jiggle = on; adapter.notifyDataSetChanged() }

    override fun onNewIntent(intent: Intent?) { super.onNewIntent(intent); setJiggle(false) }
    @Deprecated("Deprecated")
    override fun onBackPressed() { if (jiggle) setJiggle(false) }

    private fun customize(a: App) {
        AlertDialog.Builder(this).setTitle(a.label)
            .setItems(arrayOf("Change icon (pick image)", "Change color", "Reset")) { _, w ->
                when (w) {
                    0 -> { pendingPkg = a.pkg; picker.launch("image/*") }
                    1 -> {
                        val names = arrayOf("Red", "Orange", "Yellow", "Green", "Blue", "Purple", "Pink", "Gray", "Black", "White")
                        val cols = intArrayOf(0xFFFF3B30.toInt(), 0xFFFF9500.toInt(), 0xFFFFCC00.toInt(), 0xFF34C759.toInt(),
                            0xFF007AFF.toInt(), 0xFFAF52DE.toInt(), 0xFFFF2D55.toInt(), 0xFF8E8E93.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt())
                        AlertDialog.Builder(this).setTitle("Color").setItems(names) { _, c ->
                            prefs.edit().putInt("c_${a.pkg}", cols[c]).apply(); adapter.notifyDataSetChanged()
                        }.show()
                    }
                    2 -> { prefs.edit().remove("c_${a.pkg}").apply(); File(filesDir, "${a.pkg}.png").delete(); adapter.notifyDataSetChanged() }
                }
            }.show()
    }

    inner class Adapter : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(i: Int) = apps[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, v: View?, p: ViewGroup?): View {
            val a = apps[i]
            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10))
            }
            val iv = ImageView(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(60), dp(60))
                background = GradientDrawable().apply {
                    cornerRadius = dp(15).toFloat()
                    setColor(prefs.getInt("c_${a.pkg}", 0x33888888))
                }
                clipToOutline = true
                val f = File(filesDir, "${a.pkg}.png")
                if (f.exists()) {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setImageBitmap(BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = 4 }))
                } else {
                    setPadding(dp(8), dp(8), dp(8), dp(8)); setImageDrawable(a.icon)
                }
            }
            val tv = TextView(this@MainActivity).apply {
                text = a.label; maxLines = 1; textSize = 11f; gravity = Gravity.CENTER
                setTextColor(if (dark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt())
            }
            col.addView(iv); col.addView(tv)

            if (jiggle) {
                col.startAnimation(RotateAnimation(-2f, 2f, Animation.RELATIVE_TO_SELF, .5f, Animation.RELATIVE_TO_SELF, .5f).apply {
                    duration = 110L + (i % 4) * 15; repeatMode = Animation.REVERSE; repeatCount = Animation.INFINITE
                })
            } else col.clearAnimation()

            col.setOnClickListener {
                if (jiggle) customize(a) else {
                    iv.animate().scaleX(.85f).scaleY(.85f).setDuration(90).withEndAction {
                        iv.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(OvershootInterpolator(3f)).start()
                        packageManager.getLaunchIntentForPackage(a.pkg)?.let { startActivity(it) }
                    }.start()
                }
            }
            col.setOnLongClickListener { setJiggle(true); true }
            return col
        }
    }
}
