package com.example.keyboard;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    static final int BG = 0xFF1B1B1F;
    static final int KEY = 0xFF2E3036;
    static final int SPECIAL = 0xFF44474F;
    static final int ACCENT = 0xFFD0BCFF;
    static final int ON_ACCENT = 0xFF381E72;
    static final int TEXT = 0xFFE3E2E6;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(10), dp(40), dp(10), dp(28));

        // Пустое место сверху, клавиатура прижата вниз
        View top = new View(this);
        top.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(top);

        // Панель иконок
        LinearLayout tools = newRow();
        String[] icons = {"\u263A", "GIF", "\u2605", "\u2699", "\u266A"};
        for (String s : icons) {
            tools.addView(key(s, SPECIAL, TEXT, 1f, 40, 16));
        }
        root.addView(tools);

        // Подсказки
        LinearLayout chips = newRow();
        String[] words = {"Hello", "Привет", "Thanks"};
        for (String s : words) {
            chips.addView(key(s, KEY, TEXT, 1f, 40, 16));
        }
        root.addView(chips);

        // Ряд 1
        LinearLayout r1 = newRow();
        String row1 = "QWERTYUIOP";
        for (int i = 0; i < row1.length(); i++) {
            r1.addView(key(String.valueOf(row1.charAt(i)), KEY, TEXT, 1f, 52, 20));
        }
        root.addView(r1);

        // Ряд 2
        LinearLayout r2 = newRow();
        r2.addView(spacer(0.5f));
        String row2 = "ASDFGHJKL";
        for (int i = 0; i < row2.length(); i++) {
            r2.addView(key(String.valueOf(row2.charAt(i)), KEY, TEXT, 1f, 52, 20));
        }
        r2.addView(spacer(0.5f));
        root.addView(r2);

        // Ряд 3
        LinearLayout r3 = newRow();
        r3.addView(key("\u21E7", SPECIAL, TEXT, 1.5f, 52, 20));
        String row3 = "ZXCVBNM";
        for (int i = 0; i < row3.length(); i++) {
            r3.addView(key(String.valueOf(row3.charAt(i)), KEY, TEXT, 1f, 52, 20));
        }
        r3.addView(key("\u232B", SPECIAL, TEXT, 1.5f, 52, 20));
        root.addView(r3);

        // Ряд 4
        LinearLayout r4 = newRow();
        r4.addView(key("?123", SPECIAL, TEXT, 1.5f, 52, 16));
        r4.addView(key(",", KEY, TEXT, 1f, 52, 20));
        r4.addView(key("", KEY, TEXT, 5f, 52, 20));
        r4.addView(key(".", KEY, TEXT, 1f, 52, 20));
        r4.addView(key("\u23CE", ACCENT, ON_ACCENT, 1.5f, 52, 22));
        root.addView(r4);

        setContentView(root);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private LinearLayout newRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private View spacer(float weight) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(0, dp(52), weight));
        return v;
    }

    private TextView key(String text, int bg, int fg, float weight, int heightDp, int textSp) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(fg);
        t.setTextSize(textSp);
        t.setGravity(Gravity.CENTER);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(bg);
        shape.setCornerRadius(dp(18));
        t.setBackground(shape);

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(0, dp(heightDp), weight);
        lp.setMargins(dp(3), dp(4), dp(3), dp(4));
        t.setLayoutParams(lp);
        return t;
    }
}