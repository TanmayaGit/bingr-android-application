package app.bingr.wrapper;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public final class MainActivity extends Activity {
    private WebView page;
    private FrameLayout root;
    private WebChromeClient.CustomViewCallback fullscreen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        setContentView(root);
        page = new WebView(this);
        root.addView(page);
        page.getSettings().setJavaScriptEnabled(true);
        page.getSettings().setDomStorageEnabled(true);
        page.getSettings().setAllowFileAccess(false);
        page.getSettings().setAllowContentAccess(false);
        page.setWebViewClient(new WebViewClient());
        // Let the website's own video controls request a full-window view.
        page.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreen != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreen = callback;
                page.setVisibility(View.GONE);
                root.addView(view);
            }

            @Override
            public void onHideCustomView() {
                exitVideo();
            }
        });
        page.loadUrl("https://framextv.app/");
    }

    private void exitVideo() {
        if (fullscreen == null) return;
        WebChromeClient.CustomViewCallback callback = fullscreen;
        fullscreen = null;
        root.removeViewAt(1);
        page.setVisibility(View.VISIBLE);
        callback.onCustomViewHidden();
    }

    @Override
    public void onBackPressed() {
        if (fullscreen != null) exitVideo();
        else if (page.canGoBack()) page.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        exitVideo();
        root.removeView(page);
        page.destroy();
        super.onDestroy();
    }
}
