# Essential Key

Give the Essential Key of your Nothing phone your own actions, one for each gesture.

[← Back to README](../README.md)

## Gestures

| Gesture | |
|---|---|
| Single press | `1×` |
| Double press | `2×` |
| Triple press | `3×` |
| Long press | hold for half a second |

## Actions

| System | Media and volume | Apps |
|---|---|---|
| No action | Play / pause | Open any app (searchable list) |
| Flashlight | Next track | |
| Lock screen | Previous track | |
| Screenshot | Volume up | |
| Home | Volume down | |
| Back | | |
| Recent apps | | |
| Notifications | | |
| Quick settings | | |

The flashlight follows its real state, so it stays in sync even when you switch it from Quick Settings.

## Safe by default

- The module is **off by default**: until you switch it on, the key keeps working exactly as before.
- Even when the module is on, the key is only taken over if **at least one gesture has an action**. With no gestures assigned it is passed back to the system untouched.
- Once the module is on and a gesture is assigned, the app handles **all** gestures of the key: Android does not allow an intercepted key event to be handed back to the system.

## Setup

The Essential Key screen shows each step with its live status.

### 1. Free the key

Nothing's **Essential Space** and **Recorder** apps own the key. Disable them once from a computer with ADB (USB or wireless debugging). Tap a command in the app to copy it:

```bash
adb shell pm disable-user --user 0 com.nothing.ntessentialspace
adb shell pm disable-user --user 0 com.nothing.ntessentialrecorder
```

To restore them later:

```bash
adb shell pm enable com.nothing.ntessentialspace
adb shell pm enable com.nothing.ntessentialrecorder
```

### 2. Accessibility service

The same service used by the Capsule: one permission for the whole app.

### 3. The key

The Essential Key reaches apps as key code 0 with a manufacturer-specific scan code.

- On **Nothing Phone (3)** the scan code is already known (`250`): nothing to do.
- On other models tap **Identify** and press the key once, then **Save**.

### 4. Assign gestures

Pick an action for each gesture. The **try the key** strip lights up the gesture that was recognised, so you can check the timing of double and triple presses.

## How it works

Key events are filtered by the app's accessibility service. Down and up timestamps go through a small state machine: a press held for 500 ms or longer is a long press, otherwise taps are counted and the gesture is decided 350 ms after the last release (or immediately at the third tap).
