# Keep DI module classes referenced by Application startup
-keep class com.happypuppy.lumalink.di.** { *; }

# Keep Activity classes for system instantiation and lintVitalRelease Instantiatable checks
-keep public class * extends androidx.activity.ComponentActivity
-keep public class * extends androidx.appcompat.app.AppCompatActivity
-keep public class * extends android.app.Activity

# Preserve line numbers in release stack traces while hiding original filenames
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
