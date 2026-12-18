package com.calu;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.RemoteViews;

import java.util.LinkedHashMap;
import java.util.Map;

// Basic home-screen calculator widget. State lives in SharedPreferences so it
// survives launcher refreshes; '=' writes into the shared history.
public class CalcWidgetProvider extends AppWidgetProvider {

    static final String ACTION_KEY = "com.calu.action.WIDGET_KEY";
    static final String EXTRA_KEY = "key";

    private static final String PREFS = "calu_widget_calc";
    private static final String K_EXPR = "expr";
    private static final String K_FRESH = "fresh";
    private static final String K_DISPLAY = "display";

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] ids) {
        RemoteViews views = buildViews(context);
        for (int id : ids) mgr.updateAppWidget(id, views);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent != null && ACTION_KEY.equals(intent.getAction())) {
            handleKey(context, intent.getStringExtra(EXTRA_KEY));
            refreshAll(context);
        }
    }

    static void refreshAll(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        ComponentName cn = new ComponentName(context, CalcWidgetProvider.class);
        int[] ids = mgr.getAppWidgetIds(cn);
        if (ids == null || ids.length == 0) return;
        RemoteViews views = buildViews(context);
        for (int id : ids) mgr.updateAppWidget(id, views);
    }

    private static RemoteViews buildViews(Context context) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_calc);
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        views.setTextViewText(R.id.widget_calc_display, p.getString(K_DISPLAY, "0"));

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;

        for (Map.Entry<Integer, String> en : keyMap().entrySet()) {
            Intent i = new Intent(context, CalcWidgetProvider.class);
            i.setAction(ACTION_KEY);
            i.putExtra(EXTRA_KEY, en.getValue());
            PendingIntent pi = PendingIntent.getBroadcast(context, en.getKey(), i, flags);
            views.setOnClickPendingIntent(en.getKey(), pi);
        }

        Intent open = new Intent(context, CalcActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.widget_calc_display,
                PendingIntent.getActivity(context, 1, open, flags));
        return views;
    }

    private static Map<Integer, String> keyMap() {
        Map<Integer, String> m = new LinkedHashMap<Integer, String>();
        m.put(R.id.wk_c, "C");
        m.put(R.id.wk_bksp, "BKSP");
        m.put(R.id.wk_pct, "%");
        m.put(R.id.wk_div, "/");
        m.put(R.id.wk_7, "7");
        m.put(R.id.wk_8, "8");
        m.put(R.id.wk_9, "9");
        m.put(R.id.wk_mul, "*");
        m.put(R.id.wk_4, "4");
        m.put(R.id.wk_5, "5");
        m.put(R.id.wk_6, "6");
        m.put(R.id.wk_sub, "-");
        m.put(R.id.wk_1, "1");
        m.put(R.id.wk_2, "2");
        m.put(R.id.wk_3, "3");
        m.put(R.id.wk_add, "+");
        m.put(R.id.wk_0, "0");
        m.put(R.id.wk_dot, ".");
        m.put(R.id.wk_eq, "=");
        return m;
    }

    private static void handleKey(Context context, String key) {
        if (key == null) return;
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String expr = p.getString(K_EXPR, "");
        boolean fresh = p.getBoolean(K_FRESH, false);
        String display;

        if (key.equals("C")) {
            expr = "";
            fresh = false;
            display = "0";
        } else if (key.equals("BKSP")) {
            if (fresh) {
                expr = "";
                fresh = false;
            } else if (!expr.isEmpty()) {
                expr = expr.substring(0, expr.length() - 1);
            }
            display = expr.isEmpty() ? "0" : pretty(expr);
        } else if (key.equals("=")) {
            if (expr.isEmpty() || fresh) {
                display = expr.isEmpty() ? "0" : pretty(expr);
            } else {
                String target = CalcActivity.autoCloseParens(expr);
                String res;
                boolean error;
                try {
                    res = CalcActivity.trim(CalcActivity.Expr.eval(target, true));
                    error = res.equals("Error");
                } catch (Exception e) {
                    res = "Error";
                    error = true;
                }
                if (!error) {
                    CaluSettings s = CaluSettings.load(context);
                    s.addHistory(target + "=" + res);
                    s.save(context);
                    HistoryWidgetProvider.refreshAll(context);
                    expr = res;
                    fresh = true;
                    display = CalcActivity.formatNumberWithCommas(res);
                } else {
                    expr = "";
                    fresh = true;
                    display = "Error";
                }
            }
        } else {
            boolean isOp = "+-*/%^".contains(key);
            if (fresh) {
                if (!isOp) expr = "";
                fresh = false;
            }
            if (expr.length() < 32) expr += key;
            display = pretty(expr);
        }
        p.edit().putString(K_EXPR, expr).putBoolean(K_FRESH, fresh)
                .putString(K_DISPLAY, display).apply();
    }

    private static String pretty(String expr) {
        return expr.replace("*", "\u00D7").replace("/", "\u00F7").replace("-", "\u2212");
    }
}
