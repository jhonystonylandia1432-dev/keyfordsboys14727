package com.example.keyboard;

import android.app.Service;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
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
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public class OverlayService extends Service {

    static final String ACTION_REFRESH = "com.example.keyboard.REFRESH";
    static boolean running = false;

    private WindowManager wm;
    private FrameLayout root;
    private WindowManager.LayoutParams lp;
    private boolean minimized;

    // --- состояние шахматной логики (внутренние обозначения) ---
    private boolean boardScan = false;
    private final String[][] board = new String[8][8]; // [col][row], 0 — светлые снизу
    private final StringBuilder log = new StringBuilder();

    private TextView logView;
    private View boardFrame;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        minimized = ExternalPrefs.getBool(this, ExternalPrefs.MINI, false);
        initBoard();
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

    // ---------- Начальная расстановка (внутренние обозначения) ----------
    private void initBoard() {
        String[] back = {"R","N","B","Q","K","B","N","R"};
        for (int col = 0; col < 8; col++) {
            board[col][0] = back[col].toUpperCase(); // светлые
            board[col][1] = "P";
            board[col][6] = "p";
            board[col][7] = back[col].toLowerCase(); // тёмные
        }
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

        int size = ExternalPrefs.getInt(this, ExternalPrefs.SIZE, 1);
        int pos = ExternalPrefs.getInt(this, ExternalPrefs.POS, 0);
        int[] widths = {220, 280, 340};
        int[] heights = {110, 160, 220};
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int pw = dp(widths[size]);
        int ph = dp(heights[size]);
        lp.x = (dm.widthPixels - pw) / 2;
        if (pos == 0) lp.y = dp(70);
        else if (pos == 1) lp.y = (dm.heightPixels - ph) / 2;
        else lp.y = dm.heightPixels - ph - dp(110);

        FrameLayout container = new FrameLayout(this);
        float[] alphas = {0.65f, 0.82f, 1f};
        container.setAlpha(alphas[ExternalPrefs.getInt(this, ExternalPrefs.ALPHA, 1)]);

        container.addView(buildPanel(widths[size], heights[size]));
        container.addView(buildBubble());

        boardFrame = buildBoardFrame();
        boardFrame.setVisibility(boardScan ? View.VISIBLE : View.GONE);
        container.addView(boardFrame);

        root = container;
        applyMinimized();

        try {
            wm.addView(root, lp);
        } catch (RuntimeException e) {
            root = null;
            running = false;
            stopSelf();
        }
    }

    private void removeWindow() {
        if (root != null) {
            try { wm.removeView(root); } catch (RuntimeException ignored) {}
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

        // Заголовок
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("External", 17, 0xFFFFFFFF, true);
        title.setPadding(0, dp(8), 0, dp(8));
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        header.addView(circleButton("\u2212", v -> setMinimized(true)));
        header.addView(circleButton("\u2715", v -> stopSelf()));
        header.setOnTouchListener(new DragListener(null));
        panel.addView(header);

        // Переключатель обводки доски — ВНУТРИ оверлея
        LinearLayout scanRow = new LinearLayout(this);
        scanRow.setOrientation(LinearLayout.HORIZONTAL);
        scanRow.setGravity(Gravity.CENTER_VERTICAL);
        scanRow.setPadding(0, dp(6), 0, dp(2));

        TextView scanLabel = text("Обводка доски", 14, 0xFFE6DDFF, true);
        scanLabel.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        scanRow.addView(scanLabel);

        Switch scanSwitch = new Switch(this);
        scanSwitch.setChecked(boardScan);
        scanSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                boardScan = isChecked;
                if (boardFrame != null) {
                    boardFrame.setVisibility(boardScan ? View.VISIBLE : View.GONE);
                }
                appendLog(boardScan ? "Обводка: вкл" : "Обводка: выкл");
            }
        });
        scanRow.addView(scanSwitch);
        panel.addView(scanRow);

        // Тело / лог
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(120));
        slp.topMargin = dp(6);
        scroll.setLayoutParams(slp);

        logView = text(log.length() == 0
                ? "Лог ходов.\nВключите обводку и начните партию."
                : log.toString(), 13, 0xFFC9B8FF, false);
        logView.setPadding(0, dp(4), 0, dp(4));
        scroll.addView(logView);
        panel.addView(scroll);

        return panel;
    }

    private void appendLog(String s) {
        if (log.length() > 0) log.append('\n');
        log.append(s);
        if (log.length() > 3000) log.delete(0, log.length() - 3000);
        if (logView != null) logView.setText(log.toString());
    }

    // ---------- Свёрнутое окно ----------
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
            @Override public void run() { setMinimized(false); }
        }));
        return bubble;
    }

    private void setMinimized(boolean value) {
        minimized = value;
        applyMinimized();
        if (root != null) {
            try { wm.updateViewLayout(root, lp); } catch (RuntimeException ignored) {}
        }
    }

    private void applyMinimized() {
        if (root == null) return;
        root.getChildAt(0).setVisibility(minimized ? View.GONE : View.VISIBLE);
        root.getChildAt(1).setVisibility(minimized ? View.VISIBLE : View.GONE);
    }

    // ---------- Обводка доски ----------
    private View buildBoardFrame() {
        final RectF rect = BoardScanner.boardRect(this);
        View v = new View(this) {
            @Override
            protected void onDraw(Canvas canvas) {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(3));
                p.setColor(0x99B388FF);
                canvas.drawRoundRect(rect, dp(14), dp(14), p);

                Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
                line.setStyle(Paint.Style.STROKE);
                line.setStrokeWidth(dp(1));
                line.setColor(0x55FFFFFF);
                for (int i = 1; i < 8; i++) {
                    RectF r = BoardScanner.cellRect(OverlayService.this, i, 0);
                    canvas.drawLine(r.left, rect.top, r.left, rect.bottom, line);
                    RectF rr = BoardScanner.cellRect(OverlayService.this, 0, i);
                    canvas.drawLine(rect.left, rr.bottom, rect.right, rr.bottom, line);
                }
            }
        };
        v.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        v.setClickable(false);
        v.setFocusable(false);
        return v;
    }

    // ---------- Перетаскивание ----------
    private class DragListener implements View.OnTouchListener {
        private final Runnable onTap;
        private int startX, startY;
        private float downX, downY;
        private boolean moved;

        DragListener(Runnable onTap) { this.onTap = onTap; }

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    startX = lp.x; startY = lp.y;
                    downX = e.getRawX(); downY = e.getRawY();
                    moved = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downX;
                    float dy = e.getRawY() - downY;
                    if (!moved && (Math.abs(dx) > dp(6) || Math.abs(dy) > dp(6))) moved = true;
                    if (moved && root != null) {
                        lp.x = startX + (int) dx;
                        lp.y = startY + (int) dy;
                        try { wm.updateViewLayout(root, lp); } catch (RuntimeException ignored) {}
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved && onTap != null) onTap.run();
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
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }
}