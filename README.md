# Kalada App Developer (Android Client)

Native Kotlin + Jetpack Compose + Material 3 Android client for **Kalada App Developer** — describe an Android app in plain language, generate a real buildable **Kotlin (Jetpack Compose)** or **Flutter (Dart 3)** project, push to your GitHub repository, build APKs via GitHub Actions, and preview before release.

---

## Architecture Overview

- **UI Layer**: Jetpack Compose, Material 3 (`KaladaTheme` with Obsidian Dark & Daylight Light themes), adaptive `NavigationBar` / `NavigationRail` (`BoxWithConstraints`), Navigation Compose.
- **State Layer**: MVVM with `KaladaViewModel` (`StateFlow`, `SharedFlow`), live polling loops for generation progress (`2s`) and GitHub Actions build runs (`3s`).
- **API & Auth Layer**:
  - `ApiService` (`app/src/main/java/com/example/data/api/ApiService.kt`): Unified interface for Supabase Auth/OTP + `smooth-api` Edge Function calls.
  - `RealApiService`: Configured to target your Supabase Edge Function (`https://oghstklcbedhwynweteg.supabase.co/functions/v1/smooth-api/`) and Supabase GoTrue Auth (`https://oghstklcbedhwynweteg.supabase.co/auth/v1/`).
  - `ApiRepository`: Routes requests to `RealApiService` and automatically persists keys fetched from `GET /config` on `smooth-api`.

---

## Supabase Edge Function & OTP Auth

1. **Edge Function Endpoint (`DEFAULT_BASE_URL`)**:
   - `https://oghstklcbedhwynweteg.supabase.co/functions/v1/smooth-api/`
   - Fetches `GET /config` on startup (or via **Settings -> Sync Keys from smooth-api**) to retrieve `supabase_url`, `anon_key`, and `public_key` / `publishable_key`.
2. **Secrets Configuration (AI Studio Secrets Panel)**:
   - Provide `SUPABASE_ANON_KEY` and `SUPABASE_PUBLIC_KEY` in the **Secrets panel in AI Studio** (packaged via `BuildConfig`) or return them from `smooth-api/config`.
3. **Authentication & OTP Flows (`SupabaseAuthApi`)**:
   - **Sign Up + Email OTP**: Creates account (`POST /auth/v1/signup`) and verifies the 6-digit OTP (`POST /auth/v1/verify` with `type: "signup"`).
   - **Sign In (Password or Email OTP)**: Sign in with email + password (`POST /auth/v1/token?grant_type=password`) or passwordless 6-digit OTP (`POST /auth/v1/otp`).
   - **Reset Password with OTP**: Requests recovery OTP (`POST /auth/v1/recover`), verifies the 6-digit OTP (`type: "recovery"`), and updates password (`PUT /auth/v1/user`).
   - **Change Email Address with OTP**: Available in **Studio Settings -> Change Email**, requesting email change (`PUT /auth/v1/user`) and confirming via 6-digit OTP (`type: "email_change"`).
   - **Resend OTP**: Resends verification codes (`POST /auth/v1/resend`).

---

## GitHub Connect Deep Link

- Launches the backend GitHub OAuth URL in a **Chrome Custom Tab** (`CustomTabsIntent`).
- Returns to the app via the registered `AndroidManifest.xml` deep link:
  ```
  kaladaappdeveloper://github-connected?code=<oauth_code>&username=<github_handle>
  ```

---

## Previews & APK Downloads (Google Play Compliant)

1. **Code Preview** (all users, 0 credits): File tree, read-only lock badge on `.github/workflows/build.yml`, monospace line-numbered viewer.
2. **Screenshots** (all users): Static PNG gallery (`Paparazzi` for Kotlin, `Flutter Golden` for Flutter), labeled as static images.
3. **Web Preview** (Flutter projects only): Embedded `WebView` with notice that Android-only permissions/plugins may not work.
4. **Emulator Preview** (Pro plan, Flutter & Kotlin): Embedded `WebView` stream with per-session and daily minute caps.
5. **Release APK**: Requires explicit user confirmation after previews, then downloads via Android `DownloadManager` without requesting `REQUEST_INSTALL_PACKAGES`.
