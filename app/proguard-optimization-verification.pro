# Verification-only entry points; no shared-runtime ABI rules enter the production bundle.
-keepattributes *Annotation*,AnnotationDefault,Signature,InnerClasses,EnclosingMethod
-keep class androidx.test.runner.AndroidJUnitRunner { *; }
-keep class com.sagewire.rangewater.data.BackupDaoTest { *; }
-keep class com.sagewire.rangewater.data.DatabaseMigrationTest { *; }
