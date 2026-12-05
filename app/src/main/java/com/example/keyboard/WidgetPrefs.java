package com.example.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

public final class WidgetPrefs {

    private WidgetPrefs() {
    }

    static final String H24 = "h24";
    static final String SECONDS = "seconds";
    static final String WEEKDAY = "weekday";
    static final String DATE = "date";
    static final String COLOR = "color";
    static final String RADIUS = "radius";
    static final String GLASS = "glass";

    // Цвета текста
    static final int[] COLORS = {0xFFFFFFFF, 0xFFD9C8FF, 0xFFFFB3D9, 0xFF9FE8FF};

    // Прозрачность стекла: прозрачное, среднее, плотное
    static final int[] ALPHAS = {150, 205, 255};

    // Скругление углов: мягкое, среднее, круглое
    static final int[] BACKGROUNDS = {
            R.drawable.widget_bg_s,
            R.drawable.widget_bg_m,
            R.drawable.widget_bg_l
    };

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("time_widget", Context.MODE_PRIVATE);
    }

    static boolean getBool(Context c, String key, boolean def) {
        return sp(c).getBoolean(key, def);
    }

    static int getInt(Context c, String key, int def) {
        return sp(c).getInt(key, def);
    }

    static void putBool(Context c, String key, boolean value) {
        sp(c).edit().putBoolean(key, value).apply();
    }

    static void putInt(Context c, String key, int value) {
        sp(c).edit().putInt(key, value).apply();
    }
}