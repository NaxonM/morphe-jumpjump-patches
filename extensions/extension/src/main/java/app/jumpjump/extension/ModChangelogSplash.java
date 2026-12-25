package app.jumpjump.extension;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.TypedValue;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.SearchEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Locale;

@SuppressWarnings("unused")
public final class ModChangelogSplash {

    public static final String REPO_URL = "https://github.com/NaxonM/morphe-jumpjump-patches";
    public static final String ACTION_SHOW_MOD_INFO = "app.jumpjump.action.SHOW_MOD_INFO";
    private static final String PREFS_NAME = "morphe_mod_splash";
    private static final String KEY_HIDE = "hide_splash_v365";
    private static final String BADGE_TAG = "jj_mod_badge_overlay";

    // Palette aligned with the custom glowing J icon & JumpJump dark canvas.
    private static final int COL_SCRIM = 0xCC05070D;
    private static final int COL_SHEET_BG = 0xFF0E1118;
    private static final int COL_SHEET_BORDER = 0xFF1F2636;
    private static final int COL_HANDLE = 0xFF334155;
    private static final int COL_HERO_START = 0xFF131C30;
    private static final int COL_HERO_END = 0xFF0E1422;
    private static final int COL_HERO_BORDER = 0xFF23304A;
    private static final int COL_ICON_START = 0xFF4F7CFF;
    private static final int COL_ICON_END = 0xFF18E0C8;
    private static final int COL_CARD_BG = 0xFF131722;
    private static final int COL_CARD_BORDER = 0xFF1F2738;
    private static final int COL_DIVIDER = 0xFF1C2230;
    private static final int COL_SURFACE_ALT = 0xFF181D2A;
    private static final int COL_BORDER = 0xFF273044;
    private static final int COL_BRAND = 0xFF4F7CFF;
    private static final int COL_BRAND_END = 0xFF2563EB;
    private static final int COL_CYAN = 0xFF22D3EE;
    private static final int COL_CHIP_BG = 0xFF1A2E52;
    private static final int COL_CHIP_TEXT = 0xFF6EA8FF;
    private static final int COL_ICON_TILE_BG = 0xFF182238;
    private static final int COL_ACTION_IDLE_BG = 0xFF1B263B;
    private static final int COL_PILL_BG = 0xE6131824;
    private static final int COL_PILL_BORDER = 0xFF2A354D;
    private static final int COL_TEXT_PRIMARY = 0xFFF1F5F9;
    private static final int COL_TEXT_SECONDARY = 0xFF8E99AD;
    private static final int COL_TEXT_MUTED = 0xFF64748B;
    private static final int COL_UPDATE_BG = 0xFF0E241C;
    private static final int COL_UPDATE_BORDER = 0xFF22C55E;
    private static final int COL_UPDATE_TEXT = 0xFF86EFAC;
    private static final int COL_UPDATE_BTN_TEXT = 0xFF052E16;

    private static final String[] ROW_GLYPHS = {
            "\u2713", // check
            "\u221E", // infinity
            "\u2605", // star
            "\u25C6", // tile/diamond
            "\u21C4", // swap arrows
    };

    private static volatile boolean shownInProcess = false;
    private static WeakReference<Dialog> activeDialogRef = null;
    private static WeakReference<View> badgePillRef = null;
    private static WeakReference<GradientDrawable> badgePillBgRef = null;
    private static WeakReference<View> badgeDotRef = null;
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static Runnable pendingCheckRunnable = null;
    private static Boolean lastOnHome = null;

    private ModChangelogSplash() {
    }

    public static void showIfNeeded(final Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            registerShortcuts(activity);
            if (isShowInfoIntent(activity.getIntent())) {
                attachBadgeOverlay(activity, true);
                shownInProcess = true;
                postDialog(activity, true);
                return;
            }
            if (shownInProcess) {
                attachBadgeOverlay(activity, false);
                return;
            }
            final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs.getBoolean(KEY_HIDE, false)) {
                attachBadgeOverlay(activity, false);
                PatchUpdateChecker.checkAndPromptOnLaunch(activity);
                return;
            }
            attachBadgeOverlay(activity, true);
            shownInProcess = true;
            postDialog(activity, false);
        } catch (Throwable t) {
            Log.e("JJ_SPLASH", "showIfNeeded error", t);
        }
    }

    public static void handleNewIntent(final Activity activity, final Intent intent) {
        if (activity == null || !isShowInfoIntent(intent)) {
            return;
        }
        try {
            shownInProcess = true;
            postDialog(activity, true);
        } catch (Throwable t) {
            Log.e("JJ_SPLASH", "handleNewIntent error", t);
        }
    }

    private static boolean isShowInfoIntent(Intent intent) {
        return intent != null && ACTION_SHOW_MOD_INFO.equals(intent.getAction());
    }

    private static void attachBadgeOverlay(final Activity activity, final boolean willShowSheet) {
        final Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        installWindowObserver(activity, window);
        View decor = window.getDecorView();
        if (decor == null) {
            return;
        }
        decor.post(new Runnable() {
            @Override
            public void run() {
                try {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    ViewGroup content = activity.findViewById(android.R.id.content);
                    if (content == null || content.findViewWithTag(BADGE_TAG) != null) {
                        return;
                    }

                    // Glass-navy capsule pill shown only on the Home screen.
                    LinearLayout pill = new LinearLayout(activity);
                    pill.setTag(BADGE_TAG);
                    pill.setOrientation(LinearLayout.HORIZONTAL);
                    pill.setGravity(Gravity.CENTER_VERTICAL);
                    pill.setContentDescription("Mod Info & Updates");
                    pill.setClickable(true);
                    pill.setFocusable(true);
                    pill.setVisibility(View.GONE);
                    pill.setAlpha(0f);
                    pill.setPadding(dp(activity, 10), dp(activity, 4), dp(activity, 9), dp(activity, 4));
                    GradientDrawable pillBg = new GradientDrawable();
                    pillBg.setColor(COL_PILL_BG);
                    pillBg.setCornerRadius(dp(activity, 999));
                    pillBg.setStroke(dp(activity, 1), COL_PILL_BORDER);
                    pill.setBackground(pillBg);

                    TextView label = new TextView(activity);
                    label.setText("MOD");
                    label.setTextColor(COL_TEXT_PRIMARY);
                    label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
                    label.setTypeface(Typeface.DEFAULT_BOLD);
                    label.setLetterSpacing(0.08f);
                    pill.addView(label);

                    View dot = new View(activity);
                    GradientDrawable dotBg = new GradientDrawable();
                    dotBg.setShape(GradientDrawable.OVAL);
                    dotBg.setColor(COL_CYAN);
                    dot.setBackground(dotBg);
                    LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(activity, 6), dp(activity, 6));
                    dotLp.leftMargin = dp(activity, 6);
                    pill.addView(dot, dotLp);

                    badgePillRef = new WeakReference<View>(pill);
                    badgePillBgRef = new WeakReference<GradientDrawable>(pillBg);
                    badgeDotRef = new WeakReference<View>(dot);

                    pill.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            postDialog(activity, true);
                        }
                    });

                    int statusH = sysDimen(activity, "status_bar_height", 28);
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 27), Gravity.TOP | Gravity.END);
                    lp.topMargin = statusH + dp(activity, 28);
                    lp.rightMargin = dp(activity, 56);
                    content.addView(pill, lp);
                    pill.bringToFront();

                    if (!willShowSheet) {
                        PatchUpdateChecker.checkInBackground(activity, false, new PatchUpdateChecker.Callback() {
                            @Override
                            public void onResult(boolean hasUpdate, String latestVersion, String releaseUrl, String statusKey) {
                                updatePillIndicator(activity, hasUpdate);
                            }
                        });
                    }

                    scheduleHomeCheck(activity, 900L);
                    scheduleHomeCheck(activity, 2200L);
                    Log.i("JJ_SPLASH", "Attached redesigned Home-only MOD pill");
                } catch (Throwable t) {
                    Log.e("JJ_SPLASH", "attachBadgeOverlay error", t);
                }
            }
        });
    }

    private static void installWindowObserver(final Activity activity, final Window window) {
        final Window.Callback orig = window.getCallback();
        if (orig instanceof HomeCheckCallback) {
            return;
        }
        window.setCallback(new HomeCheckCallback(orig, activity));
    }

    private static void scheduleHomeCheck(final Activity activity, long delayMs) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            setBadgePillVisible(true);
            return;
        }
        if (pendingCheckRunnable != null) {
            MAIN_HANDLER.removeCallbacks(pendingCheckRunnable);
        }
        pendingCheckRunnable = new Runnable() {
            @Override
            public void run() {
                checkIfOnHomeScreen(activity);
            }
        };
        MAIN_HANDLER.postDelayed(pendingCheckRunnable, delayMs);
    }

    private static void checkIfOnHomeScreen(final Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        try {
            if (activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            if (activeDialogRef != null) {
                Dialog d = activeDialogRef.get();
                if (d != null && d.isShowing()) {
                    return;
                }
            }
            Window window = activity.getWindow();
            if (window == null) {
                return;
            }
            View decor = window.getDecorView();
            if (decor == null || decor.getWidth() <= 0 || decor.getHeight() <= 0) {
                return;
            }
            SurfaceView sv = findSurfaceView(decor);
            int w = (sv != null && sv.getWidth() > 0) ? sv.getWidth() : decor.getWidth();
            int h = (sv != null && sv.getHeight() > 0) ? sv.getHeight() : decor.getHeight();
            Rect src = new Rect(
                    (int) (w * 0.20f),
                    (int) (h * 0.12f),
                    (int) (w * 0.80f),
                    (int) (h * 0.29f)
            );
            final Bitmap bmp = Bitmap.createBitmap(96, 64, Bitmap.Config.ARGB_8888);
            PixelCopy.OnPixelCopyFinishedListener listener = new PixelCopy.OnPixelCopyFinishedListener() {
                @Override
                public void onPixelCopyFinished(int copyResult) {
                    try {
                        if (copyResult != PixelCopy.SUCCESS) {
                            return;
                        }
                        int upperDark = 0, upperTotal = 0;
                        int logoBlue = 0, logoTotal = 0;
                        int lowerDark = 0, lowerTotal = 0;
                        int[] pixels = new int[96 * 64];
                        bmp.getPixels(pixels, 0, 96, 0, 0, 96, 64);

                        for (int y = 0; y < 64; y++) {
                            int rowOff = y * 96;
                            for (int x = 0; x < 96; x++) {
                                int c = pixels[rowOff + x];
                                int r = (c >> 16) & 0xFF;
                                int g = (c >> 8) & 0xFF;
                                int b = c & 0xFF;
                                boolean isDark = r < 42 && g < 42 && b < 48;
                                boolean isJumpBlue = b >= 165 && (b - r) >= 65 && g >= 90 && r <= 145;
                                if (y < 14) {
                                    upperTotal++;
                                    if (isDark) upperDark++;
                                } else if (y >= 18 && y < 46) {
                                    logoTotal++;
                                    if (isJumpBlue) logoBlue++;
                                } else if (y >= 50) {
                                    lowerTotal++;
                                    if (isDark) lowerDark++;
                                }
                            }
                        }

                        float uRatio = upperTotal > 0 ? (float) upperDark / upperTotal : 0f;
                        float lRatio = logoTotal > 0 ? (float) logoBlue / logoTotal : 0f;
                        float dRatio = lowerTotal > 0 ? (float) lowerDark / lowerTotal : 0f;
                        boolean onHome = uRatio >= 0.60f && lRatio >= 0.08f && lRatio <= 0.65f && dRatio >= 0.80f;

                        if (lastOnHome == null || lastOnHome != onHome) {
                            lastOnHome = onHome;
                            Log.i("JJ_SPLASH", "Home check: onHome=" + onHome
                                    + " upperDark=" + uRatio + " logoBlue=" + lRatio + " lowerDark=" + dRatio);
                        }
                        setBadgePillVisible(onHome);
                    } finally {
                        bmp.recycle();
                    }
                }
            };
            if (sv != null && sv.getHolder() != null && sv.getHolder().getSurface() != null
                    && sv.getHolder().getSurface().isValid()) {
                PixelCopy.request(sv, src, bmp, listener, MAIN_HANDLER);
            } else {
                PixelCopy.request(window, src, bmp, listener, MAIN_HANDLER);
            }
        } catch (Throwable t) {
            Log.e("JJ_SPLASH", "checkIfOnHomeScreen error", t);
        }
    }

    private static SurfaceView findSurfaceView(View root) {
        if (root instanceof SurfaceView) {
            return (SurfaceView) root;
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                SurfaceView found = findSurfaceView(vg.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void setBadgePillVisible(final boolean visible) {
        if (badgePillRef == null) {
            return;
        }
        final View pill = badgePillRef.get();
        if (pill == null) {
            return;
        }
        if (visible) {
            if (pill.getVisibility() != View.VISIBLE) {
                pill.setAlpha(0f);
                pill.setVisibility(View.VISIBLE);
                pill.animate().alpha(1f).setDuration(160L).start();
            }
        } else {
            if (pill.getVisibility() == View.VISIBLE) {
                pill.animate().alpha(0f).setDuration(120L).withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        pill.setVisibility(View.GONE);
                    }
                }).start();
            }
        }
    }

    private static void updatePillIndicator(Context ctx, boolean hasUpdate) {
        if (badgeDotRef != null) {
            View dot = badgeDotRef.get();
            if (dot != null) {
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(hasUpdate ? COL_UPDATE_BORDER : COL_CYAN);
                dot.setBackground(bg);
            }
        }
        if (badgePillBgRef != null) {
            GradientDrawable pillBg = badgePillBgRef.get();
            if (pillBg != null) {
                pillBg.setColor(hasUpdate ? COL_UPDATE_BG : COL_PILL_BG);
                pillBg.setStroke(dp(ctx, 1), hasUpdate ? COL_UPDATE_BORDER : COL_PILL_BORDER);
            }
        }
    }

    private static final class HomeCheckCallback implements Window.Callback {
        private final Window.Callback wrapped;
        private final WeakReference<Activity> activityRef;

        HomeCheckCallback(Window.Callback wrapped, Activity activity) {
            this.wrapped = wrapped;
            this.activityRef = new WeakReference<Activity>(activity);
        }

        private void triggerCheck(long delayMs) {
            Activity a = activityRef.get();
            if (a != null) {
                scheduleHomeCheck(a, delayMs);
            }
        }

        @Override
        public boolean dispatchKeyEvent(KeyEvent event) {
            boolean res = wrapped != null && wrapped.dispatchKeyEvent(event);
            if (event != null && event.getAction() == KeyEvent.ACTION_UP
                    && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
                triggerCheck(350L);
            }
            return res;
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            boolean res = wrapped != null && wrapped.dispatchTouchEvent(event);
            if (event != null && event.getActionMasked() == MotionEvent.ACTION_UP) {
                triggerCheck(320L);
            }
            return res;
        }

        @Override public boolean dispatchKeyShortcutEvent(KeyEvent event) { return wrapped != null && wrapped.dispatchKeyShortcutEvent(event); }
        @Override public boolean dispatchTrackballEvent(MotionEvent event) { return wrapped != null && wrapped.dispatchTrackballEvent(event); }
        @Override public boolean dispatchGenericMotionEvent(MotionEvent event) { return wrapped != null && wrapped.dispatchGenericMotionEvent(event); }
        @Override public boolean dispatchPopulateAccessibilityEvent(AccessibilityEvent event) { return wrapped != null && wrapped.dispatchPopulateAccessibilityEvent(event); }
        @Override public View onCreatePanelView(int featureId) { return wrapped != null ? wrapped.onCreatePanelView(featureId) : null; }
        @Override public boolean onCreatePanelMenu(int featureId, Menu menu) { return wrapped != null && wrapped.onCreatePanelMenu(featureId, menu); }
        @Override public boolean onPreparePanel(int featureId, View view, Menu menu) { return wrapped != null && wrapped.onPreparePanel(featureId, view, menu); }
        @Override public boolean onMenuOpened(int featureId, Menu menu) { return wrapped != null && wrapped.onMenuOpened(featureId, menu); }
        @Override public boolean onMenuItemSelected(int featureId, MenuItem item) { return wrapped != null && wrapped.onMenuItemSelected(featureId, item); }
        @Override public void onWindowAttributesChanged(WindowManager.LayoutParams attrs) { if (wrapped != null) wrapped.onWindowAttributesChanged(attrs); }
        @Override public void onContentChanged() { if (wrapped != null) wrapped.onContentChanged(); }
        @Override
        public void onWindowFocusChanged(boolean hasFocus) {
            if (wrapped != null) wrapped.onWindowFocusChanged(hasFocus);
            if (hasFocus) {
                triggerCheck(300L);
            }
        }
        @Override public void onAttachedToWindow() { if (wrapped != null) wrapped.onAttachedToWindow(); }
        @Override public void onDetachedFromWindow() { if (wrapped != null) wrapped.onDetachedFromWindow(); }
        @Override public void onPanelClosed(int featureId, Menu menu) { if (wrapped != null) wrapped.onPanelClosed(featureId, menu); }
        @Override public boolean onSearchRequested() { return wrapped != null && wrapped.onSearchRequested(); }
        @Override public boolean onSearchRequested(SearchEvent searchEvent) { return wrapped != null && wrapped.onSearchRequested(searchEvent); }
        @Override public ActionMode onWindowStartingActionMode(ActionMode.Callback callback) { return wrapped != null ? wrapped.onWindowStartingActionMode(callback) : null; }
        @Override public ActionMode onWindowStartingActionMode(ActionMode.Callback callback, int type) { return wrapped != null ? wrapped.onWindowStartingActionMode(callback, type) : null; }
        @Override public void onActionModeStarted(ActionMode mode) { if (wrapped != null) wrapped.onActionModeStarted(mode); }
        @Override public void onActionModeFinished(ActionMode mode) { if (wrapped != null) wrapped.onActionModeFinished(mode); }
    }

    private static void postDialog(final Activity activity, final boolean forced) {
        final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        View decor = window.getDecorView();
        if (decor == null) {
            return;
        }
        decor.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    showDialog(activity, prefs, forced);
                } catch (Throwable t) {
                    Log.e("JJ_SPLASH", "Failed to show changelog sheet", t);
                }
            }
        }, forced ? 80L : 280L);
    }

    private static void registerShortcuts(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            return;
        }
        try {
            ShortcutManager sm = activity.getSystemService(ShortcutManager.class);
            if (sm == null) {
                return;
            }
            String lang = currentLang(activity);
            boolean isFa = "fa".equals(lang);
            boolean isAr = "ar".equals(lang);

            Intent infoIntent = new Intent(activity, activity.getClass());
            infoIntent.setAction(ACTION_SHOW_MOD_INFO);
            infoIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            ShortcutInfo infoShortcut = new ShortcutInfo.Builder(activity, "mod_info")
                    .setShortLabel(isFa ? "اطلاعات مود" : (isAr ? "معلومات المعدّل" : "Mod Info"))
                    .setLongLabel(isFa ? "نمایش تغییرات و بررسی آپدیت" : (isAr ? "عرض التغييرات والتحديثات" : "View Changelog & Updates"))
                    .setIcon(Icon.createWithResource(activity, android.R.drawable.ic_menu_info_details))
                    .setIntent(infoIntent)
                    .build();

            Intent repoIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL));
            ShortcutInfo repoShortcut = new ShortcutInfo.Builder(activity, "patch_repo")
                    .setShortLabel(isFa ? "ریپوی پچ" : (isAr ? "مستودع الباتش" : "GitHub Repo"))
                    .setLongLabel(isFa ? "باز کردن ریپوی پچ در گیت‌هاب" : (isAr ? "فتح مستودع الباتش" : "Open Patch Repository"))
                    .setIcon(Icon.createWithResource(activity, android.R.drawable.ic_menu_compass))
                    .setIntent(repoIntent)
                    .build();

            sm.setDynamicShortcuts(Arrays.asList(infoShortcut, repoShortcut));
        } catch (Throwable t) {
            Log.e("JJ_SPLASH", "registerShortcuts error", t);
        }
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

    private static final class MaxHeightScrollView extends ScrollView {
        private final int maxHeightPx;

        MaxHeightScrollView(Context context, int maxHeightPx) {
            super(context);
            this.maxHeightPx = maxHeightPx;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            if (maxHeightPx > 0) {
                int cappedSpec = View.MeasureSpec.makeMeasureSpec(maxHeightPx, View.MeasureSpec.AT_MOST);
                int origSize = View.MeasureSpec.getSize(heightMeasureSpec);
                int origMode = View.MeasureSpec.getMode(heightMeasureSpec);
                if (origMode == View.MeasureSpec.UNSPECIFIED || origSize > maxHeightPx) {
                    heightMeasureSpec = cappedSpec;
                }
            }
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    private static int sysDimen(Context ctx, String name, int fallbackDp) {
        int id = ctx.getResources().getIdentifier(name, "dimen", "android");
        if (id > 0) {
            return ctx.getResources().getDimensionPixelSize(id);
        }
        return dp(ctx, fallbackDp);
    }

    private static void showDialog(final Activity activity, final SharedPreferences prefs, boolean forced) {
        if (activeDialogRef != null) {
            Dialog existing = activeDialogRef.get();
            if (existing != null && existing.isShowing()) {
                return;
            }
        }
        final String lang = currentLang(activity);
        final boolean isRtl = "fa".equals(lang) || "ar".equals(lang);
        final LocalizedCopy finalCopy = copyFor(lang);

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        // Backdrop scrim
        FrameLayout backdrop = new FrameLayout(activity);
        backdrop.setBackgroundColor(COL_SCRIM);
        backdrop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        // Sheet container
        LinearLayout sheet = new LinearLayout(activity);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        if (isRtl) {
            sheet.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            sheet.setTextDirection(View.TEXT_DIRECTION_RTL);
        } else {
            sheet.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            sheet.setTextDirection(View.TEXT_DIRECTION_LTR);
        }
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(COL_SHEET_BG);
        float r = dp(activity, 28);
        sheetBg.setCornerRadii(new float[]{r, r, r, r, 0f, 0f, 0f, 0f});
        sheetBg.setStroke(dp(activity, 1), COL_SHEET_BORDER);
        sheet.setBackground(sheetBg);
        int padH = dp(activity, 18);
        int padBot = Math.max(sysDimen(activity, "navigation_bar_height", 20) + dp(activity, 14), dp(activity, 24));
        sheet.setPadding(padH, dp(activity, 10), padH, padBot);

        // Drag handle
        View handle = new View(activity);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(COL_HANDLE);
        handleBg.setCornerRadius(dp(activity, 999));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(activity, 38), dp(activity, 4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(activity, 14);
        sheet.addView(handle, handleLp);

        // Hero header card
        LinearLayout heroCard = new LinearLayout(activity);
        heroCard.setOrientation(LinearLayout.HORIZONTAL);
        heroCard.setGravity(Gravity.CENTER_VERTICAL);
        heroCard.setPadding(dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));
        GradientDrawable heroBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{COL_HERO_START, COL_HERO_END}
        );
        heroBg.setCornerRadius(dp(activity, 18));
        heroBg.setStroke(dp(activity, 1), COL_HERO_BORDER);
        heroCard.setBackground(heroBg);
        LinearLayout.LayoutParams heroLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        heroLp.bottomMargin = dp(activity, 12);

        TextView iconTile = new TextView(activity);
        iconTile.setText("J");
        iconTile.setTextColor(Color.WHITE);
        iconTile.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        iconTile.setTypeface(Typeface.DEFAULT_BOLD);
        iconTile.setGravity(Gravity.CENTER);
        GradientDrawable iconBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{COL_ICON_START, COL_ICON_END}
        );
        iconBg.setCornerRadius(dp(activity, 12));
        iconTile.setBackground(iconBg);
        heroCard.addView(iconTile, new LinearLayout.LayoutParams(dp(activity, 42), dp(activity, 42)));

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.setMarginStart(dp(activity, 12));
        tcLp.setMarginEnd(dp(activity, 12));

        LinearLayout titleRow = new LinearLayout(activity);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        TextView brandTitle = new TextView(activity);
        brandTitle.setText("JumpJump");
        brandTitle.setTextColor(COL_TEXT_PRIMARY);
        brandTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        brandTitle.setTypeface(Typeface.DEFAULT_BOLD);
        titleRow.addView(brandTitle);

        TextView modChip = new TextView(activity);
        modChip.setText("MOD");
        modChip.setTextColor(COL_CHIP_TEXT);
        modChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        modChip.setTypeface(Typeface.DEFAULT_BOLD);
        modChip.setLetterSpacing(0.06f);
        modChip.setPadding(dp(activity, 7), dp(activity, 2), dp(activity, 7), dp(activity, 2));
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setColor(COL_CHIP_BG);
        chipBg.setCornerRadius(dp(activity, 6));
        modChip.setBackground(chipBg);
        LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipLp.leftMargin = dp(activity, 7);
        titleRow.addView(modChip, chipLp);

        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.gravity = isRtl ? Gravity.RIGHT : Gravity.LEFT;
        titleCol.addView(titleRow, trLp);

        TextView subtitle = new TextView(activity);
        subtitle.setText(finalCopy.subtitle);
        subtitle.setTextColor(COL_TEXT_SECONDARY);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitle.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        subtitle.setPadding(0, dp(activity, 2), 0, 0);
        titleCol.addView(subtitle);

        heroCard.addView(titleCol, tcLp);

        TextView closeBtn = new TextView(activity);
        closeBtn.setText("\u2715");
        closeBtn.setTextColor(COL_TEXT_SECONDARY);
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setContentDescription("Close");
        GradientDrawable closeBg = new GradientDrawable();
        closeBg.setShape(GradientDrawable.OVAL);
        closeBg.setColor(COL_SURFACE_ALT);
        closeBg.setStroke(dp(activity, 1), COL_BORDER);
        closeBtn.setBackground(closeBg);
        closeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        heroCard.addView(closeBtn, new LinearLayout.LayoutParams(dp(activity, 32), dp(activity, 32)));
        sheet.addView(heroCard, heroLp);

        // Live update status capsule
        LinearLayout updateRow = new LinearLayout(activity);
        updateRow.setOrientation(LinearLayout.HORIZONTAL);
        updateRow.setGravity(Gravity.CENTER_VERTICAL);
        updateRow.setPadding(dp(activity, 13), dp(activity, 10), dp(activity, 13), dp(activity, 10));
        final GradientDrawable updateBg = new GradientDrawable();
        updateBg.setColor(COL_CARD_BG);
        updateBg.setCornerRadius(dp(activity, 14));
        updateBg.setStroke(dp(activity, 1), COL_CARD_BORDER);
        updateRow.setBackground(updateBg);
        LinearLayout.LayoutParams updLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        updLp.bottomMargin = dp(activity, 12);

        final View updDot = new View(activity);
        final GradientDrawable updDotBg = new GradientDrawable();
        updDotBg.setShape(GradientDrawable.OVAL);
        updDotBg.setColor(COL_BRAND);
        updDot.setBackground(updDotBg);
        LinearLayout.LayoutParams udLp = new LinearLayout.LayoutParams(dp(activity, 7), dp(activity, 7));
        udLp.setMarginEnd(dp(activity, 10));
        updateRow.addView(updDot, udLp);

        final TextView updText = new TextView(activity);
        updText.setText(finalCopy.checkingUpdate);
        updText.setTextColor(COL_TEXT_SECONDARY);
        updText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        updText.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        updateRow.addView(updText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView updAction = new TextView(activity);
        updAction.setText(finalCopy.checkAction);
        updAction.setTextColor(COL_BRAND);
        updAction.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        updAction.setTypeface(Typeface.DEFAULT_BOLD);
        updAction.setPadding(dp(activity, 10), dp(activity, 4), dp(activity, 10), dp(activity, 4));
        final GradientDrawable updActionBg = new GradientDrawable();
        updActionBg.setColor(COL_ACTION_IDLE_BG);
        updActionBg.setCornerRadius(dp(activity, 999));
        updAction.setBackground(updActionBg);
        LinearLayout.LayoutParams uaLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        uaLp.setMarginStart(dp(activity, 10));
        updateRow.addView(updAction, uaLp);

        final String[] updateUrlHolder = new String[]{REPO_URL + "/releases"};
        final boolean[] hasUpdateHolder = new boolean[]{false};
        final PatchUpdateChecker.Callback updateCb = new PatchUpdateChecker.Callback() {
            @Override
            public void onResult(boolean hasUpdate, String latestVersion, String releaseUrl, String statusKey) {
                updatePillIndicator(activity, hasUpdate);
                hasUpdateHolder[0] = hasUpdate;
                updateUrlHolder[0] = (releaseUrl != null && !releaseUrl.isEmpty()) ? releaseUrl : (REPO_URL + "/releases");
                if (hasUpdate) {
                    updText.setText(finalCopy.updateAvailable.replace("{v}", latestVersion));
                    updText.setTextColor(COL_UPDATE_TEXT);
                    updAction.setText(finalCopy.updateAction);
                    updAction.setTextColor(COL_UPDATE_BTN_TEXT);
                    updActionBg.setColor(COL_UPDATE_BORDER);
                    updDotBg.setColor(COL_UPDATE_BORDER);
                    updateBg.setColor(COL_UPDATE_BG);
                    updateBg.setStroke(dp(activity, 1), COL_UPDATE_BORDER);
                } else if ("up_to_date".equals(statusKey) || "no_release".equals(statusKey)) {
                    updText.setText(finalCopy.upToDate);
                    updText.setTextColor(COL_TEXT_PRIMARY);
                    updAction.setText(finalCopy.checkAction);
                    updAction.setTextColor(COL_BRAND);
                    updActionBg.setColor(COL_ACTION_IDLE_BG);
                    updDotBg.setColor(COL_BRAND);
                    updateBg.setColor(COL_CARD_BG);
                    updateBg.setStroke(dp(activity, 1), COL_CARD_BORDER);
                } else {
                    updText.setText(finalCopy.updateCheckFailed);
                    updText.setTextColor(COL_TEXT_MUTED);
                    updAction.setText(finalCopy.checkAction);
                    updAction.setTextColor(COL_TEXT_SECONDARY);
                    updActionBg.setColor(COL_ACTION_IDLE_BG);
                    updDotBg.setColor(COL_TEXT_MUTED);
                    updateBg.setColor(COL_CARD_BG);
                    updateBg.setStroke(dp(activity, 1), COL_CARD_BORDER);
                }
            }
        };
        updateRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasUpdateHolder[0]) {
                    PatchUpdateChecker.openMorpheOrReleases(activity, updateUrlHolder[0]);
                } else {
                    updText.setText(finalCopy.checkingUpdate);
                    PatchUpdateChecker.checkInBackground(activity, true, updateCb);
                }
            }
        });
        sheet.addView(updateRow, updLp);
        PatchUpdateChecker.checkInBackground(activity, forced, updateCb);

        // Section kicker
        TextView kicker = new TextView(activity);
        kicker.setText(finalCopy.kicker);
        kicker.setTextColor(COL_TEXT_MUTED);
        kicker.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        kicker.setTypeface(Typeface.DEFAULT_BOLD);
        if (!isRtl) {
            kicker.setLetterSpacing(0.08f);
        }
        kicker.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        kicker.setPadding(dp(activity, 4), 0, dp(activity, 4), 0);
        LinearLayout.LayoutParams kickerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        kickerLp.bottomMargin = dp(activity, 6);
        sheet.addView(kicker, kickerLp);

        // Grouped feature card inside height-capped ScrollView
        int maxScrollPx = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.42f);
        MaxHeightScrollView scroll = new MaxHeightScrollView(activity, maxScrollPx);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scrollLp.bottomMargin = dp(activity, 12);

        LinearLayout groupCard = new LinearLayout(activity);
        groupCard.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable groupBg = new GradientDrawable();
        groupBg.setColor(COL_CARD_BG);
        groupBg.setCornerRadius(dp(activity, 18));
        groupBg.setStroke(dp(activity, 1), COL_CARD_BORDER);
        groupCard.setBackground(groupBg);

        for (int i = 0; i < finalCopy.rows.length; i++) {
            String[] row = finalCopy.rows[i];
            String glyph = ROW_GLYPHS[i % ROW_GLYPHS.length];
            int glyphColor = (i % 2 == 0) ? COL_BRAND : COL_CYAN;
            groupCard.addView(buildChangeRow(activity, glyph, glyphColor, row[0], row[1], isRtl));
            if (i < finalCopy.rows.length - 1) {
                View divider = new View(activity);
                divider.setBackgroundColor(COL_DIVIDER);
                LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1));
                divLp.setMarginStart(dp(activity, 52));
                divLp.setMarginEnd(dp(activity, 14));
                groupCard.addView(divider, divLp);
            }
        }
        scroll.addView(groupCard);
        sheet.addView(scroll, scrollLp);

        // Quiet "don't show on launch" preference row
        final CheckBox dontShow = new CheckBox(activity);
        dontShow.setText(finalCopy.dontShowAgain);
        dontShow.setChecked(prefs.getBoolean(KEY_HIDE, false));
        dontShow.setTextColor(COL_TEXT_SECONDARY);
        dontShow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        dontShow.setButtonTintList(ColorStateList.valueOf(COL_BRAND));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.bottomMargin = dp(activity, 10);
        sheet.addView(dontShow, cbLp);

        // Bottom actions: GitHub + Done
        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 48));

        Button repoBtn = new Button(activity);
        repoBtn.setText(finalCopy.repoLabel);
        repoBtn.setTextColor(COL_TEXT_PRIMARY);
        repoBtn.setAllCaps(false);
        repoBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        repoBtn.setTypeface(Typeface.DEFAULT_BOLD);
        repoBtn.setStateListAnimator(null);
        repoBtn.setPadding(0, 0, 0, 0);
        GradientDrawable repoBg = new GradientDrawable();
        repoBg.setColor(COL_SURFACE_ALT);
        repoBg.setCornerRadius(dp(activity, 14));
        repoBg.setStroke(dp(activity, 1), COL_BORDER);
        repoBtn.setBackground(repoBg);
        repoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL)));
                } catch (Throwable t) {
                    Log.e("JJ_SPLASH", "Failed to open repo URL", t);
                }
            }
        });
        LinearLayout.LayoutParams repoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.85f);
        repoLp.setMarginEnd(dp(activity, 10));
        actions.addView(repoBtn, repoLp);

        Button doneBtn = new Button(activity);
        doneBtn.setText(finalCopy.continueLabel);
        doneBtn.setTextColor(Color.WHITE);
        doneBtn.setAllCaps(false);
        doneBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        doneBtn.setTypeface(Typeface.DEFAULT_BOLD);
        doneBtn.setStateListAnimator(null);
        doneBtn.setPadding(0, 0, 0, 0);
        GradientDrawable doneBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{COL_BRAND, COL_BRAND_END}
        );
        doneBg.setCornerRadius(dp(activity, 14));
        doneBtn.setBackground(doneBg);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        LinearLayout.LayoutParams doneLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
        actions.addView(doneBtn, doneLp);

        sheet.addView(actions, actionsLp);

        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        backdrop.addView(sheet, sheetLp);

        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                try {
                    prefs.edit().putBoolean(KEY_HIDE, dontShow.isChecked()).apply();
                } catch (Throwable ignored) {
                }
                if (activeDialogRef != null && activeDialogRef.get() == d) {
                    activeDialogRef = null;
                }
                scheduleHomeCheck(activity, 200L);
            }
        });

        dialog.setContentView(backdrop);
        Window dw = dialog.getWindow();
        if (dw != null) {
            dw.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dw.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dw.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        }

        // Slide-up entrance
        sheet.setTranslationY(dp(activity, 48));
        sheet.setAlpha(0f);
        activeDialogRef = new WeakReference<Dialog>(dialog);
        dialog.show();
        sheet.animate().translationY(0f).alpha(1f).setDuration(220L).start();
        Log.i("JJ_SPLASH", "Displayed redesigned bottom sheet for lang=" + lang + " forced=" + forced);
    }

    private static View buildChangeRow(
            Context ctx, String glyph, int glyphColor, String titleText, String descText, boolean isRtl
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 13), dp(ctx, 11), dp(ctx, 14), dp(ctx, 11));

        TextView tile = new TextView(ctx);
        tile.setText(glyph);
        tile.setTextColor(glyphColor);
        tile.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        tile.setTypeface(Typeface.DEFAULT_BOLD);
        tile.setGravity(Gravity.CENTER);
        GradientDrawable tileBg = new GradientDrawable();
        tileBg.setColor(COL_ICON_TILE_BG);
        tileBg.setCornerRadius(dp(ctx, 9));
        tile.setBackground(tileBg);
        LinearLayout.LayoutParams tileLp = new LinearLayout.LayoutParams(dp(ctx, 28), dp(ctx, 28));
        tileLp.setMarginEnd(dp(ctx, 11));
        row.addView(tile, tileLp);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);

        int align = isRtl ? Gravity.RIGHT : Gravity.LEFT;
        TextView t = new TextView(ctx);
        t.setText(titleText);
        t.setTextColor(COL_TEXT_PRIMARY);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(align);
        textCol.addView(t);

        TextView d = new TextView(ctx);
        d.setText(descText);
        d.setTextColor(COL_TEXT_SECONDARY);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
        d.setLineSpacing(0f, 1.15f);
        d.setGravity(align);
        d.setPadding(0, dp(ctx, 2), 0, 0);
        textCol.addView(d);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return row;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    private static final class LocalizedCopy {
        final String subtitle;
        final String kicker;
        final String checkingUpdate;
        final String upToDate;
        final String updateAvailable;
        final String updateCheckFailed;
        final String checkAction;
        final String updateAction;
        final String dontShowAgain;
        final String repoLabel;
        final String continueLabel;
        final String[][] rows;

        LocalizedCopy(
                String subtitle, String kicker,
                String checkingUpdate, String upToDate, String updateAvailable, String updateCheckFailed,
                String checkAction, String updateAction,
                String dontShowAgain, String repoLabel, String continueLabel, String[][] rows
        ) {
            this.subtitle = subtitle;
            this.kicker = kicker;
            this.checkingUpdate = checkingUpdate;
            this.upToDate = upToDate;
            this.updateAvailable = updateAvailable;
            this.updateCheckFailed = updateCheckFailed;
            this.checkAction = checkAction;
            this.updateAction = updateAction;
            this.dontShowAgain = dontShowAgain;
            this.repoLabel = repoLabel;
            this.continueLabel = continueLabel;
            this.rows = rows;
        }
    }

    private static LocalizedCopy copyFor(String lang) {
        if ("fa".equals(lang)) {
            return new LocalizedCopy(
                    "نسخه 3.6.5  •  پچ v" + PatchUpdateChecker.PATCH_VERSION,
                    "تغییرات این نسخه",
                    "در حال بررسی نسخه جدید...",
                    "به‌روز هستید (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "نسخه جدید v{v} در Morphe آماده است",
                    "خطا در بررسی آپدیت",
                    "بررسی",
                    "آپدیت",
                    "در شروع برنامه نمایش داده نشود",
                    "GitHub",
                    "تایید",
                    new String[][]{
                            {"بدون تبلیغات و تله‌متری", "SDKهای تبلیغاتی، ردیابی و لاگ‌های اضافی حذف شدند (~۱۶ مگابایت سبک‌تر)."},
                            {"بدون محدودیت زمانی و بنر", "تایمر ۹۰ دقیقه‌ای قطع اتصال، بنرهای VIP و پاپ‌آپ‌ها غیرفعال شدند."},
                            {"فقط سرورهای رایگان", "۵۲ سرور قفل‌شده‌ی VIP مخفی شدند تا فقط ۱۳ گروه رایگان نمایش داده شود."},
                            {"کاشی سریع J", "اتصال و قطع مستقیم از Quick Settings حتی وقتی برنامه بسته است."},
                            {"DNS و بای‌پس آماده", "AdGuard + Cloudflare DNS و استثنای ۲۱ اپ ایرانی از ابتدا تنظیم شده."}
                    }
            );
        }
        if ("ar".equals(lang)) {
            return new LocalizedCopy(
                    "الإصدار 3.6.5  •  الباتش v" + PatchUpdateChecker.PATCH_VERSION,
                    "أبرز التعديلات",
                    "جاري التحقق من التحديثات...",
                    "أنت على أحدث إصدار (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "يتوفر تحديث v{v} عبر Morphe",
                    "تعذر التحقق من التحديث",
                    "تحقق",
                    "تحديث",
                    "عدم الإظهار عند التشغيل",
                    "GitHub",
                    "حسناً",
                    new String[][]{
                            {"بدون إعلانات أو تتبع", "تمت إزالة حزم الإعلانات والتحليلات والسجلات (~16 ميجابايت أخف)."},
                            {"بدون مؤقت أو إشعارات VIP", "تعطيل فصل الاتصال بعد 90 دقيقة والبنرات والنوافذ الترويجية."},
                            {"الخوادم المجانية فقط", "إخفاء 52 خادم VIP مقفل وإبقاء 13 مجموعة مجانية."},
                            {"زر الإعدادات السريعة J", "اتصال وفصل مباشر حتى عند إغلاق التطبيق."},
                            {"DNS وقائمة استثناء جاهزة", "AdGuard + Cloudflare DNS واستثناء 21 تطبيقاً افتراضياً."}
                    }
            );
        }
        if ("ru".equals(lang)) {
            return new LocalizedCopy(
                    "3.6.5  •  Патч v" + PatchUpdateChecker.PATCH_VERSION,
                    "ЧТО ИЗМЕНЕНО",
                    "Проверка обновлений...",
                    "Актуальная версия (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "Доступно v{v} в Morphe",
                    "Не удалось проверить",
                    "Проверить",
                    "Обновить",
                    "Не показывать при запуске",
                    "GitHub",
                    "Готово",
                    new String[][]{
                            {"Без рекламы и телеметрии", "Удалены рекламные SDK, аналитика и логи (~16 МБ легче)."},
                            {"Без таймера и промо", "Отключён 90-минутный таймер и баннеры VIP."},
                            {"Только бесплатные серверы", "Скрыты 52 заблокированных VIP-сервера (13 бесплатных групп)."},
                            {"Плитка Quick Settings J", "Подключение и отключение даже при закрытом приложении."},
                            {"DNS и готовый обход", "AdGuard + Cloudflare DNS и преднастроенный список исключений."}
                    }
            );
        }
        if ("tr".equals(lang)) {
            return new LocalizedCopy(
                    "3.6.5  •  Yama v" + PatchUpdateChecker.PATCH_VERSION,
                    "NELER DEĞİŞTİ",
                    "Güncellemeler kontrol ediliyor...",
                    "Güncel sürüm (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "Morphe'da v{v} mevcut",
                    "Kontrol edilemedi",
                    "Kontrol et",
                    "Güncelle",
                    "Açılışta gösterme",
                    "GitHub",
                    "Tamam",
                    new String[][]{
                            {"Reklam ve telemetri yok", "Reklam SDK'ları, takip ve günlükler kaldırıldı (~16 MB hafif)."},
                            {"Süre sınırı ve banner yok", "90 dakikalık zamanlayıcı ve VIP uyarıları kapatıldı."},
                            {"Sadece ücretsiz sunucular", "52 kilitli VIP sunucu gizlendi (13 ücretsiz grup)."},
                            {"Hızlı Ayar kutucuğu J", "Uygulama kapalıyken bile bağlanır/keser."},
                            {"DNS ve hazır bypass", "AdGuard + Cloudflare DNS ve 21 önceden seçili uygulama."}
                    }
            );
        }
        if ("zh".equals(lang)) {
            return new LocalizedCopy(
                    "3.6.5  •  补丁 v" + PatchUpdateChecker.PATCH_VERSION,
                    "主要改进",
                    "正在检查更新...",
                    "已是最新版本 (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "Morphe 有新版本 v{v}",
                    "检查更新失败",
                    "检查",
                    "更新",
                    "启动时不再显示",
                    "GitHub",
                    "完成",
                    new String[][]{
                            {"无广告与遥测", "移除广告 SDK、统计与冗余日志（体积减少约 16 MB）。"},
                            {"无时长限制与弹窗", "禁用 90 分钟断开计时及 VIP 横幅提示。"},
                            {"仅显示免费服务器", "隐藏 52 个不可选 VIP 节点，保留 13 个免费分组。"},
                            {"快捷磁贴 J", "关闭应用时也可直接连接或断开。"},
                            {"DNS 与预设分流", "内置 AdGuard + Cloudflare DNS 与 21 个绕过应用。"}
                    }
            );
        }
        return new LocalizedCopy(
                "v3.6.5  •  Patch v" + PatchUpdateChecker.PATCH_VERSION,
                "WHAT'S INCLUDED",
                "Checking for updates...",
                "Up to date (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                "v{v} ready in Morphe Manager",
                "Update check failed",
                "Check",
                "Update",
                "Don't show on launch",
                "GitHub",
                "Done",
                new String[][]{
                        {"Ad-free & lighter", "Ad SDKs, trackers, and logs removed (~16 MB smaller)."},
                        {"No timeout or banners", "90-minute cutoff, VIP banners, and promo prompts disabled."},
                        {"Free servers only", "52 locked VIP entries hidden; 13 free groups kept."},
                        {"Quick Settings tile", "Monochrome J tile connects or disconnects without opening the app."},
                        {"DNS & preset bypass", "AdGuard + Cloudflare DNS and 21 Iranian apps bypassed by default."}
                }
        );
    }
}
