package com.extbridge.helper;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.icu.text.Transliterator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.io.InputStream;

public class LauncherActivity extends Activity {
    private static class AppEntry {
        String label;
        String pkg;
        String cls;
        String searchBlob;
        Drawable icon;
    }

    private final List<AppEntry> mAllApps = new ArrayList<>();
    private final List<AppEntry> mApps = new ArrayList<>();
    private FrameLayout mRoot;
    private FrameLayout mOverlayHost;
    private ImageView mWallpaperView;
    private LinearLayout mContent;
    private LinearLayout mSearchBox;
    private EditText mSearchInput;
    private TextView mBtnClear;
    private TextView mTvEmpty;
    private GridView mGrid;
    private TextView mTitleView;
    private TextView mBtnModeTip;
    private TextView mBtnWpRefresh;
    private TextView mHeaderInfo;
    private TextView mSplitBanner;
    private AppAdapter mAdapter;
    private String mQuery = "";
    private Bitmap mLastWpBitmap;
    private int mAppliedDensityDpi = 0;
    private boolean mCompactSplitMode = false;
    private int mLastLayoutW = 0;
    private int mLastLayoutH = 0;
    private static String sPendingQuery = "";
    private static volatile LauncherActivity sResumedInstance;
    private AlertDialog mOpenDialog;
    private Map<String, Integer> mAppModes = new HashMap<>();
    private volatile BridgeClient.Status mCachedStatus = new BridgeClient.Status();
    private int mPolicyRevision = -1;
    private boolean mAppsLoading = false;
    private int mAppsLoadToken = 0;
    private int mIconSize = DesktopAppsPolicy.ICON_MEDIUM;
    private int mWallpaperId = DesktopAppsPolicy.WALLPAPER_MIN;
    private String mWallpaperUri = "";
    private int mWallpaperLoadToken = 0;
    private boolean mPrivacyMode = false;
    private Set<String> mBlacklist = Collections.emptySet();

    private void refreshStatusAsync() {
        new Thread(() -> {
            BridgeClient.Status st = BridgeClient.getStatus();
            mCachedStatus = st;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    adjustColumns();
                    refreshHeader();
                }
            });
        }, "ExtLauncherSync").start();
    }

    public static boolean shouldConsumeRightClickAt(int screenX, int screenY) {
        LauncherActivity act = sResumedInstance;
        if (act == null || act.isFinishing() || act.isDestroyed()) return false;
        AlertDialog dlg = act.mOpenDialog;
        if (dlg != null && dlg.isShowing()) return false;
        GridView grid = act.mGrid;
        if (grid == null || grid.getVisibility() != View.VISIBLE || grid.getWidth() <= 0 || grid.getHeight() <= 0) {
            return false;
        }
        int[] loc = new int[2];
        grid.getLocationOnScreen(loc);
        int lx = screenX - loc[0];
        int ly = screenY - loc[1];
        if (lx < 0 || ly < 0 || lx >= grid.getWidth() || ly >= grid.getHeight()) return false;
        int pos = grid.pointToPosition(lx, ly);
        return pos != android.widget.AdapterView.INVALID_POSITION && pos >= 0 && pos < act.mApps.size();
    }

    private final BroadcastReceiver mSyncRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && DesktopAppsPolicy.ACTION_CHANGED.equals(intent.getAction())) {
                loadAppsAsync();
                loadWallpaperAsync(true);
                adjustColumns();
                return;
            }
            refreshStatusAsync();
            refreshAppModesAsync();
        }
    };

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private float dpF(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mAppliedDensityDpi = getResources().getConfiguration().densityDpi;
        if (BridgeClient.getService() == null) {
            BridgeClient.requestBinder(this);
        }
        BridgeService.ensureStarted(this);
        buildUi();
        mPolicyRevision = DesktopAppsPolicy.getRevision(this);
        if (!sPendingQuery.isEmpty() && mSearchInput != null) {
            mQuery = sPendingQuery;
            sPendingQuery = "";
            mSearchInput.setText(mQuery);
        }
        try {
            IntentFilter syncFilter = new IntentFilter("com.extbridge.helper.STATE_SYNC");
            syncFilter.addAction(DesktopAppsPolicy.ACTION_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(mSyncRx, syncFilter, RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(mSyncRx, syncFilter);
            }
        } catch (Throwable ignored) {}
        loadAppsAsync();
        loadWallpaperAsync(true);
        BridgeClient.setOnBinderReady(mBinderReadyCb);
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                        android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        this::handleDesktopBack);
            } catch (Throwable ignored) {}
        }
    }

    private void handleDesktopBack() {
        if (mQuery != null && !mQuery.isEmpty()) {
            clearSearch();
            return;
        }
        if (mSearchInput != null && mSearchInput.hasFocus()) {
            mSearchInput.clearFocus();
            if (mRoot != null) mRoot.requestFocus();
        }
        // Root DeX desktop: never finish() LauncherActivity on Back
    }

    @Override
    public void onBackPressed() {
        handleDesktopBack();
    }

    private final Runnable mBinderReadyCb = () -> runOnUiThread(() -> {
        if (!isFinishing() && !isDestroyed()) {
            refreshStatusAsync();
            loadWallpaperAsync(false);
        }
    });

    @Override
    protected void onStart() {
        super.onStart();
        BridgeService.setDockHidden(false);
        BridgeService.setLauncherOverlayHost(mOverlayHost, getDisplay() != null ? getDisplay().getDisplayId() : -1);
        warnIfOverlaysBlocked();
    }

    private static boolean sOverlayWarningShown = false;

    /**
     * The Dock and the pointer are overlay windows, so a missing "display over other apps"
     * permission and a disabled accessibility service remove both without any error on screen.
     */
    private void warnIfOverlaysBlocked() {
        if (sOverlayWarningShown) return;
        boolean a11y = NavAssistService.getInstance() != null;
        boolean overlay = true;
        try {
            overlay = android.provider.Settings.canDrawOverlays(this);
        } catch (Throwable ignored) {}
        if (a11y || overlay) return;
        sOverlayWarningShown = true;
        try {
            Toast.makeText(this,
                    "指针与控制栏需要「悬浮窗」权限，请在 ExtBridge 控制台点击一键核查",
                    Toast.LENGTH_LONG).show();
        } catch (Throwable ignored) {}
    }

    private boolean mWasStopped = false;

    @Override
    protected void onResume() {
        super.onResume();
        sResumedInstance = this;
        if (mWasStopped && mContent != null) {
            mWasStopped = false;
            mContent.animate().cancel();
            mContent.setScaleX(0.965f);
            mContent.setScaleY(0.965f);
            mContent.setAlpha(0.84f);
            mContent.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(220L)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
                    .start();
        }
        adjustColumns();
        refreshHeader();
        refreshStatusAsync();
        loadWallpaperAsync(true);
        refreshAppModesAsync();
        if (DesktopAppsPolicy.getRevision(this) != mPolicyRevision) {
            loadAppsAsync();
            loadWallpaperAsync(true);
        }
    }

    @Override
    protected void onStop() {
        mWasStopped = true;
        BridgeService.clearLauncherOverlayHost(mOverlayHost);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (sResumedInstance == this) sResumedInstance = null;
        if (mOpenDialog != null) {
            try { mOpenDialog.dismiss(); } catch (Throwable ignored) {}
            mOpenDialog = null;
        }
        BridgeClient.removeOnBinderReady(mBinderReadyCb);
        BridgeService.clearLauncherOverlayHost(mOverlayHost);
        try { unregisterReceiver(mSyncRx); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    @Override
    public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev != null && ev.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) {
            BridgeService.dismissPanelOnHostTouch(ev.getX(), ev.getY());
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (BridgeClient.getService() == null) {
            BridgeClient.requestBinder(this);
        }
    }

    @Override
    protected void onPause() {
        if (sResumedInstance == this) sResumedInstance = null;
        super.onPause();
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (newConfig != null && newConfig.densityDpi != 0 && newConfig.densityDpi != mAppliedDensityDpi) {
            sPendingQuery = mQuery;
            recreate();
            return;
        }
        adjustColumns();
        refreshHeader();
        refreshStatusAsync();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (mPrivacyMode) {
            return super.onKeyDown(keyCode, event);
        }
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && !mQuery.isEmpty()) {
            clearSearch();
            return true;
        }
        if (mSearchInput != null && !mSearchInput.hasFocus()) {
            boolean isSlash = (keyCode == KeyEvent.KEYCODE_SLASH);
            boolean isCtrlF = (keyCode == KeyEvent.KEYCODE_F && event != null && event.isCtrlPressed());
            int ch = event != null ? event.getUnicodeChar() : 0;
            if (isSlash || isCtrlF) {
                mSearchInput.requestFocus();
                return true;
            }
            if (ch >= 0x20 && !Character.isISOControl(ch) && (ch < 0xE000)) {
                mSearchInput.requestFocus();
                mSearchInput.append(String.valueOf((char) ch));
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private void buildUi() {
        mRoot = new FrameLayout(this);
        mRoot.setFocusable(true);
        mRoot.setFocusableInTouchMode(true);
        mRoot.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0B1120, 0xFF16213E, 0xFF0F172A}));

        // Layer 1: Original device wallpaper with GPU frosted-glass blur
        mWallpaperView = new ImageView(this);
        // Fill the desktop: CENTER_CROP scales the picture up until it covers every pixel and
        // trims the overflow, which is what a wallpaper is expected to do.
        mWallpaperView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mWallpaperView.setVisibility(View.GONE);
        if (Build.VERSION.SDK_INT >= 31) {
            mWallpaperView.setRenderEffect(RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP));
        }
        mRoot.addView(mWallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 2: Soft frosted dark scrim so icons & text remain high contrast on bright wallpapers
        View scrim = new View(this);
        scrim.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x480A101D, 0x5E0B1120, 0x78070B14}));
        mRoot.addView(scrim, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 3: Foreground desktop layout
        mContent = new LinearLayout(this);
        mContent.setOrientation(LinearLayout.VERTICAL);
        mContent.setPadding(dp(26), dp(14), dp(26), dp(62));
        mContent.setFocusable(true);
        mContent.setFocusableInTouchMode(true);

        // Top Bar
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(4), 0, dp(4), dp(12));

        mTitleView = new TextView(this);
        mTitleView.setText("ExtBridge 扩展桌面");
        mTitleView.setTextColor(Color.WHITE);
        mTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        mTitleView.getPaint().setFakeBoldText(true);
        mTitleView.setShadowLayer(dpF(4f), 0f, dpF(1.5f), 0xAA000000);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tLp.rightMargin = dp(12);
        top.addView(mTitleView, tLp);

        mSplitBanner = new TextView(this);
        mSplitBanner.setTextColor(Color.WHITE);
        mSplitBanner.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f);
        mSplitBanner.getPaint().setFakeBoldText(true);
        mSplitBanner.setGravity(Gravity.CENTER_VERTICAL);
        mSplitBanner.setPadding(dp(10), dp(4), dp(10), dp(4));
        HyperUi.setStartIcon(mSplitBanner, HyperUi.ICON_SPLIT, Color.WHITE, 13f, 5f);
        GradientDrawable splitBanBg = new GradientDrawable();
        splitBanBg.setColor(0xCC0D84FF);
        splitBanBg.setCornerRadius(dpF(15f));
        splitBanBg.setStroke(1, 0x66FFFFFF);
        mSplitBanner.setBackground(splitBanBg);
        mSplitBanner.setVisibility(View.GONE);
        LinearLayout.LayoutParams sbanLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbanLp.rightMargin = dp(8);
        top.addView(mSplitBanner, sbanLp);

        // Frosted glass Search box container (HyperOS capsule)
        LinearLayout searchBox = new LinearLayout(this);
        mSearchBox = searchBox;
        searchBox.setOrientation(LinearLayout.HORIZONTAL);
        searchBox.setGravity(Gravity.CENTER_VERTICAL);
        searchBox.setPadding(dp(12), dp(4), dp(10), dp(4));
        GradientDrawable sbBg = new GradientDrawable();
        sbBg.setColor(0x72161922);
        sbBg.setCornerRadius(dpF(18f));
        sbBg.setStroke(1, 0x38FFFFFF);
        searchBox.setBackground(sbBg);

        ImageView searchIcon = new ImageView(this);
        searchIcon.setImageDrawable(HyperUi.icon(this, HyperUi.ICON_SEARCH, 0xFFCBD5E1, 14f));
        LinearLayout.LayoutParams siLp = new LinearLayout.LayoutParams(dp(15), dp(15));
        siLp.rightMargin = dp(7);
        searchBox.addView(searchIcon, siLp);

        mSearchInput = new EditText(this);
        mSearchInput.setHint("搜索应用 / 拼音首字母 / 包名 (回车启动)");
        mSearchInput.setHintTextColor(0xFFAAB8CC);
        mSearchInput.setTextColor(Color.WHITE);
        mSearchInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        mSearchInput.setSingleLine(true);
        mSearchInput.setBackgroundColor(Color.TRANSPARENT);
        mSearchInput.setPadding(dp(2), dp(3), dp(6), dp(3));
        mSearchInput.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        mSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                applyFilter(s == null ? "" : s.toString());
            }
        });
        mSearchInput.setOnEditorActionListener((v, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE
                    || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_UP)) {
                if (!mApps.isEmpty()) {
                    launchApp(mApps.get(0));
                }
                return true;
            }
            return false;
        });
        searchBox.addView(mSearchInput, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        mBtnClear = new TextView(this);
        mBtnClear.setText("清空");
        mBtnClear.setTextColor(0xFFCBD5E1);
        mBtnClear.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        mBtnClear.setPadding(dp(8), dp(2), dp(8), dp(2));
        mBtnClear.setVisibility(View.GONE);
        mBtnClear.setOnClickListener(v -> clearSearch());
        searchBox.addView(mBtnClear);

        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sbLp.rightMargin = dp(12);
        top.addView(searchBox, sbLp);

        mBtnModeTip = new TextView(this);
        mBtnModeTip.setText("应用规则");
        mBtnModeTip.setTextColor(0xFFE2E8F0);
        mBtnModeTip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        mBtnModeTip.setGravity(Gravity.CENTER_VERTICAL);
        mBtnModeTip.setPadding(dp(11), dp(5), dp(11), dp(5));
        HyperUi.setStartIcon(mBtnModeTip, HyperUi.ICON_SLIDERS, 0xFF7AC0FF, 13f, 5f);
        GradientDrawable mtBg = new GradientDrawable();
        mtBg.setColor(0x66161922);
        mtBg.setCornerRadius(dpF(16f));
        mtBg.setStroke(1, 0x38FFFFFF);
        mBtnModeTip.setBackground(mtBg);
        mBtnModeTip.setOnClickListener(v -> showAllAppModesPicker());
        LinearLayout.LayoutParams mtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mtLp.rightMargin = dp(8);
        top.addView(mBtnModeTip, mtLp);

        mBtnWpRefresh = new TextView(this);
        mBtnWpRefresh.setText("同步壁纸");
        mBtnWpRefresh.setTextColor(0xFFE2E8F0);
        mBtnWpRefresh.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        mBtnWpRefresh.setGravity(Gravity.CENTER_VERTICAL);
        mBtnWpRefresh.setPadding(dp(11), dp(5), dp(11), dp(5));
        HyperUi.setStartIcon(mBtnWpRefresh, HyperUi.ICON_WALLPAPER, 0xFFE2E8F0, 13f, 5f);
        GradientDrawable wpBg = new GradientDrawable();
        wpBg.setColor(0x66161922);
        wpBg.setCornerRadius(dpF(16f));
        wpBg.setStroke(1, 0x38FFFFFF);
        mBtnWpRefresh.setBackground(wpBg);
        mBtnWpRefresh.setOnClickListener(v -> {
            loadWallpaperAsync(true);
            Toast.makeText(this, "正在同步主屏壁纸…", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams wpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wpLp.rightMargin = dp(10);
        top.addView(mBtnWpRefresh, wpLp);

        mHeaderInfo = new TextView(this);
        mHeaderInfo.setTextColor(0xFFE0F2FE);
        mHeaderInfo.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
        mHeaderInfo.setPadding(dp(11), dp(5), dp(11), dp(5));
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setColor(0x55121A2A);
        chipBg.setCornerRadius(dpF(15f));
        chipBg.setStroke(1, 0x3AFFFFFF);
        mHeaderInfo.setBackground(chipBg);
        top.addView(mHeaderInfo);

        mContent.addView(top);

        mTvEmpty = new TextView(this);
        mTvEmpty.setText("未找到匹配的应用，可尝试输入中文、拼音首字母或英文包名");
        mTvEmpty.setTextColor(0xFFE2E8F0);
        mTvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f);
        mTvEmpty.setShadowLayer(dpF(3f), 0f, dpF(1.2f), 0xCC000000);
        mTvEmpty.setGravity(Gravity.CENTER);
        mTvEmpty.setVisibility(View.GONE);
        mContent.addView(mTvEmpty, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        mGrid = new GridView(this);
        mGrid.setVerticalSpacing(dp(12));
        mGrid.setHorizontalSpacing(dp(8));
        mGrid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        mGrid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        mGrid.setClipToPadding(false);
        mAdapter = new AppAdapter();
        mGrid.setAdapter(mAdapter);
        mGrid.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < mApps.size()) {
                launchApp(mApps.get(position));
            }
        });
        mGrid.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < mApps.size()) {
                showAppModeDialog(mApps.get(position));
                return true;
            }
            return false;
        });
        mContent.addView(mGrid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        mRoot.addView(mContent, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 4: In-Activity host for Dock / Flyout / Cursor in Scheme A (immune to global Settings overlay hiding)
        mOverlayHost = new FrameLayout(this);
        mOverlayHost.setClipChildren(false);
        mOverlayHost.setClipToPadding(false);
        mRoot.addView(mOverlayHost, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        mRoot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> {
            int w = r - l;
            int h = b - t;
            if (Math.abs(w - mLastLayoutW) > 6 || Math.abs(h - mLastLayoutH) > 6) {
                mLastLayoutW = w;
                mLastLayoutH = h;
                mRoot.post(() -> {
                    adjustColumns();
                    refreshHeader();
                    refreshStatusAsync();
                });
            }
        });
        setContentView(mRoot);
        mContent.requestFocus();
        adjustColumns();
        refreshHeader();
        refreshStatusAsync();
    }

    private void loadWallpaperAsync(boolean force) {
        final int token = ++mWallpaperLoadToken;
        final int wallpaperId = DesktopAppsPolicy.getWallpaperId(this);
        final String wallpaperUri = DesktopAppsPolicy.getWallpaperUri(this);
        final boolean sameWallpaper = wallpaperId == mWallpaperId
                && wallpaperUri.equals(mWallpaperUri)
                && mLastWpBitmap != null && !mLastWpBitmap.isRecycled();
        if (sameWallpaper) {
            // Same picture, so show the bitmap that is already decoded.  Clearing the view and
            // decoding again painted a blank background for a frame on every reorder.
            final Bitmap cached = mLastWpBitmap;
            runOnUiThread(() -> {
                if (token != mWallpaperLoadToken || mRoot == null || mWallpaperView == null) return;
                mRoot.setBackground(wallpaperGradient(wallpaperId));
                mWallpaperView.setRenderEffect(null);
                mWallpaperView.setImageBitmap(cached);
                mWallpaperView.setVisibility(View.VISIBLE);
            });
            return;
        }
        mWallpaperId = wallpaperId;
        mWallpaperUri = wallpaperUri;
        runOnUiThread(() -> {
            if (token != mWallpaperLoadToken) return;
            if (mRoot != null) mRoot.setBackground(wallpaperGradient(wallpaperId));
            if (mWallpaperView == null) return;
            mWallpaperView.setRenderEffect(null);
            mWallpaperView.setScaleX(1f);
            mWallpaperView.setScaleY(1f);
            if (wallpaperUri.isEmpty()) {
                mWallpaperView.setImageDrawable(null);
                mWallpaperView.setVisibility(View.GONE);
            } else {
                mWallpaperView.setImageDrawable(null);
                mWallpaperView.setVisibility(View.GONE);
            }
        });
        if (wallpaperUri.isEmpty()) return;
        new Thread(() -> {
            Bitmap bmp = null;
            Uri uri = Uri.parse(wallpaperUri);
            try {
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                try (InputStream probe = getContentResolver().openInputStream(uri)) {
                    if (probe != null) BitmapFactory.decodeStream(probe, null, bounds);
                }
                // Downscale only as far as needed to keep the picture sharp on the big screen;
                // the fixed inSampleSize = 2 halved every wallpaper and then let the view scale it
                // back up.
                int sample = 1;
                int longest = Math.max(bounds.outWidth, bounds.outHeight);
                while (longest > 0 && longest / (sample * 2) >= 2048) sample *= 2;
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = sample;
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input != null) bmp = BitmapFactory.decodeStream(input, null, options);
                }
            } catch (Throwable ignored) {}
            final Bitmap decoded = bmp;
            if (decoded != null) {
                mLastWpBitmap = decoded;
                runOnUiThread(() -> {
                    if (token == mWallpaperLoadToken
                            && mWallpaperView != null && !decoded.isRecycled()) {
                        mWallpaperView.setImageBitmap(decoded);
                        mWallpaperView.setVisibility(View.VISIBLE);
                    }
                });
            }
        }).start();
    }

    private GradientDrawable wallpaperGradient(int id) {
        int[] colors;
        switch (id) {
            case 1:
                colors = new int[] {
                        0xFF3B1D18, 0xFF8A3A20, 0xFF20100F
                };
                break;
            case 2:
                colors = new int[] {
                        0xFF062E2B, 0xFF0F766E, 0xFF071A1A
                };
                break;
            case 3:
                colors = new int[] {
                        0xFF1F2937, 0xFF4B5563, 0xFF0B1120
                };
                break;
            default:
                colors = new int[] {
                        0xFF0B1120, 0xFF16213E, 0xFF0F172A
                };
                break;
        }
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
    }

    private void clearSearch() {
        if (mSearchInput != null) mSearchInput.setText("");
        if (mRoot != null) mRoot.requestFocus();
    }

    private void applyFilter(String raw) {
        mQuery = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        boolean appsEnabled = !mPrivacyMode;
        if (mBtnClear != null) {
            mBtnClear.setVisibility(appsEnabled && !mQuery.isEmpty() ? View.VISIBLE : View.GONE);
        }
        mApps.clear();
        if (appsEnabled) {
            for (AppEntry e : mAllApps) {
                if (mBlacklist.contains(e.pkg)) continue;
                if (mQuery.isEmpty() || e.searchBlob.contains(mQuery)) {
                    mApps.add(e);
                }
            }
        }

        String message = null;
        if (mPrivacyMode) {
            message = "隐私模式已开启\n请从平板端 ExtBridge 打开应用";
        } else if (mAppsLoading) {
            message = "正在加载应用列表…";
        } else if (mApps.isEmpty() && !mQuery.isEmpty()) {
            message = "未找到匹配的应用，可尝试输入中文、拼音首字母或英文包名";
        } else if (mApps.isEmpty()) {
            message = "未找到可启动的应用";
        }
        boolean showGrid = appsEnabled && !mApps.isEmpty();
        if (mTvEmpty != null) {
            if (message != null) mTvEmpty.setText(message);
            mTvEmpty.setVisibility(showGrid ? View.GONE : View.VISIBLE);
        }
        if (mGrid != null) mGrid.setVisibility(showGrid ? View.VISIBLE : View.GONE);
        if (mAdapter != null) mAdapter.notifyDataSetChanged();
    }

    private void adjustColumns() {
        if (mGrid == null) return;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int winW = (mRoot != null && mRoot.getWidth() > 0) ? mRoot.getWidth() : dm.widthPixels;
        int winH = (mRoot != null && mRoot.getHeight() > 0) ? mRoot.getHeight() : dm.heightPixels;
        BridgeClient.Status st = mCachedStatus;
        boolean singleEmpty = st.connected && st.splitActive == 1
                && ((st.splitSlot0Pkg == null || st.splitSlot0Pkg.isEmpty())
                        != (st.splitSlot1Pkg == null || st.splitSlot1Pkg.isEmpty()));
        boolean compact = singleEmpty
                || (st.connected && (winW < st.virtW * 0.88f || winH < st.virtH * 0.88f));
        float density = Math.max(0.5f, dm.density);
        float dpW = winW / density - (compact ? 24f : 52f);
        float cellDivisor;
        if (mIconSize == DesktopAppsPolicy.ICON_SMALL) {
            cellDivisor = compact ? 88f : 128f;
        } else if (mIconSize == DesktopAppsPolicy.ICON_LARGE) {
            cellDivisor = compact ? 150f : 240f;
        } else {
            cellDivisor = compact ? 108f : 165f;
        }
        int cols = compact
                ? Math.max(3, Math.min(8, Math.round(dpW / cellDivisor)))
                : Math.max(4, Math.min(14, Math.round(dpW / cellDivisor)));
        // setNumColumns() re-binds every visible cell even when the count is unchanged, which
        // showed up as another blink on each policy change.
        if (mGrid.getNumColumns() != cols) mGrid.setNumColumns(cols);
        if (compact != mCompactSplitMode) {
            mCompactSplitMode = compact;
            if (mContent != null) {
                mContent.setPadding(
                        dp(compact ? 12 : 26), dp(compact ? 10 : 14),
                        dp(compact ? 12 : 26), dp(compact ? 60 : 62));
            }
            mGrid.setVerticalSpacing(dp(compact ? 8 : 12));
            mGrid.setHorizontalSpacing(dp(compact ? 5 : 8));
        }
        if (mAdapter != null) mAdapter.notifyDataSetChanged();
    }

    private void refreshHeader() {
        if (mHeaderInfo == null) return;
        BridgeClient.Status st = mCachedStatus;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int winW = (mRoot != null && mRoot.getWidth() > 0) ? mRoot.getWidth() : dm.widthPixels;
        int winH = (mRoot != null && mRoot.getHeight() > 0) ? mRoot.getHeight() : dm.heightPixels;
        boolean singleEmpty = st.connected && st.splitActive == 1
                && ((st.splitSlot0Pkg == null || st.splitSlot0Pkg.isEmpty())
                        != (st.splitSlot1Pkg == null || st.splitSlot1Pkg.isEmpty()));
        boolean compact = singleEmpty
                || (st.connected && (winW < st.virtW * 0.88f || winH < st.virtH * 0.88f));

        if (mTitleView != null) {
            mTitleView.setText(compact ? "DeX 桌面" : "ExtBridge 扩展桌面");
            mTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, compact ? 13f : 15f);
        }
        boolean appsEnabled = !mPrivacyMode;
        if (mSearchBox != null) mSearchBox.setVisibility(appsEnabled ? View.VISIBLE : View.GONE);
        if (mBtnModeTip != null) {
            mBtnModeTip.setVisibility(appsEnabled && !compact ? View.VISIBLE : View.GONE);
        }
        if (mBtnWpRefresh != null) mBtnWpRefresh.setVisibility(compact ? View.GONE : View.VISIBLE);
        if (mHeaderInfo != null) mHeaderInfo.setVisibility(compact ? View.GONE : View.VISIBLE);

        if (mSplitBanner != null) {
            if (singleEmpty) {
                boolean port = st.virtH > st.virtW;
                boolean slot0Empty = st.splitSlot0Pkg == null || st.splitSlot0Pkg.isEmpty();
                String side = port ? (slot0Empty ? "上屏" : "下屏") : (slot0Empty ? "左屏" : "右屏");
                mSplitBanner.setText("点选填入" + side);
                mSplitBanner.setVisibility(View.VISIBLE);
            } else {
                mSplitBanner.setVisibility(View.GONE);
            }
        }
        if (mSearchInput != null) {
            mSearchInput.setHint(compact ? "搜索并点击加入分屏..." : "搜索应用名 / 拼音首字母 / 包名 (回车打开)");
        }

        if (st.connected) {
            mHeaderInfo.setText(st.virtW + "×" + st.virtH + " · " + st.virtDpi + "dpi · "
                    + Math.round(st.virtFps) + "Hz · " + (st.inputToExt == 1 ? "扩展键鼠" : "平板键鼠"));
        } else {
            android.view.Display disp = getDisplay();
            mHeaderInfo.setText("Display #" + (disp != null ? disp.getDisplayId() : 0));
        }
    }

    private void loadAppsAsync() {
        final int token = ++mAppsLoadToken;
        mPolicyRevision = DesktopAppsPolicy.getRevision(this);
        mPrivacyMode = DesktopAppsPolicy.isPrivacyMode(this);
        mBlacklist = DesktopAppsPolicy.getBlacklist(this);
        mIconSize = DesktopAppsPolicy.getIconSize(this);
        final List<String> order = DesktopAppsPolicy.getOrder(this);
        final boolean firstLoad = mAllApps.isEmpty();
        mAppsLoading = true;
        if (firstLoad) {
            // Every reload used to empty the list and the search box right away, paint the
            // "loading" placeholder, and only then fill the grid again: a visible blink of every
            // icon after each reorder or blacklist change.  With a list already on screen the old
            // one simply stays until the new one is ready.
            applyFilter(mQuery);
            refreshHeader();
        }
        new Thread(() -> {
            PackageManager pm = getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN, null);
            q.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(q, 0);
            Collections.sort(ris, new ResolveInfo.DisplayNameComparator(pm));

            Transliterator hanLatin = null;
            try {
                hanLatin = Transliterator.getInstance("Han-Latin; NFD; [:Nonspacing Mark:] Remove; NFC");
            } catch (Throwable ignored) {}

            List<AppEntry> loaded = new ArrayList<>(ris.size());
            for (ResolveInfo ri : ris) {
                if (ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                String cls = ri.activityInfo.name;
                if (getPackageName().equals(pkg) && LauncherActivity.class.getName().equals(cls)) continue;
                AppEntry e = new AppEntry();
                e.pkg = pkg;
                e.cls = cls;
                e.label = String.valueOf(ri.loadLabel(pm));
                e.searchBlob = buildSearchBlob(e.label, pkg, hanLatin);
                try { e.icon = ri.loadIcon(pm); } catch (Throwable ignored) {}
                loaded.add(e);
            }
            Map<String, Integer> orderIndex = new HashMap<>();
            for (int i = 0; i < order.size(); i++) orderIndex.put(order.get(i), i);
            Collections.sort(loaded, (a, b) -> {
                int ia = orderIndex.containsKey(a.pkg) ? orderIndex.get(a.pkg) : Integer.MAX_VALUE;
                int ib = orderIndex.containsKey(b.pkg) ? orderIndex.get(b.pkg) : Integer.MAX_VALUE;
                if (ia != ib) return Integer.compare(ia, ib);
                return a.label.compareToIgnoreCase(b.label);
            });
            runOnUiThread(() -> {
                if (token != mAppsLoadToken) return;
                mAppsLoading = false;
                mAllApps.clear();
                mAllApps.addAll(loaded);
                applyFilter(mQuery);
                adjustColumns();
                refreshHeader();
            });
        }).start();
    }

    private static String buildSearchBlob(String label, String pkg, Transliterator hanLatin) {
        StringBuilder sb = new StringBuilder();
        String lbl = label == null ? "" : label.toLowerCase(Locale.ROOT);
        sb.append(lbl).append(' ').append(pkg == null ? "" : pkg.toLowerCase(Locale.ROOT));
        if (hanLatin != null && !lbl.isEmpty()) {
            try {
                String py = hanLatin.transliterate(lbl).toLowerCase(Locale.ROOT);
                sb.append(' ').append(py).append(' ').append(py.replace(" ", ""));
                StringBuilder initials = new StringBuilder();
                for (String tok : py.split("[\\s\\p{Punct}]+")) {
                    if (!tok.isEmpty()) initials.append(tok.charAt(0));
                }
                sb.append(' ').append(initials);
            } catch (Throwable ignored) {}
        }
        return sb.toString();
    }

    private void launchApp(AppEntry e) {
        if (e == null) return;
        final int dispId = getDisplay() != null ? getDisplay().getDisplayId() : 0;
        final boolean routeSettingsToTablet = !NavAssistService.isRunning()
                && ("com.android.settings".equals(e.pkg) || "com.miui.securitycenter".equals(e.pkg));
        if (routeSettingsToTablet) {
            try {
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(Intent.CATEGORY_LAUNCHER);
                intent.setComponent(new ComponentName(e.pkg, e.cls));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                ActivityOptions opts = ActivityOptions.makeBasic();
                opts.setLaunchDisplayId(0);
                Toast.makeText(this, "未开启无障碍：已在平板打开设置", Toast.LENGTH_SHORT).show();
                startActivity(intent, opts.toBundle());
            } catch (Throwable ignored) {}
            return;
        }
        new Thread(() -> {
            try {
                if (dispId > 0) {
                    BridgeClient.Status st = BridgeClient.getStatus();
                    mCachedStatus = st;
                    if (st != null && st.connected && st.splitActive == 1) {
                        boolean s0Empty = st.splitSlot0Pkg == null || st.splitSlot0Pkg.isEmpty();
                        boolean s1Empty = st.splitSlot1Pkg == null || st.splitSlot1Pkg.isEmpty();
                        if (s0Empty != s1Empty) {
                            BridgeService.performAssignSplitFromUi(s0Empty ? 0 : 1, -1, e.pkg, e.cls);
                            return;
                        }
                    }
                    // Prefer daemon shell ATM launch on external VirtualDisplay so MIUIOP(10021) / background-start restrictions cannot silently drop launches.
                    if (BridgeClient.launchComponent(e.pkg, e.cls)) {
                        return;
                    }
                    final int mode = BridgeClient.prepareAppLaunch(e.pkg);
                    runOnUiThread(() -> {
                        try {
                            Intent intent = new Intent(Intent.ACTION_MAIN);
                            intent.addCategory(Intent.CATEGORY_LAUNCHER);
                            intent.setComponent(new ComponentName(e.pkg, e.cls));
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                            ActivityOptions opts = ActivityOptions.makeBasic();
                            opts.setLaunchDisplayId(dispId);
                            try {
                                if (mode == BridgeClient.APP_MODE_LAND_FULL) {
                                    opts.getClass().getMethod("setLaunchWindowingMode", int.class).invoke(opts, 1);
                                }
                            } catch (Throwable ignored) {}
                            startActivity(intent, opts.toBundle());
                        } catch (Throwable t2) {
                            new Thread(() -> BridgeClient.launchComponent(e.pkg, e.cls)).start();
                        }
                    });
                    return;
                }
                runOnUiThread(() -> {
                    try {
                        Intent intent = new Intent(Intent.ACTION_MAIN);
                        intent.addCategory(Intent.CATEGORY_LAUNCHER);
                        intent.setComponent(new ComponentName(e.pkg, e.cls));
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                        startActivity(intent);
                    } catch (Throwable ignored) {}
                });
            } catch (Throwable t) {
                BridgeClient.launchComponent(e.pkg, e.cls);
            }
        }, "ExtAppLaunch").start();
    }

    private void refreshAppModesAsync() {
        new Thread(() -> {
            Map<String, Integer> modes = BridgeClient.getAllAppModes();
            runOnUiThread(() -> {
                mAppModes = modes != null ? modes : new HashMap<>();
                if (mAdapter != null) mAdapter.notifyDataSetChanged();
            });
        }).start();
    }

    private int getAppModeLocal(String pkg) {
        Integer v = mAppModes != null ? mAppModes.get(pkg) : null;
        return v != null ? v : BridgeClient.APP_MODE_DEFAULT;
    }

    private void showAllAppModesPicker() {
        if (mAllApps.isEmpty()) {
            Toast.makeText(this, "应用列表加载中...", Toast.LENGTH_SHORT).show();
            return;
        }
        List<AppEntry> sorted = new ArrayList<>(mAllApps);
        Collections.sort(sorted, (a, b) -> {
            int ma = getAppModeLocal(a.pkg) > 0 ? 0 : 1;
            int mb = getAppModeLocal(b.pkg) > 0 ? 0 : 1;
            if (ma != mb) return ma - mb;
            return String.valueOf(a.label).compareToIgnoreCase(String.valueOf(b.label));
        });
        int count = sorted.size();
        String[] items = new String[count + 1];
        items[0] = "全部恢复【跟随系统默认】（清除所有自定义兼容覆盖）";
        for (int i = 0; i < count; i++) {
            AppEntry ae = sorted.get(i);
            int m = getAppModeLocal(ae.pkg);
            items[i + 1] = ae.label + "  [" + BridgeClient.appModeLabel(m) + "]";
        }
        mOpenDialog = new AlertDialog.Builder(this)
                .setTitle("分应用显示规则（可在桌面图标长按或鼠标右键设置）")
                .setItems(items, (d, which) -> {
                    if (which == 0) {
                        new Thread(() -> {
                            BridgeClient.resetAllAppModes();
                            Map<String, Integer> latest = BridgeClient.getAllAppModes();
                            runOnUiThread(() -> {
                                mAppModes = latest;
                                if (mAdapter != null) mAdapter.notifyDataSetChanged();
                                Toast.makeText(this, "已全部恢复系统默认模式（重启对应应用生效）", Toast.LENGTH_SHORT).show();
                            });
                        }).start();
                    } else if (which - 1 < sorted.size()) {
                        showAppModeDialog(sorted.get(which - 1));
                    }
                })
                .setNegativeButton("关闭", null)
                .setOnDismissListener(d -> {
                    if (mOpenDialog == d) mOpenDialog = null;
                })
                .show();
    }

    private void showAppModeDialog(AppEntry e) {
        if (e == null) return;
        int cur = getAppModeLocal(e.pkg);
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        boolean port = dm.heightPixels > dm.widthPixels;
        String slot0Label = port ? "分屏：放入上屏（支持比例调节）" : "分屏：放入左屏（支持比例调节）";
        String slot1Label = port ? "分屏：放入下屏（支持比例调节）" : "分屏：放入右屏（支持比例调节）";
        String[] labels = {
                slot0Label,
                slot1Label,
                (cur == 0 ? "● " : "") + "跟随系统默认（推荐微信 / 夸克 / 正常原生适配应用）",
                (cur == 1 ? "● " : "") + "强制横屏全屏（适合红果短剧等竖屏视频类 App）",
                (cur == 2 ? "● " : "") + "竖屏居中兼容（适合拼多多等固定比例竖屏页面）"
        };
        mOpenDialog = new AlertDialog.Builder(this)
                .setTitle(e.label + "\n" + e.pkg)
                .setItems(labels, (dialog, which) -> {
                    if (which == 0 || which == 1) {
                        final int slot = which;
                        String sideTxt = port ? (slot == 0 ? "上屏" : "下屏") : (slot == 0 ? "左屏" : "右屏");
                        Toast.makeText(this, "已放入分屏【" + sideTxt + "】： " + e.label, Toast.LENGTH_SHORT).show();
                        BridgeService.performAssignSplitFromUi(slot, -1, e.pkg, e.cls);
                        return;
                    }
                    final int chosen = which - 2;
                    Toast.makeText(this, "正在应用【" + BridgeClient.appModeLabel(chosen) + "】并重启应用...", Toast.LENGTH_SHORT).show();
                    new Thread(() -> {
                        BridgeClient.setAppMode(e.pkg, chosen, true);
                        Map<String, Integer> latest = BridgeClient.getAllAppModes();
                        runOnUiThread(() -> {
                            mAppModes = latest;
                            if (mAdapter != null) mAdapter.notifyDataSetChanged();
                        });
                    }).start();
                })
                .setNegativeButton("取消", null)
                .setOnDismissListener(d -> {
                    if (mOpenDialog == d) mOpenDialog = null;
                })
                .show();
    }

    private class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return mApps.size(); }
        @Override public Object getItem(int pos) { return mApps.get(pos); }
        @Override public long getItemId(int pos) { return pos; }

        @Override
        public View getView(int pos, View convertView, ViewGroup parent) {
            LinearLayout card;
            ImageView iv;
            TextView tv;
            TextView badge;
            if (convertView instanceof LinearLayout) {
                card = (LinearLayout) convertView;
                iv = (ImageView) card.getChildAt(0);
                tv = (TextView) card.getChildAt(1);
                badge = (TextView) card.getChildAt(2);
            } else {
                card = new LinearLayout(LauncherActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.CENTER);
                card.setPadding(dp(6), dp(8), dp(6), dp(8));

                GradientDrawable hoverBg = new GradientDrawable();
                hoverBg.setColor(0x36FFFFFF);
                hoverBg.setCornerRadius(dpF(14f));
                StateListDrawable sld = new StateListDrawable();
                sld.addState(new int[]{android.R.attr.state_pressed}, hoverBg);
                sld.addState(new int[]{android.R.attr.state_hovered}, hoverBg);
                sld.addState(new int[]{android.R.attr.state_focused}, hoverBg);
                sld.addState(new int[]{}, new ColorDrawable(Color.TRANSPARENT));
                card.setBackground(sld);

                iv = new ImageView(LauncherActivity.this);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dp(54), dp(54));
                ivLp.bottomMargin = dp(6);
                card.addView(iv, ivLp);

                tv = new TextView(LauncherActivity.this);
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
                // The shadow is painted inside the view's own bounds, so a 4dp blur with no
                // padding had its bottom sliced off flat by the clip: a grey band under the
                // letters with a straight edge.  Padding buys the blur its room.
                tv.setShadowLayer(dpF(3f), 0f, dpF(1f), 0xE6000000);
                tv.setPadding(dp(2), dp(3), dp(2), dp(3));
                tv.setGravity(Gravity.CENTER);
                tv.setMaxLines(2);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                card.addView(tv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                badge = new TextView(LauncherActivity.this);
                badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9.5f);
                badge.setPadding(dp(5), dp(1), dp(5), dp(1));
                badge.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                bLp.topMargin = dp(3);
                card.addView(badge, bLp);
            }
            AppEntry e = mApps.get(pos);
            boolean compact = mCompactSplitMode;
            int baseIconDp = compact ? 40 : 54;
            // Wide spread on purpose: the steps used to be -8/+10 dp, which read as almost the
            // same size on the external display.
            if (mIconSize == DesktopAppsPolicy.ICON_SMALL) baseIconDp -= 16;
            else if (mIconSize == DesktopAppsPolicy.ICON_LARGE) baseIconDp += 28;
            int iconPx = dp(baseIconDp);
            card.setPadding(dp(compact ? 4 : 6), dp(compact ? 5 : 8), dp(compact ? 4 : 6), dp(compact ? 5 : 8));
            ViewGroup.LayoutParams curIvLp = iv.getLayoutParams();
            if (curIvLp instanceof LinearLayout.LayoutParams && curIvLp.width != iconPx) {
                curIvLp.width = iconPx;
                curIvLp.height = iconPx;
                ((LinearLayout.LayoutParams) curIvLp).bottomMargin = dp(compact ? 4 : 6);
                iv.setLayoutParams(curIvLp);
            }
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, compact ? 10.5f : 11.5f);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, compact ? 8.5f : 9.5f);
            iv.setImageDrawable(e.icon);
            tv.setText(e.label);
            int mode = getAppModeLocal(e.pkg);
            if (mode > 0) {
                badge.setVisibility(View.VISIBLE);
                badge.setText(BridgeClient.appModeBadge(mode));
                int bgColor = mode == BridgeClient.APP_MODE_LAND_FULL ? 0xCC0284C7
                        : (mode == BridgeClient.APP_MODE_PORT_COMPAT ? 0xCCD97706 : 0xCC7C3AED);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(bgColor);
                bg.setCornerRadius(dpF(6f));
                badge.setBackground(bg);
                badge.setTextColor(Color.WHITE);
            } else {
                badge.setVisibility(View.GONE);
            }
            card.setOnTouchListener((v, ev) -> {
                if (ev != null && ev.getActionMasked() == MotionEvent.ACTION_DOWN
                        && (ev.getButtonState() & MotionEvent.BUTTON_SECONDARY) != 0) {
                    AlertDialog dlg = mOpenDialog;
                    if (dlg == null || !dlg.isShowing()) {
                        showAppModeDialog(e);
                    }
                    return true;
                }
                return false;
            });
            card.setOnGenericMotionListener((v, ev) -> {
                if (ev != null && ev.getActionMasked() == MotionEvent.ACTION_BUTTON_PRESS
                        && ev.getActionButton() == MotionEvent.BUTTON_SECONDARY) {
                    AlertDialog dlg = mOpenDialog;
                    if (dlg == null || !dlg.isShowing()) {
                        showAppModeDialog(e);
                    }
                    return true;
                }
                return false;
            });
            return card;
        }
    }
}
