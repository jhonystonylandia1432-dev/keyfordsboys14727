package com.example.keyboard;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/**
 * Общий «жидкий стеклянный» стиль для всех экранов.
 * Включается и выключается одним переключателем (isOn / setOn).
 *
 * Включено: за приложением видны обои рабочего стола (с лёгким затемнением),
 * а панели — прозрачное стекло с волнами, которые двигаются при прокрутке и касании.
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

    // ---------- Общее состояние «жидкости» ----------
    static float phase = 0f;       // фаза волн (двигается при прокрутке)
    static float energy = 0f;      // 0..1 — сила движения
    static float touchX = 0f;      // место касания в координатах окна
    static float touchY = 0f;
    static float rippleAge = 99f;  // секунды с момента касания (99 = нет ряби)

    // Подготовка окна
    static void applyWindow(Activity a, int flatColor) {
        Window w = a.getWindow();
        if (isOn(a)) {
            // Показываем обои рабочего стола под приложением
            w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            w.setFormat(PixelFormat.TRANSLUCENT);
            // Полупрозрачное затемнение поверх обоев, чтобы текст читался
            w.setBackgroundDrawable(new ColorDrawable(0x66000000));
            w.setStatusBarColor(0);
            w.setNavigationBarColor(0);
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    w.setBackgroundBlurRadius(24);
                } catch (RuntimeException ignored) {
                    // Размытие не поддерживается — просто пропускаем
                }
            }
        } else {
            w.setBackgroundDrawable(new ColorDrawable(flatColor));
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

    // ---------- ScrollView, который «оживляет» стекло ----------
    static class GlassScrollView extends ScrollView {

        private boolean running;
        private long last;
        private final int[] loc = new int[2];
        private final Runnable tick = new Runnable() {
            @Override
            public void run() {
                step();
            }
        };

        GlassScrollView(Context c) {
            super(c);
        }

        // Прокрутка: волны бегут в сторону прокрутки
        @Override
        protected void onScrollChanged(int l, int t, int oldl, int oldt) {
            super.onScrollChanged(l, t, oldl, oldt);
            float d = getResources().getDisplayMetrics().density;
            float dy = t - oldt;
            energy = Math.min(1f, energy + Math.abs(dy) / (50f * d));
            phase += dy / (40f * d);
            kick();
        }

        // Касание: по стеклу расходится рябь
        @Override
        public boolean dispatchTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                getLocationInWindow(loc);
                touchX = loc[0] + e.getX();
                touchY = loc[1] + e.getY();
                rippleAge = 0f;
                energy = Math.max(energy, 0.8f);
                kick();
            } else if (a == MotionEvent.ACTION_MOVE) {
                energy = Math.max(energy, 0.35f);
                kick();
            }
            return super.dispatchTouchEvent(e);
        }

        @Override
        protected void onDetachedFromWindow() {
            removeCallbacks(tick);
            running = false;
            super.onDetachedFromWindow();
        }

        private void kick() {
            if (!running) {
                running = true;
                last = System.nanoTime();
                postOnAnimation(tick);
            }
        }

        private void step() {
            long now = System.nanoTime();
            float dt = Math.min(0.05f, (now - last) / 1000000000f);
            last = now;

            energy *= (float) Math.exp(-dt * 2.4f);
            phase += dt * (0.8f + energy * 9f);
            if (rippleAge < 5f) {
                rippleAge += dt;
            }

            invalidateGlass(this);

            if (energy > 0.02f || rippleAge < 1.2f) {
                postOnAnimation(tick);
            } else {
                running = false;
            }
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
        private final Path ribbon = new Path();
        private final RectF rect = new RectF();
        private final RectF rimRect = new RectF();
        private final RectF specRect = new RectF();
        private final int[] loc = new int[2];

        private final Paint tint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bottom = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint spec = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fringeCyan = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fringeMagenta = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wave1 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wave2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint wave3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final float glintW;

        GlassPanel(Context c, float radiusPx) {
            super(c);
            this.radius = radiusPx;
            this.density = c.getResources().getDisplayMetrics().density;
            this.glintW = 110f * density;
            setOrientation(VERTICAL);
            setWillNotDraw(false);

            spec.setColor(0x38FFFFFF);

            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(1.6f * density);

            fringeCyan.setStyle(Paint.Style.STROKE);
            fringeCyan.setStrokeWidth(1.1f * density);
            fringeCyan.setColor(0x4D00E5FF);

            fringeMagenta.setStyle(Paint.Style.STROKE);
            fringeMagenta.setStrokeWidth(1.1f * density);
            fringeMagenta.setColor(0x4DFF3DA8);

            wave1.setStyle(Paint.Style.FILL);
            wave1.setColor(0xFFFFFFFF);
            wave2.setStyle(Paint.Style.FILL);
            wave2.setColor(0xFF8FE3FF);
            wave3.setStyle(Paint.Style.FILL);
            wave3.setColor(0xFFB78CFF);

            glint.setShader(new LinearGradient(0, 0, glintW, 0,
                    new int[]{0x00FFFFFF, 0x40FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));

            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(3f * density);
            ring.setColor(0xFFFFFFFF);
            disc.setStyle(Paint.Style.FILL);
            disc.setColor(0xFFFFFFFF);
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

            // Прозрачная тонировка: обои остаются видны сквозь стекло
            tint.setShader(new LinearGradient(0, 0, 0, h,
                    0x6A140E2A, 0x8F07040F, Shader.TileMode.CLAMP));
            glow.setShader(new RadialGradient(w * 0.12f, 0f, Math.max(w, h) * 0.6f,
                    0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            sheen.setShader(new LinearGradient(0, 0, 0, h * 0.45f,
                    0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            bottom.setShader(new LinearGradient(0, h, 0, h * 0.7f,
                    0x24A8E6FF, 0x00A8E6FF, Shader.TileMode.CLAMP));
            rim.setShader(new SweepGradient(w / 2f, h / 2f, RIM_COLORS, RIM_POS));

            specRect.set(w * 0.07f, 5 * density, w * 0.36f, 9 * density);
        }

        // Прозрачность волн растёт вместе с движением
        private int boost(int base) {
            return Math.min(255, (int) (base * (1f + energy * 1.6f)));
        }

        // Одна «лента» воды: область между двумя волнистыми линиями
        private void drawRibbon(Canvas c, float w, float base, float thick,
                                float waves, float ph, float amp, Paint p) {
            ribbon.reset();
            int n = Math.max(10, (int) (w / (12f * density)));
            double twoPi = 6.2831853;
            for (int i = 0; i <= n; i++) {
                float u = i / (float) n;
                float y = base + amp * (float) Math.sin(u * waves * twoPi + ph);
                if (i == 0) {
                    ribbon.moveTo(0, y);
                } else {
                    ribbon.lineTo(w * u, y);
                }
            }
            for (int i = n; i >= 0; i--) {
                float u = i / (float) n;
                float y = base + thick
                        + amp * 0.8f * (float) Math.sin(u * waves * 0.8 * twoPi + ph * 1.25f + 1.7f);
                ribbon.lineTo(w * u, y);
            }
            ribbon.close();
            c.drawPath(ribbon, p);
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) {
                return;
            }
            getLocationInWindow(loc);

            c.save();
            c.clipPath(path);

            // 1. Прозрачное тёмное стекло, свечение и блики
            c.drawRect(rect, tint);
            c.drawRect(rect, glow);
            c.drawRect(rect, sheen);
            c.drawRect(rect, bottom);

            // 2. Жидкие волны (двигаются при прокрутке и касании)
            float amp = (3f + energy * 9f) * density;
            float ph = phase + loc[1] / (90f * density);
            wave1.setAlpha(boost(22));
            wave2.setAlpha(boost(30));
            wave3.setAlpha(boost(34));
            drawRibbon(c, w, h * 0.22f, h * 0.30f, 1.2f, ph, amp, wave1);
            drawRibbon(c, w, h * 0.52f, h * 0.34f, 1.7f, ph * 1.3f + 1.1f, amp * 0.9f, wave2);
            drawRibbon(c, w, h * 0.76f, h * 0.28f, 1.0f, ph * 0.8f + 2.3f, amp * 1.1f, wave3);

            // 3. Бегущий блик
            float span = w + 2f * glintW;
            float t = (phase * 28f * density) % span;
            if (t < 0) {
                t += span;
            }
            c.save();
            c.translate(t - glintW, 0);
            c.skew(-0.25f, 0f);
            c.drawRect(0, 0, glintW, h, glint);
            c.restore();

            // 4. Рябь от касания
            if (rippleAge < 1.2f) {
                float cx = touchX - loc[0];
                float cy = touchY - loc[1];
                float fade = 1f - rippleAge / 1.2f;
                float r = rippleAge * 520f * density;
                ring.setAlpha((int) (fade * 115));
                c.drawCircle(cx, cy, r, ring);
                ring.setAlpha((int) (fade * 60));
                c.drawCircle(cx, cy, r * 0.72f, ring);
                disc.setAlpha((int) (fade * 26));
                c.drawCircle(cx, cy, r * 0.9f, disc);
            }

            // 5. Блик-«пузырь» сверху
            if (h > 40 * density) {
                c.drawRoundRect(specRect, 4 * density, 4 * density, spec);
            }
            c.restore();

            // 6. Яркая кромка и цветная кайма по краям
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