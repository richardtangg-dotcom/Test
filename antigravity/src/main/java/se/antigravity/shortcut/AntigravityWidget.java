package se.antigravity.shortcut;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * Hemskärmswidget i samma stil som Claude Code-widgeten: Antigravity överst,
 * {@code </>} och sök i två rutor under. Alla knappar öppnar Antigravity-appen.
 */
public class AntigravityWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_antigravity);
        views.setOnClickPendingIntent(R.id.btn_main, open(context, MainActivity.OPEN_APP, 0));
        views.setOnClickPendingIntent(R.id.btn_code, open(context, MainActivity.OPEN_NEW, 1));
        views.setOnClickPendingIntent(R.id.btn_search, open(context, MainActivity.OPEN_SEARCH, 2));
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    private static PendingIntent open(Context context, String what, int requestCode) {
        Intent intent = new Intent(context, MainActivity.class)
                .setAction("se.antigravity.shortcut.WIDGET." + what)
                .putExtra(MainActivity.EXTRA_OPEN, what)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
