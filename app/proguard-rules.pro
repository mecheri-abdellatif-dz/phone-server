# Shizuku is optional and talks to its provider and private bridge by class name.
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**
# No reflection-based libraries; default optimize rules are sufficient.
