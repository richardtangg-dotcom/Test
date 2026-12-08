package se.antigravitywidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class AntigravityWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = buildViews(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    companion object {
        fun buildViews(context: Context): RemoteViews =
            RemoteViews(context.packageName, R.layout.widget_antigravity).apply {
                setOnClickPendingIntent(R.id.btn_main, openIntent(context, LinkTarget.MAIN))
                setOnClickPendingIntent(R.id.btn_code, openIntent(context, LinkTarget.CODE))
                setOnClickPendingIntent(R.id.btn_search, openIntent(context, LinkTarget.SEARCH))
            }

        private fun openIntent(context: Context, target: LinkTarget): PendingIntent {
            val intent = Intent(context, OpenLinkActivity::class.java)
                .setAction("se.antigravitywidget.OPEN.${target.name}")
                .putExtra(OpenLinkActivity.EXTRA_TARGET, target.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            return PendingIntent.getActivity(
                context,
                target.ordinal,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, AntigravityWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context))
        }
    }
}
