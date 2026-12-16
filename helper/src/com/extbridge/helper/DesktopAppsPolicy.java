package com.extbridge.helper;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The tablet-side model of the external DeX desktop.
 *
 * <p>The desktop is an ordered list of launcher packages.  Every package is
 * visible unless it is in {@link #getBlacklist(Context)}.  Visibility is no
 * longer controlled by a global whitelist/blacklist mode; the old mode keys are
 * intentionally ignored so a fork upgrade cannot silently publish or hide the
 * whole app list.</p>
 */
public final class DesktopAppsPolicy {
    public static final String ACTION_CHANGED =
            "com.extbridge.helper.DESKTOP_APPS_POLICY_CHANGED";

    public static final int ICON_SMALL = 0;
    public static final int ICON_MEDIUM = 1;
    public static final int ICON_LARGE = 2;

    public static final int WALLPAPER_MIN = 0;
    public static final int WALLPAPER_MAX = 3;

    private static final String PREFS = "extbridge_desktop_apps";
    private static final String KEY_ORDER = "desktop_order_v2";
    private static final String KEY_BLACKLIST = "desktop_blacklist_v2";
    private static final String KEY_ICON_SIZE = "desktop_icon_size";
    private static final String KEY_WALLPAPER_ID = "desktop_wallpaper_id";
    private static final String KEY_WALLPAPER_URI = "desktop_wallpaper_uri";
    private static final String KEY_PRIVACY = "desktop_privacy";
    private static final String KEY_REVISION = "revision";

    private DesktopAppsPolicy() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getRevision(Context context) {
        if (context == null) return 0;
        return prefs(context).getInt(KEY_REVISION, 0);
    }

    /**
     * Order of all packages known to the tablet.  Unknown/new packages are
     * appended by the caller, so this list is deliberately a preference rather
     * than a hard filter.
     */
    public static List<String> getOrder(Context context) {
        String raw = prefs(context).getString(KEY_ORDER, "");
        if (raw == null || raw.isEmpty()) return Collections.emptyList();
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (String line : raw.split("\\n")) {
            String pkg = line == null ? "" : line.trim();
            if (!pkg.isEmpty()) out.add(pkg);
        }
        return Collections.unmodifiableList(new ArrayList<>(out));
    }

    public static void setOrder(Context context, Collection<String> packages) {
        StringBuilder sb = new StringBuilder();
        if (packages != null) {
            LinkedHashSet<String> unique = new LinkedHashSet<>();
            for (String pkg : packages) {
                if (pkg != null && !pkg.trim().isEmpty()) unique.add(pkg.trim());
            }
            for (String pkg : unique) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(pkg);
            }
        }
        SharedPreferences.Editor editor = prefs(context).edit()
                .putString(KEY_ORDER, sb.toString())
                .putInt(KEY_REVISION, getRevision(context) + 1);
        editor.apply();
    }

    public static Set<String> getBlacklist(Context context) {
        Set<String> stored = prefs(context).getStringSet(
                KEY_BLACKLIST, Collections.emptySet());
        if (stored == null || stored.isEmpty()) return Collections.emptySet();
        HashSet<String> copy = new HashSet<>(stored.size());
        for (String pkg : stored) {
            if (pkg != null && !pkg.trim().isEmpty()) copy.add(pkg);
        }
        return Collections.unmodifiableSet(copy);
    }

    public static void setBlacklist(Context context, Collection<String> packages) {
        HashSet<String> copy = new HashSet<>();
        if (packages != null) {
            for (String pkg : packages) {
                if (pkg != null && !pkg.trim().isEmpty()) copy.add(pkg);
            }
        }
        prefs(context).edit()
                .putStringSet(KEY_BLACKLIST, copy)
                .putInt(KEY_REVISION, getRevision(context) + 1)
                .apply();
    }

    public static boolean isBlacklisted(Context context, String pkg) {
        return pkg != null && getBlacklist(context).contains(pkg);
    }

    public static int getIconSize(Context context) {
        int value = prefs(context).getInt(KEY_ICON_SIZE, ICON_MEDIUM);
        return value < ICON_SMALL || value > ICON_LARGE ? ICON_MEDIUM : value;
    }

    public static void setIconSize(Context context, int size) {
        int safe = size < ICON_SMALL || size > ICON_LARGE ? ICON_MEDIUM : size;
        prefs(context).edit()
                .putInt(KEY_ICON_SIZE, safe)
                .putInt(KEY_REVISION, getRevision(context) + 1)
                .apply();
    }

    public static int getWallpaperId(Context context) {
        int value = prefs(context).getInt(KEY_WALLPAPER_ID, WALLPAPER_MIN);
        return value < WALLPAPER_MIN || value > WALLPAPER_MAX ? WALLPAPER_MIN : value;
    }

    public static void setWallpaperId(Context context, int id) {
        int safe = id < WALLPAPER_MIN || id > WALLPAPER_MAX ? WALLPAPER_MIN : id;
        prefs(context).edit()
                .putInt(KEY_WALLPAPER_ID, safe)
                .remove(KEY_WALLPAPER_URI)
                .putInt(KEY_REVISION, getRevision(context) + 1)
                .apply();
    }

    public static String getWallpaperUri(Context context) {
        String uri = prefs(context).getString(KEY_WALLPAPER_URI, "");
        return uri == null ? "" : uri;
    }

    public static void setWallpaperUri(Context context, String uri) {
        String safe = uri == null ? "" : uri.trim();
        prefs(context).edit()
                .putString(KEY_WALLPAPER_URI, safe)
                .putInt(KEY_REVISION, getRevision(context) + 1)
                .apply();
    }

    public static boolean isPrivacyMode(Context context) {
        return prefs(context).getBoolean(KEY_PRIVACY, false);
    }

    public static void setPrivacyMode(Context context, boolean enabled) {
        prefs(context).edit()
                .putBoolean(KEY_PRIVACY, enabled)
                .putInt(KEY_REVISION, getRevision(context) + 1)
                .apply();
    }

    /** Whether a package may appear as an icon on the external desktop. */
    public static boolean isAllowed(Context context, String pkg) {
        return pkg != null && !isPrivacyMode(context) && !isBlacklisted(context, pkg);
    }

    public static Intent changedBroadcast(Context context) {
        return new Intent(ACTION_CHANGED).setPackage(context.getPackageName());
    }
}
