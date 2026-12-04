<p align="center">
  <img src="docs/images/icon.png" width="128" alt="Nothing Toolkit icon" />
</p>

<h1 align="center">Nothing Toolkit</h1>

<p align="center">
  Three tools for Nothing phones, in one app and in Nothing's own visual language.<br/>
  Jetpack Compose · Material 3 Expressive · dot-matrix everything.
</p>

---

## Features

| Module | What it does |
|---|---|
| **[Capsule](docs/capsule.md)** | An island around the front camera with live activities: music, calls, timers, Live Updates and downloads, notifications with quick reply, charger and headphones events. |
| **[Essential Key](docs/essential-key.md)** | Your own actions for single, double, triple and long press of the Essential Key: flashlight, screenshot, media, volume, lock, open any app… |
| **[Glyph Matrix](docs/glyph-matrix.md)** | Mirrors the capsule on the back of Nothing Phone (3). **Waiting for Nothing's permission** before it can be released. |

Everything follows Nothing's style: monochrome with a single red accent (or Material You dynamic colours, if you prefer), dot-matrix typography ([Doto](https://fonts.google.com/specimen/Doto)) and dot-based progress bars, rings and animations.

## Requirements

- Android 12 or newer.
- The Capsule works on phones with a punch-hole camera; it is designed and tested on **Nothing Phone (3)**.
- The Essential Key module needs a Nothing phone with an Essential Key.

## Install and first launch

Install the APK. On first launch a short onboarding presents the modules and asks for two permissions:

| Permission | Why |
|---|---|
| **Accessibility service** | Draws the capsule above the status bar, hides it when the notification shade is open or an app is full screen (read only from the *position* of system windows) and receives the Essential Key. Screen content is never read. |
| **Notification access** | Notifications, quick replies, downloads, calls, timers and media sessions shown by the capsule. |

> **Installed outside the Play Store on Android 13+?** If the accessibility switch is greyed out, open *App info → ⋮ → Allow restricted settings* first.

Everything runs on the phone: nothing is collected or sent anywhere, and the app has no internet permission.

### Installation blocked by Play Protect?

You may see:

> *This app can request access to sensitive data. This can increase the risk of identity theft or financial fraud.*

This is Google Play Protect's fraud protection. It blocks **any** app installed from a browser, a messaging app or a file manager that declares the **accessibility service** or **notification access**, regardless of what the app actually does. Nothing Toolkit needs both (they power the Capsule and the Essential Key), so it is blocked by design, not because it was found to be harmful.

Ways to install it:

1. **ADB from a computer** (recommended; if you use the Essential Key module you need ADB anyway):
   ```bash
   adb install NothingToolkit-<version>.apk
   ```
2. **Temporarily turn off Play Protect scanning**: *Play Store → profile picture → Play Protect → ⚙ → Scan apps with Play Protect* off, install the APK, then turn scanning back on.

The app does not use the internet, does not read screen content and does not access SMS. The source code is all here to check.

Each module can be switched on and off from the Home screen. The Essential Key module is **off by default**, so the key keeps its usual behaviour until you decide otherwise.

## Languages

English, Italiano, Español, Deutsch, Français. On Android 13+ the language can be chosen per app in *Settings → Apps → Nothing Toolkit → Language*.

## Accessibility

- TalkBack: the capsule announces its content and state, exposes expand/collapse and "open the app", and media quick actions (play/pause, next, previous); progress bars report and accept a percentage; settings rows are single switches; titles and sections are headings.
- Font size: screens grow with the system font size; the capsule follows it up to 130%, like the status bar, so it is never clipped.
- Large screens: content is limited to a readable width on tablets, foldables and landscape.

## Reporting a problem

Found a bug or have an idea? Please read **[How to report an issue](docs/reporting-issues.md)**: a clear title, the device details and the steps to reproduce make it much faster to fix.

## Build

```bash
./gradlew :app:assembleCoreDebug
```

Release builds are signed only when a keystore is configured. `local.properties` points to a properties file kept outside the project:

```properties
nothingtoolkit.keystoreProperties=/path/to/keystore.properties
```

```properties
# keystore.properties
storeFile=/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

On CI the same values can come from the `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD` environment variables.

```bash
./gradlew :app:assembleCoreRelease
```

### Project layout

```
app/                 app shell: activity, the single accessibility service (overlay, window state,
                     key events), navigation, Home, onboarding, launcher icon, editions
core/ui/             design system: theme, Doto typography, dot-matrix components, icons, all strings
core/data/           settings (DataStore) and the shared state of the accessibility service
feature/capsule/     capsule model, priorities and UI, notification listener, media sessions,
                     system events, overlay helpers, Capsule screen
feature/essential/   Essential Key gestures, actions and mappings, Essential Key and app picker screens
```

## License

Nothing Toolkit is released under the [MIT License](LICENSE).

Bundled third-party assets keep their own licences:

- [Doto](https://github.com/oliverlalan/Doto) by Oliver Lalan, SIL Open Font License 1.1 (see `OFL-Doto.txt`).

## Disclaimer

Nothing Toolkit is an independent project. It is not affiliated with, endorsed or sponsored by Nothing Technology Limited. "Nothing", "Glyph" and "Essential" are trademarks of their respective owners.
