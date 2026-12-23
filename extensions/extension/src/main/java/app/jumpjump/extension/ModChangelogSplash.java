package app.jumpjump.extension;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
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
    private static volatile boolean shownInProcess = false;
    private static WeakReference<Dialog> activeDialogRef = null;
    private static WeakReference<View> badgeDotRef = null;

    private ModChangelogSplash() {
    }

    public static void showIfNeeded(final Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            registerShortcuts(activity);
            attachBadgeOverlay(activity);
            if (isShowInfoIntent(activity.getIntent())) {
                shownInProcess = true;
                postDialog(activity, true);
                return;
            }
            if (shownInProcess) {
                return;
            }
            final SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs.getBoolean(KEY_HIDE, false)) {
                PatchUpdateChecker.checkAndPromptOnLaunch(activity);
                return;
            }
            shownInProcess = true;
            postDialog(activity, false);
        } catch (Throwable t) {
            Log.e("JJ_SPLASH", "showIfNeeded error", t);
        }
    }

    private static void attachBadgeOverlay(final Activity activity) {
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
                    if (activity.isFinishing() || activity.isDestroyed()) {
                        return;
                    }
                    ViewGroup content = activity.findViewById(android.R.id.content);
                    if (content == null || content.findViewWithTag(BADGE_TAG) != null) {
                        return;
                    }
                    FrameLayout hit = new FrameLayout(activity);
                    hit.setTag(BADGE_TAG);
                    hit.setContentDescription("Mod Info & Updates");
                    hit.setClickable(true);
                    hit.setFocusable(true);

                    // Subtle indicator dot shown only when a newer patch release is detected.
                    final View updateDot = new View(activity);
                    GradientDrawable dotBg = new GradientDrawable();
                    dotBg.setShape(GradientDrawable.OVAL);
                    dotBg.setColor(0xFF22C55E);
                    updateDot.setBackground(dotBg);
                    updateDot.setVisibility(View.GONE);
                    FrameLayout.LayoutParams dotLp = new FrameLayout.LayoutParams(
                            dp(activity, 7), dp(activity, 7), Gravity.TOP | Gravity.START);
                    dotLp.topMargin = dp(activity, 6);
                    dotLp.leftMargin = dp(activity, 4);
                    hit.addView(updateDot, dotLp);
                    badgeDotRef = new WeakReference<View>(updateDot);

                    hit.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            postDialog(activity, true);
                        }
                    });

                    int statusH = sysDimen(activity, "status_bar_height", 28);
                    FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                            dp(activity, 98), dp(activity, 26), Gravity.TOP | Gravity.END);
                    lp.topMargin = Math.max(statusH - dp(activity, 2), dp(activity, 24));
                    lp.rightMargin = dp(activity, 4);
                    content.addView(hit, lp);
                    hit.bringToFront();

                    PatchUpdateChecker.checkInBackground(activity, false, new PatchUpdateChecker.Callback() {
                        @Override
                        public void onResult(boolean hasUpdate, String latestVersion, String releaseUrl, String statusKey) {
                            setBadgeDotVisible(hasUpdate);
                        }
                    });
                    Log.i("JJ_SPLASH", "Attached clickable overlay over 3.6.5 MOD badge");
                } catch (Throwable t) {
                    Log.e("JJ_SPLASH", "attachBadgeOverlay error", t);
                }
            }
        });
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
                    Log.e("JJ_SPLASH", "Failed to show changelog splash", t);
                }
            }
        }, forced ? 100L : 300L);
    }

    private static void setBadgeDotVisible(boolean visible) {
        if (badgeDotRef == null) {
            return;
        }
        View dot = badgeDotRef.get();
        if (dot != null) {
            dot.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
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
                    .setShortLabel(isFa ? "تغییرات مود" : (isAr ? "معلومات المعدّل" : "Mod Info"))
                    .setLongLabel(isFa ? "نمایش تغییرات نسخه‌ی مودشده" : (isAr ? "عرض الفروقات مع الأصلية" : "Show Mod Changelog"))
                    .setIcon(Icon.createWithResource(activity, android.R.drawable.ic_menu_info_details))
                    .setIntent(infoIntent)
                    .build();

            Intent repoIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL));
            ShortcutInfo repoShortcut = new ShortcutInfo.Builder(activity, "patch_repo")
                    .setShortLabel(isFa ? "ریپوی پچ" : (isAr ? "مستودع الباتش" : "Patch Repo"))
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
                android.app.LocaleManager lm = ctx.getSystemService(android.app.LocaleManager.class);
                if (lm != null && !lm.getApplicationLocales().isEmpty()) {
                    Locale loc = lm.getApplicationLocales().get(0);
                    if (loc != null && loc.getLanguage() != null) {
                        return loc.getLanguage().toLowerCase(Locale.US);
                    }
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
        String lang = currentLang(activity);
        boolean isRtl = "fa".equals(lang) || "ar".equals(lang);
        LocalizedCopy copy = copyFor(lang);

        final Dialog dialog = new Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setCancelable(true);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        if (isRtl) {
            root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            root.setTextDirection(View.TEXT_DIRECTION_RTL);
        } else {
            root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            root.setTextDirection(View.TEXT_DIRECTION_LTR);
        }
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF0A101E, 0xFF101B32, 0xFF0B1324}
        );
        root.setBackground(bg);
        int padH = dp(activity, 20);
        int padTop = Math.max(sysDimen(activity, "status_bar_height", 28) + dp(activity, 16), dp(activity, 40));
        int padBottom = Math.max(sysDimen(activity, "navigation_bar_height", 20) + dp(activity, 14), dp(activity, 28));
        root.setPadding(padH, padTop, padH, padBottom);

        // Badge pill
        TextView badge = new TextView(activity);
        badge.setText("JumpJump VPN 3.6.5  •  MOD");
        badge.setTextColor(0xFF93C5FD);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        badge.setPadding(dp(activity, 14), dp(activity, 6), dp(activity, 14), dp(activity, 6));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setColor(0xFF142442);
        badgeBg.setCornerRadius(dp(activity, 999));
        badgeBg.setStroke(dp(activity, 1), 0xFF2563EB);
        badge.setBackground(badgeBg);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.gravity = Gravity.CENTER_HORIZONTAL;
        badgeLp.bottomMargin = dp(activity, 14);
        root.addView(badge, badgeLp);

        // Title
        TextView title = new TextView(activity);
        title.setText(copy.title);
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleLp.bottomMargin = dp(activity, 6);
        root.addView(title, titleLp);

        // Subtitle
        TextView subtitle = new TextView(activity);
        subtitle.setText(copy.subtitle);
        subtitle.setTextColor(0xFF94A3B8);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.bottomMargin = dp(activity, 12);
        root.addView(subtitle, subLp);

        // Update status pill (tappable to force refresh or open release page)
        final TextView updatePill = new TextView(activity);
        updatePill.setText(copy.checkingUpdate);
        updatePill.setTextColor(0xFFCBD5E1);
        updatePill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        updatePill.setGravity(Gravity.CENTER);
        updatePill.setPadding(dp(activity, 12), dp(activity, 7), dp(activity, 12), dp(activity, 7));
        final GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(0xFF142038);
        pillBg.setCornerRadius(dp(activity, 10));
        pillBg.setStroke(dp(activity, 1), 0xFF2B4166);
        updatePill.setBackground(pillBg);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.bottomMargin = dp(activity, 14);
        root.addView(updatePill, pillLp);

        final LocalizedCopy finalCopy = copy;
        final String[] updateUrlHolder = new String[]{REPO_URL + "/releases"};
        final boolean[] hasUpdateHolder = new boolean[]{false};
        final PatchUpdateChecker.Callback updateCb = new PatchUpdateChecker.Callback() {
            @Override
            public void onResult(boolean hasUpdate, String latestVersion, String releaseUrl, String statusKey) {
                setBadgeDotVisible(hasUpdate);
                hasUpdateHolder[0] = hasUpdate;
                updateUrlHolder[0] = (releaseUrl != null && !releaseUrl.isEmpty()) ? releaseUrl : (REPO_URL + "/releases");
                if (hasUpdate) {
                    updatePill.setText(finalCopy.updateAvailable.replace("{v}", latestVersion));
                    updatePill.setTextColor(0xFFDCFCE7);
                    pillBg.setColor(0xFF14532D);
                    pillBg.setStroke(dp(activity, 1), 0xFF22C55E);
                } else if ("up_to_date".equals(statusKey) || "no_release".equals(statusKey)) {
                    updatePill.setText(finalCopy.upToDate);
                    updatePill.setTextColor(0xFF93C5FD);
                    pillBg.setColor(0xFF142038);
                    pillBg.setStroke(dp(activity, 1), 0xFF2B4166);
                } else {
                    updatePill.setText(finalCopy.updateCheckFailed);
                    updatePill.setTextColor(0xFF94A3B8);
                    pillBg.setColor(0xFF142038);
                    pillBg.setStroke(dp(activity, 1), 0xFF2B4166);
                }
            }
        };
        updatePill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (hasUpdateHolder[0]) {
                    PatchUpdateChecker.openMorpheOrReleases(activity, updateUrlHolder[0]);
                } else {
                    updatePill.setText(finalCopy.checkingUpdate);
                    PatchUpdateChecker.checkInBackground(activity, true, updateCb);
                }
            }
        });
        PatchUpdateChecker.checkInBackground(activity, forced, updateCb);

        // Scrollable comparison card
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        scrollLp.bottomMargin = dp(activity, 16);

        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);

        for (String[] row : copy.rows) {
            list.addView(buildDiffCard(activity, row[0], row[1], row[2], isRtl));
        }

        scroll.addView(list);
        root.addView(scroll, scrollLp);

        // Don't show again checkbox (pre-checked if already suppressed and opened via shortcut)
        final CheckBox dontShow = new CheckBox(activity);
        dontShow.setText(copy.dontShowAgain);
        dontShow.setChecked(prefs.getBoolean(KEY_HIDE, false));
        dontShow.setTextColor(0xFFCBD5E1);
        dontShow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        dontShow.setButtonTintList(ColorStateList.valueOf(0xFF3B82F6));
        LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cbLp.bottomMargin = dp(activity, 12);
        root.addView(dontShow, cbLp);

        // Action row: Patch Repo + Continue
        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 48));

        Button repoBtn = new Button(activity);
        repoBtn.setText(copy.repoLabel);
        repoBtn.setTextColor(0xFFBFDBFE);
        repoBtn.setAllCaps(false);
        repoBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        repoBtn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable repoBg = new GradientDrawable();
        repoBg.setColor(0xFF142038);
        repoBg.setCornerRadius(dp(activity, 12));
        repoBg.setStroke(dp(activity, 1), 0xFF3B82F6);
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

        Button cta = new Button(activity);
        cta.setText(copy.continueLabel);
        cta.setTextColor(Color.WHITE);
        cta.setAllCaps(false);
        cta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        cta.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(0xFF2563EB);
        btnBg.setCornerRadius(dp(activity, 12));
        cta.setBackground(btnBg);
        cta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().putBoolean(KEY_HIDE, dontShow.isChecked()).apply();
                dialog.dismiss();
            }
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.15f);
        actions.addView(cta, btnLp);

        root.addView(actions, actionsLp);

        dialog.setContentView(root);
        activeDialogRef = new WeakReference<Dialog>(dialog);
        dialog.show();
        Log.i("JJ_SPLASH", "Displayed changelog splash for lang=" + lang + " forced=" + forced);
    }

    private static View buildDiffCard(Context ctx, String heading, String origText, String modText, boolean isRtl) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(0xFF142038);
        cardBg.setCornerRadius(dp(ctx, 12));
        cardBg.setStroke(dp(ctx, 1), 0xFF233554);
        card.setBackground(cardBg);
        card.setPadding(dp(ctx, 14), dp(ctx, 11), dp(ctx, 14), dp(ctx, 11));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(ctx, 9);
        card.setLayoutParams(cardLp);

        int align = isRtl ? (Gravity.RIGHT | Gravity.CENTER_VERTICAL) : (Gravity.LEFT | Gravity.CENTER_VERTICAL);

        TextView h = new TextView(ctx);
        h.setText(heading);
        h.setTextColor(0xFFF1F5F9);
        h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setGravity(align);
        card.addView(h);

        TextView orig = new TextView(ctx);
        orig.setText("− " + origText);
        orig.setTextColor(0xFFFCA5A5);
        orig.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        orig.setGravity(align);
        orig.setPadding(0, dp(ctx, 4), 0, dp(ctx, 2));
        card.addView(orig);

        TextView mod = new TextView(ctx);
        mod.setText("+ " + modText);
        mod.setTextColor(0xFF86EFAC);
        mod.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mod.setGravity(align);
        card.addView(mod);

        return card;
    }

    private static int dp(Context ctx, int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, ctx.getResources().getDisplayMetrics()));
    }

    private static final class LocalizedCopy {
        final String title;
        final String subtitle;
        final String checkingUpdate;
        final String upToDate;
        final String updateAvailable;
        final String updateCheckFailed;
        final String dontShowAgain;
        final String repoLabel;
        final String continueLabel;
        final String[][] rows;

        LocalizedCopy(
                String title, String subtitle,
                String checkingUpdate, String upToDate, String updateAvailable, String updateCheckFailed,
                String dontShowAgain, String repoLabel, String continueLabel, String[][] rows
        ) {
            this.title = title;
            this.subtitle = subtitle;
            this.checkingUpdate = checkingUpdate;
            this.upToDate = upToDate;
            this.updateAvailable = updateAvailable;
            this.updateCheckFailed = updateCheckFailed;
            this.dontShowAgain = dontShowAgain;
            this.repoLabel = repoLabel;
            this.continueLabel = continueLabel;
            this.rows = rows;
        }
    }

    private static LocalizedCopy copyFor(String lang) {
        if ("fa".equals(lang)) {
            return new LocalizedCopy(
                    "مهم‌ترین تغییرات نسخه پچ‌شده",
                    "پچ v" + PatchUpdateChecker.PATCH_VERSION + "  •  JumpJump VPN 3.6.5",
                    "در حال بررسی نسخه جدید...",
                    "شما روی آخرین نسخه هستید (v" + PatchUpdateChecker.PATCH_VERSION + ") — برای بررسی مجدد بزنید",
                    "نسخه جدید v{v} منتشر شد — از طریق Morphe Manager آپدیت کنید",
                    "بررسی آپدیت ناموفق بود — برای تلاش مجدد بزنید",
                    "دیگر نمایش داده نشود (از شورتکات آیکون قابل باز کردن است)",
                    "ریپوی پچ",
                    "ادامه",
                    new String[][]{
                            {"حذف تبلیغات و تله‌متری",
                                    "اصلی: تبلیغات، SDKهای ردیابی و لاگ‌های پس‌زمینه.",
                                    "پچ‌شده: حذف کامل تبلیغات و ردیابی (~۱۶ مگابایت سبک‌تر)."},
                            {"حذف محدودیت زمانی",
                                    "اصلی: قطع اتصال دوره‌ای و بنرهای VIP.",
                                    "پچ‌شده: تایمر قطع اتصال و پاپ‌آپ‌های تبلیغاتی غیرفعال شد."},
                            {"فقط سرورهای رایگان",
                                    "اصلی: نمایش ۵۲ سرور VIP غیرقابل انتخاب.",
                                    "پچ‌شده: مخفی‌سازی سرورهای قفل‌شده و نمایش فقط ۱۳ گروه رایگان."},
                            {"کاشی سریع (Quick Settings)",
                                    "اصلی: فاقد کاشی اتصال سریع.",
                                    "پچ‌شده: کاشی اختصاصی J با اتصال/قطع بدون باز کردن اپ."},
                            {"DNS و Split Tunneling آماده",
                                    "اصلی: DNS پیش‌فرض و بدون لیست بای‌پس.",
                                    "پچ‌شده: AdGuard + Cloudflare DNS و بای‌پس ۲۱ اپ ایرانی."}
                    }
            );
        }
        if ("ar".equals(lang)) {
            return new LocalizedCopy(
                    "أهم تغييرات النسخة المعدّلة",
                    "الباتش v" + PatchUpdateChecker.PATCH_VERSION + "  •  JumpJump VPN 3.6.5",
                    "جاري التحقق من التحديثات...",
                    "أنت على أحدث إصدار (v" + PatchUpdateChecker.PATCH_VERSION + ") — اضغط لإعادة التحقق",
                    "يتوفر إصدار جديد v{v} — حدّث عبر Morphe Manager",
                    "تعذر التحقق — اضغط للمحاولة مجدداً",
                    "عدم الإظهار مرة أخرى (متاح من اختصار الأيقونة)",
                    "المستودع",
                    "متابعة",
                    new String[][]{
                            {"إزالة الإعلانات والتتبع",
                                    "الأصلية: إعلانات وخدمات تتبع وسجلات خلفية.",
                                    "المعدّلة: إزالة الإعلانات والتتبع (~16 ميجابايت أخف)."},
                            {"إزالة حد الوقت",
                                    "الأصلية: مؤقت فصل دوري وإعلانات VIP.",
                                    "المعدّلة: تعطيل مؤقت الاتصال ونوافذ الترقية."},
                            {"الخوادم المجانية فقط",
                                    "الأصلية: عرض 52 خادم VIP مقفل.",
                                    "المعدّلة: إخفاء الخوادم المقفلة وإبقاء 13 مجموعة مجانية."},
                            {"لوحة الإعدادات السريعة",
                                    "الأصلية: بدون زر اتصال سريع.",
                                    "المعدّلة: زر J للاتصال والفصل دون فتح التطبيق."},
                            {"DNS وتقسيم النفق",
                                    "الأصلية: إعدادات افتراضية.",
                                    "المعدّلة: AdGuard + Cloudflare DNS وقائمة استثناء جاهزة."}
                    }
            );
        }
        if ("ru".equals(lang)) {
            return new LocalizedCopy(
                    "Главные изменения патча",
                    "Патч v" + PatchUpdateChecker.PATCH_VERSION + "  •  JumpJump VPN 3.6.5",
                    "Проверка обновлений...",
                    "Установлена актуальная версия (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "Доступно v{v} — обновите через Morphe Manager",
                    "Не удалось проверить — нажмите для повтора",
                    "Больше не показывать (доступно в ярлыке)",
                    "Репозиторий",
                    "Продолжить",
                    new String[][]{
                            {"Без рекламы и телеметрии",
                                    "Оригинал: рекламные SDK, аналитика и фоновые логи.",
                                    "Патч: реклама и трекинг вырезаны (~16 МБ легче)."},
                            {"Без таймера сессии",
                                    "Оригинал: ограничение сессии и VIP-баннеры.",
                                    "Патч: таймер отключения и промо-окна удалены."},
                            {"Только бесплатные серверы",
                                    "Оригинал: 52 заблокированных VIP-сервера.",
                                    "Патч: скрыты; оставлены 13 бесплатных групп."},
                            {"Плитка, DNS и сплит-туннель",
                                    "Оригинал: нет плитки QS, обычный DNS.",
                                    "Патч: плитка J, AdGuard + Cloudflare DNS и готовый обход."}
                    }
            );
        }
        if ("tr".equals(lang)) {
            return new LocalizedCopy(
                    "Öne Çıkan Yama Değişiklikleri",
                    "Yama v" + PatchUpdateChecker.PATCH_VERSION + "  •  JumpJump VPN 3.6.5",
                    "Güncellemeler kontrol ediliyor...",
                    "Güncel sürüm kullanıyorsunuz (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "Yeni sürüm v{v} — Morphe Manager ile güncelleyin",
                    "Kontrol edilemedi — tekrar denemek için dokunun",
                    "Bir daha gösterme (simgeden açılabilir)",
                    "Repo",
                    "Devam Et",
                    new String[][]{
                            {"Reklam ve Telemetri Kaldırıldı",
                                    "Orijinal: reklam SDK'ları, takip ve arka plan günlükleri.",
                                    "Yamalı: reklam ve telemetri temizlendi (~16 MB hafif)."},
                            {"Süre Sınırı Kaldırıldı",
                                    "Orijinal: bağlantı zamanlayıcısı ve VIP bannerları.",
                                    "Yamalı: zaman sınırı ve tanıtım uyarıları devre dışı."},
                            {"Sadece Ücretsiz Sunucular",
                                    "Orijinal: 52 kilitli VIP sunucu listelenir.",
                                    "Yamalı: kilitli sunucular gizlendi (13 ücretsiz grup)."},
                            {"Hızlı Ayar, DNS ve Ayrılmış Tünel",
                                    "Orijinal: hızlı ayar kutucuğu yok, varsayılan DNS.",
                                    "Yamalı: J kutucuğu, AdGuard + Cloudflare DNS ve hazır liste."}
                    }
            );
        }
        if ("zh".equals(lang)) {
            return new LocalizedCopy(
                    "主要修改内容",
                    "补丁 v" + PatchUpdateChecker.PATCH_VERSION + "  •  JumpJump VPN 3.6.5",
                    "正在检查更新...",
                    "当前已是最新版本 (v" + PatchUpdateChecker.PATCH_VERSION + ")",
                    "发现新版本 v{v} — 请通过 Morphe Manager 更新",
                    "检查失败 — 点击重试",
                    "不再显示（可从应用图标快捷方式打开）",
                    "仓库",
                    "继续",
                    new String[][]{
                            {"移除广告与遥测",
                                    "原版：广告 SDK、统计上报和日志记录。",
                                    "修改版：移除广告与遥测（体积减少约 16 MB）。"},
                            {"解除时长限制",
                                    "原版：连接定时断开与 VIP 横幅。",
                                    "修改版：禁用计时限制与推广弹窗。"},
                            {"仅显示免费服务器",
                                    "原版：混合显示 52 个不可选 VIP 节点。",
                                    "修改版：隐藏锁定节点，仅保留 13 个免费分组。"},
                            {"快捷磁贴、DNS 与分流",
                                    "原版：无磁贴、默认 DNS。",
                                    "修改版：新增 J 快捷磁贴、AdGuard + Cloudflare DNS 与预设绕过。"}
                    }
            );
        }
        return new LocalizedCopy(
                "Key Changes in Patched Build",
                "Patch v" + PatchUpdateChecker.PATCH_VERSION + "  •  JumpJump VPN 3.6.5",
                "Checking for patch updates...",
                "Up to date (v" + PatchUpdateChecker.PATCH_VERSION + ") — tap to recheck",
                "Update v{v} available — open Morphe Manager to update",
                "Couldn't check for updates — tap to retry",
                "Don't show again (reopen from app icon shortcut)",
                "Patch Repo",
                "Continue",
                new String[][]{
                        {"No Ads or Telemetry",
                                "Original: ad SDKs, analytics & background logging.",
                                "Patched: stripped cleanly (~16 MB smaller)."},
                        {"No Session Timer or Prompts",
                                "Original: periodic disconnect timer & VIP banners.",
                                "Patched: runtime timer and promo prompts disabled."},
                        {"Free Servers Only",
                                "Original: 52 locked VIP entries clutter the list.",
                                "Patched: hides locked VIP servers; keeps 13 free groups."},
                        {"Quick Settings Tile",
                                "Original: no Quick Settings tile.",
                                "Patched: J tile connects/disconnects without opening the app."},
                        {"AdGuard DNS & Preset Bypass",
                                "Original: default DNS and empty split-tunnel list.",
                                "Patched: AdGuard + Cloudflare DNS & 21 preset Bypass VPN apps."}
                }
        );
    }
}
