package com.example.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    // Название приложения (меняется только здесь)
    static final String APP_NAME = "Sign Launcher";

    // Палитра
    static final int BG = 0xFF101012;
    static final int ITEM_BG = 0xFF1E1F23;
    static final int HERO_BG = 0xFFB8C5F0;
    static final int HERO_BLOB = 0xFFA9B8E8;
    static final int NAVY = 0xFF1B2650;
    static final int WHITE = 0xFFEDEDF2;
    static final int SUB = 0xFFC4C6D2;
    static final int SECTION = 0xFFBBC3F4;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(28), dp(18), dp(20));

        content.addView(buildTitle());
        content.addView(buildHero());
        content.addView(sectionLabel("Оформление"));

        content.addView(listItem("Цвета и тема", "Material You, акцент, палитра, контраст",
                0xFF3B4A80, "\u270E", 0xFFDCE4FF, 0));
        content.addView(listItem("Шрифты", "Гарнитура и жирность",
                0xFF3F4254, "Aa", 0xFFD8DAE8, 1));
        content.addView(listItem("Иконки", "Форма, цвет, размер, подписи",
                0xFF6B5416, "\u2605", 0xFFFFE7A0, 1));
        content.addView(listItem("Анимации", "Плавность и эффекты",
                0xFF34457A, "\u25B6", 0xFFDCE4FF, 2));

        scroll.addView(content);

        // Корень: прокручиваемое содержимое + нижняя панель
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.addView(scroll);
        root.addView(buildTimePanel());

        setContentView(root);
    }

    // ---------- Нижняя панель «Время» (liquid glass) ----------
    private LinearLayout buildTimePanel() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.HORIZONTAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(18), dp(16), dp(22), dp(16));

        float r = dp(34);

        // Основа: фиолетово-чёрный градиент
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF4A2A8F, 0xFF0E0818});
        base.setCornerRadius(r);

        // Блик сверху (эффект стекла)
        GradientDrawable shine = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x40FFFFFF, 0x00FFFFFF, 0x00FFFFFF});
        shine.setCornerRadius(r);

        // Светлая кромка
        GradientDrawable edge = new GradientDrawable();
        edge.setColor(0x00000000);
        edge.setCornerRadius(r);
        edge.setStroke(dp(1), 0x55FFFFFF);

        panel.setBackground(new LayerDrawable(new Drawable[]{base, shine, edge}));

        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pp.setMargins(dp(14), dp(6), dp(14), dp(14));
        panel.setLayoutParams(pp);

        // Иконка в стеклянном круге
        TextView icon = text("\u25F7", 24, 0xFFFFFFFF, false);
        icon.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0x33FFFFFF);
        circle.setStroke(dp(1), 0x44FFFFFF);
        icon.setBackground(circle);
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        panel.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = dp(16);
        texts.setLayoutParams(tp);
        texts.addView(text("Время", 19, 0xFFFFFFFF, true));
        TextView sub = text("Виджет для рабочего стола", 14, 0xFFC9B8FF, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(2);
        sub.setLayoutParams(sp);
        texts.addView(sub);
        panel.addView(texts);

        panel.addView(text("\u203A", 32, 0xFFFFFFFF, false));

        // Реальное нажатие: открывает настройки времени
        panel.setClickable(true);
        panel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TimeSettingsActivity.class));
            }
        });

        // Лёгкая анимация нажатия
        panel.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                }
                return false;
            }
        });

        return panel;
    }

    // ---------- Заголовок + beta ----------
    private LinearLayout buildTitle() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(6), 0, 0, dp(20));

        TextView title = text("Настройки", 34, WHITE, true);
        row.addView(title);

        TextView beta = text("beta", 14, 0xFFFFE7A0, true);
        beta.setGravity(Gravity.CENTER);
        beta.setPadding(dp(16), dp(9), dp(16), dp(9));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF5E4C14);
        bg.setCornerRadius(dp(30));
        beta.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(16);
        beta.setLayoutParams(lp);
        row.addView(beta);

        return row;
    }

    // ---------- Большая карточка ----------
    private LinearLayout buildHero() {
        HeroCard card = new HeroCard(this, HERO_BG, HERO_BLOB, dp(36));
        card.setPadding(dp(24), dp(26), dp(24), dp(26));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        CookieView icon = new CookieView(this, 0xFFA3B1E2, "\u2302", NAVY, dp(32));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(76), dp(76)));
        top.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = dp(20);
        texts.setLayoutParams(tp);

        texts.addView(text(APP_NAME, 24, NAVY, true));
        TextView sub = text("Сейчас не основной", 16, 0xFF3A4670, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(2);
        sub.setLayoutParams(sp);
        texts.addView(sub);

        top.addView(texts);
        card.addView(top);

        TextView button = text("Сделать основным", 17, 0xFFDDE4FF, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(30), dp(17), dp(30), dp(17));
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(0xFF1E2B5B);
        bb.setCornerRadius(dp(40));
        button.setBackground(bb);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(22);
        button.setLayoutParams(bp);
        card.addView(button);

        return card;
    }

    // ---------- Подпись раздела ----------
    private TextView sectionLabel(String s) {
        TextView t = text(s, 15, SECTION, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(14), dp(32), 0, dp(12));
        t.setLayoutParams(lp);
        return t;
    }

    // ---------- Пункт списка ----------
    // position: 0 = первый, 1 = средний, 2 = последний
    private LinearLayout listItem(String title, String subtitle, int cookieColor,
                                  String glyph, int glyphColor, int position) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(18), dp(20), dp(18));

        float big = dp(28);
        float small = dp(8);
        float topR = (position == 0) ? big : small;
        float botR = (position == 2) ? big : small;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ITEM_BG);
        bg.setCornerRadii(new float[]{topR, topR, topR, topR, botR, botR, botR, botR});
        row.setBackground(bg);

        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.topMargin = dp(3);
        row.setLayoutParams(rp);

        CookieView icon = new CookieView(this, cookieColor, glyph, glyphColor, dp(22));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(60), dp(60)));
        row.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = dp(20);
        texts.setLayoutParams(tp);

        texts.addView(text(title, 19, WHITE, true));
        TextView sub = text(subtitle, 15, SUB, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(3);
        sub.setLayoutParams(sp);
        texts.addView(sub);
        row.addView(texts);

        TextView arrow = text("\u203A", 32, WHITE, false);
        arrow.setPadding(dp(10), 0, 0, 0);
        row.addView(arrow);

        return row;
    }

    // ---------- Помощники ----------
    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    // ---------- Карточка с декоративным кругом на фоне ----------
    static class HeroCard extends LinearLayout {
        private final Paint blob = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final float radius;

        HeroCard(Context c, int bgColor, int blobColor, int radiusPx) {
            super(c);
            this.radius = radiusPx;
            setOrientation(VERTICAL);
            setWillNotDraw(false);
            blob.setColor(blobColor);
            GradientDrawable g = new GradientDrawable();
            g.setColor(bgColor);
            g.setCornerRadius(radiusPx);
            setBackground(g);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            clip.reset();
            clip.addRoundRect(new RectF(0, 0, getWidth(), getHeight()),
                    radius, radius, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);
            canvas.drawCircle(getWidth() * 0.9f, getHeight() * 0.25f,
                    getHeight() * 0.48f, blob);
            canvas.restore();
        }
    }

    // ---------- Иконка-«печенька» (волнистый кружок) ----------
    static class CookieView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final String glyph;

        CookieView(Context c, int color, String glyph, int glyphColor, int glyphPx) {
            super(c);
            this.glyph = glyph;
            fill.setColor(color);
            fill.setStyle(Paint.Style.FILL);
            txt.setColor(glyphColor);
            txt.setTextSize(glyphPx);
            txt.setTextAlign(Paint.Align.CENTER);
            txt.setTypeface(Typeface.DEFAULT_BOLD);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float base = Math.min(cx, cy) * 0.93f;

            path.reset();
            int steps = 120;
            for (int i = 0; i <= steps; i++) {
                double a = 2 * Math.PI * i / steps;
                float r = (float) (base * (1 + 0.05 * Math.cos(9 * a)));
                float x = cx + r * (float) Math.cos(a);
                float y = cy + r * (float) Math.sin(a);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            path.close();
            canvas.drawPath(path, fill);

            Paint.FontMetrics fm = txt.getFontMetrics();
            float ty = cy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(glyph, cx, ty, txt);
        }
    }
}