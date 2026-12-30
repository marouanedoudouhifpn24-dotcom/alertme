# Binance Alert Vibrator

تطبيق أندرويد خفيف كيراقب إشعارات تطبيق **Binance** (`com.binance.dev`)، وغير يوصل تنبيه ديال السعر كيشعل الشاشة وكيفيبري لمدة **دقيقة كاملة (60 ثانية)**، وكيوقف ديريكت ملي تضغط على **Volume Up** أو **Volume Down** (أو على زر الإيقاف فالشاشة).

## شنو كاين فالمشروع
- [AndroidManifest.xml](app/src/main/AndroidManifest.xml): الصلاحيات، `MainActivity`، `AlarmActivity`، وخدمة `BinanceNotificationListener`.
- [BinanceNotificationListener.kt](app/src/main/java/com/example/binancealert/BinanceNotificationListener.kt): كيراقب غير إشعارات `com.binance.dev`، كيقلّب على كلمات التنبيه (`alert`, `price`, `reached`, `crossed`, `above`, `below`, `rose`, `fell`, `تنبيه`, `سعر`)، وكيطلق الإنذار + إشعار `Full-Screen Intent` باش يخدم حتى فالتليفون المبلوكي (خصوصاً Android 14+).
- [AlarmActivity.kt](app/src/main/java/com/example/binancealert/AlarmActivity.kt): كيشغل الفيبريشن بنمط `1000ms` خدام / `400ms` واقف لمدة `60` ثانية مع `USAGE_ALARM` باش يفيبري حتى فـ Silent، وكيوقف ديريكت بـ `Volume Up` أو `Volume Down`.
- [MainActivity.kt](app/src/main/java/com/example/binancealert/MainActivity.kt): كيعرض حالة صلاحية قراءة الإشعارات، وفيه 3 أزرار: تفعيل الصلاحية، تجربة الفيبريشن، وفتح إعدادات البطارية.

## كيفاش تخرج الـ APK
1. حلّ المجلد `c:\Users\hp\Desktop\alert` فـ **Android Studio**.
2. تسنى **Gradle Sync** يسالي (المشروع مضبوط على `AGP 8.2.0` و `Kotlin 1.9.20` و `compileSdk 34` و `minSdk 23`).
3. دير **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. غادي تلقى الملف هنا: `app/build/outputs/apk/debug/app-debug.apk`.

## إعداد التطبيق فالتليفون
1. ثبّت `app-debug.apk` وحلّ التطبيق.
2. ضغط على **1. تفعيل صلاحية قراءة إشعارات Binance** وفعّل **Binance Alert Vibrator**.
3. ضغط على **3. إعدادات البطارية (Unrestricted)** ودير للتطبيق **Unrestricted** باش ما يطفيهش الأندرويد فالخلفية.
4. ضغط على **2. تجربة الفيبريشن دابا** وتأكد باللي الفيبريشن كيشعل وكيوقف ملي تضغط على **Volume Up** أو **Volume Down**.
