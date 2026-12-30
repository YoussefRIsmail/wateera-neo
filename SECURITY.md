# Security & Privacy Policy (Wateera)

## Repository Protection Rules
1. **Zero Secrets in Git:** Signing keystores (`.jks`, `.keystore`), passwords, API keys, `.env`, and `google-services.json` are strictly forbidden from version control and enforced via `.gitignore` and `.github/workflows/secret-scan.yml`.
2. **Encrypted CI Signing:** Release APK and AAB signing runs exclusively inside GitHub Actions using encrypted Repository Secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), and the decoded keystore is shredded immediately after build.
3. **App Privacy:** Wateera is offline-first with zero ad SDKs, zero third-party analytics trackers, and stripped debug logs in Release builds.
