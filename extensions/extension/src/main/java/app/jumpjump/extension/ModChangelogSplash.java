package app.jumpjump.extension;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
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
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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

    // Ground-up Bento-Editorial dark palette
    private static final int COL_SCRIM = 0xD406080E;
    private static final int COL_SHEET_BG = 0xFF10131B;
    private static final int COL_SHEET_BORDER = 0xFF242C3D;
    private static final int COL_HANDLE = 0xFF334155;
    private static final int COL_TILE_BG = 0xFF161B26;
    private static final int COL_TILE_BORDER = 0xFF222B3D;
    private static final int COL_STRIP_BG = 0xFF141923;
    private static final int COL_STRIP_BORDER = 0xFF1F2738;
    private static final int COL_SURFACE_ALT = 0xFF181E2B;
    private static final int COL_BORDER = 0xFF283347;
    private static final int COL_PILL_BG = 0xE6131824;
    private static final int COL_PILL_BORDER = 0xFF2A354D;

    private static final int COL_TEXT_PRIMARY = 0xFFF8FAFC;
    private static final int COL_TEXT_SECONDARY = 0xFF94A3B8;
    private static final int COL_TEXT_MUTED = 0xFF7B879B;

    private static final int COL_METRIC_CYAN = 0xFF38BDF8;
    private static final int COL_METRIC_BLUE = 0xFF60A5FA;
    private static final int COL_METRIC_EMERALD = 0xFF34D399;
    private static final int COL_METRIC_INDIGO = 0xFF818CF8;

    private static final int COL_CTA_START = 0xFF3B82F6;
    private static final int COL_CTA_END = 0xFF0EA5E9;

    private static final int COL_STATUS_IDLE_BG = 0xFF1A2130;
    private static final int COL_STATUS_OK_BG = 0xFF13222E;
    private static final int COL_STATUS_OK_BORDER = 0xFF1E3A52;
    private static final int COL_STATUS_UPD_BG = 0xFF102A1E;
    private static final int COL_STATUS_UPD_BORDER = 0xFF22C55E;
    private static final int COL_STATUS_UPD_TEXT = 0xFF4ADE80;
    private static final int COL_TOGGLE_ON_BG = 0xFF163052;
    private static final int COL_TOGGLE_ON_BORDER = 0xFF3B82F6;
    private static final int COL_TOGGLE_OFF_BG = 0xFF1C2230;
    private static final int COL_TOGGLE_OFF_BORDER = 0xFF2C3548;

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
                    dotBg.setColor(COL_METRIC_CYAN);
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
                    scheduleHomeCheck(activity, 2400L);
                    Log.i("JJ_SPLASH", "Attached Home-only MOD pill");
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
            StartupProgressHud.markHomeReached();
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
                        if (onHome) {
                            StartupProgressHud.markHomeReached();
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
                bg.setColor(hasUpdate ? COL_STATUS_UPD_BORDER : COL_METRIC_CYAN);
                dot.setBackground(bg);
            }
        }
        if (badgePillBgRef != null) {
            GradientDrawable pillBg = badgePillBgRef.get();
            if (pillBg != null) {
                pillBg.setColor(hasUpdate ? COL_STATUS_UPD_BG : COL_PILL_BG);
                pillBg.setStroke(dp(ctx, 1), hasUpdate ? COL_STATUS_UPD_BORDER : COL_PILL_BORDER);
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
                    Log.e("JJ_SPLASH", "Failed to show Bento sheet", t);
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
        final LocalizedCopy copy = copyFor(lang);

        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        // Full-screen dim scrim
        FrameLayout scrim = new FrameLayout(activity);
        scrim.setBackgroundColor(COL_SCRIM);
        scrim.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        // Floating Bento-Editorial card sheet (rounded all 4 corners, inset margins)
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setClickable(true);
        if (isRtl) {
            card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            card.setTextDirection(View.TEXT_DIRECTION_RTL);
        } else {
            card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            card.setTextDirection(View.TEXT_DIRECTION_LTR);
        }
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(COL_SHEET_BG);
        cardBg.setCornerRadius(dp(activity, 28));
        cardBg.setStroke(dp(activity, 1), COL_SHEET_BORDER);
        card.setBackground(cardBg);
        card.setPadding(dp(activity, 18), dp(activity, 10), dp(activity, 18), dp(activity, 18));

        // Top subtle handle
        View handle = new View(activity);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setColor(COL_HANDLE);
        handleBg.setCornerRadius(dp(activity, 999));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(activity, 32), dp(activity, 4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(activity, 16);
        card.addView(handle, handleLp);

        // Open typographic header + inline interactive Update Pill
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.bottomMargin = dp(activity, 16);

        LinearLayout titleCol = new LinearLayout(activity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tcLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tcLp.setMarginEnd(dp(activity, 10));

        TextView brand = new TextView(activity);
        brand.setText("JumpJump");
        brand.setTextColor(COL_TEXT_PRIMARY);
        brand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        titleCol.addView(brand);

        TextView meta = new TextView(activity);
        meta.setText(copy.meta);
        meta.setTextColor(COL_TEXT_MUTED);
        meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        meta.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        meta.setPadding(0, dp(activity, 2), 0, 0);
        titleCol.addView(meta);

        header.addView(titleCol, tcLp);

        // Inline interactive Update Pill
        final TextView statusPill = new TextView(activity);
        statusPill.setText(copy.pillChecking);
        statusPill.setTextColor(COL_TEXT_SECONDARY);
        statusPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        statusPill.setTypeface(Typeface.DEFAULT_BOLD);
        statusPill.setPadding(dp(activity, 12), dp(activity, 7), dp(activity, 12), dp(activity, 7));
        final GradientDrawable statusPillBg = new GradientDrawable();
        statusPillBg.setColor(COL_STATUS_IDLE_BG);
        statusPillBg.setCornerRadius(dp(activity, 999));
        statusPillBg.setStroke(dp(activity, 1), COL_BORDER);
        statusPill.setBackground(statusPillBg);
        header.addView(statusPill, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final String[] updateUrlHolder = new String[]{REPO_URL + "/releases"};
        final boolean[] hasUpdateHolder = new boolean[]{false};
        final PatchUpdateChecker.Callback updateCb = new PatchUpdateChecker.Callback() {
            @Override
            public void onResult(boolean hasUpdate, String latestVersion, String releaseUrl, String statusKey) {
                updatePillIndicator(activity, hasUpdate);
                hasUpdateHolder[0] = hasUpdate;
                updateUrlHolder[0] = (releaseUrl != null && !releaseUrl.isEmpty()) ? releaseUrl : (REPO_URL + "/releases");
                if (hasUpdate) {
                    statusPill.setText(copy.pillUpdate.replace("{v}", latestVersion));
                    statusPill.setTextColor(COL_STATUS_UPD_TEXT);
                    statusPillBg.setColor(COL_STATUS_UPD_BG);
                    statusPillBg.setStroke(dp(activity, 1), COL_STATUS_UPD_BORDER);
                } else if ("up_to_date".equals(statusKey) || "no_release".equals(statusKey)) {
                    statusPill.setText(copy.pillLatest);
                    statusPill.setTextColor(COL_METRIC_CYAN);
                    statusPillBg.setColor(COL_STATUS_OK_BG);
                    statusPillBg.setStroke(dp(activity, 1), COL_STATUS_OK_BORDER);
                } else {
                    statusPill.setText(copy.pillRetry);
                    statusPill.setTextColor(COL_TEXT_SECONDARY);
                    statusPillBg.setColor(COL_STATUS_IDLE_BG);
                    statusPillBg.setStroke(dp(activity, 1), COL_BORDER);
                }
            }
        };
        statusPill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasUpdateHolder[0]) {
                    PatchUpdateChecker.openMorpheOrReleases(activity, updateUrlHolder[0]);
                } else {
                    statusPill.setText(copy.pillChecking);
                    PatchUpdateChecker.checkInBackground(activity, true, updateCb);
                }
            }
        });
        card.addView(header, headerLp);
        PatchUpdateChecker.checkInBackground(activity, forced, updateCb);

        // 2x2 Bento Metric Grid
        int[] metricColors = new int[]{
                COL_METRIC_CYAN, COL_METRIC_BLUE, COL_METRIC_EMERALD, COL_METRIC_INDIGO
        };
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout gridRow = new LinearLayout(activity);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            gridRow.setBaselineAligned(false);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(activity, 10);

            for (int colIdx = 0; colIdx < 2; colIdx++) {
                int idx = rowIdx * 2 + colIdx;
                String[] tileData = copy.tiles[idx];
                View tile = buildBentoTile(activity, tileData[0], metricColors[idx], tileData[1], tileData[2], isRtl);
                LinearLayout.LayoutParams tileLp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (colIdx == 0) {
                    tileLp.setMarginEnd(dp(activity, 10));
                }
                gridRow.addView(tile, tileLp);
            }
            card.addView(gridRow, rowLp);
        }

        // Clean Auto-Show Toggle Strip (replaces stock CheckBox)
        final boolean[] showOnLaunchHolder = new boolean[]{!prefs.getBoolean(KEY_HIDE, false)};
        LinearLayout toggleStrip = new LinearLayout(activity);
        toggleStrip.setOrientation(LinearLayout.HORIZONTAL);
        toggleStrip.setGravity(Gravity.CENTER_VERTICAL);
        toggleStrip.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 12), dp(activity, 10));
        GradientDrawable stripBg = new GradientDrawable();
        stripBg.setColor(COL_STRIP_BG);
        stripBg.setCornerRadius(dp(activity, 14));
        stripBg.setStroke(dp(activity, 1), COL_STRIP_BORDER);
        toggleStrip.setBackground(stripBg);
        LinearLayout.LayoutParams stripLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stripLp.bottomMargin = dp(activity, 14);

        TextView toggleLabel = new TextView(activity);
        toggleLabel.setText(copy.showOnLaunch);
        toggleLabel.setTextColor(COL_TEXT_SECONDARY);
        toggleLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        toggleLabel.setGravity(isRtl ? Gravity.RIGHT : Gravity.LEFT);
        toggleStrip.addView(toggleLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView toggleBadge = new TextView(activity);
        toggleBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        toggleBadge.setTypeface(Typeface.DEFAULT_BOLD);
        toggleBadge.setPadding(dp(activity, 11), dp(activity, 4), dp(activity, 11), dp(activity, 4));
        final GradientDrawable toggleBg = new GradientDrawable();
        toggleBg.setCornerRadius(dp(activity, 999));
        toggleBadge.setBackground(toggleBg);
        applyToggleStyle(activity, toggleBadge, toggleBg, showOnLaunchHolder[0], copy);
        LinearLayout.LayoutParams tbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tbLp.setMarginStart(dp(activity, 10));
        toggleStrip.addView(toggleBadge, tbLp);

        toggleStrip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showOnLaunchHolder[0] = !showOnLaunchHolder[0];
                applyToggleStyle(activity, toggleBadge, toggleBg, showOnLaunchHolder[0], copy);
            }
        });
        card.addView(toggleStrip, stripLp);

        // Footer Action Row: GitHub + Continue
        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 46));

        Button repoBtn = new Button(activity);
        repoBtn.setText(copy.repoLabel);
        repoBtn.setTextColor(COL_TEXT_PRIMARY);
        repoBtn.setAllCaps(false);
        repoBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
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
        LinearLayout.LayoutParams repoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.72f);
        repoLp.setMarginEnd(dp(activity, 10));
        actions.addView(repoBtn, repoLp);

        Button doneBtn = new Button(activity);
        doneBtn.setText(copy.continueLabel);
        doneBtn.setTextColor(Color.WHITE);
        doneBtn.setAllCaps(false);
        doneBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        doneBtn.setTypeface(Typeface.DEFAULT_BOLD);
        doneBtn.setStateListAnimator(null);
        doneBtn.setPadding(0, 0, 0, 0);
        GradientDrawable doneBg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{COL_CTA_START, COL_CTA_END}
        );
        doneBg.setCornerRadius(dp(activity, 14));
        doneBtn.setBackground(doneBg);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        LinearLayout.LayoutParams doneLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.28f);
        actions.addView(doneBtn, doneLp);

        card.addView(actions, actionsLp);

        int navH = sysDimen(activity, "navigation_bar_height", 16);
        FrameLayout.LayoutParams cardLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        cardLp.leftMargin = dp(activity, 12);
        cardLp.rightMargin = dp(activity, 12);
        cardLp.bottomMargin = Math.max(navH + dp(activity, 10), dp(activity, 16));
        scrim.addView(card, cardLp);

        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                try {
                    prefs.edit().putBoolean(KEY_HIDE, !showOnLaunchHolder[0]).apply();
                } catch (Throwable ignored) {
                }
                if (activeDialogRef != null && activeDialogRef.get() == d) {
                    activeDialogRef = null;
                }
                StartupProgressHud.setSuspended(false);
                scheduleHomeCheck(activity, 200L);
            }
        });

        dialog.setContentView(scrim);
        Window dw = dialog.getWindow();
        if (dw != null) {
            dw.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dw.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dw.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        }

        StartupProgressHud.setSuspended(true);
        card.setTranslationY(dp(activity, 40));
        card.setAlpha(0f);
        activeDialogRef = new WeakReference<Dialog>(dialog);
        dialog.show();
        card.animate().translationY(0f).alpha(1f).setDuration(220L).start();
        Log.i("JJ_SPLASH", "Displayed Bento Mod Info sheet for lang=" + lang + " forced=" + forced);
    }

    private static void applyToggleStyle(
            Context ctx, TextView badge, GradientDrawable bg, boolean enabled, LocalizedCopy copy
    ) {
        badge.setText(enabled ? copy.toggleOn : copy.toggleOff);
        badge.setTextColor(enabled ? COL_METRIC_CYAN : COL_TEXT_MUTED);
        bg.setColor(enabled ? COL_TOGGLE_ON_BG : COL_TOGGLE_OFF_BG);
        bg.setStroke(dp(ctx, 1), enabled ? COL_TOGGLE_ON_BORDER : COL_TOGGLE_OFF_BORDER);
    }

    private static View buildBentoTile(
            Context ctx, String metric, int metricColor, String titleText, String descText, boolean isRtl
    ) {
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(ctx, 13), dp(ctx, 12), dp(ctx, 13), dp(ctx, 12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(COL_TILE_BG);
        bg.setCornerRadius(dp(ctx, 16));
        bg.setStroke(dp(ctx, 1), COL_TILE_BORDER);
        tile.setBackground(bg);

        int align = isRtl ? Gravity.RIGHT : Gravity.LEFT;

        TextView m = new TextView(ctx);
        m.setText(metric);
        m.setTextColor(metricColor);
        m.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        m.setTypeface(Typeface.DEFAULT_BOLD);
        m.setGravity(align);
        tile.addView(m);

        TextView t = new TextView(ctx);
        t.setText(titleText);
        t.setTextColor(COL_TEXT_PRIMARY);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setGravity(align);
        t.setPadding(0, dp(ctx, 6), 0, 0);
        tile.addView(t);

        TextView d = new TextView(ctx);
        d.setText(descText);
        d.setTextColor(COL_TEXT_SECONDARY);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.2f);
        d.setLineSpacing(0f, 1.15f);
        d.setGravity(align);
        d.setPadding(0, dp(ctx, 2), 0, 0);
        tile.addView(d);

        return tile;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    private static final class LocalizedCopy {
        final String meta;
        final String pillChecking;
        final String pillLatest;
        final String pillUpdate;
        final String pillRetry;
        final String showOnLaunch;
        final String toggleOn;
        final String toggleOff;
        final String repoLabel;
        final String continueLabel;
        final String[][] tiles; // {metric, title, caption}

        LocalizedCopy(
                String meta, String pillChecking, String pillLatest, String pillUpdate, String pillRetry,
                String showOnLaunch, String toggleOn, String toggleOff,
                String repoLabel, String continueLabel, String[][] tiles
        ) {
            this.meta = meta;
            this.pillChecking = pillChecking;
            this.pillLatest = pillLatest;
            this.pillUpdate = pillUpdate;
            this.pillRetry = pillRetry;
            this.showOnLaunch = showOnLaunch;
            this.toggleOn = toggleOn;
            this.toggleOff = toggleOff;
            this.repoLabel = repoLabel;
            this.continueLabel = continueLabel;
            this.tiles = tiles;
        }
    }

    private static LocalizedCopy copyFor(String lang) {
        if ("fa".equals(lang)) {
            return new LocalizedCopy(
                    "نسخه 3.6.5  ·  پچ v" + PatchUpdateChecker.PATCH_VERSION,
                    "بررسی…",
                    "✓ به‌روز",
                    "↑ v{v}",
                    "↻ تلاش مجدد",
                    "نمایش در شروع برنامه",
                    "روشن",
                    "خاموش",
                    "GitHub ↗",
                    "ادامه",
                    new String[][]{
                            {"-23 MB", "سبک و بدون تبلیغ", "حذف SDK تبلیغات، تله‌متری و لاگ"},
                            {"∞", "بدون محدودیت", "حذف تایمر ۹۰ دقیقه‌ای و بنر VIP"},
                            {"13 رایگان", "فقط سرور آزاد", "مخفی شدن ۵۲ سرور قفل‌شده VIP"},
                            {"DNS + QS", "آماده اتصال", "AdGuard DNS، ۲۱ بای‌پس و کاشی J"}
                    }
            );
        }
        if ("ar".equals(lang)) {
            return new LocalizedCopy(
                    "الإصدار 3.6.5  ·  الباتش v" + PatchUpdateChecker.PATCH_VERSION,
                    "تحقق…",
                    "✓ محدث",
                    "↑ v{v}",
                    "↻ إعادة",
                    "إظهار عند التشغيل",
                    "مفعّل",
                    "متوقف",
                    "GitHub ↗",
                    "متابعة",
                    new String[][]{
                            {"-23 MB", "أخف وبلا إعلانات", "إزالة الإعلانات والتتبع والسجلات"},
                            {"∞", "بلا قيود", "إلغاء مؤقت 90 دقيقة وبنرات VIP"},
                            {"13 مجاني", "خوادم مجانية", "إخفاء 52 خادم VIP مقفل"},
                            {"DNS + QS", "جاهز للعمل", "AdGuard DNS و21 استثناء وزر J"}
                    }
            );
        }
        if ("ru".equals(lang)) {
            return new LocalizedCopy(
                    "3.6.5  ·  Патч v" + PatchUpdateChecker.PATCH_VERSION,
                    "Проверка…",
                    "✓ Актуален",
                    "↑ v{v}",
                    "↻ Повтор",
                    "Показывать при запуске",
                    "ВКЛ",
                    "ВЫКЛ",
                    "GitHub ↗",
                    "Продолжить",
                    new String[][]{
                            {"-23 MB", "Без рекламы", "Удалены рекламные SDK и логи"},
                            {"∞", "Без лимитов", "Нет таймера 90 мин и баннеров"},
                            {"13 Free", "Только бесплатные", "Скрыты 52 VIP-сервера"},
                            {"DNS + QS", "Всё настроено", "AdGuard DNS, обход и плитка J"}
                    }
            );
        }
        if ("tr".equals(lang)) {
            return new LocalizedCopy(
                    "3.6.5  ·  Yama v" + PatchUpdateChecker.PATCH_VERSION,
                    "Kontrol…",
                    "✓ Güncel",
                    "↑ v{v}",
                    "↻ Tekrar",
                    "Açılışta göster",
                    "AÇIK",
                    "KAPALI",
                    "GitHub ↗",
                    "Devam",
                    new String[][]{
                            {"-23 MB", "Reklamsız", "Reklam SDK'ları ve takip silindi"},
                            {"∞", "Sınırsız", "90 dk sınırı ve VIP uyarıları yok"},
                            {"13 Ücretsiz", "Ücretsiz sunucular", "52 kilitli VIP sunucu gizli"},
                            {"DNS + QS", "Hazır kurulum", "AdGuard DNS, bypass ve J kutusu"}
                    }
            );
        }
        if ("zh".equals(lang)) {
            return new LocalizedCopy(
                    "3.6.5  ·  补丁 v" + PatchUpdateChecker.PATCH_VERSION,
                    "检查中…",
                    "✓ 最新",
                    "↑ v{v}",
                    "↻ 重试",
                    "启动时显示",
                    "开启",
                    "关闭",
                    "GitHub ↗",
                    "继续",
                    new String[][]{
                            {"-23 MB", "精简无广告", "移除广告 SDK、遥测与日志"},
                            {"∞", "无时长限制", "禁用 90 分钟断开与 VIP 弹窗"},
                            {"13 免费", "仅免费节点", "隐藏 52 个不可选 VIP 服务器"},
                            {"DNS + QS", "开箱即用", "AdGuard DNS、分流与 J 磁贴"}
                    }
            );
        }
        return new LocalizedCopy(
                "3.6.5  ·  Patch v" + PatchUpdateChecker.PATCH_VERSION,
                "Checking…",
                "✓ Latest",
                "↑ v{v}",
                "↻ Retry",
                "Show on launch",
                "ON",
                "OFF",
                "GitHub ↗",
                "Continue",
                new String[][]{
                        {"-23 MB", "Clean & Ad-Free", "Ads, trackers & dead libs removed"},
                        {"∞", "Unlimited", "No 90m cutoff or VIP prompts"},
                        {"13 Free", "Free Servers", "52 locked VIP nodes hidden"},
                        {"DNS + QS", "Ready to Run", "AdGuard DNS, 21 bypass & J tile"}
                }
        );
    }
}
