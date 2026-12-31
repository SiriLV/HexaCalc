-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

-dontwarn kotlinx.serialization.**
-keepclassmembers class com.hexacalc.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.hexacalc.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.hexacalc.app.data.**$$serializer { *; }
