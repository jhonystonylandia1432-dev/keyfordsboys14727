package com.example.keyboard;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/**
 * Общий «жидкий стеклянный» стиль для всех экранов.
 * Включается и выключается одним переключателем (isOn / setOn).
 */
final class GlassKit {

    private GlassKit() {
    }

    private static final String FILE = "glass";
    private static final String KEY = "on";

    static boolean isOn(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(KEY, true);
    }

    static void setOn(Context c, boolean on) {
        c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply();
    }

    // Подготовка окна: при включённом стекле ставим красочный фон, иначе обычный
    static void applyWindow(Activity a, int flatColor) {
        Window w = a.getWindow();
        if (isOn(a)) {
            ensure();
            w.setBackgroundDrawable(new BackdropDrawable());
            w.setStatusBarColor(0);
            w.setNavigationBarColor(0);
        } else {
            w.setStatusBarColor(flatColor);
            w.setNavigationBarColor(flatColor);
        }
    }

    // Тонкая линия между строками внутри стеклянной панели
    static View divider(Context c) {
        float d = c.getResources().getDisplayMetrics().density;
        View v = new View(c);
        v.setBackgroundColor(0x26FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) (d * 0.5f)));
        lp.setMargins((int) (20 * d), 0, (int) (20 * d), 0);
        v.setLayoutParams(lp);
        return v;
    }

    // ---------- Фон: красочные волны + размытая копия для стекла ----------
    private static Bitmap sharp;
    private static Bitmap blurred;

    static synchronized void ensure() {
        if (sharp != null) {
            return;
        }
        final int w = 360;
        final int h = 720;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF070C16);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        blob(c, p, w * 0.85f, h * 0.14f, w * 0.80f, 0xFF8FD3E8, 0.95f);
        blob(c, p, w * 0.10f, h * 0.32f, w * 0.70f, 0xFF2E8FA8, 0.90f);
        blob(c, p, w * 0.75f, h * 0.55f, w * 0.85f, 0xFF5A3FB8, 0.85f);
        blob(c, p, w * 0.15f, h * 0.80f, w * 0.80f, 0xFF1D6E8F, 0.90f);
        blob(c, p, w * 0.95f, h * 0.95f, w * 0.65f, 0xFFB04FD0, 0.65f);
        blob(c, p, w * 0.50f, h * 0.40f, w * 0.45f, 0xFFBFE9F5, 0.45f);

        // Волнистые полосы (чёткие линии, которые стекло потом «размывает»)
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for (int k = 0; k < 9; k++) {
            float y0 = h * (0.04f + 0.115f * k);
            float amp = 22f + (k % 3) * 10f;
            float phase = k * 0.9f;
            Path path = new Path();
            for (int i = 0; i <= 48; i++) {
                float x = w * i / 48f;
                float y = y0 + amp * (float) Math.sin(i / 48f * 6.2832f * 1.3f + phase);
                if (i == 0) {
                    path.moveTo(x, y);
                } else {
                    path.lineTo(x, y);
                }
            }
            p.setStrokeWidth(6f + (k % 4) * 5f);
            p.setColor(k % 2 == 0 ? 0x66D6F3FF : 0x5532A6C8);
            c.drawPath(path, p);
        }

        sharp = b;
        Bitmap small = Bitmap.createScaledBitmap(b, w / 12, h / 12, true);
        blurred = Bitmap.createScaledBitmap(small, w / 4, h / 4, true);
    }

    private static void blob(Canvas c, Paint p, float cx, float cy, float r,
                             int color, float alpha) {
        int rgb = color & 0x00FFFFFF;
        int start = rgb | (((int) (alpha * 255)) << 24);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, r, start, rgb, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
    }

    // Фон окна
    static class BackdropDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);

        @Override
        public void draw(Canvas canvas) {
            ensure();
            canvas.drawBitmap(sharp, null, getBounds(), paint);
            // Лёгкое затемнение, чтобы текст вне стекла читался
            canvas.drawColor(0x4D000000);
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    // ScrollView, который перерисовывает стекло при прокрутке
    // (чтобы преломление фона двигалось правильно)
    static class GlassScrollView extends ScrollView {
        GlassScrollView(Context c) {
            super(c);
        }

        @Override
        protected void onScrollChanged(int l, int t, int oldl, int oldt) {
            super.onScrollChanged(l, t, oldl, oldt);
            invalidateGlass(this);
        }

        private static void invalidateGlass(View v) {
            if (v instanceof GlassPanel) {
                v.invalidate();
            }
            if (v instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) v;
                for (int i = 0; i < g.getChildCount(); i++) {
                    invalidateGlass(g.getChildAt(i));
                }
            }
        }
    }

    // ---------- Стеклянная панель ----------
    static class GlassPanel extends LinearLayout {

        private static final int[] RIM_COLORS = {
                0x33FFFFFF, 0x1AFFFFFF, 0x4DFFFFFF, 0x1AFFFFFF, 0x66FFFFFF,
                0xF2FFFFFF, 0x80FFFFFF, 0x26FFFFFF, 0x33FFFFFF};
        private static final float[] RIM_POS = {
                0f, 0.12f, 0.25f, 0.38f, 0.50f, 0.625f, 0.75f, 0.88f, 1f};

        private final float radius;
        private final float density;
        private final Path path = new Path();
        private final Path rimPath = new Path();
        private final RectF rect = new RectF();
        private final RectF rimRect = new RectF();
        private final RectF specRect = new RectF();
        private final RectF dst = new RectF();
        private final int[] loc = new int[2];

        private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
        private final Paint tint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bottom = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fringeCyan = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fringeMagenta = new Paint(Paint.ANTI_ALIAS_FLAG);

        GlassPanel(Context c, float radiusPx) {
            super(c);
            ensure();
            this.radius = radiusPx;
            this.density = c.getResources().getDisplayMetrics().density;
            setOrientation(VERTICAL);
            setWillNotDraw(false);

            // Преломление: фон чуть насыщеннее
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(1.35f);
            bmpPaint.setColorFilter(new ColorMatrixColorFilter(cm));

            spec.setColor(0x38FFFFFF);

            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(1.6f * density);

            fringeCyan.setStyle(Paint.Style.STROKE);
            fringeCyan.setStrokeWidth(1.1f * density);
            fringeCyan.setColor(0x4D00E5FF);

            fringeMagenta.setStyle(Paint.Style.STROKE);
            fringeMagenta.setStrokeWidth(1.1f * density);
            fringeMagenta.setColor(0x4DFF3DA8);
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);

            rect.set(0, 0, w, h);
            path.reset();
            path.addRoundRect(rect, radius, radius, Path.Direction.CW);

            float inset = 0.8f * density;
            rimRect.set(inset, inset, w - inset, h - inset);
            rimPath.reset();
            rimPath.addRoundRect(rimRect, radius - inset, radius - inset, Path.Direction.CW);

            tint.setShader(new LinearGradient(0, 0, 0, h,
                    0x8C0E1A2B, 0xB3060B14, Shader.TileMode.CLAMP));
            glow.setShader(new RadialGradient(w * 0.12f, 0f, Math.max(w, h) * 0.6f,
                    0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            sheen.setShader(new LinearGradient(0, 0, 0, h * 0.45f,
                    0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            bottom.setShader(new LinearGradient(0, h, 0, h * 0.7f,
                    0x24A8E6FF, 0x00A8E6FF, Shader.TileMode.CLAMP));
            rim.setShader(new SweepGradient(w / 2f, h / 2f, RIM_COLORS, RIM_POS));

            specRect.set(w * 0.07f, 5 * density, w * 0.36f, 9 * density);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }

            c.save();
            c.clipPath(path);

            // 1. Размытый и «преломлённый» фон позади панели
            View root = getRootView();
            int rw = root.getWidth();
            int rh = root.getHeight();
            if (blurred != null && rw > 0 && rh > 0) {
                getLocationInWindow(loc);
                dst.set(-loc[0], -loc[1], rw - loc[0], rh - loc[1]);
                c.save();
                c.scale(1.10f, 1.10f, w / 2f, h / 2f);
                c.drawBitmap(blurred, null, dst, bmpPaint);
                c.restore();
            }

            // 2. Тёмная стеклянная тонировка, свечение, блики
            c.drawRect(rect, tint);
            c.drawRect(rect, glow);
            c.drawRect(rect, sheen);
            c.drawRect(rect, bottom);
            if (h > 40 * density) {
                c.drawRoundRect(specRect, 4 * density, 4 * density, spec);
            }
            c.restore();

            // 3. Цветная кайма по краям и яркая кромка (как на стекле)
            c.save();
            c.translate(-1.2f * density, 0);
            c.drawPath(rimPath, fringeCyan);
            c.restore();
            c.save();
            c.translate(1.2f * density, 0);
            c.drawPath(rimPath, fringeMagenta);
            c.restore();
            c.drawPath(rimPath, rim);
        }

        // Содержимое не выходит за скруглённые края панели
        @Override
        protected void dispatchDraw(Canvas canvas) {
            canvas.save();
            canvas.clipPath(path);
            super.dispatchDraw(canvas);
            canvas.restore();
        }
    }
}