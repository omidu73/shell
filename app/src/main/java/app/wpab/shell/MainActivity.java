package app.wpab.shell;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private WebView web;
    private JSONObject cfg;
    private String host;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            cfg = new JSONObject(readAsset("config.json"));
        } catch (Exception e) { finish(); return; }
        host = bare(Uri.parse(cfg.optString("url")).getHost());

        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        try { w.setStatusBarColor(Color.parseColor(cfg.optString("color", "#0ea5e9"))); } catch (Exception ignored) {}

        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setUserAgentString(s.getUserAgentString() + cfg.optString("ua"));

        web.addJavascriptInterface(new Object() {
            @JavascriptInterface public void retry() {
                runOnUiThread(new Runnable() { public void run() { web.loadUrl(cfg.optString("url")); } });
            }
        }, "Android");

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String sc = u.getScheme() == null ? "" : u.getScheme();
                if (sc.equals("file")) return false;
                if ((sc.equals("http") || sc.equals("https")) && host.equals(bare(u.getHost()))) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
                return true;
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadUrl("file:///android_asset/offline.html");
            }
        });
        web.loadUrl(cfg.optString("url"));
    }

    private static String bare(String h) { return h == null ? "" : (h.startsWith("www.") ? h.substring(4) : h); }

    private String readAsset(String n) throws Exception {
        InputStream in = getAssets().open(n);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[4096]; int r;
        while ((r = in.read(buf)) > 0) o.write(buf, 0, r);
        in.close();
        return o.toString("UTF-8");
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
