# Only loaded in the emulator instrumentation variant, never the Play AAB.
# The independent test APK uses the application's Kotlin runtime. R8 changed
# Intrinsics.checkNotNullParameter(Object,String) to (String,Object), but the
# test runner still calls the original descriptor. Preserve this ABI boundary
# while allowing obfuscated names for mapping-aware instrumentation.
-keep,allowobfuscation class kotlin.jvm.internal.Intrinsics {
    public static *;
}
