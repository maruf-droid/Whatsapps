package com.dsk.watool;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {

    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                openExternal(u);
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "AndroidBridge");
        web.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    private void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (Exception ignored) { }
    }

    /** JS থেকে ডাকা মেথডগুলো (window.AndroidBridge.*) */
    public class Bridge {

        @JavascriptInterface
        public void openWhatsApp(final String phone, final String text, final boolean business) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    String p = phone == null ? "" : phone.replaceAll("\\D", "");
                    Uri uri = Uri.parse("https://wa.me/" + p + "?text=" + Uri.encode(text == null ? "" : text));
                    Intent i = new Intent(Intent.ACTION_VIEW, uri);
                    i.setPackage(business ? "com.whatsapp.w4b" : "com.whatsapp");
                    try {
                        startActivity(i);
                    } catch (ActivityNotFoundException e) {
                        // নির্ধারিত WhatsApp না থাকলে ব্রাউজার/অন্য অ্যাপ দিয়ে খোলো
                        openExternal(uri);
                    }
                }
            });
        }

        @JavascriptInterface
        public void openUrl(final String url) {
            runOnUiThread(new Runnable() {
                @Override public void run() { openExternal(Uri.parse(url)); }
            });
        }

        @JavascriptInterface
        public void copy(final String text) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("dsk", text));
                }
            });
        }

        /** অটো-রিপ্লাই কনফিগ (JSON) সংরক্ষণ — সার্ভিস এখান থেকেই পড়ে */
        @JavascriptInterface
        public void setConfig(String json) {
            SharedPreferences sp = getSharedPreferences(ReplyListenerService.PREFS, MODE_PRIVATE);
            sp.edit().putString("config", json).apply();
        }

        @JavascriptInterface
        public boolean isListenerEnabled() {
            String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            return flat != null && flat.contains(getPackageName());
        }

        @JavascriptInterface
        public void openListenerSettings() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
                    } catch (Exception e) {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                    }
                }
            });
        }
    }
}
