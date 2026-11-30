# Mihogo Point — Testing Guide

## Android Robolectric & Unit Tests
Run all local JVM tests (covering phone normalization, PBKDF2 password hashing, seeded Admin Payar authentication, pending staff restrictions, live package price sync & stale checkout protection, rider isolation, delivery stages, and financial net balance calculations):

```bash
gradle :app:testDebugUnitTest
```

## Android APK Build
Build the signed debug APK (`com.mihogopoint.app`):
```bash
gradle :app:assembleDebug
```
Output APK path: `app/build/outputs/apk/debug/app-debug.apk`.
