package app.jumpjump.extension;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.Locale;

@SuppressWarnings("unused")
public final class StartupProgressHud {

    private static final String TAG = "JJ_HUD";
    private static final String HUD_TAG = "jj_startup_progress_hud";
    private static final long SAFETY_TIMEOUT_MS = 35000L;

    private static final int COL_BG = 0xE60C1018;
    private static final int COL_BORDER = 0xFF222B3E;
    private static final int COL_TEXT = 0xFFE2E8F0;
    private static final int COL_TIMER = 0xFF64748B;
    private static final int COL_TRACK = 0xFF1B2333;
    private static final int COL_CYAN = 0xFF38BDF8;
    private static final int COL_BLUE = 0xFF4F7CFF;
    private static final int COL_READY = 0xFF34D399;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean homeReached = false;
    private static volatile boolean suspended = false;
    private static volatile int currentStage = 1;
    private static volatile long startElapsedMs = 0L;

    private static WeakReference<View> hudRef = null;
    private static WeakReference<TextView> labelRef = null;
    private static WeakReference<TextView> timerRef = null;
    private static WeakReference<View> dotRef = null;
    private static WeakReference<View> barFillRef = null;
    private static WeakReference<Context> ctxRef = null;
    private static int trackWidthPx = 0;

    private static final Runnable TICK_RUNNABLE = new Runnable() {
        @Override
        public void run() {
            if (homeReached) {
                return;
            }
            long elapsed = SystemClock.elapsedRealtime() - startElapsedMs;
            if (elapsed >= SAFETY_TIMEOUT_MS) {
                markHomeReached();
                return;
            }
            TextView tv = (timerRef != null) ? timerRef.get() : null;
            if (tv != null) {
                tv.setText(String.format(Locale.US, "%.1fs", elapsed / 1000.0));
            }
            MAIN.postDelayed(this, 100L);
        }
    };

    private StartupProgressHud() {
    }

    public static void attach(final Activity activity) {
        if (activity == null || homeReached) {
            return;
        }
        if (startElapsedMs == 0L) {
            startElapsedMs = SystemClock.elapsedRealtime();
        }
        ctxRef = new WeakReference<Context>(activity.getApplicationContext());
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        View decor = window.getDecorView();
        if (decor == null) {
            return;
        }
        decor.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (homeReached || activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    ViewGroup content = activity.findViewById(android.R.id.content);
                    if (content == null || content.findViewWithTag(HUD_TAG) != null) {
                        return;
                    }
                    String lang = currentLang(activity);
                    boolean isRtl = "fa".equals(lang) || "ar".equals(lang);

                    LinearLayout hud = new LinearLayout(activity);
                    hud.setTag(HUD_TAG);
                    hud.setOrientation(LinearLayout.VERTICAL);
                    if (isRtl) {
                        hud.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                    }
                    hud.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(COL_BG);
                    bg.setCornerRadius(dp(activity, 16));
                    bg.setStroke(dp(activity, 1), COL_BORDER);
                    hud.setBackground(bg);

                    LinearLayout topRow = new LinearLayout(activity);
                    topRow.setOrientation(LinearLayout.HORIZONTAL);
                    topRow.setGravity(Gravity.CENTER_VERTICAL);

                    View dot = new View(activity);
                    GradientDrawable dotBg = new GradientDrawable();
                    dotBg.setShape(GradientDrawable.OVAL);
                    dotBg.setColor(COL_CYAN);
                    dot.setBackground(dotBg);
                    LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(activity, 7), dp(activity, 7));
                    dotLp.setMarginEnd(dp(activity, 8));
                    topRow.addView(dot, dotLp);

                    TextView label = new TextView(activity);
                    label.setText(stageLabel(lang, currentStage));
                    label.setTextColor(COL_TEXT);
                    label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                    label.setTypeface(Typeface.DEFAULT_BOLD);
                    label.setSingleLine(true);
                    topRow.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    TextView timer = new TextView(activity);
                    timer.setText("0.0s");
                    timer.setTextColor(COL_TIMER);
                    timer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                    timer.setTypeface(Typeface.MONOSPACE);
                    LinearLayout.LayoutParams timerLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    timerLp.setMarginStart(dp(activity, 10));
                    topRow.addView(timer, timerLp);

                    hud.addView(topRow, new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                    int totalW = dp(activity, 240);
                    trackWidthPx = totalW - dp(activity, 28);
                    FrameLayout track = new FrameLayout(activity);
                    GradientDrawable trackBg = new GradientDrawable();
                    trackBg.setColor(COL_TRACK);
                    trackBg.setCornerRadius(dp(activity, 999));
                    track.setBackground(trackBg);
                    LinearLayout.LayoutParams trackLp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 3));
                    trackLp.topMargin = dp(activity, 8);

                    View fill = new View(activity);
                    GradientDrawable fillBg = new GradientDrawable(
                            GradientDrawable.Orientation.LEFT_RIGHT,
                            new int[]{COL_CYAN, COL_BLUE}
                    );
                    fillBg.setCornerRadius(dp(activity, 999));
                    fill.setBackground(fillBg);
                    int initW = Math.max(dp(activity, 16), (int) (trackWidthPx * stageFraction(currentStage)));
                    track.addView(fill, new FrameLayout.LayoutParams(initW, ViewGroup.LayoutParams.MATCH_PARENT));

                    hud.addView(track, trackLp);

                    int navH = sysDimen(activity, "navigation_bar_height", 20);
                    FrameLayout.LayoutParams hudLp = new FrameLayout.LayoutParams(
                            totalW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
                    hudLp.bottomMargin = navH + dp(activity, 54);
                    if (suspended) {
                        hud.setVisibility(View.GONE);
                    }
                    content.addView(hud, hudLp);
                    hud.bringToFront();

                    hudRef = new WeakReference<View>(hud);
                    labelRef = new WeakReference<TextView>(label);
                    timerRef = new WeakReference<TextView>(timer);
                    dotRef = new WeakReference<View>(dot);
                    barFillRef = new WeakReference<View>(fill);

                    MAIN.removeCallbacks(TICK_RUNNABLE);
                    MAIN.post(TICK_RUNNABLE);
                    Log.i(TAG, "Attached live startup HUD (stage=" + currentStage + ")");
                } catch (Throwable t) {
                    Log.e(TAG, "attach error", t);
                }
            }
        });
    }

    public static void onApiProbeStart() {
        onStage(2);
    }

    public static void onApiProbeDone() {
        onStage(3);
    }

    public static void onCatalogLoaded() {
        onStage(4);
    }

    public static void onStage(final int stage) {
        if (homeReached || stage <= currentStage) {
            return;
        }
        currentStage = stage;
        Log.i(TAG, "Startup stage -> " + stage);
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Context ctx = (ctxRef != null) ? ctxRef.get() : null;
                    String lang = currentLang(ctx);
                    TextView label = (labelRef != null) ? labelRef.get() : null;
                    if (label != null) {
                        label.setText(stageLabel(lang, currentStage));
                    }
                    View fill = (barFillRef != null) ? barFillRef.get() : null;
                    if (fill != null && trackWidthPx > 0) {
                        ViewGroup.LayoutParams lp = fill.getLayoutParams();
                        lp.width = Math.max(16, (int) (trackWidthPx * stageFraction(currentStage)));
                        fill.setLayoutParams(lp);
                    }
                    if (currentStage >= 4) {
                        View dot = (dotRef != null) ? dotRef.get() : null;
                        if (dot != null) {
                            GradientDrawable bg = new GradientDrawable();
                            bg.setShape(GradientDrawable.OVAL);
                            bg.setColor(COL_READY);
                            dot.setBackground(bg);
                        }
                        MAIN.postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                markHomeReached();
                            }
                        }, 450L);
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    public static void setSuspended(final boolean isSuspended) {
        suspended = isSuspended;
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                View hud = (hudRef != null) ? hudRef.get() : null;
                if (hud == null) {
                    return;
                }
                if (homeReached || isSuspended) {
                    hud.setVisibility(View.GONE);
                } else {
                    hud.setVisibility(View.VISIBLE);
                    hud.bringToFront();
                }
            }
        });
    }

    public static void markHomeReached() {
        if (homeReached) {
            return;
        }
        homeReached = true;
        MAIN.removeCallbacks(TICK_RUNNABLE);
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                final View hud = (hudRef != null) ? hudRef.get() : null;
                if (hud == null) {
                    return;
                }
                hud.animate().alpha(0f).setDuration(220L).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            ViewGroup p = (ViewGroup) hud.getParent();
                            if (p != null) {
                                p.removeView(hud);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }).start();
            }
        });
    }

    private static float stageFraction(int stage) {
        if (stage <= 1) return 0.22f;
        if (stage == 2) return 0.52f;
        if (stage == 3) return 0.80f;
        return 1.0f;
    }

    private static String stageLabel(String lang, int stage) {
        if ("fa".equals(lang)) {
            if (stage <= 1) return "راه‌اندازی هسته…";
            if (stage == 2) return "بررسی سرورهای کنترل…";
            if (stage == 3) return "دریافت لیست سرورها…";
            return "آماده";
        }
        if ("ar".equals(lang)) {
            if (stage <= 1) return "تشغيل النواة…";
            if (stage == 2) return "فحص خوادم التحكم…";
            if (stage == 3) return "تحميل قائمة الخوادم…";
            return "جاهز";
        }
        if ("ru".equals(lang)) {
            if (stage <= 1) return "Запуск ядра…";
            if (stage == 2) return "Проверка серверов…";
            if (stage == 3) return "Загрузка списка…";
            return "Готово";
        }
        if ("tr".equals(lang)) {
            if (stage <= 1) return "Çekirdek başlatılıyor…";
            if (stage == 2) return "API sunucuları deneniyor…";
            if (stage == 3) return "Sunucu listesi alınıyor…";
            return "Hazır";
        }
        if ("zh".equals(lang)) {
            if (stage <= 1) return "正在启动核心…";
            if (stage == 2) return "正在检测接口节点…";
            if (stage == 3) return "正在加载服务器列表…";
            return "已就绪";
        }
        if (stage <= 1) return "Starting engine…";
        if (stage == 2) return "Probing API endpoints…";
        if (stage == 3) return "Loading server list…";
        return "Ready";
    }

    private static String currentLang(Context ctx) {
        try {
            if (ctx != null && Build.VERSION.SDK_INT >= 33) {
                String appLang = Api33LocaleHelper.getAppLanguage(ctx);
                if (appLang != null) {
                    return appLang;
                }
            }
            if (ctx != null) {
                Locale loc = ctx.getResources().getConfiguration().getLocales().get(0);
                if (loc != null && loc.getLanguage() != null) {
                    return loc.getLanguage().toLowerCase(Locale.US);
                }
            }
        } catch (Throwable ignored) {
        }
        String lang = Locale.getDefault().getLanguage();
        return lang == null ? "en" : lang.toLowerCase(Locale.US);
    }

    private static final class Api33LocaleHelper {
        private Api33LocaleHelper() {
        }

        static String getAppLanguage(Context ctx) {
            android.app.LocaleManager lm = ctx.getSystemService(android.app.LocaleManager.class);
            if (lm != null && !lm.getApplicationLocales().isEmpty()) {
                Locale loc = lm.getApplicationLocales().get(0);
                if (loc != null && loc.getLanguage() != null) {
                    return loc.getLanguage().toLowerCase(Locale.US);
                }
            }
            return null;
        }
    }

    private static int sysDimen(Context ctx, String name, int fallbackDp) {
        int id = ctx.getResources().getIdentifier(name, "dimen", "android");
        if (id > 0) {
            return ctx.getResources().getDimensionPixelSize(id);
        }
        return dp(ctx, fallbackDp);
    }

    private static int dp(Context ctx, int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }
}
