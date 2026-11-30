# Quickstart: Headless Verification

## 1. Build `:core` and `:jvm-bridge`
```powershell
.\amper build -m jvm-bridge
```

## 2. Run Grey-Box Behavioral Tests
```powershell
bun test tests/note-app.test.ts
```
(Or with Node/tsx if Bun is not installed.)
