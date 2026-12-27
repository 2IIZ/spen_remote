## 0.0.5
* Needs Flutter 3.44 or later. Builds with Android Gradle plugin 9 and no longer applies the Kotlin Gradle plugin.
* Fix a crash ("Reply already submitted") when Samsung's pen service restarts
* `connect` really tries again after a failure
* `connect` always answers: `NOT_SUPPORTED` on a phone without a supported S Pen, `CONNECT_FAILED` if the pen service does not reply within 5 seconds
* `disconnect` always answers, also when nothing is connected or supported
* The pen is released when Android closes the app, and reconnects when the activity is recreated, such as by a rotation
* The plugin declares the Android permission and package query that the SDK needs, so apps no longer have to
* Release builds work without an extra R8 rule in the app
* Remove the unused `spen_remote_method_channel.dart` and `spen_remote_platform_interface.dart`

## 0.0.4
* Fix some bugs
* improve doc
## 0.0.3
* Fix crash on non-Samsung devices
## 0.0.2
* Pub dev analysis corrections 
* Write some doc
## 0.0.1
* Configure PlatformChannel methods connect/disconnect + events
* Example + README.md
