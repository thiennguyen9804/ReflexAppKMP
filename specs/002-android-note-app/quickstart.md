# Quickstart: Android Note App

## 1. Build Android App
```powershell
.\kotlin.bat build -m androidApp
```

## 2. Verify Headless Core Tests Still Pass
```powershell
node --experimental-strip-types --test tests/note-app.test.ts
```
