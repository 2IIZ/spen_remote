import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:spen_remote/spen_remote.dart';

void main() => runApp(const MaterialApp(home: PenPage()));

/// Connects and disconnects the pen, and shows what it sends.
class PenPage extends StatefulWidget {
  const PenPage({super.key});

  @override
  State<PenPage> createState() => _PenPageState();
}

class _PenPageState extends State<PenPage> {
  late final StreamSubscription<SPenEvent> _events;
  String _status = 'Not connected';
  String _button = '-';
  String _motion = '-';
  int _presses = 0;

  @override
  void initState() {
    super.initState();
    _events = SpenRemote.events.listen(
      _show,
      onError: (Object error) => setState(() => _status = 'Lost: $error'),
    );
    _connect();
  }

  @override
  void dispose() {
    _events.cancel();
    SpenRemote.disconnect().ignore();
    super.dispose();
  }

  void _show(SPenEvent event) => setState(() {
    if (event.type == 'button') {
      _button = event.action == 0 ? 'pressed' : 'released';
      if (event.action == 0) _presses++;
    } else {
      _motion =
          '${event.dx?.toStringAsFixed(3)}, ${event.dy?.toStringAsFixed(3)}';
    }
  });

  Future<void> _connect() async {
    setState(() => _status = 'Connecting');
    await _run(SpenRemote.connect, 'Connected');
  }

  Future<void> _disconnect() => _run(SpenRemote.disconnect, 'Not connected');

  Future<void> _run(Future<void> Function() call, String done) async {
    String status;
    try {
      await call();
      status = done;
    } on PlatformException catch (error) {
      status = '${error.code}: ${error.message}';
    } on MissingPluginException {
      status = 'Only works on Android';
    }
    if (mounted) setState(() => _status = status);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('S Pen Remote')),
      body: ListView(
        children: [
          ListTile(title: const Text('Status'), subtitle: Text(_status)),
          ListTile(
            title: const Text('Button'),
            subtitle: Text('$_button ($_presses presses)'),
          ),
          ListTile(title: const Text('Motion'), subtitle: Text(_motion)),
          OverflowBar(
            alignment: MainAxisAlignment.center,
            spacing: 8,
            children: [
              FilledButton(onPressed: _connect, child: const Text('Connect')),
              OutlinedButton(
                onPressed: _disconnect,
                child: const Text('Disconnect'),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
