# ساخت APK نسخه Stage 15 — OverPlayer

1. محتویات ZIP را مستقیماً در ریشه مخزن GitHub جایگزین کنید. پوشه‌های `.github/` و `app/` و فایل‌های `settings.gradle.kts` و `build.gradle.kts` باید در ریشه باشند.
2. وارد **Actions** شوید.
3. گردش‌کار **OverPlayer Android Build** را اجرا کنید.
4. منتظر بمانید هر دو مرحله `testDebugUnitTest` و `assembleDebug` موفق شوند.
5. از بخش **Artifacts** فایل `OverPlayer-debug-apk` را دریافت کنید.

Workflow از JDK 17، Gradle 8.9 و Android SDK 35 استفاده می‌کند.

## نکته مهم

در این محیط Android SDK و Gradle نصب نبودند؛ بنابراین APK این نسخه در اینجا ساخته نشده است. تا سبز شدن GitHub Actions و نصب APK روی گوشی، کامپایل و عملکرد نسخه نهایی تأییدشده محسوب نمی‌شود.
