package se.bilbio

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Mobilsidan: behörigheter, instruktioner och "skicka länk till bilen". */
class MainActivity : Activity() {

    private lateinit var permissionStatus: TextView
    private lateinit var permissionButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        handleShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshPermission()
    }

    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val url = CarBridge.extractUrl(intent.getStringExtra(Intent.EXTRA_TEXT)) ?: return
        sendToCar(url)
    }

    private fun sendToCar(url: String) {
        val shown = CarBridge.open(url)
        Toast.makeText(
            this,
            if (shown) "Visas på bilskärmen" else "Sparad – visas när du öppnar Bilbio i bilen",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun hasLocation(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun refreshPermission() {
        if (hasLocation()) {
            permissionStatus.text = "✅ Platsbehörighet given. Bilden döljs automatiskt när bilen rör sig."
            permissionButton.visibility = View.GONE
        } else {
            permissionStatus.text =
                "⚠️ Bilbio behöver plats för att kunna dölja bilden när bilen rör sig. Utan den visas ingen video i bilen."
            permissionButton.visibility = View.VISIBLE
        }
    }

    private fun buildUi(): ScrollView {
        val pad = (20 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        fun text(s: String, size: Float = 16f, bold: Boolean = false, top: Int = pad / 2) =
            TextView(this).apply {
                text = s
                textSize = size
                setTextColor(Color.WHITE)
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setPadding(0, top, 0, 0)
            }.also { col.addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }

        text("Bilbio", 30f, bold = true, top = 0)
        text("YouTube på bilskärmen via Android Auto – för när bilen står parkerad (t.ex. vid laddning).", 16f)

        text("1. Plats", 20f, bold = true, top = pad)
        permissionStatus = text("")
        permissionButton = Button(this).apply {
            text = "Tillåt plats"
            setOnClickListener {
                requestPermissions(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        "com.google.android.gms.permission.CAR_SPEED",
                    ),
                    1
                )
            }
        }
        col.addView(permissionButton, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))

        text("2. Slå på okända källor i Android Auto (en gång)", 20f, bold = true, top = pad)
        text(
            "Android Auto visar bara appar från Play Butik om du inte gör så här:\n" +
                "• Öppna Inställningar → sök \"Android Auto\" → öppna det.\n" +
                "• Scrolla längst ner och tryck 10 gånger på \"Version\" → OK.\n" +
                "• Tre prickar uppe till höger → \"Inställningar för utvecklare\".\n" +
                "• Bocka i \"Okända källor\".\n" +
                "• Koppla ur och in mobilen i bilen. Bilbio finns nu bland apparna på bilskärmen."
        )

        text("3. Titta", 20f, bold = true, top = pad)
        text(
            "• Öppna Bilbio på bilskärmen – där visas YouTube och du styr med pekskärmen.\n" +
                "• Eller: i YouTube-appen på mobilen, tryck Dela → Bilbio så öppnas videon i bilen.\n" +
                "• Knapparna uppe i hörnet: Bakåt, Hem, ⏯ (spela/paus) och Zoom (textstorlek)."
        )

        val urlField = EditText(this).apply {
            hint = "Klistra in en YouTube-länk"
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
        }
        col.addView(urlField, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = pad / 2 })
        col.addView(Button(this).apply {
            text = "Visa i bilen"
            setOnClickListener {
                val url = CarBridge.extractUrl(urlField.text.toString())
                if (url == null) {
                    Toast.makeText(this@MainActivity, "Ingen länk hittades", Toast.LENGTH_SHORT).show()
                } else {
                    sendToCar(url)
                }
            }
        }, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))

        text("Säkerhet", 20f, bold = true, top = pad)
        text(
            "Video får inte distrahera föraren. Bilbio täcker bilden så fort bilen rör sig (ljudet fortsätter, " +
                "som en podd) och visar den igen först när bilen har stått still i 10 sekunder.",
            14f
        )

        return ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
            addView(col)
            col.gravity = Gravity.TOP
        }
    }
}
