package com.ammar.japanbudget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

/** Home-screen widget: shows "Trip left" saved by the app, with add-expense and transfer buttons. */
public class WidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) { m.updateAppWidget(ids, views(c)); }

    /** Called by the app after every save, so the widget always shows the latest numbers. */
    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetProvider.class));
        if (ids.length > 0) m.updateAppWidget(ids, views(c));
    }

    private static RemoteViews views(Context c) {
        SharedPreferences p = c.getSharedPreferences("widget", Context.MODE_PRIVATE);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        String rm = p.getString("rm", null);
        if (rm != null) {
            int col = p.getBoolean("neg", false) ? 0xFFF4735C : 0xFF7BCF8A; // same red/green as the app
            v.setTextViewText(R.id.w_rm, rm);
            v.setTextViewText(R.id.w_jp, p.getString("jp", ""));
            v.setTextColor(R.id.w_rm, col);
            v.setTextColor(R.id.w_jp, col);
        }
        v.setOnClickPendingIntent(R.id.w_icon, open(c, "", 0));
        v.setOnClickPendingIntent(R.id.w_text, open(c, "", 0));
        v.setOnClickPendingIntent(R.id.w_add, open(c, "exp", 1));
        v.setOnClickPendingIntent(R.id.w_xfer, open(c, "xfer", 2));
        return v;
    }

    private static PendingIntent open(Context c, String what, int code) {
        Intent i = new Intent(c, MainActivity.class).putExtra("open", what)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
