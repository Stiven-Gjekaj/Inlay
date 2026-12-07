# R8 rules for the release build.
# kotlinx.serialization ships its own consumer rules. This file holds only the rules that Inlay needs in addition.

# Keep the line numbers, so that a crash report points to a line.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# The widget spec and the GitHub release are @Serializable classes, some of them sealed. Keep their serializers.
-keepclassmembers @kotlinx.serialization.Serializable class io.github.stivengjekaj.inlay.** {
    static ** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.github.stivengjekaj.inlay.**$$serializer { *; }
-keepclassmembers class io.github.stivengjekaj.inlay.** {
    *** Companion;
}
