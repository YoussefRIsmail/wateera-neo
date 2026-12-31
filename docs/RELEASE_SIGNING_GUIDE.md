# دليل تجهيز الريبو وبناء نسخة Release الموقّعة بأمان (Wateera)

> **قاعدة الحماية:** لا تضع أبداً ملف الـ `.jks` أو كلمات السر أو أي مفاتيح API داخل الريبو. كل الأسرار تُخزَّن مشفّرة داخل **GitHub Secrets** فقط، وهناك فحص أمني تلقائي (`.github/workflows/secret-scan.yml`) يمنع أي رفع خاطئ لملفات سرية.

---

## 1. إنشاء مفتاح التوقيع الخاص بك محلياً (خارج مجلد الريبو)

نفّذ الأمر التالي في **Windows PowerShell** داخل مجلد آمن على جهازك (مثلاً `C:\Keys` — **وليس** داخل مجلد المشروع):

```powershell
mkdir C:\Keys -Force
keytool -genkeypair -v `
  -keystore C:\Keys\wateera-release.jks `
  -keyalg RSA -keysize 2048 -validity 10000 `
  -alias wateera_release
```

احتفظ بكلمة سر الـ Keystore وكلمة سر الـ Alias في مدير كلمات مرور آمن (Password Manager).

---

## 2. تحويل المفتاح إلى Base64 لإضافته في GitHub Secrets

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\Keys\wateera-release.jks")) | Set-Clipboard
Write-Host "Copied KEYSTORE_BASE64 to clipboard!"
```

---

## 3. إضافة الأسرار المشفّرة داخل GitHub

افتح الريبو الخاص بك على GitHub ثم اذهب إلى:
**Settings → Secrets and variables → Actions → New repository secret**

أضف الـ 4 أسرار التالية فقط:

| Secret Name | Value |
| :--- | :--- |
| `KEYSTORE_BASE64` | النص المنسوخ في الحافظة من الخطوة 2 |
| `KEYSTORE_PASSWORD` | كلمة سر ملف `wateera-release.jks` |
| `KEY_ALIAS` | `wateera_release` |
| `KEY_PASSWORD` | كلمة سر الـ Alias |

---

## 4. رفع الريبو لأول مرة وإصدار نسخة Release تلقائياً

1. فك ضغط `Wateera_Android_Release_Repo.zip` وادخل لمجلد `WateeraAndroid`.
2. أنشئ ريبو جديد (يفضل **Private**) على GitHub بدون README.
3. شغّل سكربت التهيئة الآمن من PowerShell:

```powershell
.\init_repo.ps1 -RemoteUrl "https://github.com/YOUR_USERNAME/wateera-android.git"
```

4. لإصدار نسخة **Signed Release APK + Play Store AAB** منشورة تلقائياً في صفحة **GitHub Releases**:

```powershell
git tag v1.0.0
git push origin v1.0.0
```

سيقوم **GitHub Actions** تلقائياً بـ:
- فحص الريبو للتأكد من عدم وجود أي ملفات سرية.
- تشغيل اختبارات الوحدة (`testDebugUnitTest`).
- فك تشفير المفتاح مؤقتاً، وبناء `app-release.apk` و`app-release.aab` الموقّعين مع تفعيل ProGuard وحذف سجلات الـ Debug.
- مسح ملف المفتاح المؤقت فوراً بأمر `shred -u`.
- رفع الملفات الجاهزة للتحميل في **GitHub Releases** و**Actions Artifacts** بدون استهلاك أي كريديت من AntiGravity.
