package com.calu;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

// Home-screen history widget: the latest entries, newest first.
public class HistoryWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        RemoteViews views = buildViews(context);
        for (int id : ids) mgr.updateAppWidget(id, views);
    }

    static void refreshAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        ComponentName cn = new ComponentName(context, HistoryWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(cn);
        if (ids == null || ids.length == 0) return;
        RemoteViews views = buildViews(context);
        for (int id : ids) mgr.updateAppWidget(id, views);
    }

    private static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_history);
        CaluSettings s = CaluSettings.load(context);
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (int i = s.history.size() - 1; i >= 0 && shown < 4; i--, shown++) {
            String item = s.history.get(i);
            int eq = item.lastIndexOf('=');
            if (eq <= 0) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(CalcActivity.prettifyPlain(item.substring(0, eq)))
                    .append(" = ").append(item.substring(eq + 1));
        }
        views.setTextViewText(R.id.widget_history_body,
                sb.length() == 0 ? "No history yet" : sb.toString());

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        Intent open = new Intent(context, CalcActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.widget_history_root,
                PendingIntent.getActivity(context, 2, open, flags));
        return views;
    }
}
