package com.example.keyboard;

import android.content.Context;
import android.graphics.RectF;
import android.util.DisplayMetrics;

/**
 * Внутренняя система обозначения фигур (без сторонних названий):
 *   R — ладья, N — конь, B — слон, Q — ферзь, K — король, P — пешка
 *   Большая буква = светлая сторона, маленькая = тёмная
 *   Поле — A1..H8
 */
final class BoardScanner {

    static final int REF_W = 1080;
    static final int REF_H = 2400;

    // Эталонные координаты доски (по вашему скриншоту)
    static final float REF_LEFT   = 0f;
    static final float REF_RIGHT  = 1080f;
    static final float REF_TOP    = 756f;
    static final float REF_BOTTOM = 1866f;

    static final float REF_CELL_W = 135f;     // 1080 / 8
    static final float REF_CELL_H = 138.75f;  // 1110 / 8

    static final String[] FILES = {"a","b","c","d","e","f","g","h"};

    private BoardScanner() {}

    // ---------- Масштабирование под текущий экран ----------
    static float sx(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        return dm.widthPixels / (float) REF_W;
    }

    static float sy(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        return dm.heightPixels / (float) REF_H;
    }

    static RectF boardRect(Context c) {
        float sx = sx(c), sy = sy(c);
        return new RectF(
                REF_LEFT * sx,
                REF_TOP * sy,
                REF_RIGHT * sx,
                REF_BOTTOM * sy
        );
    }

    static RectF cellRect(Context c, int col, int row) {
        // col 0..7 слева направо, row 0..7 снизу вверх
        float sx = sx(c), sy = sy(c);
        float w = REF_CELL_W * sx;
        float h = REF_CELL_H * sy;
        float left = REF_LEFT * sx + col * w;
        float top  = REF_BOTTOM * sy - (row + 1) * h;
        return new RectF(left, top, left + w, top + h);
    }

    static String cellName(int col, int row) {
        return FILES[col] + (row + 1);
    }

    // ---------- Начальная расстановка (внутренняя нотация) ----------
    static String[][] initialBoard() {
        String[][] b = new String[8][8]; // [col][row]
        String[] back = {"R","N","B","Q","K","B","N","R"};
        for (int col = 0; col < 8; col++) {
            b[col][0] = back[col].toUpperCase(); // светлые
            b[col][1] = "P";
            b[col][6] = "p";
            b[col][7] = back[col].toLowerCase(); // тёмные
        }
        return b;
    }
}