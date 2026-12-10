package com.ammar.japanbudget;

import android.app.Activity;
import android.app.AlertDialog;
import android.webkit.JsResult;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Shows the bundled web app (assets/index.html) full screen, fully offline. */
public class MainActivity extends Activity {
    private static final int PICK_FILE = 1, SAVE_FILE = 2;
    private WebView web;
    private ValueCallback<Uri[]> pickCallback;
    private String pendingText;
    private String pendingOpen; // "exp" or "xfer" when started from a widget button
    private boolean loaded;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(0xFF55544F);
        getWindow().setNavigationBarColor(0xFF55544F);
        web = new WebView(this);
        web.setBackgroundColor(0xFF403F3D);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        web.addJavascriptInterface(new Bridge(), "AndroidApp");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url.startsWith("file:")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
                return true;
            }

            @Override
            public void onPageFinished(WebView v, String url) { loaded = true; runOpen(); }
        });
        pendingOpen = getIntent().getStringExtra("open");
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (pickCallback != null) pickCallback.onReceiveValue(null);
                pickCallback = cb;
                try {
                    startActivityForResult(p.createIntent(), PICK_FILE);
                } catch (Exception e) {
                    pickCallback = null;
                    return false;
                }
                return true;
            }

            // Plain pop-ups without the 'The page at "file://" says:' title.
            @Override
            public boolean onJsAlert(WebView v, String url, String msg, JsResult r) {
                new AlertDialog.Builder(MainActivity.this).setMessage(msg)
                    .setPositiveButton(android.R.string.ok, (d, w) -> r.confirm())
                    .setOnCancelListener(d -> r.confirm()).show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView v, String url, String msg, JsResult r) {
                new AlertDialog.Builder(MainActivity.this).setMessage(msg)
                    .setPositiveButton(android.R.string.ok, (d, w) -> r.confirm())
                    .setNegativeButton(android.R.string.cancel, (d, w) -> r.cancel())
                    .setOnCancelListener(d -> r.cancel()).show();
                return true;
            }
        });
        setContentView(web);
        if (saved != null) web.restoreState(saved);
        else web.loadUrl("file:///android_asset/index.html");
    }

    /** Called from the page as AndroidApp.save(name, mime, text) for Backup / Export CSV. */
    class Bridge {
        @JavascriptInterface
        public void save(final String name, final String mime, final String text) {
            runOnUiThread(() -> {
                pendingText = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_TITLE, name);
                try { startActivityForResult(i, SAVE_FILE); }
                catch (Exception e) { toast("Can't open the save screen on this phone"); }
            });
        }

        /** Called from the page after every save: the "Trip left" numbers for the home-screen widget. */
        @JavascriptInterface
        public void widget(String rm, String jp, boolean neg) {
            getSharedPreferences("widget", MODE_PRIVATE).edit()
                .putString("rm", rm).putString("jp", jp).putBoolean("neg", neg).apply();
            WidgetProvider.refresh(MainActivity.this);
        }
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        pendingOpen = i.getStringExtra("open");
        if (loaded) runOpen();
    }

    /** Widget buttons: open the Add expense or Transfer sheet. */
    private void runOpen() {
        String js = "exp".equals(pendingOpen) ? "closeSheet();openSheet()" : "xfer".equals(pendingOpen) ? "closeSheet();openXfer()" : null;
        pendingOpen = null;
        if (js != null) web.evaluateJavascript(js, null);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == PICK_FILE) {
            if (pickCallback != null) pickCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            pickCallback = null;
        } else if (req == SAVE_FILE) {
            String text = pendingText;
            pendingText = null;
            if (res != RESULT_OK || data == null || data.getData() == null || text == null) return;
            try (OutputStream o = getContentResolver().openOutputStream(data.getData(), "wt")) {
                o.write(text.getBytes(StandardCharsets.UTF_8));
                toast("Saved");
            } catch (Exception e) {
                toast("Could not save the file");
            }
        }
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }

    @Override
    public void onBackPressed() {
        // Close an open sheet first; otherwise leave the app.
        web.evaluateJavascript(
            "(function(){var s=document.getElementById('sheet');if(s&&s.style.display==='block'){closeSheet();return 1}return 0})()",
            v -> { if (!"1".equals(v)) finish(); });
    }

    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }
}
