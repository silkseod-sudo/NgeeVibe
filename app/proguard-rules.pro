# NGEEVIBE Release ProGuard / R8 rules

# Keep JavaScript Bridge methods accessible from WebView JS
-keepclassmembers class com.example.webview.NgeeVibeJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Keep WebView callback classes safe
-keepattributes *Annotation*,JavascriptInterface

# Preserve line numbers for clean crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
