# Rad Health Monitor

اپ سلامت برای گوشی اندروید + ساعت Galaxy Watch (Wear OS)، با طراحی شبیه Samsung Health Monitor و تم لوگوی Rad.

## ساخت APK (بدون Android Studio)

1. در GitHub یک Repository جدید بساز (**Private** بهتر است).
2. کل محتوای این پوشه را در آن آپلود کن. **پوشه `.github` حتماً باید آپلود شود.**
   اگر در مرورگر آپلود نشد: Add file ← Create new file ← نام `.github/workflows/build.yml` را بنویس و محتوای فایل `build.yml` را Paste کن.
3. تب **Actions** ← **Build Rad Health Monitor APKs** ← **Run workflow**.
4. بعد از حدود ۵ تا ۱۰ دقیقه در بخش **Artifacts** فایل `Rad-Health-Monitor-APKs` را دانلود کن:
   - `Rad-Health-Monitor-PHONE.apk` برای گوشی
   - `Rad-Health-Monitor-WATCH.apk` برای ساعت

## نصب

- **گوشی:** APK را مثل هر APK دیگری نصب کن.
- **ساعت:** با adb (Wi-Fi debugging ساعت روشن): `adb connect IP:PORT` سپس `adb install Rad-Health-Monitor-WATCH.apk`

هر دو APK باید از **یک بار ساخت** باشند تا ارتباط برقرار شود.

## چه چیزهایی کار می‌کند

| قابلیت | وضعیت |
|---|---|
| ضربان قلب زنده + نمودار | ساعت ← گوشی، زنده |
| قدم‌شمار | زنده |
| ECG (موج ۳۰ ثانیه‌ای) | نیاز به فایل SDK سامسونگ (پایین را ببین) |
| فشار خون | ثبت دستی (فشارسنج) + خواندن از Health Connect |
| خواب (مراحل + اکسیژن) | خواندن از Health Connect |
| IHRN و آپنه خواب | **ممکن نیست**: فقط داخل Samsung Health Monitor. دکمه‌ای برای باز کردن آن گذاشته شده |

## ECG

1. فایل **Samsung Health Sensor SDK** (پسوند `.aar`) را از https://developer.samsung.com/health/sensor دانلود کن (ثبت‌نام رایگان).
2. آن را داخل پوشه `wear/libs/` در ریپو آپلود کن (به همین دلیل ریپو Private باشد؛ مجوز SDK).
3. دوباره Build بگیر.
4. روی ساعت، Developer mode برنامه Health Platform را روشن کن (Settings ← Apps ← Health Platform، چند بار روی عنوان بالا ضربه بزن). بدون تایید رسمی سامسونگ، ECG فقط برای استفاده شخصی در Developer mode کار می‌کند.
5. در ساعت: ECG ← Start ← انگشت دست دیگر روی دکمه بالایی، ۳۰ ثانیه ثابت.

فقط **موج خام** ECG نمایش داده می‌شود. تشخیص ریتم یا فیبریلاسیون دهلیزی انجام نمی‌شود.

## Health Connect (خواب و فشار خون)

1. روی گوشی: Samsung Health ← تنظیمات ← Health Connect ← اشتراک داده‌ها (خواب، فشار خون، اکسیژن) را روشن کن.
2. در Rad Health Monitor روی کارت **Allow access** بزن.
3. اندروید ۱۳ یا قدیمی‌تر: اپ Health Connect را از Google Play نصب کن.

## محدودیت‌ها

- ضربان فقط وقتی برنامه روی ساعت باز است اندازه‌گیری می‌شود.
- این برنامه دستگاه پزشکی نیست و چیزی را تشخیص نمی‌دهد.
- کد هنوز روی دستگاه واقعی تست نشده؛ اگر Build خطا داد، لاگ را بفرست.

## ساختار

- `phone/` برنامه گوشی (Compose + Material 3 + Health Connect)
- `wear/` برنامه ساعت (Wear Compose، بزل، ECG)
- `wear/libs/` جای فایل SDK سامسونگ
- ارتباط: Wearable Data Layer با `applicationId` یکسان (`com.rad.healthmonitor`)
