package com.example.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

final class ExternalPrefs {

    private ExternalPrefs() {}

    static final String SIZE  = "size";     // 0 малое, 1 среднее, 2 большое
    static final String ALPHA = "alpha";    // 0 сильная, 1 средняя, 2 нет
    static final String POS   = "pos";      // 0 сверху, 1 центр, 2 снизу
    static final String MINI  = "mini";

    // Новое
    static final String BOARD_SCAN = "board_scan"; // включён ли поиск доски

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("external", Context.MODE_PRIVATE);
    }

    static int getInt(Context c, String key, int def) {
        return sp(c).getInt(key, def);
    }

    static void putInt(Context c, String key, int value) {
        sp(c).edit().putInt(key, value).apply();
    }

    static boolean getBool(Context c, String key, boolean def) {
        return sp(c).getBoolean(key, def);
    }

    static void putBool(Context c, String key, boolean value) {
        sp(c).edit().putBoolean(key, value).apply();
    }
}