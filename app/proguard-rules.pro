# ===== 基础加固 =====
# 不做任何保留的情况下，R8 full mode 会删掉所有未使用的代码与成员

# Shizuku AAR 里有 binder / hidden api 反射，必须保留
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-dontwarn rikka.shizuku.**

# 系统 Binder / ServiceManager 相关
-keep class android.app.** { *; }
-dontwarn android.**

# 保留枚举与注解，避免反射类场景崩溃
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, Exceptions
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 原生桥接层：JNI 符号名依赖未被混淆的类名，必须整体保留
-keep class dev.amber.control.core.Guard { *; }

# 自定义 View / ViewModel 的构造函数会被反射调用
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# ===== 激进混淆策略 =====
-repackageclasses 'o'
-allowaccessmodification
-adaptclassstrings
# 名称混淆字典：让类名/成员名变成无意义但非顺序的短串
-obfuscationdictionary obfuscation-dict.txt
-classobfuscationdictionary obfuscation-dict.txt
-packageobfuscationdictionary obfuscation-dict.txt

# 移除日志调用
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}
