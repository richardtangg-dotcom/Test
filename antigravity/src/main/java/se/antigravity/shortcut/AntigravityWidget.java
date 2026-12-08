package se.antigravity.shortcut;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * Hemskärmswidget i samma stil som Claude Code-widgeten, med två knappar:
 * Antigravity (den här appen) och Gemini (den officiella Gemini-appen).
 * Varje knapp startar sin app direkt, utan mellansteg.
 */
public class AntigravityWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews views = buildViews(context);
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    /** Efter en uppdatering av appen ritas widgeten om så att knapparna pekar rätt. */
    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) updateAll(context);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, AntigravityWidget.class));
        if (ids.length > 0) manager.updateAppWidget(ids, buildViews(context));
    }

    private static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_antigravity);
        views.setOnClickPendingIntent(R.id.btn_main,
                pending(context, 0, new Intent(context, MainActivity.class)));
        views.setOnClickPendingIntent(R.id.btn_gemini, pending(context, 1, geminiIntent(context)));
        return views;
    }

    /**
     * Gemini-appens egen startaktivitet. Saknas appen används en liten mellanstation
     * som startar den om den har installerats sedan dess, annars Play Butik.
     */
    private static Intent geminiIntent(Context context) {
        Intent launch = context.getPackageManager()
                .getLaunchIntentForPackage(OpenGeminiActivity.GEMINI_PACKAGE);
        return launch != null ? launch : new Intent(context, OpenGeminiActivity.class);
    }

    private static PendingIntent pending(Context context, int requestCode, Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
