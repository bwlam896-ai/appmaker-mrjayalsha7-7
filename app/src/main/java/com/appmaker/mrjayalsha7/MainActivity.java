package com.appmaker.mrjayalsha7;

import android.annotation.SuppressLint;
import androidx.appcompat.app.AppCompatActivity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private View splashView;
    private SwipeRefreshLayout swipeRefresh;
    private FrameLayout adContainerView;
    private ValueCallback<Uri[]> uploadMessage;
    private final static int FILECHOOSER_RESULTCODE = 1001;
    private SharedPreferences securePrefs;
    private String pendingSharedText = null;


    public class AndroidBridge {
        Context mContext;
        AndroidBridge(Context c) { mContext = c; }

        @JavascriptInterface
        public void showToast(String toast) { Toast.makeText(mContext, toast, Toast.LENGTH_SHORT).show(); }

        @JavascriptInterface
        public void vibrate(long milliseconds) {
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null && v.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        v.vibrate(VibrationEffect.createOneShot(milliseconds, VibrationEffect.DEFAULT_AMPLITUDE));
                    } else {
                        v.vibrate(milliseconds);
                    }
                }
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void share(String title, String text, String url) {
            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            String shareBody = text + (url != null && !url.isEmpty() ? " " + url : "");
            sendIntent.putExtra(Intent.EXTRA_TEXT, shareBody);
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, title);
            sendIntent.setType("text/plain");
            startActivity(Intent.createChooser(sendIntent, title));
        }

        @JavascriptInterface
        public void showInterstitialAd() {
        }

        @JavascriptInterface
        public void showRewardedAd() {
        }

        @JavascriptInterface
        public void buy(String productId) {
            Toast.makeText(mContext, "الشراء غير مفعل في هذا الإصدار", Toast.LENGTH_SHORT).show();
        }

        @JavascriptInterface
        public boolean isPurchased(String productId) {
            return isProductPurchased(productId);
        }

        @JavascriptInterface
        public void restorePurchases() {
        }

        @JavascriptInterface
        public void exitApp() { finish(); }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initEncryptedStorage();
        webView = findViewById(R.id.appWebView);
        splashView = findViewById(R.id.splashView);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        adContainerView = findViewById(R.id.adContainerView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setDatabaseEnabled(true);
        s.setGeolocationEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);

        webView.addJavascriptInterface(new AndroidBridge(this), "AndroidBridge");
        webView.addJavascriptInterface(new AndroidBridge(this), "AppMaker");

        setupClients();
        webView.loadUrl("file:///android_asset/www/index.html");
        handleIncomingShareIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingShareIntent(intent);
    }

    private void handleIncomingShareIntent(Intent intent) {
        if (intent != null && Intent.ACTION_SEND.equals(intent.getAction()) && "text/plain".equals(intent.getType())) {
            String shared = intent.getStringExtra(Intent.EXTRA_TEXT);
            String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
            if (shared != null && !shared.trim().isEmpty()) {
                if (subject != null && !subject.trim().isEmpty() && !shared.contains(subject.trim())) {
                    pendingSharedText = subject.trim() + " " + shared.trim();
                } else {
                    pendingSharedText = shared.trim();
                }
                dispatchSharedTextToWeb();
            }
        }
    }

    private void dispatchSharedTextToWeb() {
        if (pendingSharedText != null && webView != null) {
            final String textToSend = pendingSharedText;
            String escaped = org.json.JSONObject.quote(textToSend);
            String js = "(function(){ if(typeof window.receiveSharedText === 'function'){ window.receiveSharedText(" + escaped + "); return 'ok'; } else if(typeof window.handleSharedText === 'function'){ window.handleSharedText(" + escaped + "); return 'ok'; } return 'wait'; })()";
            webView.post(() -> {
                webView.evaluateJavascript(js, value -> {
                    if (value != null && value.contains("ok")) {
                        pendingSharedText = null;
                    }
                });
            });
        }
    }

    private void initEncryptedStorage() {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            securePrefs = EncryptedSharedPreferences.create(
                "appmaker_secure_prefs",
                masterKeyAlias,
                this,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            securePrefs = getSharedPreferences("appmaker_prefs", Context.MODE_PRIVATE);
        }
    }

    private boolean isProductPurchased(String productId) {
        return securePrefs != null && securePrefs.getBoolean("p_" + productId, false);
    }

    private void setProductPurchased(String productId, boolean state) {
        if (securePrefs != null) {
            securePrefs.edit().putBoolean("p_" + productId, state).apply();
            if ("remove_ads".equals(productId) && state) {
                runOnUiThread(this::destroyAds);
            }
        }
    }

    private void destroyAds() {
        // no ads configured
    }

    private void setupClients() {
        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {
                try {
                    DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                    request.setMimeType(mimeType);
                    request.addRequestHeader("User-Agent", userAgent);
                    request.setDescription("جارٍ تنزيل الملف...");
                    String fileName = URLUtil.guessFileName(url, contentDisposition, mimeType);
                    request.setTitle(fileName);
                    request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
                    DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                    if (dm != null) {
                        dm.enqueue(request);
                        Toast.makeText(getApplicationContext(), "بدأ التنزيل: " + fileName, Toast.LENGTH_LONG).show();
                    }
                } catch (Exception e) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                        startActivity(intent);
                    } catch (Exception ex) {
                        Toast.makeText(getApplicationContext(), "فشل التنزيل", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });

        swipeRefresh.setColorSchemeColors(0xFF4F46E5);
        swipeRefresh.setOnRefreshListener(() -> webView.reload());

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("tel:") || url.startsWith("mailto:") || url.startsWith("whatsapp:") || url.startsWith("market:")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                        return true;
                    } catch (Exception e) {
                        return false;
                    }
                }
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                if (splashView != null && splashView.getVisibility() == View.VISIBLE) {
                    splashView.animate().alpha(0f).setDuration(400).withEndAction(() -> splashView.setVisibility(View.GONE));
                }
                dispatchSharedTextToWeb();
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) { request.grant(request.getResources()); }
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) { callback.invoke(origin, true, false); }
            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, WebChromeClient.FileChooserParams fileChooserParams) {
                if (uploadMessage != null) { uploadMessage.onReceiveValue(null); uploadMessage = null; }
                uploadMessage = filePathCallback;
                try {
                    startActivityForResult(fileChooserParams.createIntent(), FILECHOOSER_RESULTCODE);
                } catch (Exception e) {
                    uploadMessage = null;
                    return false;
                }
                return true;
            }
        });

    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILECHOOSER_RESULTCODE) {
            if (uploadMessage == null) return;
            uploadMessage.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            uploadMessage = null;
        } else {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) { webView.goBack(); }
        else { super.onBackPressed(); }
    }
}