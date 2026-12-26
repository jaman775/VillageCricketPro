import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:supabase_flutter/supabase_flutter.dart';
import 'home.dart';
import 'store.dart';
import 'ui.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  prefs = await SharedPreferences.getInstance();
  dark.value = prefs.getBool('dark') ?? false;
  final ready = supabaseUrl.isNotEmpty && supabaseKey.isNotEmpty;
  if (ready) await Supabase.initialize(url: supabaseUrl, publishableKey: supabaseKey);
  runApp(MyApp(ready));
}

class MyApp extends StatelessWidget {
  final bool ready;
  const MyApp(this.ready, {super.key});

  ThemeData theme(Brightness b) {
    final base = ThemeData(useMaterial3: true, brightness: b, colorSchemeSeed: green);
    return base.copyWith(
      textTheme: GoogleFonts.hindSiliguriTextTheme(base.textTheme),
      scaffoldBackgroundColor: b == Brightness.light ? const Color(0xFFEDF2F7) : const Color(0xFF07111F),
    );
  }

  @override
  Widget build(BuildContext context) => ValueListenableBuilder<bool>(
        valueListenable: dark,
        builder: (_, d, __) => MaterialApp(
          title: 'মাঠস্কোর',
          debugShowCheckedModeBanner: false,
          theme: theme(Brightness.light),
          darkTheme: theme(Brightness.dark),
          themeMode: d ? ThemeMode.dark : ThemeMode.light,
          home: ready ? const Splash() : const Scaffold(body: Center(child: Text('সার্ভারের তথ্য নেই। GitHub secrets সেট করে আবার build করুন।', textAlign: TextAlign.center))),
        ),
      );
}
