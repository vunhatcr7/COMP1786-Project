package com.example.comp1786.attendee;

import android.app.Activity;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.IOException;

public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private WebView browser;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        browser = new WebView(this);
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.getSettings().setAllowFileAccess(false);
        browser.getSettings().setAllowContentAccess(false);
        browser.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        browser.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                if (!"https".equals(url.getScheme()) || !HOST.equals(url.getHost())) return null;
                String path = url.getPath();
                if (path == null) return null;
                switch (path) {
                    case "/index.html": return asset("index.html", "text/html");
                    case "/app.js": return asset("app.js", "application/javascript");
                    case "/style.css": return asset("style.css", "text/css");
                    default: return null;
                }
            }
        });
        setContentView(browser);
        browser.loadUrl("https://" + HOST + "/index.html");
    }

    private WebResourceResponse asset(String file, String mime) {
        try {
            return new WebResourceResponse(mime, "UTF-8", getAssets().open(file));
        } catch (IOException e) {
            throw new IllegalStateException("Missing packaged resource " + file, e);
        }
    }

    @Override
    protected void onDestroy() {
        browser.destroy();
        super.onDestroy();
    }
}
