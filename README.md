# 📦 spen_remote

A Flutter plugin to integrate with the **Samsung S Pen Remote SDK**.  
This allows Flutter apps to respond to **S Pen button presses** and **air gestures** (remote controls), making it perfect for games, creative apps, and productivity tools.

---

## ✨ Features

- Connect/disconnect to Samsung S Pen Remote.
- Listen for **button events** (press/release).
- Listen for **air motion gestures** (dx/dy deltas).

⚠️ **Note**: Works only on Samsung devices that support S Pen Remote. On other Android devices, `connect` throws a `PlatformException` with the code `NOT_SUPPORTED`.

---

## Platform support

| Platform | Supported | Notes                                 |
| -------- | --------- | ------------------------------------- |
| Android  | ✅        | Samsung devices with S Pen Remote SDK |
| iOS      | ❌        | Not supported                         |
| Web      | ❌        | Not supported                         |
| Desktop  | ❌        | Not supported                         |

---

## 🚀 Getting Started

### 1. Install

Add to your `pubspec.yaml`:

```yaml
dependencies:
  spen_remote: ^0.0.5
```

Needs Flutter 3.44 or later. There is nothing to add to your `AndroidManifest.xml`: the plugin declares the permission Samsung's SDK needs.

---

## Usage

```dart
import 'package:flutter/services.dart';
import 'package:spen_remote/spen_remote.dart';

Future<void> connectSPen() async {
  // Listen once, and share the events with the rest of your app.
  SpenRemote.events.listen((event) {
    if (event.type == 'button') {
      print('Button action: ${event.action}'); // 0 = press, 1 = release
    } else if (event.type == 'motion') {
      print('Air motion dx=${event.dx}, dy=${event.dy}');
    }
  }, onError: (error) => print('S Pen connection lost: $error'));

  try {
    await SpenRemote.connect();
    print('S Pen connected successfully!');
  } on PlatformException catch (e) {
    print('S Pen not connected: ${e.code}');
  } on MissingPluginException {
    print('Not on Android.');
  }
}
```

Call `SpenRemote.disconnect()` when you no longer need the pen. The plugin also releases it when Android closes the app.

### Errors of `connect`

| Code             | Meaning                                                              |
| ---------------- | -------------------------------------------------------------------- |
| `NOT_SUPPORTED`  | This device has no supported S Pen. Trying again will not help.      |
| `CONNECT_FAILED` | The connection failed or took more than 5 seconds. You can try again. |
| `NO_ACTIVITY`    | The app has no Android activity right now.                           |

### SPenEvent (fields)

- **type** — `String`  
  `"button"` or `"motion"`
- **action** — `int?`  
  Button action code (only for `"button"`)
- **dx** — `double?`  
  Motion delta X (only for `"motion"`)
- **dy** — `double?`  
  Motion delta Y (only for `"motion"`)

## Example (game integration)

Simple example: use the S Pen button to fire, air motion to move a crosshair.

```dart
SpenRemote.events.listen((event) {
  if (event.type == 'button' && event.action == 0) {
    game.fire();
  } else if (event.type == 'motion') {
    game.moveCrosshair(event.dx ?? 0, event.dy ?? 0);
  }
});
```

Always provide a fallback to touch input for non-Samsung devices.

---

## Development

Clone and run the example app:

```bash
git clone https://github.com/2IIZ/spen_remote.git
cd spen_remote/example
flutter pub get
flutter run
```

Run the tests:

```bash
flutter test                                   # Dart, from the root
cd example && flutter build apk --debug        # once, creates gradlew
cd android && ./gradlew :spen_remote:testDebugUnitTest
```

---

## Contributing

Contributions welcome — open an issue or PR :)

Some ideas:

- Add method for SingleTap, DoubleTap, LongPress.
- Adding Custom AirGesture.
