package com.extbridge.helper;

import android.content.Context;

/**
 * UI strings from the app's resources: English in res/values, Chinese in res/values-zh.
 * Usable from any code (Compose or not); initialised by BridgeProvider, which Android creates at process start.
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
}
