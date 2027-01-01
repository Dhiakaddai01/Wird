# Wird ProGuard rules
-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}

-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}
