package app.bingr.wrapper;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
public final class MainActivity extends Activity {

    private static final String CUSTOM_URL = "custom_url";

    private static final long LOCK_ICON_TIMEOUT_MS = 3_000;

    private static final int EDGE_MARGIN_DP = 12;

    private static final String DEFAULT_HOME = "https://framextv.app/";

    private static final int ACCENT = 0xFFA2E8D0;

    private final int background = 0xFF101316;

    private final int foreground = 0xFFF3F5F3;

    private FrameLayout root;

    private FrameLayout screen;

    private LinearLayout status;

    private TextView message;

    private Button retry;

    private Button changeWebsite;

    private WebView webView;

    private BrowserSignIn browserSignIn;

    private View video;

    private FrameLayout player;

    private View touchShield;

    private ImageButton playerLock;

    private int previousOrientation;

    private int videoAccessibility;

    private final Runnable hidePlayerLock = () -> {
        if (playerLock != null && !playerLock.hasFocus()) {
            playerLock.setVisibility(View.INVISIBLE);
        }
    };

    private WebChromeClient.CustomViewCallback videoCallback;

    private SharedPreferences preferences;

    private URI activeOrigin;

    private URI openingUrl;

    private URI customUrl;

    private boolean loaded;

    private boolean loadFailed;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        preferences = getSharedPreferences("domains", MODE_PRIVATE);
        // Set the new home once, then keep any later website choice.
        if (!preferences.getBoolean("frametv_home_v114", false)) {
            preferences.edit().putString(CUSTOM_URL, DEFAULT_HOME).remove("last")
                    .putBoolean("frametv_home_v114", true).apply();
        }
        customUrl = WebsiteAddress.parse(preferences.getString(CUSTOM_URL, DEFAULT_HOME));
        if (customUrl == null) customUrl = URI.create(DEFAULT_HOME);
        root = new FrameLayout(this);
        root.setBackgroundColor(background);
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams attributes = getWindow().getAttributes();
            attributes.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30
                    ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(attributes);
        }
        setContentView(root);
        enterImmersiveMode();
        screen = new FrameLayout(this);
        root.addView(screen, new FrameLayout.LayoutParams(-1, -1));
        webView = new WebView(this);
        webView.setBackgroundColor(background);
        FrameLayout.LayoutParams page = new FrameLayout.LayoutParams(-1, -1);
        screen.addView(webView, page);
        browserSignIn = new BrowserSignIn(this, webView);
        setupWebView();
        status = new LinearLayout(this);
        status.setOrientation(LinearLayout.VERTICAL);
        status.setGravity(Gravity.CENTER);
        status.setPadding(dp(24), dp(12), dp(24), dp(12));
        status.setBackgroundColor(background);
        status.setVisibility(View.GONE);
        screen.addView(status, new FrameLayout.LayoutParams(page));
        TextView title = new TextView(this);
        title.setText("Connection unavailable");
        title.setTextSize(24);
        title.setTextColor(foreground);
        title.setGravity(Gravity.CENTER);
        status.addView(title);
        message = new TextView(this);
        message.setGravity(Gravity.CENTER);
        message.setTextColor(foreground);
        message.setTextSize(16);
        message.setPadding(0, dp(8), 0, dp(16));
        status.addView(message, new LinearLayout.LayoutParams(-1, -2));
        retry = button("Try again");
        retry.setOnClickListener(view -> openStartPage());
        status.addView(retry, new LinearLayout.LayoutParams(-2, -2));
        changeWebsite = button("Change website");
        changeWebsite.setOnClickListener(view -> showWebsiteEditor());
        status.addView(changeWebsite, new LinearLayout.LayoutParams(-2, -2));
        if (Build.VERSION.SDK_INT >= 28) {
            root.setOnApplyWindowInsetsListener((view, insets) -> applyDisplayInsets(insets));
            root.requestApplyInsets();
        }
        openStartPage();
    }

    private WindowInsets applyDisplayInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.graphics.Insets available = insets.getInsets(
                    WindowInsets.Type.captionBar() | WindowInsets.Type.ime());
            root.setPadding(available.left, available.top, available.right, available.bottom);
        }
        DisplayCutout cutout = insets.getDisplayCutout();
        safeLeft = cutout == null ? 0 : cutout.getSafeInsetLeft();
        safeRight = cutout == null ? 0 : cutout.getSafeInsetRight();
        safeTop = cutout == null ? 0 : cutout.getSafeInsetTop();
        safeBottom = cutout == null ? 0 : cutout.getSafeInsetBottom();
        placeLock();
        return insets;
    }

    private int safeLeft, safeRight, safeTop, safeBottom;

    private float lockX, lockY;

    private final android.graphics.Rect lockBounds = new android.graphics.Rect();

    private void placeLock() {
        if (playerLock == null || playerLock.getWidth() == 0) return;
        int margin = dp(EDGE_MARGIN_DP);
        int left = safeLeft + margin;
        int top = safeTop + margin;
        lockBounds.set(left, top,
                Math.max(left, player.getWidth() - safeRight - margin - playerLock.getWidth()),
                Math.max(top, player.getHeight() - safeBottom - margin - playerLock.getHeight()));
        playerLock.setX(left + lockX * lockBounds.width());
        playerLock.setY(top + lockY * lockBounds.height());
    }

    private final class LockDrag implements View.OnTouchListener {
        private final int slop = android.view.ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
        private float downX, downY, startX, startY;
        private boolean dragging;
        @Override
        public boolean onTouch(View view, MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = event.getRawX();
                downY = event.getRawY();
                startX = lockX;
                startY = lockY;
                dragging = false;
                view.setPressed(true);
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN) {
                view.setPressed(false);
                lockX = startX;
                lockY = startY;
                placeLock();
                return true;
            }
            if (!view.isPressed()) return true;
            float dx = event.getRawX() - downX;
            float dy = event.getRawY() - downY;
            if (Math.hypot(dx, dy) > slop) dragging = true;
            if (dragging) {
                lockX = Math.max(0f, Math.min(1f, startX + dx / Math.max(1, lockBounds.width())));
                lockY = Math.max(0f, Math.min(1f, startY + dy / Math.max(1, lockBounds.height())));
                placeLock();
            }
            if (action == MotionEvent.ACTION_UP) {
                view.setPressed(false);
                if (dragging) {
                    preferences.edit().putFloat("lock_x", lockX).putFloat("lock_y", lockY).apply();
                } else {
                    view.performClick();
                }
            }
            return true;
        }
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        root.requestApplyInsets();
    }

    private Button button(String text) {
        Button button = new Button(this, null, android.R.attr.borderlessButtonStyle);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(ACCENT);
        button.setMinHeight(dp(48));
        return button;
    }

    private RippleDrawable controlBackground(boolean locked) {
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(locked ? 0xF5FFFFFF : 0x99000000);
        pill.setStroke(dp(1), 0x40FFFFFF);
        pill.setCornerRadius(dp(24));
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), pill, null);
    }

    private void enterImmersiveMode() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            if (Build.VERSION.SDK_INT >= 28) {
                flags |= View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            }
            root.setSystemUiVisibility(flags);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && root != null) enterImmersiveMode();
    }

    private int dp(int units) {
        return Math.round(units * getResources().getDisplayMetrics().density);
    }

    private void setupWebView() {
        final String overlayFilter;
        try (java.util.Scanner script = new java.util.Scanner(
                getResources().openRawResource(R.raw.overlay_filter), "UTF-8")) {
            overlayFilter = script.useDelimiter("\\A").next();
        }
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        // Route new windows to WebChromeClient, whose default policy rejects them.
        settings.setSupportMultipleWindows(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        if (Build.VERSION.SDK_INT >= 26) settings.setSafeBrowsingEnabled(true);
        WebView.setWebContentsDebuggingEnabled(false);
        CookieManager.getInstance().setAcceptCookie(true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (request.isForMainFrame() || !AdFilter.blocks(url.getHost(), url.getPath(), false)) {
                    return null;
                }
                return new WebResourceResponse("text/plain", "UTF-8", 204, "No Content",
                        Collections.emptyMap(), new java.io.ByteArrayInputStream(new byte[0]));
            }
            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript(overlayFilter, null);
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri destination = request.getUrl();
                if (AdFilter.blocks(destination.getHost(), destination.getPath(), request.isForMainFrame())) {
                    if (request.isForMainFrame() && !loaded) {
                        loadFailed = true;
                        showStatus("Blocked an advertising redirect. Try again or change the website.", true);
                    }
                    return true;
                }
                if (!request.isForMainFrame()) return false;
                String target = request.getUrl().toString();
                URI origin = DomainResolver.httpsOrigin(target);
                if (origin == null) return true;
                if (BingrLogin.providerStart(activeOrigin, view.getUrl(), target)) {
                    browserSignIn.prompt(activeOrigin);
                    return true;
                }
                if (origin.equals(activeOrigin)) return false;
                if (BingrLogin.mirrorLogin(activeOrigin, view.getUrl(), target)) {
                    browserSignIn.cancel();
                    activeOrigin = origin;
                    openingUrl = origin.resolve("/home");
                    return false;
                }
                if (request.isRedirect() && !loaded) {
                    activeOrigin = origin;
                    return false;
                }
                if (request.hasGesture()) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Open external link?")
                            .setMessage("Continue to " + origin.getHost() + " in your browser?")
                            .setNegativeButton("Stay here", null)
                            .setPositiveButton("Open", (dialog, which) -> {
                                try {
                                    startActivity(new Intent(Intent.ACTION_VIEW, destination));
                                } catch (ActivityNotFoundException unavailable) {
                                    Toast.makeText(MainActivity.this, "No browser is available.",
                                            Toast.LENGTH_SHORT).show();
                                }
                            }).show();
                }
                return true;
            }
            @Override
            public void onPageCommitVisible(WebView view, String url) {
                if (!loadFailed && activeOrigin != null
                        && activeOrigin.equals(DomainResolver.httpsOrigin(url))) {
                    loaded = true;
                    status.setVisibility(View.GONE);
                }
            }
            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (error.getErrorCode() == ERROR_UNSUPPORTED_SCHEME) return;
                onLoadFailure(request, "The website couldn’t load. Try again or enter another address.");
            }
            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request,
                    WebResourceResponse response) {
                int code = response.getStatusCode();
                if (code >= 400) {
                    onLoadFailure(request, "The website returned HTTP " + code
                            + ". Try again or enter another address.");
                }
            }
            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.cancel();
                if (error.getUrl().equals(view.getUrl())
                        || (openingUrl != null && error.getUrl().equals(openingUrl.toString()))) {
                    loadFailed = true;
                    showStatus("The website’s secure connection failed. Try again or enter another address.", true);
                }
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (video != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                showVideo(view, callback);
            }
            @Override
            public void onHideCustomView() {
                closeVideo(false);
            }
        });
    }

    private void onLoadFailure(WebResourceRequest request, String reason) {
        if (!request.isForMainFrame() || activeOrigin == null
                || !activeOrigin.equals(DomainResolver.httpsOrigin(request.getUrl().toString()))) return;
        loadFailed = true;
        showStatus(reason, true);
    }

    private void openStartPage() {
        loadHome(customUrl);
    }

    @Override
    protected void onResume() {
        super.onResume();
        browserSignIn.resume();
    }

    @Override
    protected void onPause() {
        browserSignIn.pause();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    private void loadHome(URI url) {
        browserSignIn.cancel();
        activeOrigin = DomainResolver.httpsOrigin(url.toString());
        openingUrl = url;
        loaded = false;
        loadFailed = false;
        status.setVisibility(View.GONE);
        webView.loadUrl(url.toString());
    }

    private void showStatus(String text, boolean canRetry) {
        message.setText(text);
        retry.setVisibility(canRetry ? View.VISIBLE : View.GONE);
        changeWebsite.setVisibility(View.VISIBLE);
        status.setVisibility(View.VISIBLE);
    }

    private void showOptions() {
        String domain = activeOrigin == null ? "FrameTV" : activeOrigin.getHost();
        String automatic = "Reset to FrameTV";
        List<String> options = new ArrayList<>(Arrays.asList(
                "Change website", automatic, "Reload page", "Open homepage in browser", "Exit app"));
        if (browserSignIn.canReopenApproval()) options.add("Open sign-in approval");
        android.app.Dialog sheet = new android.app.Dialog(this);
        sheet.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(20), dp(20), dp(20), dp(16));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(0xFF1D2427);
        surface.setCornerRadius(dp(24));
        panel.setBackground(surface);
        TextView heading = new TextView(this);
        heading.setText("App settings");
        heading.setTextColor(foreground);
        heading.setTextSize(24);
        if (Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        panel.addView(heading);
        TextView address = new TextView(this);
        address.setText(domain);
        address.setTextColor(ACCENT);
        address.setPadding(0, dp(4), 0, dp(12));
        panel.addView(address);
        for (int i = 0; i < options.size(); i++) {
            final int option = i;
            Button row = button(options.get(i));
            row.setTextColor(foreground);
            row.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            panel.addView(row, -1, -2);
            row.setOnClickListener(view -> {
                sheet.dismiss();
                    switch (option) {
                        case 0:
                            showWebsiteEditor();
                            break;
                        case 1:
                            customUrl = URI.create(DEFAULT_HOME);
                            preferences.edit().putString(CUSTOM_URL, DEFAULT_HOME).remove("last").apply();
                            openStartPage();
                            break;
                        case 2:
                            if (openingUrl != null) {
                                browserSignIn.cancel();
                                loadFailed = false;
                                status.setVisibility(View.GONE);
                                if (webView.getUrl() == null) loadHome(openingUrl);
                                else webView.reload();
                            }
                            break;
                        case 3:
                            Uri page = Uri.parse(openingUrl == null
                                    ? DEFAULT_HOME
                                    : openingUrl.toString());
                            try {
                                startActivity(new Intent(Intent.ACTION_VIEW, page));
                            } catch (ActivityNotFoundException unavailable) {
                                Toast.makeText(this, "No browser is available.", Toast.LENGTH_SHORT).show();
                            }
                            break;
                        case 4:
                            finish();
                            break;
                        case 5:
                            browserSignIn.openApproval();
                            break;
                    }
            });
        }
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(panel);
        scroll.setPadding(dp(8), dp(8), dp(8), dp(8));
        sheet.setContentView(scroll);
        android.view.Window window = sheet.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        window.setLayout(Math.min(root.getWidth(), dp(520)), -2);
        sheet.show();
    }

    private void showWebsiteEditor() {
        EditText input = new EditText(this);
        input.setSingleLine();
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("https://example.com");
        URI current = customUrl != null ? customUrl : openingUrl;
        if (current != null) {
            input.setText(current.toString());
            input.selectAll();
        }
        FrameLayout field = new FrameLayout(this);
        field.setPadding(dp(24), dp(8), dp(24), 0);
        field.addView(input, new FrameLayout.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change website")
                .setMessage("Enter a domain or HTTPS website address. It will open each time you launch the app.")
                .setView(field)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save and open", null)
                .create();
        dialog.setOnShowListener(ignored -> {
            input.requestFocus();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
                URI address = WebsiteAddress.parse(input.getText().toString());
                if (address == null) {
                    input.setError("Enter a valid HTTPS website address.");
                    return;
                }
                customUrl = address;
                preferences.edit().putString(CUSTOM_URL, address.toString()).apply();
                webView.stopLoading();
                dialog.dismiss();
                loadHome(address);
            });
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        dialog.show();
    }

    private void showVideo(View view, WebChromeClient.CustomViewCallback callback) {
        video = view;
        videoCallback = callback;
        videoAccessibility = video.getImportantForAccessibility();
        screen.setVisibility(View.GONE);
        player = new FrameLayout(this) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent event) {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN && playerLock != null) {
                    playerLock.removeCallbacks(hidePlayerLock);
                }
                boolean handled = super.dispatchTouchEvent(event);
                if (playerLock != null && (action == MotionEvent.ACTION_UP
                        || action == MotionEvent.ACTION_CANCEL
                        || (action == MotionEvent.ACTION_DOWN && !handled))) {
                    showPlayerLock();
                }
                return handled;
            }
        };
        player.setBackgroundColor(Color.BLACK);
        player.setKeepScreenOn(true);
        player.addView(video, new FrameLayout.LayoutParams(-1, -1));
        // This transparent layer consumes touches while leaving playback running.
        touchShield = new View(this);
        touchShield.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        touchShield.setClickable(true);
        touchShield.setVisibility(View.GONE);
        player.addView(touchShield, new FrameLayout.LayoutParams(-1, -1));
        playerLock = new ImageButton(this);
        lockX = preferences.getFloat("lock_x", 1f);
        lockY = preferences.getFloat("lock_y", 0.5f);
        playerLock.setOnTouchListener(new LockDrag());
        player.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> placeLock());
        playerLock.setPadding(dp(12), dp(12), dp(12), dp(12));
        playerLock.setOnClickListener(control -> setPlayerLocked(touchShield.getVisibility() != View.VISIBLE));
        playerLock.setOnFocusChangeListener((control, focused) -> {
            if (!focused && playerLock == control) showPlayerLock();
        });
        player.addView(playerLock, new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.LEFT));
        root.addView(player, new FrameLayout.LayoutParams(-1, -1));
        root.requestApplyInsets();
        setPlayerLocked(false);
        previousOrientation = getRequestedOrientation();
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        enterImmersiveMode();
    }

    private void setPlayerLocked(boolean locked) {
        touchShield.setVisibility(locked ? View.VISIBLE : View.GONE);
        video.setImportantForAccessibility(locked
                ? View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS : videoAccessibility);
        playerLock.setBackground(controlBackground(locked));
        playerLock.setImageTintList(ColorStateList.valueOf(locked ? Color.BLACK : Color.WHITE));
        playerLock.setImageResource(locked ? R.drawable.ic_lock : R.drawable.ic_lock_open);
        playerLock.setContentDescription(locked ? "Unlock video controls" : "Lock video controls");
        showPlayerLock();
    }

    private void showPlayerLock() {
        playerLock.setVisibility(View.VISIBLE);
        playerLock.removeCallbacks(hidePlayerLock);
        playerLock.postDelayed(hidePlayerLock, LOCK_ICON_TIMEOUT_MS);
    }

    private void closeVideo(boolean requestExit) {
        if (video == null) return;
        playerLock.setOnFocusChangeListener(null);
        video.setImportantForAccessibility(videoAccessibility);
        player.removeView(video);
        root.removeView(player);
        playerLock.removeCallbacks(hidePlayerLock);
        player = null;
        touchShield = null;
        playerLock = null;
        video = null;
        screen.setVisibility(View.VISIBLE);
        if (!isDestroyed() && !isFinishing()) {
            setRequestedOrientation(previousOrientation);
            enterImmersiveMode();
        }
        WebChromeClient.CustomViewCallback callback = videoCallback;
        videoCallback = null;
        if (requestExit) callback.onCustomViewHidden();
    }

    @Override
    public void onBackPressed() {
        if (video != null) closeVideo(true);
        else if (webView.canGoBack()) webView.goBack();
        else showOptions();
    }

    @Override
    protected void onDestroy() {
        browserSignIn.cancel();
        closeVideo(false);
        if (webView != null) {
            ((FrameLayout) webView.getParent()).removeView(webView);
            webView.destroy();
        }
        super.onDestroy();
    }
}
