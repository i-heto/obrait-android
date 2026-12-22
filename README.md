# Obrait (أوبرايت) — Android

The Android app for Obrait, the Arabic music app at https://obrait.cc.cd.
Kotlin, Jetpack Compose, Material 3, dark, RTL by default.

Package `com.heto.obrait` (same as the old app, so it replaces it), versionCode 22, versionName 2.0.0.

## Building

You need JDK 17, the Android SDK with platform 34 and build-tools 34.0.0, and Gradle 8.7.

```bash
cd app
# point Gradle at your SDK
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# signing material is not in the repo; create app/keystore.properties:
#   storeFile=../../obrait-release.p12
#   storePassword=…
#   keyAlias=obrait
#   keyPassword=…

./gradlew :app:assembleRelease
```

The APK lands in `app/app/build/outputs/apk/release/app-release.apk`.
`./gradlew :app:assembleDebug` builds an unsigned-for-release debug variant.

`setup-toolchain.sh` in the parent folder downloads and unpacks a complete toolchain
(JDK 17, Gradle 8.7, SDK platform 34, build-tools) for a machine that has none.

### Signing

The release build is signed with the PKCS12 key in `obrait-release.p12` (alias `obrait`,
RSA 4096). The keystore and `keystore.properties` are gitignored on purpose: the key must
never be committed. Certificate SHA-256:

```
12:83:7C:F1:A0:96:62:B8:75:0C:3F:44:D9:B6:54:D6:73:92:E0:70:B3:69:9A:08:F5:C8:CB:E5:8B:EC:20:90
```

This is the fingerprint for `https://obrait.cc.cd/.well-known/assetlinks.json` so shared
`/u/`, `/t/` and `/g/` links open in the app.

## Screens

| Screen | What it does |
| --- | --- |
| الرئيسية (Home) | Hero pick, new tracks, the full feed, and "على ذوقك" recommendations |
| استكشف (Explore) | New releases and a numbered chart |
| مكتبتي (Library) | Playlists, liked tracks, and downloaded tracks |
| حسابي (Profile) | Account, following, your tracks, cache size, sign out, delete account |
| Track | Big cover, waveform seek bar, large play button, like, download, up next |
| Upload | Pick audio and cover art, title/artist, real upload progress |
| Artist | Profile, follow, their playlists and tracks |
| شلة (Crew) | Crew list and a crew's tracks with voting |
| Playlist | One playlist, with delete for your own |
| راديو (Radio) | The shared راديو مصر stream and its queue |
| Search | Tracks and artists together |
| Login | Phone number, then the 6-digit code from WhatsApp |

A mini player sits above the bottom navigation on every tab: cover, title, play/pause.
Tap it or swipe up for the full track screen; the down arrow dismisses it.

## What changed from 1.0.6

The old app was native Kotlin with `HttpURLConnection`, `org.json`, a `MediaPlayer`, and one
hand-written screen builder per feature. This is a rewrite on Compose, but the API calls are
the same endpoints and the same shapes.

Defects fixed:

- **Missing `ACCESS_NETWORK_STATE`**, the old app's only crash: declared now.
- **`RECORD_AUDIO`** was declared and never used: removed.
- **Playback died in the background.** The old app held a notification and a MediaSession with
  no foreground service. Now a Media3 `MediaSessionService` with
  `foregroundServiceType="mediaPlayback"`, so audio and long uploads survive.
- **The login session was in auto-backup.** `allowBackup="false"`, plus data-extraction rules
  that exclude the preferences and files that hold the cookie.
- **Only one screen caught errors.** Every screen here loads through one `Load` type with
  three states, and a failure renders an in-place notice with a "جرب تاني" retry. No crash
  dialog anywhere.
- **Downloads started a thread per track with no limits.** Now at most 2 at a time, with a
  600 MB cache trimmed oldest-first, fed from the API's stream endpoint.
- **Cleartext and timeouts.** Still HTTPS-only (`usesCleartextTraffic="false"`), 20s connect
  and 60s read timeouts.

Design and UX:

- Material 3, dark, RTL throughout, real elevation and rounded cards.
- Fixed bottom navigation (home, explore, library, profile) with a mini player above it.
- Bottom sheets and inline dialogs instead of raw browser-style dialogs.
- Skeleton placeholders while loading, so no screen is ever blank.
- Track cards lead with a large cover, then title, then artist and listen count.
- Icons are drawn locally (`ui/icons/ObraitIcons.kt`) instead of pulling the Material icons
  artifact, which is ~87 MB of classes and dominated the APK.

## Notes

- Audio, covers and voice notes live in a private Telegram channel addressed by Telegram file
  ids that the API resolves. The app never talks to Telegram, and never holds the bot token.
- The upload flow is built against the API, not the site's copy. `/api/health` reports
  `storage: true`, so uploads are live.
- Release minification (R8) is off in `app/build.gradle.kts`: the machine this was built on had
  1 GB of RAM and R8 needs more. Flip `isMinifyEnabled` and `isShrinkResources` on to shrink
  the ~10 MB APK on a normal machine.
