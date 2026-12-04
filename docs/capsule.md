# Capsule

An island around the front camera that shows what is happening right now, drawn in Nothing's dot-matrix style.

[← Back to README](../README.md)

## What it shows

| Activity | Compact | Expanded |
|---|---|---|
| **Music and media** | Artwork and a dot equalizer | Title, artist, seekable dot progress bar, previous / play-pause / next |
| **Calls** | Caller and call timer | Answer and decline (incoming), hang up and open (ongoing) |
| **Timers and stopwatches** | Remaining or elapsed time | Large dot-matrix time with a seconds ring |
| **Live Updates and downloads** | Short text (e.g. "5 min") or percentage | Title, details, dot progress bar with stops (Android 16 `ProgressStyle`) |
| **Notifications** | App icon and title | App, title, text, **quick reply** and open |
| **System events** | Charger with battery level, ringer mode, headphones connected or disconnected | — |

Notifications and system events appear for a few seconds and then the capsule returns to what was there before.

### Priorities

When several things happen at once, the capsule shows the most important one:

1. Incoming call
2. New notification
3. System event
4. Ongoing call
5. Timer
6. Playing media
7. Live Update / download
8. Paused media (only for a few seconds after pausing)

### Split capsule

If two activities are running (for example a timer and music), the second one appears in a small **bubble** next to the capsule. Tap the bubble to bring it to the front.

## Gestures

| Gesture | Action |
|---|---|
| Tap | Expand / collapse |
| Long press | Open the app |
| Horizontal swipe (compact music) | Next / previous track |
| Tap outside, Back | Collapse |
| Swipe down on the status bar | Opens the notification shade as usual |

## When it hides

- **Notification shade open** – the shade already shows everything.
- **Full-screen apps** (videos, games) – only incoming calls stay visible.
- **Lock screen** – by default; the lock screen already shows music and notifications. Can be enabled in the settings.
- **Landscape**.

Shade and full-screen states are read only from the **position of system windows**, never from their content.

### No duplicate notifications on the lock screen

When the phone is locked or the screen is off, the system already shows new notifications, so the capsule does not show its own pop-up.

## Settings

- **Content**: music and media, notifications, calls, timers, downloads and Live Updates, system events.
- **Behaviour**: split capsule, hide in full screen, capsule on lock screen (and pop-ups there), show when idle, dot animations, vibration, notification duration.
- **Position and size**: width, height and horizontal / vertical offset, with reset.
- **Preview**: an interactive capsule with demo content (media, notification, download, call, timer, idle) to try every state.

## Fitting the camera

The capsule centres itself on the camera hole using the **real shape of the display cutout**, not the rectangle reported by the system (on Nothing Phone (3) that rectangle is inflated to the full status bar height). If your phone needs it, width, height and offsets can be adjusted by hand.

## Appearance

- **Nothing style**: true black, greys and a single red accent.
- **Dynamic colours** (default): the capsule and the app follow Material You colours from your wallpaper.
- Dot-matrix reveal when the capsule expands ("pixels turning on"), Material 3 Expressive motion and shape morphing.

## Permissions

| Permission | Used for |
|---|---|
| Accessibility service | The overlay above the status bar and the window state (shade, full screen) |
| Notification access | Notifications, quick replies, calls, timers, downloads and media sessions |
