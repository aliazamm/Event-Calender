
package com.eventcalender.webviewapp;

import android.Manifest;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.PermissionRequest;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String HOME_URL =
        "https://script.google.com/macros/s/AKfycbx10qxP0XUh3Yke0J2pU2mmDeHxSpeC4UbhluBQv6OJeOeeDXTZDrGEjOkrD_QzdhDq/exec";

    private WebView webView;
    private ProgressBar progressBar;

    private ValueCallback<Uri[]> fileUploadCallback;

    private PermissionRequest pendingWebPermission;

    private String[] pendingResources;

    private ActivityResultLauncher<Intent> filePickerLauncher;

    private ActivityResultLauncher<String[]> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        buildScreen();

        setupLaunchers();

        setupWebView();

        if (savedInstanceState == null) {
            webView.loadUrl(HOME_URL);
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    // Main Screen

    private void buildScreen() {

        LinearLayout root = new LinearLayout(this);

        root.setOrientation(LinearLayout.VERTICAL);

        root.setBackgroundColor(Color.WHITE);

        LinearLayout toolbar = new LinearLayout(this);

        toolbar.setGravity(Gravity.CENTER_VERTICAL);

        toolbar.setPadding(dp(8), dp(5), dp(8), dp(5));

        toolbar.setBackgroundColor(Color.rgb(18, 59, 104));

        TextView title = new TextView(this);

        title.setText("Event Calender");

        title.setTextColor(Color.WHITE);

        title.setTextSize(18);

        title.setTypeface(null, 1);

        title.setGravity(Gravity.CENTER_VERTICAL);

        toolbar.addView(title,
            new LinearLayout.LayoutParams(0, dp(48), 1));

        Button share = toolbarButton("Share");

        share.setOnClickListener(v -> sharePage());

        toolbar.addView(share);

        Button reload = toolbarButton("Reload");

        reload.setOnClickListener(v -> webView.loadUrl(HOME_URL));

        toolbar.addView(reload);

        progressBar = new ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        );

        progressBar.setMax(100);

        progressBar.setProgressTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(215, 25, 32)
            )
        );

        progressBar.setVisibility(View.GONE);

        webView = new WebView(this);

        root.addView(toolbar);

        root.addView(progressBar,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(3)
            )
        );

        root.addView(webView,
            new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
            )
        );

        setContentView(root);
    }

    private Button toolbarButton(String text) {

        Button button = new Button(this);

        button.setText(text);

        button.setTextSize(12);

        button.setTextColor(Color.WHITE);

        button.setAllCaps(false);

        button.setMinWidth(0);

        button.setMinimumWidth(0);

        button.setPadding(dp(7), 0, dp(7), 0);

        button.setBackgroundTintList(
            android.content.res.ColorStateList.valueOf(
                Color.rgb(35, 83, 132)
            )
        );

        return button;
    }

    // Activity Launchers

    private void setupLaunchers() {

        filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {

                if (fileUploadCallback == null) return;

                Uri[] results = null;

                if (result.getResultCode() == RESULT_OK
                    && result.getData() != null) {

                    Intent data = result.getData();

                    if (data.getClipData() != null) {

                        int count = data.getClipData().getItemCount();

                        results = new Uri[count];

                        for (int i = 0; i < count; i++) {
                            results[i] = data.getClipData()
                                .getItemAt(i).getUri();
                        }

                    } else if (data.getData() != null) {

                        results = new Uri[]{data.getData()};
                    }
                }

                fileUploadCallback.onReceiveValue(results);

                fileUploadCallback = null;
            }
        );

        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> handleWebPermissions(result)
        );
    }

    // WebView Setup

    private void setupWebView() {

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);

        settings.setDomStorageEnabled(true);

        settings.setDatabaseEnabled(true);

        settings.setAllowFileAccess(true);

        settings.setAllowContentAccess(true);

        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        settings.setSupportMultipleWindows(false);

        settings.setLoadsImagesAutomatically(true);

        settings.setMediaPlaybackRequiresUserGesture(false);

        settings.setMixedContentMode(
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        );

        CookieManager.getInstance().setAcceptCookie(true);

        CookieManager.getInstance()
            .setAcceptThirdPartyCookies(webView, true);

        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);

        // WebView Client

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request
            ) {

                return handleUrl(request.getUrl());
            }

            @Override
            public void onReceivedError(
                WebView view,
                WebResourceRequest request,
                WebResourceError error
            ) {

                if (request.isForMainFrame()) {
                    showOfflinePage();
                }
            }
        });

        // Chrome Client

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public void onProgressChanged(
                WebView view,
                int newProgress
            ) {

                progressBar.setProgress(newProgress);

                progressBar.setVisibility(
                    newProgress >= 100 ? View.GONE : View.VISIBLE
                );
            }

            // File Manager / File Upload

            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {

                if (fileUploadCallback != null) {
                    fileUploadCallback.onReceiveValue(null);
                }

                fileUploadCallback = callback;

                try {

                    Intent intent = params.createIntent();

                    filePickerLauncher.launch(intent);

                } catch (Exception e) {

                    fileUploadCallback = null;

                    callback.onReceiveValue(null);

                    Toast.makeText(
                        MainActivity.this,
                        "ফাইল নির্বাচন করা যাচ্ছে না",
                        Toast.LENGTH_LONG
                    ).show();
                }

                return true;
            }

            // Camera and Microphone Permission

            @Override
            public void onPermissionRequest(PermissionRequest request) {

                runOnUiThread(() -> {

                    ArrayList<String> androidPermissions =
                        new ArrayList<>();

                    ArrayList<String> allowedResources =
                        new ArrayList<>();

                    for (String resource : request.getResources()) {

                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE
                            .equals(resource)) {

                            androidPermissions.add(
                                Manifest.permission.CAMERA
                            );

                            allowedResources.add(resource);
                        }

                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE
                            .equals(resource)) {

                            androidPermissions.add(
                                Manifest.permission.RECORD_AUDIO
                            );

                            allowedResources.add(resource);
                        }
                    }

                    if (allowedResources.isEmpty()) {
                        request.deny();
                        return;
                    }

                    ArrayList<String> missing =
                        new ArrayList<>();

                    for (String permission : androidPermissions) {

                        if (ContextCompat.checkSelfPermission(
                            MainActivity.this,
                            permission
                        ) != PackageManager.PERMISSION_GRANTED) {

                            missing.add(permission);
                        }
                    }

                    pendingWebPermission = request;

                    pendingResources =
                        allowedResources.toArray(new String[0]);

                    if (missing.isEmpty()) {

                        grantWebPermissions();

                    } else {

                        permissionLauncher.launch(
                            missing.toArray(new String[0])
                        );
                    }
                });
            }

            @Override
            public void onPermissionRequestCanceled(
                PermissionRequest request
            ) {

                if (pendingWebPermission == request) {

                    pendingWebPermission = null;

                    pendingResources = null;
                }
            }
        });

        // Download Listener

        webView.setDownloadListener(
            (url, userAgent, contentDisposition, mimeType,
             contentLength) -> downloadFile(
                url,
                userAgent,
                contentDisposition,
                mimeType
            )
        );
    }

    // Grant Camera / Microphone

    private void handleWebPermissions(
        Map<String, Boolean> results
    ) {

        if (pendingWebPermission == null) return;

        boolean allGranted = true;

        for (String resource : pendingResources) {

            String permission = null;

            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE
                .equals(resource)) {

                permission = Manifest.permission.CAMERA;
            }

            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE
                .equals(resource)) {

                permission = Manifest.permission.RECORD_AUDIO;
            }

            if (permission != null) {

                boolean granted =
                    ContextCompat.checkSelfPermission(
                        this,
                        permission
                    ) == PackageManager.PERMISSION_GRANTED;

                if (!granted) {
                    allGranted = false;
                }
            }
        }

        if (allGranted) {

            grantWebPermissions();

        } else {

            pendingWebPermission.deny();

            pendingWebPermission = null;

            pendingResources = null;

            Toast.makeText(
                this,
                "Camera অথবা Microphone Permission দেওয়া হয়নি",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    private void grantWebPermissions() {

        if (pendingWebPermission == null) return;

        pendingWebPermission.grant(pendingResources);

        pendingWebPermission = null;

        pendingResources = null;
    }

    // External Links / Phone / Share

    private boolean handleUrl(Uri uri) {

        String scheme = uri.getScheme() == null
            ? ""
            : uri.getScheme().toLowerCase();

        if (scheme.equals("http") || scheme.equals("https")) {
            return false;
        }

        try {

            Intent intent;

            if (scheme.equals("tel")) {

                intent = new Intent(Intent.ACTION_DIAL, uri);

            } else if (scheme.equals("mailto")
                || scheme.equals("sms")) {

                intent = new Intent(Intent.ACTION_SENDTO, uri);

            } else if (scheme.equals("intent")) {

                intent = Intent.parseUri(
                    uri.toString(),
                    Intent.URI_INTENT_SCHEME
                );

            } else {

                intent = new Intent(Intent.ACTION_VIEW, uri);
            }

            startActivity(intent);

        } catch (Exception e) {

            Toast.makeText(
                this,
                "এই লিংক খোলার উপযুক্ত অ্যাপ পাওয়া যায়নি",
                Toast.LENGTH_SHORT
            ).show();
        }

        return true;
    }

    // File Download

    private void downloadFile(
        String url,
        String userAgent,
        String contentDisposition,
        String mimeType
    ) {

        try {

            DownloadManager.Request request =
                new DownloadManager.Request(Uri.parse(url));

            String cookies =
                CookieManager.getInstance().getCookie(url);

            if (cookies != null) {
                request.addRequestHeader("Cookie", cookies);
            }

            if (userAgent != null) {
                request.addRequestHeader("User-Agent", userAgent);
            }

            request.setTitle("Event Calender Download");

            request.setDescription("ফাইল ডাউনলোড হচ্ছে");

            if (mimeType != null) {
                request.setMimeType(mimeType);
            }

            request.setNotificationVisibility(
                DownloadManager.Request
                    .VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            );

            request.setAllowedOverMetered(true);

            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                URLUtil.guessFileName(
                    url,
                    contentDisposition,
                    mimeType
                )
            );

            DownloadManager manager =
                (DownloadManager) getSystemService(
                    DOWNLOAD_SERVICE
                );

            manager.enqueue(request);

            Toast.makeText(
                this,
                "ডাউনলোড শুরু হয়েছে",
                Toast.LENGTH_SHORT
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                this,
                "ডাউনলোড শুরু করা যায়নি",
                Toast.LENGTH_LONG
            ).show();
        }
    }

    // Share Intent

    private void sharePage() {

        String url = webView.getUrl() == null
            ? HOME_URL
            : webView.getUrl();

        Intent send = new Intent(Intent.ACTION_SEND);

        send.setType("text/plain");

        send.putExtra(
            Intent.EXTRA_SUBJECT,
            "Event Calender"
        );

        send.putExtra(
            Intent.EXTRA_TEXT,
            "Event Calender\n" + url
        );

        startActivity(
            Intent.createChooser(send, "শেয়ার করুন")
        );
    }

    // Internet Error Page

    private void showOfflinePage() {

        String html =
            "<html>" +
            "<meta name='viewport' content='width=device-width, initial-scale=1'>" +
            "<body style='font-family:sans-serif;text-align:center;padding:35px'>" +
            "<h2>ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না</h2>" +
            "<p>ইন্টারনেট চালু করে আবার চেষ্টা করুন।</p>" +
            "<button onclick=\"location.href='" + HOME_URL + "'\" " +
            "style='padding:12px 25px'>আবার চেষ্টা করুন</button>" +
            "</body></html>";

        webView.loadDataWithBaseURL(
            null,
            html,
            "text/html",
            "UTF-8",
            null
        );
    }

    // DP Converter

    private int dp(int value) {

        return (int) (
            value * getResources()
                .getDisplayMetrics().density + 0.5f
        );
    }

    // Back Button

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }

    // Save WebView State

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        if (webView != null) {
            webView.saveState(outState);
        }

        super.onSaveInstanceState(outState);
    }

    // Destroy WebView

    @Override
    protected void onDestroy() {

        if (fileUploadCallback != null) {

            fileUploadCallback.onReceiveValue(null);

            fileUploadCallback = null;
        }

        if (pendingWebPermission != null) {

            pendingWebPermission.deny();

            pendingWebPermission = null;
        }

        if (webView != null) {

            webView.stopLoading();

            webView.destroy();
        }

        super.onDestroy();
    }
}
