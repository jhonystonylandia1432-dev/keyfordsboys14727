package com.example.keyboard;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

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

    private static final int REQ_PICK = 1001;

    private boolean glass;
    private Switch glassSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        glass = GlassKit.isOn(this);
        GlassKit.applyWindow(this, BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        if (!glass) {
            root.setBackgroundColor(BG);
        }

        GlassKit.GlassScrollView scroll = new GlassKit.GlassScrollView(this);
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
        content.addView(buildList());

        scroll.addView(content);
        root.addView(scroll);
        root.addView(buildExternalPanel());

        setContentView(root);
    }

    // Волны на стекле: рябь от касания
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (glass) {
            GlassKit.onTouch(getWindow().getDecorView(), ev);
        }
        return super.dispatchTouchEvent(ev);
    }

    // ---------- Список настроек оформления ----------
    private View buildList() {
        String[] titles = {"Liquid Glass", "Фон стекла"};
        String[] subs = {"Стеклянный стиль на всех вкладках",
                GlassKit.hasCustomImage(this)
                        ? "Своя картинка · удерживайте, чтобы сбросить"
                        : "Выбрать картинку из галереи"};
        int[] cookies = {0xFF1F6F8B, 0xFF3B4A80};
        String[] glyphs = {"\u2726", "\u25A3"};
        int[] glyphColors = {0xFFD6F3FF, 0xFFDCE4FF};

        int total = titles.length;
        LinearLayout[] rows = new LinearLayout[total];
        for (int i = 0; i < total; i++) {
            View trailing = (i == 0) ? buildGlassSwitch() : null;
            rows[i] = listItem(titles[i], subs[i], cookies[i], glyphs[i], glyphColors[i],
                    i, total, trailing);
        }

        // Нажатие на всю строку переключает стекло
        makePressable(rows[0], new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                glassSwitch.toggle();
            }
        });

        // Выбор своей картинки-фона; долгое нажатие сбрасывает на стандартную
        makePressable(rows[1], new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickImage();
            }
        });
        rows[1].setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                GlassKit.clearCustomImage(MainActivity.this);
                Toast.makeText(MainActivity.this, "Фон сброшен", Toast.LENGTH_SHORT).show();
                recreate();
                return true;
            }
        });

        if (glass) {
            GlassKit.GlassPanel panel = new GlassKit.GlassPanel(this, dp(30));
            panel.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            for (int i = 0; i < total; i++) {
                panel.addView(rows[i]);
                if (i < total - 1) {
                    panel.addView(GlassKit.divider(this));
                }
            }
            return panel;
        }

        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        for (int i = 0; i < total; i++) {
            wrap.addView(rows[i]);
        }
        return wrap;
    }

    private Switch buildGlassSwitch() {
        glassSwitch = new Switch(this);
        glassSwitch.setChecked(glass);
        glassSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                GlassKit.setOn(MainActivity.this, checked);
                recreate();
            }
        });
        return glassSwitch;
    }

    // ---------- Выбор картинки-фона (разрешения не нужны) ----------
    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(intent, "Фон стекла"), REQ_PICK);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Не нашлось приложения для выбора картинки",
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK && resultCode == RESULT_OK
                && data != null && data.getData() != null) {
            boolean ok = GlassKit.setCustomImage(this, data.getData());
            Toast.makeText(this, ok ? "Фон обновлён" : "Не удалось открыть картинку",
                    Toast.LENGTH_SHORT).show();
            recreate();
        }
    }

    // ---------- Нижняя панель External ----------
    private View buildExternalPanel() {
        LinearLayout row = listItem("External", null, 0xFF5B3FB0, "\u25A3", 0xFFE4D8FF,
                0, 1, null);
        row.setPadding(dp(18), dp(20), dp(20), dp(20));
        makePressable(row, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, ExternalActivity.class));
            }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(14), dp(6), dp(14), dp(14));

        if (glass) {
            GlassKit.GlassPanel panel = new GlassKit.GlassPanel(this, dp(34));
            panel.setLayoutParams(lp);
            panel.addView(row);
            return panel;
        }
        row.setLayoutParams(lp);
        return row;
    }

    // Нажатие: в обычном стиле строка слегка сжимается, в стеклянном подсвечивается
    private void makePressable(View item, View.OnClickListener listener) {
        item.setClickable(true);
        item.setOnClickListener(listener);
        item.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getAction();
                boolean down = (a == MotionEvent.ACTION_DOWN);
                boolean up = (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL);
                if (glass) {
                    if (down) {
                        v.setBackgroundColor(0x22FFFFFF);
                    } else if (up) {
                        v.setBackground(null);
                    }
                } else {
                    if (down) {
                        v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(90).start();
                    } else if (up) {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    }
                }
                return false;
            }
        });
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
        LinearLayout card;
        if (glass) {
            card = new GlassKit.GlassPanel(this, dp(36));
        } else {
            card = new HeroCard(this, HERO_BG, HERO_BLOB, dp(36));
        }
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

        texts.addView(text(APP_NAME, 24, glass ? WHITE : NAVY, true));
        TextView sub = text("Версия 0.1 · beta", 16, glass ? SUB : 0xFF3A4670, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(2);
        sub.setLayoutParams(sp);
        texts.addView(sub);

        top.addView(texts);
        card.addView(top);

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
    // subtitle == null: только название; trailing == null: справа стрелка
    private LinearLayout listItem(String title, String subtitle, int cookieColor,
                                  String glyph, int glyphColor, int index, int total,
                                  View trailing) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(18), dp(20), dp(18));

        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

        if (!glass) {
            // Обычный стиль: тёмная карточка, скруглены только верх и низ списка
            float big = dp(28);
            float small = dp(8);
            float topR = (index == 0) ? big : small;
            float botR = (index == total - 1) ? big : small;
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(ITEM_BG);
            bg.setCornerRadii(new float[]{topR, topR, topR, topR, botR, botR, botR, botR});
            row.setBackground(bg);
            rp.topMargin = dp(3);
        }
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
        if (subtitle != null) {
            TextView sub = text(subtitle, 15, SUB, false);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sp.topMargin = dp(3);
            sub.setLayoutParams(sp);
            texts.addView(sub);
        }
        row.addView(texts);

        if (trailing != null) {
            row.addView(trailing);
        } else {
            TextView arrow = text("\u203A", 32, WHITE, false);
            arrow.setPadding(dp(10), 0, 0, 0);
            row.addView(arrow);
        }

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

    // ---------- Карточка с декоративным кругом на фоне (обычный стиль) ----------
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