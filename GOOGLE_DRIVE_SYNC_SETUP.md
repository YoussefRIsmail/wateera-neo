# Wateera — 100% Free Per-User Google Drive Cloud Sync Setup

Wateera uses **Google Sign-In + Google Drive API (`drive.appdata` hidden folder)** so each user's backup is stored privately inside **their own free 15 GB Google Drive account** — zero Firebase billing, zero servers, and zero secrets committed to Git.

## 2-Minute One-Time Google Cloud Setup
1. Open [Google Cloud Console](https://console.cloud.google.com/) and create/select a project (e.g., `wateera-neo`).
2. Go to **APIs & Services → Library**, search **Google Drive API**, and click **Enable**.
3. Go to **APIs & Services → OAuth consent screen**:
   - Choose **External**, fill app name `Wateera وتيرة` and support email `yousefzaky25@gmail.com`.
   - Add scope `.../auth/drive.appdata` (non-sensitive hidden app folder).
4. Go to **APIs & Services → Credentials → Create Credentials → OAuth client ID → Android**:
   - **Package name**: `com.wateera.app`
   - **SHA-1 certificate fingerprint**: paste the SHA-1 from your release keystore (`keytool -list -v -keystore your-release.jks`).
5. Done! No `google-services.json`, API key, or client secret needs to be committed to Git.
