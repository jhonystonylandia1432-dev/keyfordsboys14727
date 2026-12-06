package com.example.keyboard;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class TimeSettingsActivity extends Activity {

    static final int BG = 0xFF101012;
    static final int ITEM_BG = 0xFF1E1F23;
    static final int WHITE = 0xFFEDEDF2;
    static final int SUB = 0xFFC4C6D2;
    static final int SECTION = 0xFFBBC3F4;
    static final int VIOLET = 0xFF7B5CF0;

    private LinearLayout content;
    private boolean glass;

    interface Picker {
        void pick(int index);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        glass = GlassKit.isOn(this);
        GlassKit.applyWindow(this, BG);

        GlassKit.GlassScrollView scroll = new GlassKit.GlassScrollView(this);
        if (!glass) {
            scroll.setBackgroundColor(BG);
        }
        scroll.setVerticalScrollBarEnabled(false);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(20), dp(18), dp(36));

        scroll.addView(content);
        setContentView(scroll);

        render();
    }

    // Перерисовка всего экрана (после любого изменения)
    private void render() {
        content.removeAllViews();

        content.addView(header());
        content.addView(preview());

        TextView hint = text("Нажмите на виджет на рабочем столе, чтобы открыть эти настройки.",
                13, SUB, false);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.setMargins(dp(8), dp(10), dp(8), 0);
        hint.setLayoutParams(hp);
        content.addView(hint);

        // Формат времени
        content.addView(section("Формат времени"));
        boolean h24 = WidgetPrefs.getBool(this, WidgetPrefs.H24, true);
        content.addView(segmented(new String[]{"24 часа", "12 часов"}, h24 ? 0 : 1, new Picker() {
            @Override
            public void pick(int index) {
                WidgetPrefs.putBool(TimeSettingsActivity.this, WidgetPrefs.H24, index == 0);
                changed();
            }
        }));

        // Что показывать
        content.addView(section("Показывать"));
        content.addView(toggleGroup());

        // Цвет текста
        content.addView(section("Цвет текста"));
        content.addView(colorRow());

        // Скругление
        content.addView(section("Скругление углов"));
        content.addView(segmented(new String[]{"Мягкое", "Среднее", "Круглое"},
                WidgetPrefs.getInt(this, WidgetPrefs.RADIUS, 1), new Picker() {
                    @Override
                    public void pick(int index) {
                        WidgetPrefs.putInt(TimeSettingsActivity.this, WidgetPrefs.RADIUS, index);
                        changed();
                    }
                }));

        // Стекло
        content.addView(section("Стекло"));
        content.addView(segmented(new String[]{"Прозрачное", "Среднее", "Плотное"},
                WidgetPrefs.getInt(this, WidgetPrefs.GLASS, 1), new Picker() {
                    @Override
                    public void pick(int index) {
                        WidgetPrefs.putInt(TimeSettingsActivity.this, WidgetPrefs.GLASS, index);
                        changed();
                    }
                }));

        content.addView(pinButton());
    }

    private void changed() {
        TimeWidgetProvider.refreshAll(this);
        render();
    }

    // ---------- Блоки экрана ----------
    private LinearLayout header() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 0, 0, dp(18));

        TextView back = text("\u2039", 40, WHITE, false);
        back.setPadding(dp(8), 0, dp(18), dp(4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(back);

        row.addView(text("Время", 32, WHITE, true));
        return row;
    }

    private FrameLayout preview() {
        FrameLayout box = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1F6F8B, 0xFF2B2E7A, 0xFF6A2C91});
        g.setCornerRadius(dp(28));
        box.setBackground(g);
        box.setPadding(dp(16), dp(16), dp(16), dp(16));
        box.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        try {
            View widget = TimeWidgetProvider.build(this, false).apply(this, box);
            box.addView(widget, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(124)));
        } catch (RuntimeException e) {
            box.addView(text("Предпросмотр недоступен", 15, WHITE, false));
        }
        return box;
    }

    private TextView section(String s) {
        TextView t = text(s, 15, SECTION, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(10), dp(28), 0, dp(10));
        t.setLayoutParams(lp);
        return t;
    }

    // Три переключателя: в стеклянном стиле одна панель, в обычном — карточки
    private LinearLayout toggleGroup() {
        String[] titles = {"Секунды", "День недели", "Дата"};
        String[] keys = {WidgetPrefs.SECONDS, WidgetPrefs.WEEKDAY, WidgetPrefs.DATE};
        boolean[] defaults = {false, true, true};

        LinearLayout group;
        if (glass) {
            group = new GlassKit.GlassPanel(this, dp(28));
        } else {
            group = new LinearLayout(this);
            group.setOrientation(LinearLayout.VERTICAL);
        }
        group.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < titles.length; i++) {
            boolean value = WidgetPrefs.getBool(this, keys[i], defaults[i]);
            group.addView(toggle(titles[i], keys[i], value, i));
            if (glass && i < titles.length - 1) {
                group.addView(GlassKit.divider(this));
            }
        }
        return group;
    }

    // position: 0 = первый, 1 = средний, 2 = последний
    private LinearLayout toggle(String title, final String key, boolean value, int position) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(22), dp(14), dp(18), dp(14));

        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);

        if (!glass) {
            float big = dp(28);
            float small = dp(8);
            float topR = (position == 0) ? big : small;
            float botR = (position == 2) ? big : small;
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(ITEM_BG);
            bg.setCornerRadii(new float[]{topR, topR, topR, topR, botR, botR, botR, botR});
            row.setBackground(bg);
            rp.topMargin = dp(3);
        }
        row.setLayoutParams(rp);

        TextView t = text(title, 18, WHITE, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);

        Switch s = new Switch(this);
        s.setChecked(value);
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                WidgetPrefs.putBool(TimeSettingsActivity.this, key, checked);
                changed();
            }
        });
        row.addView(s);

        return row;
    }

    // Выбор из нескольких вариантов
    private LinearLayout segmented(String[] labels, int selected, final Picker picker) {
        LinearLayout box;
        if (glass) {
            box = new GlassKit.GlassPanel(this, dp(28));
            box.setOrientation(LinearLayout.HORIZONTAL);
        } else {
            box = new LinearLayout(this);
            box.setOrientation(LinearLayout.HORIZONTAL);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFF26272D);
            bg.setCornerRadius(dp(28));
            box.setBackground(bg);
        }
        box.setPadding(dp(4), dp(4), dp(4), dp(4));
        box.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            boolean on = (i == selected);
            TextView t = text(labels[i], 15, on ? 0xFFFFFFFF : SUB, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(13), dp(6), dp(13));
            t.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (on) {
                GradientDrawable sel = new GradientDrawable();
                sel.setColor(glass ? 0xCC7B5CF0 : VIOLET);
                sel.setCornerRadius(dp(24));
                if (glass) {
                    sel.setStroke(dp(1), 0x66FFFFFF);
                }
                t.setBackground(sel);
            }
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    picker.pick(index);
                }
            });
            box.addView(t);
        }
        return box;
    }

    private LinearLayout colorRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(dp(8), dp(4), 0, 0);

        int selected = WidgetPrefs.getInt(this, WidgetPrefs.COLOR, 0);
        for (int i = 0; i < WidgetPrefs.COLORS.length; i++) {
            final int index = i;
            View dot = new View(this);
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(WidgetPrefs.COLORS[i]);
            if (i == selected) {
                d.setStroke(dp(3), VIOLET);
            } else {
                d.setStroke(dp(1), 0x44FFFFFF);
            }
            dot.setBackground(d);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(46), dp(46));
            lp.rightMargin = dp(14);
            dot.setLayoutParams(lp);
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    WidgetPrefs.putInt(TimeSettingsActivity.this, WidgetPrefs.COLOR, index);
                    changed();
                }
            });
            row.addView(dot);
        }
        return row;
    }

    private TextView pinButton() {
        TextView b = text("Добавить виджет на рабочий стол", 17, 0xFFFFFFFF, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(20), dp(18), dp(20), dp(18));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(glass ? 0xCC7B5CF0 : VIOLET);
        bg.setCornerRadius(dp(40));
        if (glass) {
            bg.setStroke(dp(1), 0x77FFFFFF);
        }
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(34);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pinWidget();
            }
        });
        return b;
    }

    private void pinWidget() {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        if (Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported()) {
            manager.requestPinAppWidget(
                    new ComponentName(this, TimeWidgetProvider.class), null, null);
        } else {
            Toast.makeText(this,
                    "Долгое нажатие на рабочем столе → Виджеты → Sign Launcher",
                    Toast.LENGTH_LONG).show();
        }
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
}