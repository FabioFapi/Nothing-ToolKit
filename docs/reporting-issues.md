# How to report an issue

A good report is one that can be reproduced. This page explains what to write, with a template you can copy.

[← Back to README](../README.md)

## Before opening an issue

- Update to the **latest version** and check that the problem is still there.
- Search the existing issues: if someone already reported it, add your details there instead of opening a new one.
- Check that both permissions are granted (Home screen of the app, *Permissions* section).
- For the Essential Key: check that Essential Space and Recorder are disabled (see [Essential Key → Setup](essential-key.md#setup)).

## Title

One line that says **where** and **what**, starting with the module:

| ✅ Good | ❌ Not helpful |
|---|---|
| `[Capsule] Stays hidden after unlocking with fingerprint` | `Doesn't work` |
| `[Capsule] Spotify artwork missing in compact capsule` | `Bug!!` |
| `[Essential Key] Double press detected as two single presses` | `Key problem` |
| `[App] Crash when opening the app picker` | `Crash` |

Prefixes: `[Capsule]`, `[Essential Key]`, `[App]` (onboarding, settings, anything else), `[Idea]` for suggestions.

## Description

Explain in a few sentences:

- **What happened** (actual behaviour).
- **What you expected** instead.
- **How often**: always, sometimes, only once.
- **Since when**: after an update, after changing a setting, from the first launch.

One problem per issue: two unrelated problems are easier to track in two issues.

## How to reproduce

Numbered steps that start from a known state, so that someone else can follow them and see the same problem. Be specific: which app, which setting, which gesture.

```
1. Turn on "Capsule on lock screen" in Capsule → Behaviour
2. Start a song in Spotify
3. Lock the phone and unlock it with the fingerprint
4. Look at the camera area
```

If you cannot reproduce it on purpose, describe what you were doing right before it happened.

## Device information

| | Where to find it |
|---|---|
| Phone model | Settings → About phone |
| Nothing OS / Android version | Settings → About phone |
| App version | Bottom of the app's Home screen |
| Other apps that draw over the screen or use accessibility | e.g. other islands, gesture or key remappers |

## Screenshots and screen recordings

A short screen recording is often worth more than any description, especially for animations and gestures (*Quick Settings → Screen record*). Before attaching it, **hide personal data**: notification texts, contact names, phone numbers.

## Logs (optional, very helpful for crashes)

With the phone connected to a computer with ADB, reproduce the problem and then run:

```bash
adb logcat -d | grep -E "AndroidRuntime|CapsuleOverlay|EssentialAction|nothingtoolkit" > nothing-toolkit-log.txt
```

Attach `nothing-toolkit-log.txt`. Have a quick look first: logs can contain app names or text from your phone, remove anything you do not want to share.

## Template

Copy this into the issue and fill it in:

```markdown
**What happened**


**What I expected**


**How often**
Always / Sometimes / Once

**How to reproduce**
1.
2.
3.

**Device**
- Phone model:
- Nothing OS / Android version:
- App version:
- Other overlay / accessibility apps:

**Screenshots / recording / logs**

```

## Ideas and feature requests

Ideas are welcome too. Use the `[Idea]` prefix and describe **the problem you want to solve** before the solution: "I miss my bus because I don't see the countdown" is more useful than "add a bus widget".
