# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Hide original source file names while keeping useful crash line numbers
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature
-renamesourcefileattribute SourceFile

# Preserve Firestore POJOs annotated with @Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class com.example.data.** { *; }

# Keep security guard intact
-keep class com.example.security.SecurityGuard { *; }
-keep class com.example.security.SecurityGuard$Report { *; }

