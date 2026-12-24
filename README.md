# TidyBoxHub

تنظيم الملفات بخصوصية محلية 100% — Desktop (Windows/macOS) مع إزالة تكرارات، فرز، PDF، وقواعد مخصصة، **وإلغاء تثبيت عميق لتطبيقات macOS**.

## الإصدار الحالي

`v1.0.1-desktop` — يتضمن:

- تطبيق سطح المكتب الكامل: `desktop/filecraft_desktop.py`
- تبويب **إلغاء تثبيت عميق (macOS)** (فحص البقايا + Dry-Run + حذف من الجذور)
- أيقونات PNG/ICO
- GitHub Actions لبناء Windows و macOS

## هيكل مهم

| المسار | الوصف |
|--------|--------|
| `desktop/filecraft_desktop.py` | التطبيق الرئيسي (جميع التبويبات) |
| `desktop/tidyboxhub_icon.png` / `.ico` | الأيقونة |
| `desktop/requirements.txt` | تشغيل محلي (`pymupdf`) |
| `desktop/requirements-build.txt` | بناء PyInstaller |
| `.github/workflows/build-all.yml` | بناء وإصدار Windows/macOS |
| `core/deep_uninstaller.py` | نواة CLI للإزالة العميقة |
| `cli/deep_uninstall_tui.py` | واجهة نصية للإزالة |
| `mobile_flutter/` | نواة Flutter (جزئية) |
| `web/` | صفحة تعريفية |

## تشغيل سطح المكتب

```bash
cd desktop
python3 -m venv .venv
source .venv/bin/activate   # Windows: .venv\Scripts\activate
pip install -r requirements.txt
python filecraft_desktop.py
```

## التبويبات

1. إزالة التكرارات (BLAKE2b + dHash) مع خيار الحجر
2. الفرز والتصنيف
3. معالجة PDF
4. التنظيف والتسطيح
5. فرز حسب قواعد مخصصة
6. **إلغاء تثبيت عميق (macOS)** — جديد

## البناء من GitHub

المستودع: https://github.com/ahmedsamara1277/TidyBoxHub

```bash
git remote set-url origin git@github.com:ahmedsamara1277/TidyBoxHub.git
git add .
git commit -m "Desktop v1.0.1: deep uninstall tab"
git push origin main

# إصدار رسمي
git tag v1.0.1
git push origin v1.0.1
```

أو: Actions → **TidyBoxHub Installers** → Run workflow

## ملاحظات

- الإزالة العميقة للحذف الفعلي تعمل على **macOS فقط**.
- وضع المعاينة (Dry-Run) مفعّل افتراضياً.
- مشروع Android/Kotlin الكامل غير مضمّن في هذه الحزمة (موجود كـ snapshot نصي فقط).
