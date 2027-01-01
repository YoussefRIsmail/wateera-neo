---
trigger: always_on
---
# Wateera Project Guardrails

- **Cloud CI Builds Only:** NEVER run `./gradlew` or `gradle` locally (all compilation, unit tests, and signed APK/AAB assembly run exclusively on GitHub Actions).
- **Color Palette:** Never use pure black `#000000` or `Color.Black`.
- **Localization:** Keep `values/strings.xml` and `values-ar/strings.xml` at 100% key and placeholder parity, verified via `python3 scripts/check_strings.py`.
- **Database Stability:** Preserve Room `version = 4` compatibility unless an explicit migration is planned and tested.
- **Secrets Safety:** Never print, log, or commit signing secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) or OAuth tokens.
