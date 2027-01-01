# 默认不开启混淆；如后续启用 minify，请保留 kotlinx.serialization 与 Retrofit 相关规则
-keepattributes Signature, *Annotation*
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
