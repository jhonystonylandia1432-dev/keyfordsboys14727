package com.example.keyboard;

import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Окно «External» поверх всех приложений.
 * Сейчас это только оболочка: заголовок, кнопки свернуть/закрыть и заготовка под подсказки.
 * Окно можно перетаскивать, сворачивать в кружок и раскрывать обратно.
 */
public class OverlayService extends Service {

    static final String ACTION_REFRESH = "com.example.keyboard.REFRESH";

    // Показывает экрану настроек, работает ли окно
    static boolean running = false;

    private WindowManager wm;
    private FrameLayout root;
    private WindowManager.LayoutParams lp;
    private boolean minimized;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        minimized = ExternalPrefs.getBool(this, ExternalPrefs.MINI, false);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (root == null) {
            createWindow();
        } else if (intent != null && ACTION_REFRESH.equals(intent.getAction())) {
            createWindow();
        }
        running = (root != null);
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        removeWindow();
        running = false;
        super.onDestroy();
    }

    // ---------- Создание окна ----------
    private void createWindow() {
        removeWindow();

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        lp = new WindowManager.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;

        // Начальное положение по настройке
        int size = ExternalPrefs.getInt(this, ExternalPrefs.SIZE, 1);
        int pos = ExternalPrefs.getInt(this, ExternalPrefs.POS, 0);
        int[] widths = {220, 280, 340};
        int[] heights = {110, 160, 220};
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int pw = dp(widths[size]);
        int ph = dp(heights[size]);
        lp.x = (dm.widthPixels - pw) / 2;
        if (pos == 0) {
            lp.y = dp(70);
        } else if (pos == 1) {
            lp.y = (dm.heightPixels - ph) / 2;
        } else {
            lp.y = dm.heightPixels - ph - dp(110);
        }

        FrameLayout container = new FrameLayout(this);
        float[] alphas = {0.65f, 0.82f, 1f};
        container.setAlpha(alphas[ExternalPrefs.getInt(this, ExternalPrefs.ALPHA, 1)]);
        container.addView(buildPanel(widths[size], heights[size]));
        container.addView(buildBubble());
        root = container;
        applyMinimized();

        try {
            wm.addView(root, lp);
        } catch (RuntimeException e) {
            // Нет разрешения «Поверх других приложений»
            root = null;
            running = false;
            stopSelf();
        }
    }

    private void removeWindow() {
        if (root != null) {
            try {
                wm.removeView(root);
            } catch (RuntimeException ignored) {
                // Окно уже удалено
            }
            root = null;
        }
    }

    // ---------- Развёрнутое окно ----------
    private View buildPanel(int widthDp, int minHeightDp) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(10), dp(12), dp(16));
        panel.setBackground(glassBackground(dp(26)));
        panel.setLayoutParams(new FrameLayout.LayoutParams(
                dp(widthDp), ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.setMinimumHeight(dp(minHeightDp));

        // Заголовок: за него окно перетаскивается
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("External", 17, 0xFFFFFFFF, true);
        title.setPadding(0, dp(8), 0, dp(8));
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        header.addView(circleButton("\u2212", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setMinimized(true);
            }
        }));
        header.addView(circleButton("\u2715", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopSelf();
            }
        }));
        header.setOnTouchListener(new DragListener(null));
        panel.addView(header);

        TextView body = text("Окно готово.\nЗдесь появятся подсказки.", 14, 0xFFC9B8FF, false);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = dp(12);
        body.setLayoutParams(bp);
        panel.addView(body);

        return panel;
    }

    // ---------- Свёрнутое окно (кружок) ----------
    private View buildBubble() {
        TextView bubble = text("E", 22, 0xFFFFFFFF, true);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF4A2A8F, 0xFF0E0818});
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(dp(1), 0x88FFFFFF);
        bubble.setBackground(g);
        bubble.setLayoutParams(new FrameLayout.LayoutParams(dp(54), dp(54)));
        bubble.setOnTouchListener(new DragListener(new Runnable() {
            @Override
            public void run() {
                setMinimized(false);
            }
        }));
        return bubble;
    }

    private void setMinimized(boolean value) {
        minimized = value;
        applyMinimized();
        if (root != null) {
            try {
                wm.updateViewLayout(root, lp);
            } catch (RuntimeException ignored) {
                // Окно уже закрыто
            }
        }
    }

    private void applyMinimized() {
        if (root == null) {
            return;
        }
        root.getChildAt(0).setVisibility(minimized ? View.GONE : View.VISIBLE);
        root.getChildAt(1).setVisibility(minimized ? View.VISIBLE : View.GONE);
    }

    // ---------- Перетаскивание (и нажатие, если палец не двигался) ----------
    private class DragListener implements View.OnTouchListener {
        private final Runnable onTap;
        private int startX;
        private int startY;
        private float downX;
        private float downY;
        private boolean moved;

        DragListener(Runnable onTap) {
            this.onTap = onTap;
        }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = lp.x;
                    startY = lp.y;
                    downX = e.getRawX();
                    downY = e.getRawY();
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downX;
                    float dy = e.getRawY() - downY;
                    if (!moved && (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6))) {
                        moved = true;
                    }
                    if (moved && root != null) {
                        lp.x = startX + (int) dx;
                        lp.y = startY + (int) dy;
                        try {
                            wm.updateViewLayout(root, lp);
                        } catch (RuntimeException ignored) {
                            // Окно уже закрыто
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved && onTap != null) {
                        onTap.run();
                    }
                    return true;
                default:
                    return true;
            }
        }
    }

    // ---------- Помощники ----------
    private Drawable glassBackground(float r) {
        GradientDrawable base = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xF04A2A8F, 0xF20E0818});
        base.setCornerRadius(r);

        GradientDrawable shine = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x40FFFFFF, 0x00FFFFFF, 0x00FFFFFF});
        shine.setCornerRadius(r);

        GradientDrawable edge = new GradientDrawable();
        edge.setColor(0x00000000);
        edge.setCornerRadius(r);
        edge.setStroke(dp(1), 0x66FFFFFF);

        return new LayerDrawable(new Drawable[]{base, shine, edge});
    }

    private TextView circleButton(String label, View.OnClickListener listener) {
        TextView b = text(label, 16, 0xFFFFFFFF, true);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0x33FFFFFF);
        g.setStroke(dp(1), 0x44FFFFFF);
        b.setBackground(g);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(dp(34), dp(34));
        lp2.leftMargin = dp(8);
        b.setLayoutParams(lp2);
        b.setOnClickListener(listener);
        return b;
    }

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