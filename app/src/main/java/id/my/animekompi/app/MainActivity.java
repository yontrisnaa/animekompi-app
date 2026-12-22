package id.my.animekompi.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.DownloadListener;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Single-activity WebView shell for https://animekompi.my.id.
 *
 * <p>Works as a regular phone/tablet app and as an Android TV / STB app:
 * the same APK exposes LAUNCHER and LEANBACK_LAUNCHER entries. On TV devices the
 * remote's D-pad drives spatial navigation inside the page (assets/ak-tv.js) and
 * long-press OK / MENU toggles a virtual pointer for players and iframes.</p>
 */
public class MainActivity extends Activity {

    private static final String HOME_URL = "https://animekompi.my.id/";
    private static final String HOST = "animekompi.my.id";
    private static final String STATE_URL = "ak_state_url";
    private static final String UA_SUFFIX = " AnimeKompiApp/1.0";

    private static final int REQ_FILE_CHOOSER = 1001;
    private static final long LONG_PRESS_MS = 550L;
    private static final long NAV_REPEAT_MS = 110L;
    private static final long BACK_EXIT_WINDOW_MS = 2200L;

    private FrameLayout root;
    private FrameLayout browserHost;
    private WebView webView;
    private SwipeRefreshLayout swipeRefresh;
    private ProgressBar loadingProgress;
    private View splashOverlay;
    private View errorView;
    private TextView errorDetail;
    private Button retryButton;
    private Button openBrowserButton;
    private ImageView tvPointer;

    private boolean isTv;
    private boolean firstLoadDone;
    private boolean errorShowing;
    private boolean imeVisible;
    private String lastRequestedUrl;

    // Assets injected into the page
    private String cssScript;
    private String bridgeScript;
    private String tvScript;

    // Fullscreen video (WebChromeClient custom view)
    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;
    private FrameLayout fullscreenContainer;

    // File chooser bridge
    private ValueCallback<Uri[]> filePathCallback;

    // Back-press confirmation
    private long lastBackPress;

    // TV remote state
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable centerLongPressRunnable;
    private boolean centerLongPressFired;
    private long lastNavAt;
    private boolean pointerMode;
    private boolean pointerInitialized;
    private float pointerX;
    private float pointerY;

    // ---------------------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_AnimeKompi);
        super.onCreate(savedInstanceState);

        isTv = detectTv();
        setContentView(R.layout.activity_main);
        bindViews();
        setupEdgeToEdge();
        prepareInjectedAssets();
        setupWebView();
        attachWebView();
        setupUiListeners();

        String startUrl;
        if (savedInstanceState != null) {
            startUrl = savedInstanceState.getString(STATE_URL, HOME_URL);
            if (startUrl == null || startUrl.startsWith("about:")) startUrl = HOME_URL;
        } else {
            String fromIntent = urlFromIntent(getIntent());
            startUrl = fromIntent != null ? fromIntent : HOME_URL;
        }
        webView.loadUrl(startUrl);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String url = urlFromIntent(intent);
        if (url != null && webView != null) {
            hideError();
            webView.loadUrl(url);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_URL, currentUrl());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.resumeTimers();
            if (isTv) webView.requestFocus();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
            webView.pauseTimers();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (fullscreenContainer != null) {
            fullscreenContainer.removeAllViews();
        }
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.setDownloadListener(null);
            if (webView.getParent() instanceof ViewGroup) {
                ((ViewGroup) webView.getParent()).removeView(webView);
            }
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    // ---------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------

    private void bindViews() {
        root = findViewById(R.id.root);
        browserHost = findViewById(R.id.browser_host);
        loadingProgress = findViewById(R.id.loading_progress);
        splashOverlay = findViewById(R.id.splash_overlay);
        errorView = findViewById(R.id.error_view);
        errorDetail = findViewById(R.id.error_detail);
        retryButton = findViewById(R.id.retry_button);
        openBrowserButton = findViewById(R.id.open_browser_button);
        tvPointer = findViewById(R.id.tv_pointer);
    }

    private boolean detectTv() {
        try {
            android.app.UiModeManager uiModeManager =
                    (android.app.UiModeManager) getSystemService(Context.UI_MODE_SERVICE);
            if (uiModeManager != null
                    && uiModeManager.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
                return true;
            }
            PackageManager pm = getPackageManager();
            if (pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                    || pm.hasSystemFeature(PackageManager.FEATURE_TELEVISION)) {
                return true;
            }
            // Many generic STBs are not certified Android TV: treat non-touch devices as TV mode.
            return !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
                    && !pm.hasSystemFeature(PackageManager.FEATURE_FAKETOUCH);
        } catch (Exception e) {
            return false;
        }
    }

    private void setupEdgeToEdge() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            window.setNavigationBarContrastEnforced(false);
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                imeVisible = ime.bottom > 0;
                int bottom = Math.max(bars.bottom, ime.bottom);
                v.setPadding(bars.left, bars.top, bars.right, bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            window.setStatusBarColor(getColor(R.color.app_bg));
            window.setNavigationBarColor(getColor(R.color.app_bg));
        }
    }

    private void prepareInjectedAssets() {
        String css = readAsset("ak-tv.css");
        cssScript = "(function(){try{if(document.getElementById('ak-app-style'))return;"
                + "var s=document.createElement('style');s.id='ak-app-style';s.textContent="
                + JSONObject.quote(css)
                + ";(document.head||document.documentElement).appendChild(s);}catch(e){}})();";
        bridgeScript = readAsset("ak-bridge.js");
        tvScript = readAsset("ak-tv.js");
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toString("UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void setupWebView() {
        webView = new WebView(this);
        webView.setBackgroundColor(getColor(R.color.app_bg));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= 26) {
            s.setSafeBrowsingEnabled(true);
        }
        s.setUserAgentString(s.getUserAgentString() + UA_SUFFIX);

        webView.addJavascriptInterface(new JsBridge(), "Android");
        webView.setWebViewClient(new ShellWebViewClient());
        webView.setWebChromeClient(new ShellChromeClient());
        webView.setDownloadListener(new ShellDownloadListener());
    }

    private void attachWebView() {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);

        if (isTv) {
            browserHost.addView(webView, lp);
            return;
        }

        swipeRefresh = new SwipeRefreshLayout(this);
        swipeRefresh.setColorSchemeColors(getColor(R.color.brand_green), getColor(R.color.brand_green_dark));
        swipeRefresh.setProgressBackgroundColorSchemeColor(getColor(R.color.app_surface));
        swipeRefresh.setDistanceToTriggerSync(dp(72));
        swipeRefresh.setOnRefreshListener(() -> {
            if (webView == null) return;
            hideError();
            lastRequestedUrl = currentUrl();
            webView.reload();
        });
        browserHost.addView(swipeRefresh, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        swipeRefresh.addView(webView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void setupUiListeners() {
        retryButton.setOnClickListener(v -> retryLoad());
        openBrowserButton.setOnClickListener(v -> {
            String target = lastRequestedUrl != null ? lastRequestedUrl : HOME_URL;
            openExternal(target);
        });
    }

    // ---------------------------------------------------------------------
    // Navigation, errors, retry
    // ---------------------------------------------------------------------

    private void retryLoad() {
        hideError();
        loadingProgress.setProgress(0);
        loadingProgress.setVisibility(View.VISIBLE);
        String target = (lastRequestedUrl != null && lastRequestedUrl.startsWith("http"))
                ? lastRequestedUrl
                : currentUrl();
        if (webView != null) {
            if (target != null) {
                webView.loadUrl(target);
            } else {
                webView.reload();
            }
        }
    }

    private String urlFromIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction())) return null;
        Uri data = intent.getData();
        if (data == null) return null;
        String scheme = data.getScheme() == null ? "" : data.getScheme().toLowerCase(Locale.ROOT);
        String host = data.getHost() == null ? "" : data.getHost().toLowerCase(Locale.ROOT);
        if (!(scheme.equals("http") || scheme.equals("https"))) return null;
        if (host.equals(HOST) || host.equals("www." + HOST)) {
            return data.toString();
        }
        return null;
    }

    private String currentUrl() {
        if (webView != null) {
            String url = webView.getUrl();
            if (url != null && url.startsWith("http")) return url;
        }
        return lastRequestedUrl != null ? lastRequestedUrl : HOME_URL;
    }

    private void showError(String detail) {
        firstLoadDone = true;
        errorShowing = true;
        loadingProgress.setVisibility(View.GONE);
        if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
        hideSplash();

        if (detail != null && !detail.isEmpty()) {
            errorDetail.setText(detail);
            errorDetail.setVisibility(View.VISIBLE);
        } else {
            errorDetail.setVisibility(View.GONE);
        }
        errorView.setVisibility(View.VISIBLE);
        if (isTv) retryButton.requestFocus();
    }

    private void hideError() {
        if (!errorShowing) return;
        errorShowing = false;
        errorView.setVisibility(View.GONE);
        if (isTv && webView != null) webView.requestFocus();
    }

    private void hideSplash() {
        if (splashOverlay.getVisibility() != View.VISIBLE) return;
        splashOverlay.animate()
                .alpha(0f)
                .setDuration(200L)
                .withEndAction(() -> {
                    splashOverlay.setVisibility(View.GONE);
                    splashOverlay.setAlpha(1f);
                })
                .start();
    }

    private void updateProgress(int progress) {
        if (progress >= 100) {
            loadingProgress.setVisibility(View.GONE);
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
        } else {
            loadingProgress.setProgress(progress);
            loadingProgress.setVisibility(View.VISIBLE);
        }
    }

    private void injectAssets() {
        if (webView == null) return;
        if (cssScript != null && !cssScript.isEmpty()) webView.evaluateJavascript(cssScript, null);
        if (bridgeScript != null && !bridgeScript.isEmpty()) webView.evaluateJavascript(bridgeScript, null);
        if (isTv && tvScript != null && !tvScript.isEmpty()) webView.evaluateJavascript(tvScript, null);
    }

    private void js(String script) {
        if (webView != null) webView.evaluateJavascript(script, null);
    }

    // ---------------------------------------------------------------------
    // URL handling
    // ---------------------------------------------------------------------

    /** @return true if the URL was handled outside the WebView and must not be loaded there. */
    private boolean handleUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isEmpty()) return false;
        Uri uri;
        try {
            uri = Uri.parse(rawUrl);
        } catch (Exception e) {
            return false;
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);

        if (scheme.equals("http") || scheme.equals("https")) {
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (host.equals(HOST) || host.equals("www." + HOST)) {
                return false; // stay inside the app
            }
            openExternal(rawUrl);
            return true;
        }

        if (scheme.equals("about") || scheme.equals("javascript") || scheme.equals("data") || scheme.equals("blob")) {
            return false;
        }

        if (scheme.equals("intent")) {
            return handleIntentUri(rawUrl);
        }

        // mailto:, tel:, sms:, tg:, whatsapp:, market:, magnet: ... -> external handler
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private boolean handleIntentUri(String rawUrl) {
        try {
            Intent intent = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME);
            String fallback = intent.getStringExtra("browser_fallback_url");
            // Never launch an explicit component supplied by a web page.
            intent.setComponent(null);
            intent.setSelector(null);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            if (intent.getData() != null || intent.getPackage() != null) {
                try {
                    startActivity(intent);
                    return true;
                } catch (ActivityNotFoundException ignored) {
                    // try the declared fallback below
                }
            }
            if (fallback != null && (fallback.startsWith("http://") || fallback.startsWith("https://"))) {
                openExternal(fallback);
                return true;
            }
        } catch (Exception ignored) {
            // fall through to the toast
        }
        Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        return true;
    }

    private void openExternal(String url) {
        if (url == null || url.isEmpty()) return;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }

    private class JsBridge {
        @JavascriptInterface
        public void openExternal(final String url) {
            if (url == null) return;
            String lower = url.toLowerCase(Locale.ROOT);
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return;
            runOnUiThread(() -> MainActivity.this.openExternal(url));
        }

        @JavascriptInterface
        public boolean isTv() {
            return isTv;
        }

        @JavascriptInterface
        public void toast(final String message) {
            if (message == null) return;
            runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show());
        }
    }

    // ---------------------------------------------------------------------
    // WebViewClient / WebChromeClient / DownloadListener
    // ---------------------------------------------------------------------

    private class ShellWebViewClient extends WebViewClient {

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            // Sub-frame loads (embedded players, widgets) always stay inside the page;
            // only top-level navigations can leave the app.
            if (request != null && !request.isForMainFrame()) return false;
            return handleUrl(request != null && request.getUrl() != null ? request.getUrl().toString() : null);
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleUrl(url);
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            if (url != null && url.startsWith("http")) {
                lastRequestedUrl = url;
            }
            hideError();
            if (!firstLoadDone) {
                loadingProgress.setVisibility(View.VISIBLE);
            }
        }

        @Override
        public void onPageCommitVisible(WebView view, String url) {
            injectAssets();
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            boolean wasFirst = !firstLoadDone;
            firstLoadDone = true;
            loadingProgress.setVisibility(View.GONE);
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
            injectAssets();
            if (isTv) {
                view.evaluateJavascript("window.__akRecenter&&window.__akRecenter()", null);
            }
            if (wasFirst) hideSplash();
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request != null && request.isForMainFrame()) {
                CharSequence desc = error != null ? error.getDescription() : null;
                showError(desc != null ? desc.toString() : null);
            }
        }

        @Override
        public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse errorResponse) {
            if (request != null && request.isForMainFrame() && errorResponse != null
                    && errorResponse.getStatusCode() >= 500) {
                showError("HTTP " + errorResponse.getStatusCode());
            }
        }

        @Override
        public boolean onRenderProcessGone(WebView view, android.webkit.RenderProcessGoneDetail detail) {
            // The renderer crashed or was killed: rebuild the activity cleanly.
            if (isFinishing() || isDestroyed()) return true;
            handler.post(MainActivity.this::recreate);
            return true;
        }
    }

    private class ShellChromeClient extends WebChromeClient {

        @Override
        public void onProgressChanged(WebView view, int newProgress) {
            updateProgress(newProgress);
        }

        @Override
        public void onShowCustomView(View view, CustomViewCallback callback) {
            if (customView != null) {
                callback.onCustomViewHidden();
                return;
            }
            customView = view;
            customViewCallback = callback;

            if (fullscreenContainer == null) {
                fullscreenContainer = new FrameLayout(MainActivity.this);
                fullscreenContainer.setBackgroundColor(Color.BLACK);
            }
            fullscreenContainer.addView(view, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            ViewGroup content = findViewById(android.R.id.content);
            content.addView(fullscreenContainer, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            tvPointer.setVisibility(View.GONE);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            setSystemBarsHidden(true);
        }

        @Override
        public void onHideCustomView() {
            exitFullscreen();
        }

        @Override
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback,
                                         FileChooserParams fileChooserParams) {
            if (MainActivity.this.filePathCallback != null) {
                MainActivity.this.filePathCallback.onReceiveValue(null);
            }
            MainActivity.this.filePathCallback = filePathCallback;

            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            String mime = "*/*";
            if (fileChooserParams != null && fileChooserParams.getAcceptTypes() != null) {
                for (String accept : fileChooserParams.getAcceptTypes()) {
                    if (accept != null && accept.contains("/")) {
                        mime = accept.trim();
                        break;
                    }
                }
            }
            intent.setType(mime);
            if (fileChooserParams != null
                    && fileChooserParams.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            }
            try {
                startActivityForResult(Intent.createChooser(intent, getString(R.string.chooser_title)), REQ_FILE_CHOOSER);
                return true;
            } catch (Exception e) {
                MainActivity.this.filePathCallback = null;
                return false;
            }
        }

        @Override
        public void onPermissionRequest(PermissionRequest request) {
            request.deny();
        }

        @Override
        public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
            callback.invoke(origin, false, false);
        }
    }

    private class ShellDownloadListener implements DownloadListener {
        @Override
        public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                    String mimetype, long contentLength) {
            if (url == null) return;
            String lower = url.toLowerCase(Locale.ROOT);
            if (lower.startsWith("http://") || lower.startsWith("https://")) {
                openExternal(url);
            } else {
                Toast.makeText(MainActivity.this, R.string.download_unsupported, Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_FILE_CHOOSER) {
            if (filePathCallback != null) {
                Uri[] results = null;
                if (resultCode == RESULT_OK && data != null) {
                    if (data.getClipData() != null) {
                        List<Uri> uris = new ArrayList<>();
                        int count = data.getClipData().getItemCount();
                        for (int i = 0; i < count; i++) {
                            Uri uri = data.getClipData().getItemAt(i).getUri();
                            if (uri != null) uris.add(uri);
                        }
                        if (!uris.isEmpty()) results = uris.toArray(new Uri[0]);
                    } else if (data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    }
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    // ---------------------------------------------------------------------
    // Fullscreen helpers
    // ---------------------------------------------------------------------

    private void exitFullscreen() {
        if (customView == null) return;
        if (fullscreenContainer != null) {
            fullscreenContainer.removeAllViews();
            if (fullscreenContainer.getParent() instanceof ViewGroup) {
                ((ViewGroup) fullscreenContainer.getParent()).removeView(fullscreenContainer);
            }
        }
        customView = null;
        if (customViewCallback != null) {
            customViewCallback.onCustomViewHidden();
            customViewCallback = null;
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setSystemBarsHidden(false);
        if (pointerMode) tvPointer.setVisibility(View.VISIBLE);
        if (webView != null) webView.requestFocus();
    }

    private void setSystemBarsHidden(boolean hidden) {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = window.getInsetsController();
            if (controller == null) return;
            if (hidden) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            } else {
                controller.show(WindowInsets.Type.systemBars());
            }
        } else if (hidden) {
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        } else {
            window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    // ---------------------------------------------------------------------
    // Back handling
    // ---------------------------------------------------------------------

    @Override
    public void onBackPressed() {
        if (customView != null) {
            exitFullscreen();
            return;
        }
        if (pointerMode) {
            setPointerMode(false);
            return;
        }
        if (errorShowing) {
            if (webView != null && webView.canGoBack()) {
                hideError();
                webView.goBack();
            } else {
                confirmExit();
            }
            return;
        }
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        confirmExit();
    }

    private void confirmExit() {
        long now = SystemClock.uptimeMillis();
        if (lastBackPress > 0 && now - lastBackPress <= BACK_EXIT_WINDOW_MS) {
            lastBackPress = 0;
            finish();
            return;
        }
        lastBackPress = now;
        Toast.makeText(this, R.string.exit_hint, Toast.LENGTH_SHORT).show();
    }

    // ---------------------------------------------------------------------
    // Android TV / STB remote handling
    // ---------------------------------------------------------------------

    private boolean isImeVisible() {
        if (Build.VERSION.SDK_INT >= 30) return imeVisible;
        // Pre-30: with adjustResize the content area shrinks while the keyboard is up.
        View decor = getWindow().getDecorView();
        return decor.getHeight() - root.getHeight() > dp(120);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (!isTv) return super.dispatchKeyEvent(event);

        int key = event.getKeyCode();
        int action = event.getAction();

        // Volume always belongs to the system.
        if (key == KeyEvent.KEYCODE_VOLUME_UP || key == KeyEvent.KEYCODE_VOLUME_DOWN
                || key == KeyEvent.KEYCODE_VOLUME_MUTE) {
            return super.dispatchKeyEvent(event);
        }
        // While an on-screen keyboard is open, let it consume the remote's keys.
        if (isImeVisible()) return super.dispatchKeyEvent(event);
        // Fullscreen video or the native error screen use standard Android focus handling.
        if (customView != null || errorShowing) return super.dispatchKeyEvent(event);

        if (pointerMode) {
            return handlePointerKey(key, action, event);
        }
        return handleSpatialKey(key, action, event);
    }

    private boolean handleSpatialKey(int key, int action, KeyEvent event) {
        switch (key) {
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT: {
                if (action == KeyEvent.ACTION_DOWN) {
                    long now = SystemClock.uptimeMillis();
                    if (event.getRepeatCount() == 0 || now - lastNavAt >= NAV_REPEAT_MS) {
                        lastNavAt = now;
                        String dir;
                        if (key == KeyEvent.KEYCODE_DPAD_UP) dir = "up";
                        else if (key == KeyEvent.KEYCODE_DPAD_DOWN) dir = "down";
                        else if (key == KeyEvent.KEYCODE_DPAD_LEFT) dir = "left";
                        else dir = "right";
                        js("window.__akNav&&window.__akNav('" + dir + "')");
                    }
                }
                return true;
            }
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A: {
                if (action == KeyEvent.ACTION_DOWN) {
                    if (event.getRepeatCount() == 0) {
                        centerLongPressFired = false;
                        centerLongPressRunnable = () -> {
                            centerLongPressRunnable = null;
                            centerLongPressFired = true;
                            setPointerMode(true);
                        };
                        handler.postDelayed(centerLongPressRunnable, LONG_PRESS_MS);
                    }
                } else if (action == KeyEvent.ACTION_UP) {
                    if (centerLongPressRunnable != null) {
                        handler.removeCallbacks(centerLongPressRunnable);
                        centerLongPressRunnable = null;
                    }
                    if (!centerLongPressFired) {
                        js("window.__akClick&&window.__akClick()");
                    }
                    centerLongPressFired = false;
                }
                return true;
            }
            case KeyEvent.KEYCODE_MENU: {
                if (action == KeyEvent.ACTION_UP) setPointerMode(true);
                return true;
            }
            case KeyEvent.KEYCODE_INFO: {
                if (action == KeyEvent.ACTION_UP) {
                    Toast.makeText(this, R.string.tv_cursor_hint, Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            default:
                return super.dispatchKeyEvent(event);
        }
    }

    private boolean handlePointerKey(int key, int action, KeyEvent event) {
        if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_MENU) {
            if (action == KeyEvent.ACTION_UP) setPointerMode(false);
            return true;
        }
        if (action == KeyEvent.ACTION_DOWN) {
            int step = dp(14) + Math.min(event.getRepeatCount(), 8) * dp(3);
            switch (key) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    pointerMove(-step, 0);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    pointerMove(step, 0);
                    return true;
                case KeyEvent.KEYCODE_DPAD_UP:
                    pointerMove(0, -step);
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    pointerMove(0, step);
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_NUMPAD_ENTER:
                case KeyEvent.KEYCODE_BUTTON_A:
                    if (event.getRepeatCount() == 0) pointerClick();
                    return true;
                default:
                    break;
            }
        } else if (action == KeyEvent.ACTION_UP) {
            switch (key) {
                case KeyEvent.KEYCODE_DPAD_LEFT:
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                case KeyEvent.KEYCODE_DPAD_UP:
                case KeyEvent.KEYCODE_DPAD_DOWN:
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_NUMPAD_ENTER:
                case KeyEvent.KEYCODE_BUTTON_A:
                    return true;
                default:
                    break;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void setPointerMode(boolean enable) {
        if (!isTv || pointerMode == enable) return;
        pointerMode = enable;
        if (enable) {
            if (!pointerInitialized) {
                pointerInitialized = true;
                int[] wl = new int[2];
                webView.getLocationOnScreen(wl);
                pointerX = wl[0] + webView.getWidth() * 0.5f;
                pointerY = wl[1] + webView.getHeight() * 0.5f;
            }
            placePointer(0f, 0f, false);
            tvPointer.setVisibility(View.VISIBLE);
            tvPointer.bringToFront();
            Toast.makeText(this, R.string.tv_cursor_on, Toast.LENGTH_LONG).show();
        } else {
            tvPointer.setVisibility(View.GONE);
            Toast.makeText(this, R.string.tv_cursor_off, Toast.LENGTH_SHORT).show();
        }
    }

    private void pointerMove(float dx, float dy) {
        placePointer(dx, dy, true);
    }

    private void placePointer(float dx, float dy, boolean allowEdgeScroll) {
        int[] rl = new int[2];
        root.getLocationOnScreen(rl);
        int size = dp(28);
        float minX = rl[0] + root.getPaddingLeft() + dp(2);
        float minY = rl[1] + root.getPaddingTop() + dp(2);
        float maxX = Math.max(minX, rl[0] + root.getWidth() - root.getPaddingRight() - size - dp(2));
        float maxY = Math.max(minY, rl[1] + root.getHeight() - root.getPaddingBottom() - size - dp(2));

        float rawX = pointerX + dx;
        float rawY = pointerY + dy;

        if (allowEdgeScroll) {
            // Pushing against the top/bottom edge scrolls the page, like a mouse at the screen border.
            if (rawY < minY && dy < 0) js("window.__akScroll&&window.__akScroll(-220)");
            else if (rawY > maxY && dy > 0) js("window.__akScroll&&window.__akScroll(220)");
        }

        pointerX = Math.max(minX, Math.min(maxX, rawX));
        pointerY = Math.max(minY, Math.min(maxY, rawY));

        tvPointer.setX(pointerX - rl[0]);
        tvPointer.setY(pointerY - rl[1]);
    }

    private void pointerClick() {
        if (webView == null) return;
        int[] wl = new int[2];
        webView.getLocationOnScreen(wl);
        final float x = pointerX - wl[0];
        final float y = pointerY - wl[1];
        final long downTime = SystemClock.uptimeMillis();

        MotionEvent down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0);
        down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
        webView.dispatchTouchEvent(down);
        down.recycle();

        handler.postDelayed(() -> {
            if (webView == null) return;
            long now = SystemClock.uptimeMillis();
            MotionEvent up = MotionEvent.obtain(downTime, now, MotionEvent.ACTION_UP, x, y, 0);
            up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
            webView.dispatchTouchEvent(up);
            up.recycle();
        }, 60L);
    }

    // ---------------------------------------------------------------------
    // Small helpers
    // ---------------------------------------------------------------------

    private int dp(float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }
}
