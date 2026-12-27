# Room / OkHttp / Gopeed reflection safety for downstream minification.
-keep class com.yunx.app.data.db.** { *; }
-keep class com.gopeed.** { *; }
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
