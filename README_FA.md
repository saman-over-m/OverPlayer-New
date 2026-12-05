# OverPlayer — سورس مرحله ۱۳

این بسته ادامه مستقیم سورس مرحله سوم رفع هنگ است. هدف مرحله ۱۳، پیاده‌سازی یکپارچه طراحی‌های HTML تأییدشده در صفحات واقعی اندروید است؛ در کنار حفظ بهینه‌سازی‌های عملکردی Songs، Recently Added و Folders.

## صفحات و قابلیت‌ها

- Library: Songs، Folders، Playlists، Recently Added، Favorites، Recently Played و Most Played
- فیلتر و مرتب‌سازی کتابخانه در پس‌زمینه، ردیف‌های آهنگ کارت‌محور و منوی عملیات هر آهنگ
- فولدرها و صفحه محتوای مستقل هر فولدر با جست‌وجو و پخش
- Now Playing با سه چیدمان، Visualizer، Shuffle، Repeat و ژست کشیدن رو به پایین
- Mini Player سراسری با زمان و نوار پیشرفت
- OverLyrics با جست‌وجوی آنلاین، کش محلی، LRC در صورت موجود بودن، Karaoke Sync و ترجمه اختیاری زیر متن اصلی
- Playing Queue با کارت آهنگ جاری، Up Next، Drag & Drop، حذف آیتم و Clear Queue
- Equalizer هفت‌باند و ۳۱‌باند، هفت Preset، Bass Boost و Volume Boost تا ۱۵۰ درصد
- Search، ۱۶ تم سراسری، منوی همبرگری و Recognition History

## نکته درباره Music Recognition

مسیر فعلی شناسایی از برنامه خارجی Shazam یا Google استفاده می‌کند و نتیجه با Share به OverPlayer ذخیره می‌شود. موتور مستقل تشخیص اثرانگشت صوتی در این مرحله اضافه نشده است.

## ساخت APK با GitHub Actions

1. محتویات ZIP را در ریشه مخزن GitHub آپلود/جایگزین کن؛ پوشه‌های `.github/` و `app/` باید مستقیماً در ریشه مخزن باشند.
2. از بخش **Actions** گردش‌کار **OverPlayer Android Build** را اجرا کن.
3. گردش‌کار `testDebugUnitTest` و سپس `assembleDebug` را اجرا می‌کند.
4. فقط پس از سبز شدن کامل اجرا، Artifact با نام `OverPlayer-debug-apk` را دریافت کن.

راهنمای کامل: `BUILD-ON-GITHUB-FA.md`.

## اعتبارسنجی

- فایل‌های مرجع HTML در `design-reference/approved-html/` حفظ شده‌اند.
- بررسی نحوی اولیه Kotlin انجام شده و خطای parser گزارش نشده است.
- Android SDK و Gradle در محیط فعلی نصب نیستند؛ کامپایل واقعی Android/Compose، اجرای تست‌های Gradle و تست روی گوشی هنوز تأیید نشده‌اند.
- قبل از نصب، نتیجه کامل GitHub Actions را بررسی کن و سپس صفحات را روی گوشی Android 13 و Android 16 آزمایش کن.

گزارش طراحی و محدودیت‌ها: `DESIGN-IMPLEMENTATION-QA-FA.md`.
