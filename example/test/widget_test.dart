import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:spen_remote_example/main.dart';

void main() {
  testWidgets('shows why the pen did not connect', (tester) async {
    const methods = MethodChannel('spen_remote/methods');
    tester.binding.defaultBinaryMessenger.setMockMethodCallHandler(
      methods,
      (_) async =>
          throw PlatformException(code: 'NOT_SUPPORTED', message: 'No S Pen'),
    );
    tester.binding.defaultBinaryMessenger.setMockStreamHandler(
      const EventChannel('spen_remote/events'),
      MockStreamHandler.inline(onListen: (_, _) {}),
    );

    await tester.pumpWidget(const MaterialApp(home: PenPage()));
    await tester.pumpAndSettle();

    expect(find.text('NOT_SUPPORTED: No S Pen'), findsOneWidget);
  });
}
