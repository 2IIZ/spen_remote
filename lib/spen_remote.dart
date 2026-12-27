import 'dart:async';
import 'package:flutter/services.dart';

/// S Pen events, such as button presses and motion
class SPenEvent {
  /// Creates an event of the given [type].
  SPenEvent({required this.type, this.action, this.dx, this.dy});

  /// Can be "button" or "motion"
  final String type;

  /// Button action code (only for "button") 0 = press, 1 = release
  final int? action;

  /// Motion delta X (only for "motion")
  final double? dx;

  /// Motion delta Y (only for "motion")
  final double? dy;

  /// Convert from a map to SPenEvent()
  factory SPenEvent.fromMap(Map<dynamic, dynamic> map) {
    return SPenEvent(
      type: map['type'] as String,
      action: map['action'] as int?,
      dx: (map['dx'] as num?)?.toDouble(),
      dy: (map['dy'] as num?)?.toDouble(),
    );
  }
}

/// A Flutter plugin to integrate with the Samsung S Pen Remote SDK
class SpenRemote {
  static const MethodChannel _method = MethodChannel('spen_remote/methods');
  static const EventChannel _events = EventChannel('spen_remote/events');

  /// Connects to the S Pen, and completes once it is ready.
  ///
  /// Does nothing if it is already connected, and can be called again after a
  /// failure. Throws a [PlatformException] whose code is:
  ///
  /// * `NOT_SUPPORTED` if this device has no supported S Pen;
  /// * `CONNECT_FAILED` if the connection failed, did not come within five
  ///   seconds, or was ended by [disconnect];
  /// * `NO_ACTIVITY` if the app has no Android activity.
  ///
  /// Throws a [MissingPluginException] on other platforms than Android.
  static Future<void> connect() async => _method.invokeMethod('connect');

  /// Disconnects the S Pen. Does nothing if it is not connected.
  ///
  /// The plugin also releases the pen by itself when Android closes the app.
  static Future<void> disconnect() async => _method.invokeMethod('disconnect');

  /// The pen's button presses and movements while it is connected.
  ///
  /// A connection that fails is an error with the code `CONNECT_FAILED`.
  /// Listen once and share the stream: a second listener replaces the first.
  static Stream<SPenEvent> get events => _events.receiveBroadcastStream().map(
    (e) => SPenEvent.fromMap(e as Map<dynamic, dynamic>),
  );
}
