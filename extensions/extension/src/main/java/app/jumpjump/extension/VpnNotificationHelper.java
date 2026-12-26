package app.jumpjump.extension;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

@SuppressWarnings({"unused", "deprecation"})
public final class VpnNotificationHelper {

    public static final int NOTIFICATION_ID = 1;
    public static final String CHANNEL_ID = "jj_vpn_status_ch";
    public static final String ACTION_STOP = "app.jumpjump.action.VPN_STOP";
    public static final String ACTION_RESTART = "app.jumpjump.action.VPN_RESTART";

    private static final String TAG = "JJ_NOTIF";
    private static final String MAIN_ACTIVITY_CLASS = "app.jumpjumpvpn.jumpjumpvpn.MainActivity";
    private static final String PREFS_NAME = "morphe_mod_splash";
    private static final String KEY_PERM_REQUESTED = "jj_notif_perm_requested";
    private static final String POST_NOTIFICATIONS_PERM = "android.permission.POST_NOTIFICATIONS";
    private static final int REQ_CODE_NOTIF = 9912;

    private static volatile Context appContext;
    private static volatile String currentState = "CONNECTING";
    private static volatile String currentServer = "";
    private static volatile long connectedSinceMs = 0L;

    private VpnNotificationHelper() {
    }

    public static void requestPermissionIfNeeded(Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < 33) {
            return;
        }
        try {
            if (activity.checkSelfPermission(POST_NOTIFICATIONS_PERM) == PackageManager.PERMISSION_GRANTED) {
                return;
            }
            SharedPreferences prefs = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs.getBoolean(KEY_PERM_REQUESTED, false)) {
                return;
            }
            prefs.edit().putBoolean(KEY_PERM_REQUESTED, true).apply();
            activity.requestPermissions(new String[]{POST_NOTIFICATIONS_PERM}, REQ_CODE_NOTIF);
        } catch (Throwable t) {
            Log.w(TAG, "requestPermissionIfNeeded skipped: " + t.getClass().getSimpleName());
        }
    }

    public static void captureServerInfo(String optionsJson) {
        if (optionsJson == null || optionsJson.isEmpty()) {
            return;
        }
        try {
            JSONObject root = new JSONObject(optionsJson);
            String label = extractServerLabel(root);
            if (!label.isEmpty()) {
                currentServer = label;
                refreshIfRunning();
            }
        } catch (Throwable t) {
            Log.w(TAG, "captureServerInfo skipped: " + t.getClass().getSimpleName());
        }
    }

    public static void updateState(Enum<?> state) {
        if (state == null) {
            return;
        }
        String name = state.name();
        if ("NODEMEASURESUCCESS".equals(name)) {
            return;
        }
        currentState = name;
        if ("CONNECTED".equals(name)) {
            if (connectedSinceMs == 0L) {
                connectedSinceMs = System.currentTimeMillis();
            }
            refreshIfRunning();
        } else if ("CONNECTING".equals(name)) {
            connectedSinceMs = 0L;
            refreshIfRunning();
        } else if ("DISCONNECTING".equals(name)) {
            refreshIfRunning();
        } else if ("DISCONNECTED".equals(name) || "CONNECTERROR".equals(name)) {
            connectedSinceMs = 0L;
            if ("CONNECTERROR".equals(name)) {
                refreshIfRunning();
            } else {
                cancel();
            }
        }
    }

    public static void showRestarting(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
        currentState = "RESTARTING";
        connectedSinceMs = 0L;
        refreshIfRunning();
    }

    public static void cancel() {
        Context ctx = appContext;
        if (ctx == null) {
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.cancel(NOTIFICATION_ID);
            }
        } catch (Throwable ignored) {
        }
    }

    public static Notification build(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
        Context ctx = context != null ? context : appContext;
        ensureChannel(ctx);

        ModCopy copy = new ModCopy(ctx);
        String state = currentState;
        String statusText;
        boolean showTimer = false;
        if ("CONNECTED".equals(state)) {
            statusText = copy.text("qs_connected");
            showTimer = true;
        } else if ("DISCONNECTING".equals(state)) {
            statusText = copy.text("notif_disconnecting");
        } else if ("RESTARTING".equals(state)) {
            statusText = copy.text("notif_restarting");
        } else if ("CONNECTERROR".equals(state)) {
            statusText = copy.text("notif_error");
        } else {
            statusText = copy.text("qs_connecting");
        }

        String server = currentServer;
        if (server == null || server.isEmpty()) {
            server = loadCachedServerLabel(ctx);
        }
        String title = (server != null && !server.isEmpty()) ? server : "JumpJump MOD";
        String body = (server != null && !server.isEmpty())
                ? statusText + "  ·  JumpJump MOD"
                : statusText;

        Notification.Builder builder = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? Api26Helper.newBuilder(ctx, CHANNEL_ID)
                : new Notification.Builder(ctx).setPriority(Notification.PRIORITY_LOW);

        int iconRes = resolveSmallIcon(ctx);
        builder.setSmallIcon(iconRes)
                .setColor(0xFF345EE1)
                .setContentTitle(title)
                .setContentText(body)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openAppIntent(ctx));

        if (showTimer) {
            long when = connectedSinceMs > 0L ? connectedSinceMs : System.currentTimeMillis();
            builder.setShowWhen(true)
                    .setWhen(when)
                    .setUsesChronometer(true);
        } else {
            builder.setShowWhen(false)
                    .setUsesChronometer(false);
        }

        builder.addAction(new Notification.Action.Builder(
                android.R.drawable.ic_menu_close_clear_cancel,
                copy.text("notif_stop"),
                receiverIntent(ctx, ACTION_STOP, 101)
        ).build());
        builder.addAction(new Notification.Action.Builder(
                android.R.drawable.ic_popup_sync,
                copy.text("notif_restart"),
                receiverIntent(ctx, ACTION_RESTART, 102)
        ).build());

        return builder.build();
    }

    private static void refreshIfRunning() {
        Context ctx = appContext;
        if (ctx == null) {
            return;
        }
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify(NOTIFICATION_ID, build(ctx));
            }
        } catch (Throwable t) {
            Log.w(TAG, "notify skipped: " + t.getClass().getSimpleName());
        }
    }

    private static void ensureChannel(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ctx == null) {
            return;
        }
        Api26Helper.ensureChannel(ctx, CHANNEL_ID, new ModCopy(ctx).text("notif_channel"));
    }

    private static int resolveSmallIcon(Context ctx) {
        int tileId = ctx.getResources().getIdentifier("ic_xvpn_tile", "drawable", ctx.getPackageName());
        if (tileId != 0) {
            return tileId;
        }
        int xvpnId = ctx.getResources().getIdentifier("ic_xvpn", "drawable", ctx.getPackageName());
        return xvpnId != 0 ? xvpnId : android.R.drawable.stat_sys_warning;
    }

    private static PendingIntent openAppIntent(Context ctx) {
        Intent intent = new Intent();
        intent.setClassName(ctx, MAIN_ACTIVITY_CLASS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(ctx, 100, intent, flags);
    }

    private static PendingIntent receiverIntent(Context ctx, String action, int requestCode) {
        Intent intent = new Intent(ctx, VpnNotificationReceiver.class);
        intent.setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(ctx, requestCode, intent, flags);
    }

    private static String loadCachedServerLabel(Context ctx) {
        if (ctx == null) {
            return "";
        }
        try {
            SharedPreferences prefs = ctx.getSharedPreferences("xvpn_core", Context.MODE_MULTI_PROCESS);
            String raw = prefs.getString("connectorStartOptions", "");
            if (raw != null && !raw.isEmpty()) {
                return extractServerLabel(new JSONObject(raw));
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static String extractServerLabel(JSONObject root) {
        JSONArray nodes = root.optJSONArray("nodes");
        if (nodes == null || nodes.length() == 0) {
            return "";
        }
        JSONObject node = nodes.optJSONObject(0);
        if (node == null) {
            return "";
        }
        String name = firstNonEmpty(node, "name", "nodeName", "remark", "groupName", "group", "groupCode", "country");
        String coreType = node.optString("coreType", "").toUpperCase(Locale.US);
        String protocol = "";
        String address = "";
        Object cfgObj = node.opt("coreConfig");
        try {
            JSONObject cfg = cfgObj instanceof String ? new JSONObject((String) cfgObj)
                    : (cfgObj instanceof JSONObject ? (JSONObject) cfgObj : null);
            if (cfg != null) {
                JSONArray outbounds = cfg.optJSONArray("outbounds");
                if (outbounds != null) {
                    for (int i = 0; i < outbounds.length(); i++) {
                        JSONObject o = outbounds.optJSONObject(i);
                        if (o == null) continue;
                        String proto = o.optString("protocol", "").toLowerCase(Locale.US);
                        if ("vless".equals(proto) || "trojan".equals(proto) || "vmess".equals(proto) || "shadowsocks".equals(proto)) {
                            protocol = proto.toUpperCase(Locale.US);
                            JSONObject settings = o.optJSONObject("settings");
                            if (settings != null) {
                                JSONArray vnext = settings.optJSONArray("vnext");
                                JSONArray servers = settings.optJSONArray("servers");
                                if (vnext != null && vnext.length() > 0 && vnext.optJSONObject(0) != null) {
                                    address = vnext.optJSONObject(0).optString("address", "");
                                } else if (servers != null && servers.length() > 0 && servers.optJSONObject(0) != null) {
                                    address = servers.optJSONObject(0).optString("address", "");
                                }
                            }
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }

        String primary = !name.isEmpty() ? name : address;
        String tag = !protocol.isEmpty() ? protocol : coreType;
        if (!primary.isEmpty() && !tag.isEmpty()) {
            return primary + " (" + tag + ")";
        }
        if (!primary.isEmpty()) {
            return primary;
        }
        return tag;
    }

    private static String firstNonEmpty(JSONObject obj, String... keys) {
        for (String key : keys) {
            String value = obj.optString(key, "").trim();
            if (!value.isEmpty() && !"null".equalsIgnoreCase(value)) {
                return value;
            }
        }
        return "";
    }

    private static final class Api26Helper {
        private Api26Helper() {
        }

        static Notification.Builder newBuilder(Context ctx, String channelId) {
            return new Notification.Builder(ctx, channelId);
        }

        static void ensureChannel(Context ctx, String channelId, String name) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            NotificationChannel existing = nm.getNotificationChannel(channelId);
            if (existing != null) {
                return;
            }
            NotificationChannel ch = new NotificationChannel(channelId, name, NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            ch.enableLights(false);
            ch.enableVibration(false);
            ch.setSound(null, null);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
    }
}
