package com.familychore.app;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowInsetsControllerCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {

    private static final String START_URL = "file:///android_asset/www/index.html";
    private WebView webView;
    private ValueCallback<Uri[]> fileUploadCallback;
    private long lastBackPressAt = 0L;

    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (fileUploadCallback == null) return;
                Uri[] uris = null;
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    if (data.getClipData() != null && data.getClipData().getItemCount() > 0) {
                        int count = data.getClipData().getItemCount();
                        uris = new Uri[count];
                        for (int i = 0; i < count; i++) {
                            uris[i] = data.getClipData().getItemAt(i).getUri();
                        }
                    } else if (data.getData() != null) {
                        uris = new Uri[]{data.getData()};
                    }
                }
                fileUploadCallback.onReceiveValue(uris);
                fileUploadCallback = null;
            });

    @SuppressLint({"SetJavaScriptEnabled"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        applySystemBarAppearance();

        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        webView = new WebView(this);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root.addView(webView);
        setContentView(root);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setTextZoom(100);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(false);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri == null) return false;
                String scheme = uri.getScheme();
                if ("file".equalsIgnoreCase(scheme) || "about".equalsIgnoreCase(scheme) || "data".equalsIgnoreCase(scheme)) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException ignored) {
                    Toast.makeText(MainActivity.this, "未找到可打开该链接的应用", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                injectDownloadBridge(view);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view,
                                             ValueCallback<Uri[]> filePathCallback,
                                             FileChooserParams fileChooserParams) {
                if (fileUploadCallback != null) {
                    fileUploadCallback.onReceiveValue(null);
                }
                fileUploadCallback = filePathCallback;

                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                String[] extraMimeTypes = {"application/json", "text/csv", "text/plain"};
                intent.putExtra(Intent.EXTRA_MIME_TYPES, extraMimeTypes);

                try {
                    fileChooserLauncher.launch(Intent.createChooser(intent, "选择备份或配置快照文件"));
                } catch (ActivityNotFoundException e) {
                    fileUploadCallback = null;
                    Toast.makeText(MainActivity.this, "未找到文件管理器", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }
        });

        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition, String mimeType, long contentLength) {
                if (url != null && url.startsWith("data:")) {
                    handleDataUrlDownload(url, mimeType);
                } else {
                    Toast.makeText(MainActivity.this, "请在应用内点击导出按钮触发系统分享保存", Toast.LENGTH_SHORT).show();
                }
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView != null && webView.canGoBack()) {
                    webView.goBack();
                    return;
                }
                long now = System.currentTimeMillis();
                if (now - lastBackPressAt < 2000L) {
                    finish();
                } else {
                    lastBackPressAt = now;
                    Toast.makeText(MainActivity.this, "再按一次退出家务消消乐", Toast.LENGTH_SHORT).show();
                }
            }
        });

        webView.loadUrl(START_URL);
    }

    private void applySystemBarAppearance() {
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = (nightModeFlags == Configuration.UI_MODE_NIGHT_YES);
        int bgColor = ContextCompat.getColor(this, isDark ? R.color.surface_bg_dark : R.color.surface_bg);
        getWindow().setStatusBarColor(bgColor);
        getWindow().setNavigationBarColor(bgColor);
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!isDark);
        controller.setAppearanceLightNavigationBars(!isDark);
    }

    private void injectDownloadBridge(WebView view) {
        String js = "(function(){"
                + "if(window.__androidDownloadHooked||!window.AndroidBridge)return;"
                + "window.__androidDownloadHooked=true;"
                + "var origClick=HTMLAnchorElement.prototype.click;"
                + "var blobMap=new Map();"
                + "var origCreate=URL.createObjectURL;"
                + "URL.createObjectURL=function(obj){"
                + "  var u=origCreate.call(URL,obj);"
                + "  try{if(obj instanceof Blob){blobMap.set(u,obj);}}catch(e){}"
                + "  return u;"
                + "};"
                + "HTMLAnchorElement.prototype.click=function(){"
                + "  try{"
                + "    var dl=this.getAttribute('download');"
                + "    var href=this.getAttribute('href')||'';"
                + "    if(dl&&href.indexOf('blob:')===0&&blobMap.has(href)){"
                + "      var blob=blobMap.get(href);"
                + "      var reader=new FileReader();"
                + "      reader.onloadend=function(){"
                + "        var res=String(reader.result||'');"
                + "        var idx=res.indexOf(',');"
                + "        var b64=idx>=0?res.slice(idx+1):res;"
                + "        window.AndroidBridge.shareBase64File(dl,b64,blob.type||'application/octet-stream');"
                + "      };"
                + "      reader.readAsDataURL(blob);"
                + "      return;"
                + "    }"
                + "  }catch(e){}"
                + "  return origClick.apply(this,arguments);"
                + "};"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    private void handleDataUrlDownload(String dataUrl, String fallbackMime) {
        try {
            int comma = dataUrl.indexOf(',');
            if (comma < 0) return;
            String meta = dataUrl.substring(5, comma);
            String payload = dataUrl.substring(comma + 1);
            String mime = (fallbackMime != null && !fallbackMime.isEmpty()) ? fallbackMime : "application/octet-stream";
            String ext = mime.contains("csv") ? ".csv" : (mime.contains("json") ? ".json" : ".txt");
            if (meta.contains(";base64")) {
                byte[] bytes = Base64.decode(payload, Base64.DEFAULT);
                shareBytesFile("family-chore-export" + ext, bytes, mime);
            } else {
                String text = Uri.decode(payload);
                shareBytesFile("family-chore-export" + ext, text.getBytes(StandardCharsets.UTF_8), mime);
            }
        } catch (Exception e) {
            Toast.makeText(this, "导出失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void shareBytesFile(String rawName, byte[] data, String mimeType) {
        String safeName = (rawName == null || rawName.trim().isEmpty()) ? "family-chore-export.txt"
                                : rawName.replaceAll("[^a-zA-Z0-9._\\-\u4e00-\u9fa5]", "_");
        try {
            File dir = new File(getCacheDir(), "shared");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("无法创建缓存目录");
            }
            File out = new File(dir, safeName);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(data);
                fos.flush();
            }
            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", out);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType((mimeType != null && !mimeType.isEmpty()) ? mimeType : "*/*");
            share.putExtra(Intent.EXTRA_STREAM, contentUri);
            share.putExtra(Intent.EXTRA_SUBJECT, safeName);
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "分享或保存：" + safeName));
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "分享文件失败：" + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    public class AndroidBridge {
        @JavascriptInterface
        public void shareTextFile(String filename, String content, String mimeType) {
            byte[] bytes = (content == null ? "" : content).getBytes(StandardCharsets.UTF_8);
            shareBytesFile(filename, bytes, mimeType);
        }

        @JavascriptInterface
        public void shareBase64File(String filename, String base64Data, String mimeType) {
            byte[] bytes = Base64.decode(base64Data == null ? "" : base64Data, Base64.DEFAULT);
            shareBytesFile(filename, bytes, mimeType);
        }

        @JavascriptInterface
        public void showToast(String message) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, message == null ? "" : message, Toast.LENGTH_SHORT).show());
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
