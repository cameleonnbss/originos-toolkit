# Shizuku talks to a transparent proxy: keep its API and any hidden classes it
# resolves reflectively, otherwise the binder handshake fails in release builds.
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**

# The Shizuku user service is instantiated *by name* from the installed package:
# Shizuku does Class.forName("...core.shell.ShellBinder") and then calls one of
# the two constructors below. Renaming the class or deleting a constructor in a
# release build breaks every privileged command with no error the user can see.
-keep class dev.cameleonnbss.originostoolkit.core.shell.ShellBinder {
    public <init>(android.content.Context);
    public <init>();
}
-keepclassmembers class dev.cameleonnbss.originostoolkit.core.shell.ShellBinder {
    public boolean onTransact(int, android.os.Parcel, android.os.Parcel, int);
}

# The catalog parser reads JSON by key name; nothing to keep, but keep the model
# class members' names stable so stack traces stay readable in issues.
-keepclassmembers class dev.cameleonnbss.originostoolkit.core.model.** { <fields>; }

# Glance resolves the callback class by name from the pending intent.
-keep class dev.cameleonnbss.originostoolkit.widget.FavoriteToggleAction { *; }
-keep class dev.cameleonnbss.originostoolkit.widget.FavoritesGlanceReceiver { *; }

# Compose
-dontwarn androidx.compose.**

# Crash reports: keep line numbers so bug reports are actionable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
