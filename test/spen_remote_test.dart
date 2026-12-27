import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:spen_remote/spen_remote.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  const methods = MethodChannel('spen_remote/methods');
  const events = EventChannel('spen_remote/events');
  final messenger =
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;

  tearDown(() {
    messenger.setMockMethodCallHandler(methods, null);
    messenger.setMockStreamHandler(events, null);
  });

  test('connect and disconnect reach the Android side', () async {
    final calls = <String>[];
    messenger.setMockMethodCallHandler(methods, (call) async {
      calls.add(call.method);
      return null;
    });

    await SpenRemote.connect();
    await SpenRemote.disconnect();

    expect(calls, ['connect', 'disconnect']);
  });

  test('a phone without a supported pen throws NOT_SUPPORTED', () {
    messenger.setMockMethodCallHandler(
      methods,
      (_) async => throw PlatformException(code: 'NOT_SUPPORTED'),
    );

    expect(
      SpenRemote.connect(),
      throwsA(
        isA<PlatformException>().having((e) => e.code, 'code', 'NOT_SUPPORTED'),
      ),
    );
  });

  test('button and motion events carry their own fields', () async {
    messenger.setMockStreamHandler(
      events,
      MockStreamHandler.inline(
        onListen: (_, sink) {
          sink.success({'type': 'button', 'action': 1});
          sink.success({'type': 'motion', 'dx': 0.5, 'dy': -1});
          sink.endOfStream();
        },
      ),
    );

    final [button, motion] = await SpenRemote.events.toList();

    expect((button.type, button.action, button.dx), ('button', 1, null));
    expect((motion.type, motion.dx, motion.dy), ('motion', 0.5, -1.0));
  });
}
