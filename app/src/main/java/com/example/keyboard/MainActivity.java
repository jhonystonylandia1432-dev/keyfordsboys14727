package com.example.keyboard;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Calendar;
import java.util.Random;

/**
 * Один экран в стиле музыкального приложения:
 * шапка с фильтрами, быстрые плейлисты, «Недавно слушали»,
 * тренды с волнами (как в SoundCloud), мини-плеер и нижняя навигация.
 * Всё нарисовано кодом, без картинок, интернета и разрешений.
 */
public class MainActivity extends Activity {

    // Палитра
    static final int BG = 0xFF121212;
    static final int TILE = 0xFF282828;
    static final int CARD = 0xFF1C1C1E;
    static final int WHITE = 0xFFFFFFFF;
    static final int GRAY = 0xFFB3B3B3;
    static final int GREEN = 0xFF1DB954;
    static final int ORANGE = 0xFFFF5500;

    // Градиенты обложек
    static final int[][] PALETTE = {
            {0xFF450AF5, 0xFFC4EFD9}, {0xFFFF5500, 0xFFFFB347},
            {0xFF1E3264, 0xFF509BF5}, {0xFFE8115B, 0xFF8C1932},
            {0xFF148A08, 0xFF1DB954}, {0xFF8D67AB, 0xFF2D1B4E},
            {0xFFE1118C, 0xFF5B0E3A}, {0xFF0D73EC, 0xFF1B1B4B}};

    // Треки
    static final int COUNT = 5;
    static final String[] T_TITLE = {"Midnight Drive", "Neon Dreams", "Low Tide",
            "Sunset FM", "Deep Focus"};
    static final String[] T_ARTIST = {"Nova Lane", "Kira Moon", "Atlas",
            "Velvet Hour", "Echo Park"};
    static final String[] T_PLAYS = {"1,2 млн", "845 тыс.", "2,3 млн", "412 тыс.", "3,1 млн"};
    static final String[] T_LIKES = {"34 тыс.", "12 тыс.", "51 тыс.", "8 тыс.", "76 тыс."};
    static final int[][] T_COLORS = {
            {0xFFFF5500, 0xFFFFB347}, {0xFF450AF5, 0xFF8D67AB},
            {0xFF1E3264, 0xFF509BF5}, {0xFFE8115B, 0xFF8C1932},
            {0xFF148A08, 0xFF1DB954}};

    // Состояние плеера
    private int current = 0;
    private boolean playing = false;
    private float progress = 0f;
    private final boolean[] liked = new boolean[COUNT];

    // Виджеты, которые обновляются
    private TextView[] chips;
    private TextView[] trackTitles = new TextView[COUNT];
    private WaveformView[] waves = new WaveformView[COUNT];
    private RoundLayout miniBox;
    private CoverView miniCover;
    private TextView miniTitle;
    private TextView miniArtist;
    private IconView miniHeart;
    private IconView miniPlay;
    private ProgressLine miniProgress;
    private IconView[] navIcons;
    private TextView[] navLabels;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!playing) {
                return;
            }
            progress += 0.004f;
            if (progress >= 1f) {
                selectTrack((current + 1) % COUNT, true);
                return;
            }
            applyProgress();
            handler.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(16));

        content.addView(buildHeader());
        content.addView(buildGreeting());
        content.addView(buildQuickGrid());
        content.addView(sectionTitle("Недавно слушали"));
        content.addView(buildRecent());
        content.addView(sectionTitle("Тренды"));
        content.addView(buildTracks());

        scroll.addView(content);
        root.addView(scroll);
        root.addView(buildMiniPlayer());
        root.addView(buildNav());

        setContentView(root);

        selectTrack(0, false);
        progress = 0.32f;
        applyProgress();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---------- Шапка: аватар и фильтры ----------
    private View buildHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView avatar = text("S", 16, 0xFF000000, true);
        avatar.setGravity(Gravity.CENTER);
        GradientDrawable ag = new GradientDrawable();
        ag.setShape(GradientDrawable.OVAL);
        ag.setColor(GREEN);
        avatar.setBackground(ag);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(dp(36), dp(36));
        alp.rightMargin = dp(12);
        avatar.setLayoutParams(alp);
        row.addView(avatar);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);

        String[] labels = {"Всё", "Музыка", "Подкасты", "Тренды"};
        chips = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView c = text(labels[i], 14, WHITE, true);
            c.setPadding(dp(16), dp(8), dp(16), dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            c.setLayoutParams(lp);
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectChip(index);
                }
            });
            chips[i] = c;
            chipRow.addView(c);
        }
        hs.addView(chipRow);
        row.addView(hs);

        selectChip(0);
        return row;
    }

    private void selectChip(int selected) {
        for (int i = 0; i < chips.length; i++) {
            boolean on = (i == selected);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(100));
            g.setColor(on ? GREEN : TILE);
            chips[i].setBackground(g);
            chips[i].setTextColor(on ? 0xFF000000 : WHITE);
        }
    }

    // ---------- Приветствие ----------
    private View buildGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String s;
        if (hour < 5) {
            s = "Доброй ночи";
        } else if (hour < 12) {
            s = "Доброе утро";
        } else if (hour < 18) {
            s = "Добрый день";
        } else {
            s = "Добрый вечер";
        }
        TextView t = text(s, 28, WHITE, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(20), 0, dp(14));
        t.setLayoutParams(lp);
        return t;
    }

    // ---------- Быстрые плейлисты (сетка 2 × 3) ----------
    private View buildQuickGrid() {
        String[] titles = {"Любимые треки", "Тренды недели", "Плейлист дня",
                "Ночной драйв", "Новые релизы", "Chill вайб"};

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);

        for (int r = 0; r < 3; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = dp(8);
            row.setLayoutParams(rp);

            for (int c = 0; c < 2; c++) {
                final int idx = r * 2 + c;
                RoundLayout tile = new RoundLayout(this, dp(6), TILE);
                tile.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                        0, dp(56), 1f);
                tp.leftMargin = (c == 0) ? 0 : dp(4);
                tp.rightMargin = (c == 0) ? dp(4) : 0;
                tile.setLayoutParams(tp);

                CoverView cover = new CoverView(this, 0);
                int[] pal = PALETTE[idx % PALETTE.length];
                cover.setData(titles[idx], pal[0], pal[1]);
                cover.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
                tile.addView(cover);

                TextView title = text(titles[idx], 13, WHITE, true);
                title.setMaxLines(2);
                title.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                lp.leftMargin = dp(10);
                lp.rightMargin = dp(8);
                title.setLayoutParams(lp);
                tile.addView(title);

                tile.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selectTrack(idx % COUNT, true);
                    }
                });
                row.addView(tile);
            }
            grid.addView(row);
        }
        return grid;
    }

    private TextView sectionTitle(String s) {
        TextView t = text(s, 22, WHITE, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(24), 0, dp(12));
        t.setLayoutParams(lp);
        return t;
    }

    // ---------- «Недавно слушали»: горизонтальная лента ----------
    private View buildRecent() {
        String[] titles = {"Ночной драйв", "Neon Dreams", "Low Tide", "Sunset FM", "Deep Focus"};
        String[] subs = {"Плейлист", "Альбом", "Исполнитель", "Подкаст", "Плейлист"};

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        for (int i = 0; i < titles.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                    dp(140), ViewGroup.LayoutParams.WRAP_CONTENT);
            ip.rightMargin = dp(14);
            item.setLayoutParams(ip);

            CoverView cover = new CoverView(this, dp(8));
            int[] pal = PALETTE[(i + 2) % PALETTE.length];
            cover.setData(titles[i], pal[0], pal[1]);
            cover.setLayoutParams(new LinearLayout.LayoutParams(dp(140), dp(140)));
            item.addView(cover);

            TextView title = text(titles[i], 14, WHITE, true);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tp.topMargin = dp(8);
            title.setLayoutParams(tp);
            item.addView(title);

            item.addView(text(subs[i], 12, GRAY, false));

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTrack(index % COUNT, true);
                }
            });
            row.addView(item);
        }

        hs.addView(row);
        return hs;
    }

    // ---------- Тренды: карточки с волнами ----------
    private View buildTracks() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        for (int i = 0; i < COUNT; i++) {
            final int index = i;
            RoundLayout card = new RoundLayout(this, dp(14), CARD);
            card.setPadding(dp(12), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cp.bottomMargin = dp(10);
            card.setLayoutParams(cp);

            CoverView cover = new CoverView(this, dp(8));
            cover.setData(T_TITLE[i], T_COLORS[i][0], T_COLORS[i][1]);
            cover.setLayoutParams(new LinearLayout.LayoutParams(dp(72), dp(72)));
            card.addView(cover);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            colp.leftMargin = dp(14);
            col.setLayoutParams(colp);

            col.addView(text(T_ARTIST[i], 12, GRAY, false));

            TextView title = text(T_TITLE[i], 16, WHITE, true);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            trackTitles[i] = title;
            col.addView(title);

            WaveformView wave = new WaveformView(this, i * 7 + 3);
            LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
            wp.topMargin = dp(6);
            wave.setLayoutParams(wp);
            waves[i] = wave;
            col.addView(wave);

            LinearLayout stats = new LinearLayout(this);
            stats.setOrientation(LinearLayout.HORIZONTAL);
            stats.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sp.topMargin = dp(4);
            stats.setLayoutParams(sp);

            IconView playIcon = new IconView(this, IconView.PLAY, GRAY);
            playIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(14), dp(14)));
            stats.addView(playIcon);
            TextView plays = text(T_PLAYS[i], 12, GRAY, false);
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pp.leftMargin = dp(4);
            pp.rightMargin = dp(16);
            plays.setLayoutParams(pp);
            stats.addView(plays);

            IconView heartIcon = new IconView(this, IconView.HEART, GRAY);
            heartIcon.setLayoutParams(new LinearLayout.LayoutParams(dp(14), dp(14)));
            stats.addView(heartIcon);
            TextView likes = text(T_LIKES[i], 12, GRAY, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.leftMargin = dp(4);
            likes.setLayoutParams(lp);
            stats.addView(likes);

            col.addView(stats);
            card.addView(col);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTrack(index, true);
                }
            });
            list.addView(card);
        }
        return list;
    }

    // ---------- Мини-плеер ----------
    private View buildMiniPlayer() {
        miniBox = new RoundLayout(this, dp(10), 0xFF3A2A20);
        miniBox.setOrientation(LinearLayout.VERTICAL);
        miniBox.setPadding(dp(8), dp(8), dp(8), dp(8));
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mp.setMargins(dp(8), dp(4), dp(8), dp(4));
        miniBox.setLayoutParams(mp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        miniCover = new CoverView(this, dp(6));
        miniCover.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        row.addView(miniCover);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tp.leftMargin = dp(10);
        texts.setLayoutParams(tp);
        miniTitle = text("", 14, WHITE, true);
        miniTitle.setSingleLine(true);
        miniTitle.setEllipsize(TextUtils.TruncateAt.END);
        miniArtist = text("", 12, GRAY, false);
        miniArtist.setSingleLine(true);
        miniArtist.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(miniTitle);
        texts.addView(miniArtist);
        row.addView(texts);

        miniHeart = new IconView(this, IconView.HEART, GRAY);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(dp(26), dp(26));
        hp.rightMargin = dp(14);
        miniHeart.setLayoutParams(hp);
        miniHeart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                liked[current] = !liked[current];
                updateHeart();
            }
        });
        row.addView(miniHeart);

        miniPlay = new IconView(this, IconView.PLAY, WHITE);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(30), dp(30));
        pp.rightMargin = dp(4);
        miniPlay.setLayoutParams(pp);
        miniPlay.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setPlaying(!playing);
            }
        });
        row.addView(miniPlay);

        miniBox.addView(row);

        miniProgress = new ProgressLine(this);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        pl.topMargin = dp(8);
        miniProgress.setLayoutParams(pl);
        miniBox.addView(miniProgress);

        return miniBox;
    }

        // ---------- Нижняя навигация ----------
    private View buildNav() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(BG);
        nav.setPadding(dp(8), dp(8), dp(8), dp(10));

        String[] labels = {"Главная", "Поиск", "Медиатека", "Создать"};
        int[] types = {IconView.HOME, IconView.SEARCH, IconView.LIBRARY, IconView.PLUS};
        navIcons = new IconView[labels.length];
        navLabels = new TextView[labels.length];

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            IconView icon = new IconView(this, types[i], GRAY);
            icon.setLayoutParams(new LinearLayout.LayoutParams(dp(26), dp(26)));
            item.addView(icon);

            TextView label = text(labels[i], 10, GRAY, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(3);
            label.setLayoutParams(lp);
            item.addView(label);

            item.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(index);
                }
            });
            navIcons[i] = icon;
            navLabels[i] = label;
            nav.addView(item);
        }

        selectTab(0);
        return nav;
    }

    private void selectTab(int selected) {
        for (int i = 0; i < navIcons.length; i++) {
            boolean on = (i == selected);
            navIcons[i].setColor(on ? WHITE : GRAY);
            navIcons[i].setFilled(on);
            navLabels[i].setTextColor(on ? WHITE : GRAY);
        }
    }

    // ---------- Логика плеера ----------
    private void selectTrack(int idx, boolean play) {
        current = idx;
        progress = 0f;

        miniCover.setData(T_TITLE[idx], T_COLORS[idx][0], T_COLORS[idx][1]);
        miniTitle.setText(T_TITLE[idx]);
        miniArtist.setText(T_ARTIST[idx]);
        miniBox.setFill(darken(T_COLORS[idx][0], 0.45f));
        updateHeart();

        for (int k = 0; k < COUNT; k++) {
            trackTitles[k].setTextColor(k == idx ? ORANGE : WHITE);
            waves[k].setProgress(0f);
        }

        setPlaying(play);
        applyProgress();
    }

    private void setPlaying(boolean value) {
        playing = value;
        miniPlay.setType(playing ? IconView.PAUSE : IconView.PLAY);
        handler.removeCallbacks(ticker);
        if (playing) {
            handler.postDelayed(ticker, 200);
        }
    }

    private void updateHeart() {
        boolean on = liked[current];
        miniHeart.setFilled(on);
        miniHeart.setColor(on ? GREEN : GRAY);
    }

    private void applyProgress() {
        miniProgress.setProgress(progress);
        waves[current].setProgress(progress);
    }

    private static int darken(int color, float f) {
        int r = (int) (((color >> 16) & 255) * f);
        int g = (int) (((color >> 8) & 255) * f);
        int b = (int) ((color & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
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
    // ---------- Контейнер со скруглёнными краями ----------
    static class RoundLayout extends LinearLayout {
        private final Path clip = new Path();
        private final float radius;

        RoundLayout(Context c, float radiusPx, int fill) {
            super(c);
            this.radius = radiusPx;
            setFill(fill);
        }

        void setFill(int color) {
            GradientDrawable g = new GradientDrawable();
            g.setColor(color);
            g.setCornerRadius(radius);
            setBackground(g);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            clip.reset();
            clip.addRoundRect(new RectF(0, 0, w, h), radius, radius, Path.Direction.CW);
        }

        @Override
        protected void dispatchDraw(Canvas canvas) {
            canvas.save();
            canvas.clipPath(clip);
            super.dispatchDraw(canvas);
            canvas.restore();
        }
    }

    // ---------- Обложка: градиент и первая буква ----------
    static class CoverView extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final float radius;
        private int c1 = 0xFF444444;
        private int c2 = 0xFF222222;
        private String letter = "";

        CoverView(Context c, float radiusPx) {
            super(c);
            this.radius = radiusPx;
            txt.setColor(0xDDFFFFFF);
            txt.setTypeface(Typeface.DEFAULT_BOLD);
            txt.setTextAlign(Paint.Align.CENTER);
        }

        void setData(String title, int a, int b) {
            letter = title.isEmpty() ? "" : title.substring(0, 1).toUpperCase();
            c1 = a;
            c2 = b;
            rebuild();
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            rebuild();
        }

        private void rebuild() {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            fill.setShader(new LinearGradient(0, 0, w, h, c1, c2, Shader.TileMode.CLAMP));
            txt.setTextSize(h * 0.42f);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, radius, radius, fill);
            Paint.FontMetrics fm = txt.getFontMetrics();
            float ty = h / 2f - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(letter, w / 2f, ty, txt);
        }
    }

    // ---------- Волна трека (как в SoundCloud) ----------
    static class WaveformView extends View {
        private final float[] bars = new float[56];
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float progress = 0f;

        WaveformView(Context c, int seed) {
            super(c);
            Random r = new Random(seed);
            float prev = 0.5f;
            for (int i = 0; i < bars.length; i++) {
                float v = 0.25f + r.nextFloat() * 0.75f;
                prev = prev * 0.45f + v * 0.55f;
                bars[i] = Math.min(1f, prev * 1.15f);
            }
        }

        void setProgress(float p) {
            progress = p;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            int n = bars.length;
            float slot = w / n;
            float bw = slot * 0.66f;
            float base = h * 0.68f;
            int played = (int) (progress * n);

            for (int i = 0; i < n; i++) {
                float x = i * slot + (slot - bw) / 2f;
                float bh = Math.max(base * 0.12f, bars[i] * base);
                boolean on = i < played;

                paint.setColor(on ? ORANGE : 0xFF8A8A8A);
                canvas.drawRect(x, base - bh, x + bw, base, paint);

                // Отражение под волной
                paint.setColor(on ? 0x55FF5500 : 0x33FFFFFF);
                canvas.drawRect(x, base + 1f, x + bw, base + 1f + bh * 0.35f, paint);
            }
        }
    }

    // ---------- Тонкая полоса прогресса ----------
    static class ProgressLine extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float progress = 0f;

        ProgressLine(Context c) {
            super(c);
        }

        void setProgress(float p) {
            progress = p;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            paint.setColor(0x40FFFFFF);
            canvas.drawRect(0, 0, w, h, paint);
            paint.setColor(WHITE);
            canvas.drawRect(0, 0, w * progress, h, paint);
        }
    }
    // ---------- Иконки, нарисованные кодом (без шрифтов и картинок) ----------
    static class IconView extends View {
        static final int HOME = 0;
        static final int SEARCH = 1;
        static final int LIBRARY = 2;
        static final int PLAY = 3;
        static final int PAUSE = 4;
        static final int HEART = 5;
        static final int PLUS = 6;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF r = new RectF();
        private int type;
        private int color;
        private boolean filled = false;

        IconView(Context c, int type, int color) {
            super(c);
            this.type = type;
            this.color = color;
        }

        void setType(int t) {
            type = t;
            invalidate();
        }

        void setColor(int c) {
            color = c;
            invalidate();
        }

        void setFilled(boolean f) {
            filled = f;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float s = Math.min(getWidth(), getHeight());
            if (s <= 0) {
                return;
            }
            canvas.save();
            canvas.translate((getWidth() - s) / 2f, (getHeight() - s) / 2f);
            canvas.scale(s / 24f, s / 24f);

            paint.setColor(color);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(filled ? 2.6f : 2f);
            Paint.Style style = filled ? Paint.Style.FILL : Paint.Style.STROKE;
            path.reset();

            switch (type) {
                case HOME:
                    path.moveTo(12, 3);
                    path.lineTo(21, 11);
                    path.lineTo(19, 11);
                    path.lineTo(19, 21);
                    path.lineTo(14, 21);
                    path.lineTo(14, 15);
                    path.lineTo(10, 15);
                    path.lineTo(10, 21);
                    path.lineTo(5, 21);
                    path.lineTo(5, 11);
                    path.lineTo(3, 11);
                    path.close();
                    paint.setStyle(style);
                    canvas.drawPath(path, paint);
                    break;
                case SEARCH:
                    paint.setStyle(Paint.Style.STROKE);
                    canvas.drawCircle(10, 10, 6.5f, paint);
                    canvas.drawLine(15, 15, 21, 21, paint);
                    break;
                case LIBRARY:
                    paint.setStyle(style);
                    r.set(4, 4, 7.5f, 20);
                    canvas.drawRoundRect(r, 1f, 1f, paint);
                    r.set(9.5f, 4, 13, 20);
                    canvas.drawRoundRect(r, 1f, 1f, paint);
                    r.set(15.5f, 6, 19, 20);
                    canvas.drawRoundRect(r, 1f, 1f, paint);
                    break;
                case PLAY:
                    path.moveTo(8, 5);
                    path.lineTo(19, 12);
                    path.lineTo(8, 19);
                    path.close();
                    paint.setStyle(Paint.Style.FILL);
                    canvas.drawPath(path, paint);
                    break;
                case PAUSE:
                    paint.setStyle(Paint.Style.FILL);
                    r.set(6, 5, 10, 19);
                    canvas.drawRoundRect(r, 1f, 1f, paint);
                    r.set(14, 5, 18, 19);
                    canvas.drawRoundRect(r, 1f, 1f, paint);
                    break;
                case HEART:
                    path.moveTo(12, 20.5f);
                    path.cubicTo(3, 14, 2.5f, 8, 6.5f, 5.8f);
                    path.cubicTo(9, 4.4f, 11.2f, 5.6f, 12, 7.4f);
                    path.cubicTo(12.8f, 5.6f, 15, 4.4f, 17.5f, 5.8f);
                    path.cubicTo(21.5f, 8, 21, 14, 12, 20.5f);
                    path.close();
                    paint.setStyle(style);
                    canvas.drawPath(path, paint);
                    break;
                case PLUS:
                    paint.setStyle(Paint.Style.STROKE);
                    canvas.drawLine(12, 5, 12, 19, paint);
                    canvas.drawLine(5, 12, 19, 12, paint);
                    break;
                default:
                    break;
            }
            canvas.restore();
        }
    }
}