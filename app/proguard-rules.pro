# قواعد R8 الشاملة لحماية الجسر والتشفير والوساطة
-keepattributes *Annotation*,JavascriptInterface,Signature,Exceptions,InnerClasses
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# تحصين كلاس MainActivity وجسر AndroidBridge من التغيير أو الحذف
-keep class com.appmaker.mrjayalsha7.MainActivity { *; }
-keep class com.appmaker.mrjayalsha7.MainActivity$AndroidBridge { *; }

# استثناء مكتبة الأمان والتشفير
-keep class androidx.security.crypto.** { *; }
-dontwarn androidx.security.crypto.**

# استثناء مكتبة وسيط الإعلانات AppLovin MAX
-keep class com.applovin.** { *; }
-dontwarn com.applovin.**
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**

# استثناء مكتبة الدفع Google Play Billing
-keep class com.android.billingclient.** { *; }
-dontwarn com.android.billingclient.**

# الحفاظ على مكونات الـ WebView
-keepclassmembers class android.webkit.WebView { public *; }
-keepclassmembers class android.webkit.WebSettings { public *; }
-dontwarn android.webkit.**
