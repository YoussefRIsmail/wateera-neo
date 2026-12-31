# AntiGravity QA Verification Command — `pierridotite/mobile-agent-testers`

Use this prompt inside **AntiGravity** right after pushing **Wateera v5.7.0** (`./push_update.ps1`) to run automated real-device AI persona QA on **GitHub Actions** (zero local Android builds):

```text
After confirming the latest commit of YoussefRIsmail/wateera-neo (v5.7.0) built cleanly on GitHub Actions (DO NOT run ./gradlew locally):

1. Set up an automated QA testing repository from https://github.com/pierridotite/mobile-agent-testers:
   gh repo create wateera-agent-testers --public --template pierridotite/mobile-agent-testers --clone
   cd wateera-agent-testers
   .\setup.ps1

2. Trigger parallel Android AI persona testers on GitHub Actions against Wateera (com.wateera.app), covering Arabic RTL, English LTR, Dark Mode, Smart Exit dialog, Settings Auto/Manual Drive Sync overlay centering, Notebook Paper Studio, Multi-Format Export, and Notifications/Permissions:
   gh workflow run agent-testers.yml `
     -f source_repo=YoussefRIsmail/wateera-neo `
     -f app_id=com.wateera.app `
     -f android_personas=anna,malik

3. When the GitHub Actions QA workflow finishes, collect and decrypt the bug reports & screenshots:
   bash scripts/collect.sh

4. Inspect the generated runs/<run_id>/SUMMARY.md and screenshots, then fix any verified layout, RTL alignment, translation, or flow bug in YoussefRIsmail/wateera-neo and push via .\push_update.ps1 (cloud CI build only).
```
