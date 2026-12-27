# Keep WebView JavaScript bridge methods
-keepclassmembers class com.familychore.app.MainActivity$AndroidBridge {
    @android.webkit.JavascriptInterface <methods>;
}
-keepattributes JavascriptInterface
