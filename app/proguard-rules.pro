# Chaquopy Python 运行时
-keep class com.chaquo.** { *; }
-dontwarn com.chaquo.**

# Room 生成的数据库实现与实体
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep class io.github.moirania.nuonuoparse.engine.generated.** { *; }

# Kotlin / Compose 反射元数据
-keepclassmembers class **.Companion
-dontwarn kotlinx.coroutines.**

# 保留注解以兼容反射与序列化
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature
