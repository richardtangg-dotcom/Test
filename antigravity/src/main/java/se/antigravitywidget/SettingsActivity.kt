package se.antigravitywidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

/** Enkel inställningssida: vilka adresser knapparna öppnar, och en knapp för att lägga till widgeten. */
class SettingsActivity : Activity() {

    private lateinit var fields: Map<LinkTarget, EditText>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        fields = mapOf(
            LinkTarget.MAIN to findViewById<EditText>(R.id.url_main),
            LinkTarget.CODE to findViewById<EditText>(R.id.url_code),
            LinkTarget.SEARCH to findViewById<EditText>(R.id.url_search),
        )
        load()

        findViewById<Button>(R.id.btn_save).setOnClickListener {
            fields.forEach { (target, field) -> Links.save(this, target, field.text.toString()) }
            load()
            AntigravityWidget.updateAll(this)
            Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            Links.reset(this)
            load()
        }

        val addButton = findViewById<Button>(R.id.btn_add_widget)
        val manager = AppWidgetManager.getInstance(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            addButton.setOnClickListener {
                manager.requestPinAppWidget(
                    ComponentName(this, AntigravityWidget::class.java), null, null
                )
            }
        } else {
            addButton.visibility = View.GONE
        }
    }

    private fun load() {
        fields.forEach { (target, field) -> field.setText(Links.url(this, target)) }
    }
}
