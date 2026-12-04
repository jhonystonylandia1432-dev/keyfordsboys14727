package com.example.keyboard;

import android.app.Activity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    // Палитра в стиле Claude
    static final int BG = 0xFFF5F4ED;
    static final int CARD = 0xFFFFFFFF;
    static final int BORDER = 0xFFE3DFD2;
    static final int TEXT_C = 0xFF3D3929;
    static final int MUTED = 0xFF83827D;
    static final int ACCENT = 0xFFD97757;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window w = getWindow();
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 23) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(14), dp(6), dp(14), dp(14));
        root.setFocusableInTouchMode(true);

        root.addView(buildTopBar());
        root.addView(buildCenter());
        root.addView(buildInputCard());

        setContentView(root);
        root.requestFocus();
    }

    // ---------- Верхняя панель ----------
    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)));

        bar.addView(roundButton("\u2630", 44, 20, 0, MUTED, 0));

        TextView title = label("Claude", 20, TEXT_C);
        title.setTypeface(Typeface.SERIF);
        title.setGravity(Gravity.CENTER);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(title);

        bar.addView(roundButton("\u270E", 44, 20, 0, MUTED, 0));
        return bar;
    }

    // ---------- Центр: логотип, приветствие, панельки ----------
    private LinearLayout buildCenter() {
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView logo = label("\u273B", 56, ACCENT);
        logo.setGravity(Gravity.CENTER);
        center.addView(logo);

        TextView hello = label("Добрый вечер", 32, TEXT_C);
        hello.setTypeface(Typeface.SERIF);
        hello.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = dp(8);
        hello.setLayoutParams(hp);
        center.addView(hello);

        LinearLayout row1 = chipRow();
        row1.addView(chip("\u270E  Писать"));
        row1.addView(chip("\u2689  Учиться"));
        row1.addView(chip("</>  Код"));
        LinearLayout.LayoutParams r1p = (LinearLayout.LayoutParams) row1.getLayoutParams();
        r1p.topMargin = dp(32);
        center.addView(row1);

        LinearLayout row2 = chipRow();
        row2.addView(chip("\u2615  Жизнь"));
        row2.addView(chip("\u2726  Выбор Claude"));
        center.addView(row2);

        return center;
    }

    // ---------- Нижняя карточка ввода ----------
    private LinearLayout buildInputCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(shape(CARD, 28, BORDER));
        card.setElevation(dp(2));
        card.setPadding(dp(18), dp(12), dp(12), dp(12));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        EditText input = new EditText(this);
        input.setHint("Чем могу помочь?");
        input.setHintTextColor(MUTED);
        input.setTextColor(TEXT_C);
        input.setTextSize(17);
        input.setBackground(null);
        input.setMinHeight(dp(56));
        input.setPadding(0, dp(8), dp(6), dp(8));
        input.setGravity(Gravity.TOP | Gravity.START);
        card.addView(input);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        actions.addView(roundButton("+", 40, 22, 0, TEXT_C, BORDER));

        View space = new View(this);
        space.setLayoutParams(new LinearLayout.LayoutParams(0, dp(1), 1f));
        actions.addView(space);

        TextView model = label("Sonnet  \u25BE", 14, MUTED);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.rightMargin = dp(10);
        model.setLayoutParams(mp);
        actions.addView(model);

        actions.addView(roundButton("\u2191", 40, 20, ACCENT, 0xFFFFFFFF, 0));

        card.addView(actions);
        return card;
    }

    // ---------- Помощники ----------
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int fill, int radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) {
            g.setStroke(dp(1), strokeColor);
        }
        return g;
    }

    private GradientDrawable circle(int fill, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        if (strokeColor != 0) {
            g.setStroke(dp(1), strokeColor);
        }
        return g;
    }

    private TextView label(String text, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    // fill = 0 -> без заливки, stroke = 0 -> без рамки
    private TextView roundButton(String text, int sizeDp, int sp, int fill, int fg, int stroke) {
        TextView t = label(text, sp, fg);
        t.setGravity(Gravity.CENTER);
        t.setBackground(circle(fill, stroke));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return t;
    }

    private LinearLayout chipRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private TextView chip(String text) {
        TextView t = label(text, 14, TEXT_C);
        t.setGravity(Gravity.CENTER);
        t.setBackground(shape(0x00000000, 20, BORDER));
        t.setPadding(dp(14), dp(9), dp(14), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(5), dp(4), dp(5));
        t.setLayoutParams(lp);
        return t;
    }
}