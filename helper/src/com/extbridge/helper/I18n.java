package com.extbridge.helper;

import android.app.LocaleManager;
import android.content.Context;
import android.os.Build;
import android.os.LocaleList;

/**
 * UI strings from the app's resources: English in res/values, Chinese in res/values-zh.
 * Usable from any code (Compose or not); initialised by BridgeProvider, which Android creates at process start.
 * The app's own language (Android 13+ per-app language) is set here too.
 */
public final class I18n {
    private static volatile Context sApp;

    private I18n() {}

    static void init(Context context) {
        if (context == null || sApp != null) return;
        Context app = context.getApplicationContext();
        sApp = (app != null) ? app : context;
    }

    public static String s(int id, Object... args) {
        Context c = sApp;
        if (c == null) return "";
        return (args == null || args.length == 0) ? c.getString(id) : c.getString(id, args);
    }

    /** Language choices of Settings: index 0 follows the system; names are shown in their own language. */
    private static final String[] LANGUAGE_TAGS = {"", "en", "zh-CN"};

    public static boolean canChooseLanguage() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    public static String[] languageLabels() {
        return new String[] {s(R.string.language_system_default), "English", "简体中文"};
    }

    public static int languageIndex(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 0;
        LocaleList locales = ctx.getSystemService(LocaleManager.class).getApplicationLocales();
        if (locales.isEmpty()) return 0;
        String lang = locales.get(0).getLanguage();
        return "zh".equals(lang) ? 2 : ("en".equals(lang) ? 1 : 0);
    }

    /** Applies the choice; Android then recreates the visible activities in the new language. */
    public static void setLanguageIndex(Context ctx, int index) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        LocaleList locales = (index <= 0 || index >= LANGUAGE_TAGS.length)
                ? LocaleList.getEmptyLocaleList()
                : LocaleList.forLanguageTags(LANGUAGE_TAGS[index]);
        ctx.getSystemService(LocaleManager.class).setApplicationLocales(locales);
    }
}
