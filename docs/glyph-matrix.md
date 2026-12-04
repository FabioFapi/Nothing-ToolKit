# Glyph Matrix

> **Status: waiting for Nothing's permission.**
> This module uses Nothing's Glyph Matrix SDK. Its licence does not allow redistribution or commercial use without written permission from Nothing, so the module is not included in the public build or in the source code until that permission is granted.

Mirror the Capsule on the round dot-matrix display on the back of **Nothing Phone (3)**.

[← Back to README](../README.md)

## The idea

The Capsule is already made of dots, and so is the Glyph Matrix. The same activity is shown on both sides of the phone, in the same visual language:

| Activity | On the Glyph Matrix |
|---|---|
| Music | Dot equalizer, with a ring showing the track progress |
| Downloads and Live Updates | Percentage and progress ring (a spinning comet when indeterminate) |
| Timers | Remaining time in dot digits, with a seconds hand on the ring |
| Calls | Pulsing ring and phone icon when ringing, call duration when ongoing |
| Notifications | A flash of the ring with the app icon |
| System events | Battery level when charging, ringer mode, headphones |

Rings follow the real outer contour of the matrix (a 25 × 25 circle of 489 LEDs), so they have no gaps, and the leading dot fades in for smooth progress.

## Modes

| Mode | Behaviour |
|---|---|
| **Off** | Nothing on the back. |
| **Face down** (default) | The mirror turns on when the phone lies screen down on a table. Notifications received while locked still show up on the back. |
| **Always** | The back always mirrors the Capsule. |

Glyph Toys chosen with the Glyph Button always keep priority over the mirror.

## Availability

- Nothing Phone (3) only, Android 13 or newer.
- Released once Nothing grants permission to use the Glyph Matrix SDK in this app.
