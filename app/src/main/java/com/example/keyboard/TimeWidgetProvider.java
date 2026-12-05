package com.example.keyboard;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.RemoteViews;

public class TimeWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            manager.updateAppWidget(id, build(context, true));
        }
    }

    // Обновить все виджеты на рабочем столе (после изменения настроек)
    static void refreshAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, TimeWidgetProvider.class));
        for (int id : ids) {
            manager.updateAppWidget(id, build(context, true));
        }
    }

    // Собирает вид виджета по сохранённым настройкам
    static RemoteViews build(Context context, boolean withClick) {
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget_time);

        boolean h24 = WidgetPrefs.getBool(context, WidgetPrefs.H24, true);
        boolean seconds = WidgetPrefs.getBool(context, WidgetPrefs.SECONDS, false);
        boolean weekday = WidgetPrefs.getBool(context, WidgetPrefs.WEEKDAY, true);
        boolean date = WidgetPrefs.getBool(context, WidgetPrefs.DATE, true);
        int colorIndex = WidgetPrefs.getInt(context, WidgetPrefs.COLOR, 0);
        int radiusIndex = WidgetPrefs.getInt(context, WidgetPrefs.RADIUS, 1);
        int glassIndex = WidgetPrefs.getInt(context, WidgetPrefs.GLASS, 1);

        // Формат времени (оба формата одинаковые, чтобы не зависеть от системной настройки)
        String format;
        if (h24) {
            format = seconds ? "HH:mm:ss" : "HH:mm";
        } else {
            format = seconds ? "h:mm:ss a" : "h:mm a";
        }
        v.setCharSequence(R.id.widget_time, "setFormat24Hour", format);
        v.setCharSequence(R.id.widget_time, "setFormat12Hour", format);

        // Цвета
        int color = WidgetPrefs.COLORS[colorIndex];
        int softColor = (color & 0x00FFFFFF) | 0xCC000000;
        v.setTextColor(R.id.widget_time, color);
        v.setTextColor(R.id.widget_weekday, softColor);
        v.setTextColor(R.id.widget_date, softColor);

        // Что показывать
        v.setViewVisibility(R.id.widget_weekday, weekday ? View.VISIBLE : View.GONE);
        v.setViewVisibility(R.id.widget_date, date ? View.VISIBLE : View.GONE);

        // Фон: скругление и прозрачность стекла
        v.setImageViewResource(R.id.widget_bg, WidgetPrefs.BACKGROUNDS[radiusIndex]);
        v.setInt(R.id.widget_bg, "setImageAlpha", WidgetPrefs.ALPHAS[glassIndex]);

        // Нажатие на виджет открывает настройки времени
        if (withClick) {
            Intent intent = new Intent(context, TimeSettingsActivity.class);
            PendingIntent pi = PendingIntent.getActivity(
                    context, 0, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(R.id.widget_root, pi);
        }

        return v;
    }
}