# Gson reads these by reflection when chats, projects and code sessions are
# persisted, so their fields and no-arg construction must survive shrinking.
-keep class com.claudeskin.app.data.** { *; }
-keepattributes Signature, *Annotation*, EnclosingMethod, InnerClasses
-dontwarn org.json.**
