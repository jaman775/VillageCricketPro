import 'dart:math';
import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';
import 'match.dart';
import 'ui.dart';
import 'screens.dart';

final dark = ValueNotifier<bool>(false);

void main() => runApp(const MyApp());

class MyApp extends StatelessWidget {
  const MyApp({super.key});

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
          home: const Splash(),
        ),
      );
}

int randomSide() => Random().nextInt(2);
MatchData newMatch(String a, String b, int overs) => MatchData(a, b, overs);
