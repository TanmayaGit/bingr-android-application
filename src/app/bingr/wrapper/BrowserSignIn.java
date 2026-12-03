package app.bingr.wrapper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.SystemClock;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;

final class BrowserSignIn {
    private static final String STATE = "window.__bingrAppDeviceSignIn";
    private static final String START = "(() => {"
            + "const api = 'https://api.' + location.hostname + '/api/auth/qr/';"
            + "const state = " + STATE + " = { status: 'starting' };"
            + "fetch(api + 'start', {method:'POST', credentials:'include'})"
            + ".then(r => {if(!r.ok) throw Error(); return r.json();})"
            + ".then(d => {state.code = d.code; state.link = d.pair_url; state.status = 'pending';})"
            + ".catch(() => {state.status = 'unavailable';});"
            + "})()";
    private static final String CHECK = "(() => {"
            + "const s = " + STATE + "; if (!s) return null;"
            + "if (s.status === 'pending' && !s.busy) {"
            + "s.busy = true;"
            + "fetch('https://api.' + location.hostname + '/api/auth/qr/status?code='"
            + " + encodeURIComponent(s.code), {credentials:'include'})"
            + ".then(r => {if(!r.ok) return null; return r.json();})"
            + ".then(d => {if (d && ['approved','rejected','expired','invalid'].includes(d.status))"
            + " s.status = d.status;})"
            + ".catch(() => {}).finally(() => {s.busy = false;});"
            + "} return [s.status, s.link || null];"
            + "})()";

    private final Activity activity;
    private final WebView webView;
    private final Runnable check = this::check;
    private URI origin;
    private long deadline;
    private int request;
    private boolean resumed;
    private String approvalUrl;

    BrowserSignIn(Activity activity, WebView webView) {
        this.activity = activity;
        this.webView = webView;
    }

    boolean pending() {
        return origin != null;
    }

    boolean canReopenApproval() {
        return approvalUrl != null;
    }

    void prompt(URI requestedOrigin) {
        if (approvalUrl != null) {
            openApproval();
            return;
        }
        if (pending()) return;
        new AlertDialog.Builder(activity)
                .setTitle("Sign in with your browser")
                .setMessage("Sign in on Bingr’s approval page, tap Approve, then return to the app.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Continue", (dialog, which) -> start(requestedOrigin))
                .show();
    }

    private boolean onLoginPage(URI expected) {
        String current = webView.getUrl();
        return expected.equals(DomainResolver.httpsOrigin(current))
                && BingrLogin.authenticationPage(current);
    }

    private void start(URI requestedOrigin) {
        if (!onLoginPage(requestedOrigin)) return;
        origin = requestedOrigin;
        deadline = SystemClock.elapsedRealtime() + 15_000;
        int attempt = ++request;
        String guard = "location.origin===" + JSONObject.quote(origin.toString());
        webView.evaluateJavascript("if (" + guard + ") " + START, ignored -> {
            if (attempt == request) schedule(450);
        });
    }

    void openApproval() {
        if (!pending() || !onLoginPage(origin) || approvalUrl == null) return;
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(approvalUrl)));
        } catch (ActivityNotFoundException unavailable) {
            fail("No browser is available. You can sign in with email or use Bingr’s QR code.");
        }
    }

    void resume() {
        resumed = true;
        schedule(0);
    }

    void pause() {
        resumed = false;
        webView.removeCallbacks(check);
    }

    void cancel() {
        ++request;
        origin = null;
        approvalUrl = null;
        webView.removeCallbacks(check);
    }

    private void schedule(long delay) {
        webView.removeCallbacks(check);
        if (pending() && resumed) webView.postDelayed(check, delay);
    }

    private void check() {
        if (!pending() || !resumed) return;
        if (!onLoginPage(origin)) {
            cancel();
            return;
        }
        if (SystemClock.elapsedRealtime() >= deadline) {
            fail(approvalUrl == null ? "Bingr’s approval service didn’t respond. Try email sign-in."
                    : "The approval request expired. Start sign-in again.");
            return;
        }
        int attempt = request;
        String guard = "location.origin===" + JSONObject.quote(origin.toString());
        webView.evaluateJavascript("(" + guard + ") ? " + CHECK + " : null", result -> {
            if (attempt != request || !resumed) return;
            try {
                JSONArray state = new JSONArray(result);
                String status = state.getString(0);
                if ("approved".equals(status)) {
                    cancel();
                    CookieManager.getInstance().flush();
                    webView.reload();
                    return;
                }
                if ("rejected".equals(status) || "expired".equals(status) || "invalid".equals(status)) {
                    fail("The approval request ended. Start sign-in again.");
                    return;
                }
                if ("unavailable".equals(status)) {
                    fail("Bingr’s approval service is unavailable. Try email sign-in or another official domain.");
                    return;
                }
                if ("pending".equals(status) && approvalUrl == null) {
                    String link = state.optString(1, "");
                    if (!BingrLogin.approvalLink(origin, link)) {
                        fail("Bingr returned an invalid approval link. Try email sign-in.");
                        return;
                    }
                    approvalUrl = link;
                    deadline = SystemClock.elapsedRealtime() + 5 * 60_000;
                    openApproval();
                }
                schedule(2300);
            } catch (JSONException unavailable) {
                fail("Couldn’t start browser sign-in. Try email sign-in or use Bingr’s QR code.");
            }
        });
    }

    private void fail(String message) {
        cancel();
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }
}
