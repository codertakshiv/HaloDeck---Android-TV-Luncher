# HaloDeck R8 / ProGuard keep rules
# NanoHTTPD / WebSocket uses reflection internally for mime/websocket handshake
-keep class fi.iki.elonen.** { *; }
-dontwarn fi.iki.elonen.**

# Keep only QRCodeWriter used by QrCodeGenerator; allow R8 to strip other ZXing barcode formats
-keep class com.google.zxing.qrcode.QRCodeWriter { *; }

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
