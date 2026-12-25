# HaloDeck R8 / ProGuard keep rules
-keep class fi.iki.elonen.** { *; }
-dontwarn fi.iki.elonen.**
-keep class com.google.zxing.** { *; }
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class com.auratv.launcher.data.** { *; }
-keepclassmembers class com.auratv.launcher.connect.** { *; }
