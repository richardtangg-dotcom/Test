package se.antigravity.shortcut;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * Hemskärmswidget i samma stil som Claude Code-widgeten, med två knappar:
 * Antigravity (den här appen) och Gemini (den officiella Gemini-appen).
 */
public class AntigravityWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_antigravity);
        views.setOnClickPendingIntent(R.id.btn_main, open(context, MainActivity.class, 0));
        views.setOnClickPendingIntent(R.id.btn_gemini, open(context, OpenGeminiActivity.class, 1));
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    private static PendingIntent open(Context context, Class<?> activity, int requestCode) {
        Intent intent = new Intent(context, activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
