# TidyBoxHub Mobile Targets

## Flutter (موصى به في هذا المستودع)

المسار: `mobile_flutter/`

```bash
cd mobile_flutter
flutter create --project-name tidyboxhub_mobile .
flutter pub get
flutter run
```

- Android: بعد `flutter create` يظهر مجلد `android/`.
- iOS: يتطلب Xcode وتوقيع Apple للإصدار.

## Capacitor (هيكل أولي)

- `package.json` + `capacitor.config.json` في جذر المستودع.
- لا يوجد مشروع Android/iOS مولَّد بعد. استخدم:
  ```bash
  cd mobile
  npm install
  npx cap add android
  ```

## Gradle Android الأصلي

غير مضمّن في هذه الحزمة. راجع `PROJECT_CODEBASE_SNAPSHOT.md` إن احتجت استعادة الملفات من اللقطة.
