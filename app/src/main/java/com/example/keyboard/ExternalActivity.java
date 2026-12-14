package com.example.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class ExternalActivity extends Activity {

    static final int BG = 0xFF101012;
    static final int ITEM_BG = 0xFF1E1F23;
    static final int WHITE = 0xFFEDEDF2;
    static final int SUB = 0xFFC4C6D2;
    static final int SECTION = 0xFFBBC3F4;
    static final int VIOLET = 0xFF7B5CF0;

    private LinearLayout content;

    interface Picker {
        void pick(int index);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setVerticalScrollBarEnabled(false);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(18), dp(20), dp(18), dp(36));

        scroll.addView(content);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        content.removeAllViews();

        content.addView(header());
        content.addView(hero());

        if (needsPermission()) {
            content.addView(hint("Для окна поверх приложений нужно разрешение "
                    + "«Поверх других приложений». Нажмите Start, и откроются настройки."));
        }

        content.addView(section("Размер окна"));
        content.addView(segmented(new String[]{"Малое", "Среднее", "Большое"},
                ExternalPrefs.getInt(this, ExternalPrefs.SIZE, 1), picker(ExternalPrefs.SIZE)));

        content.addView(section("Прозрачность окна"));
        content.addView(segmented(new String[]{"Сильная", "Средняя", "Нет"},
                ExternalPrefs.getInt(this, ExternalPrefs.ALPHA, 1), picker(ExternalPrefs.ALPHA)));

        content.addView(section("Положение при запуске"));
        content.addView(segmented(new String[]{"Сверху", "По центру", "Снизу"},
                ExternalPrefs.getInt(this, ExternalPrefs.POS, 0), picker(ExternalPrefs.POS)));

        content.addView(section("Поведение"));
// В render() после блока «Поведение» добавьте:

content.addView(section("Поиск доски"));
content.addView(toggleCard("Показывать обводку доски",
        ExternalPrefs.BOARD_SCAN,
        ExternalPrefs.getBool(this, ExternalPrefs.BOARD_SCAN, false)));

content.addView(section("Лог ходов"));
content.addView(logCard());
        content.addView(toggleCard("Запускать свёрнутым", ExternalPrefs.MINI,
                ExternalPrefs.getBool(this, ExternalPrefs.MINI, false)));

        content.addView(hint("Окно можно перетаскивать за заголовок, сворачивать в кружок "
                + "кнопкой «−» и раскрывать обратно нажатием на кружок."));
    }

    // ---------- Действия ----------
    private boolean needsPermission() {
        return Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this);
    }

    private void onStartClicked() {
        if (OverlayService.running) {
            stopService(new Intent(this, OverlayService.class));
            OverlayService.running = false;
            render();
            return;
        }
        if (needsPermission()) {
            Toast.makeText(this, "Включите «Поверх других приложений» для Sign Launcher",
                    Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        startService(new Intent(this, OverlayService.class));
        OverlayService.running = true;
        render();
    }

    // Применить новые настройки к уже открытому окну
    private void changed() {
        if (OverlayService.running) {
            Intent i = new Intent(this, OverlayService.class);
            i.setAction(OverlayService.ACTION_REFRESH);
            startService(i);
        }
        render();
    }

    private Picker picker(final String key) {
        return new Picker() {
            @Override
            public void pick(int index) {
                ExternalPrefs.putInt(ExternalActivity.this, key, index);
                changed();
            }
        };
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

        row.addView(text("External", 32, WHITE, true));
        return row;
    }

    // Большая карточка со статусом и кнопкой Start
    private LinearLayout hero() {
        MainActivity.HeroCard card = new MainActivity.HeroCard(this, MainActivity.HERO_BG,
                MainActivity.HERO_BLOB, dp(36));
        card.setPadding(dp(24), dp(26), dp(24), dp(26));
        card.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        boolean on = OverlayService.running;

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        MainActivity.CookieView icon = new MainActivity.CookieView(this, 0xFFA3B1E2,
                "\u25A3", MainActivity.NAVY, dp(30));
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(76), dp(76)));
        top.addView(icon);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = dp(20);
        texts.setLayoutParams(tp);
        texts.addView(text("Окно External", 22, MainActivity.NAVY, true));
        TextView sub = text(on ? "Сейчас работает" : "Сейчас выключено", 16,
                0xFF3A4670, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.topMargin = dp(2);
        sub.setLayoutParams(sp);
        texts.addView(sub);
        top.addView(texts);
        card.addView(top);

        TextView button = text(on ? "Stop" : "Start", 18, 0xFFDDE4FF, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(30), dp(17), dp(30), dp(17));
        GradientDrawable bb = new GradientDrawable();
        bb.setColor(0xFF1E2B5B);
        bb.setCornerRadius(dp(40));
        button.setBackground(bb);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(22);
        button.setLayoutParams(bp);
        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onStartClicked();
            }
        });
        card.addView(button);

        return card;
    }

    private TextView section(String s) {
        TextView t = text(s, 15, SECTION, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(10), dp(28), 0, dp(10));
        t.setLayoutParams(lp);
        return t;
    }

    private TextView hint(String s) {
        TextView t = text(s, 13, SUB, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(8), dp(14), dp(8), 0);
        t.setLayoutParams(lp);
        return t;
    }

    // Переключатель в карточке
    private LinearLayout toggleCard(String title, final String key, boolean value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(22), dp(14), dp(18), dp(14));

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ITEM_BG);
        bg.setCornerRadius(dp(28));
        row.setBackground(bg);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView t = text(title, 18, WHITE, true);
        t.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);

        Switch s = new Switch(this);
        s.setChecked(value);
        s.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                ExternalPrefs.putBool(ExternalActivity.this, key, checked);
                changed();
            }
        });
        row.addView(s);

        return row;
    }

    // Выбор из нескольких вариантов
    private LinearLayout segmented(String[] labels, int selected, final Picker picker) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF26272D);
        bg.setCornerRadius(dp(28));
        box.setBackground(bg);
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
                sel.setColor(VIOLET);
                sel.setCornerRadius(dp(24));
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