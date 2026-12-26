import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'match.dart';

/// সব ডেটা শুধু এই ফোনে থাকে
late SharedPreferences prefs;
final dark = ValueNotifier<bool>(false);

String newId() => DateTime.now().microsecondsSinceEpoch.toString();

List<Map<String, dynamic>> readList(String key) =>
    [for (final x in jsonDecode(prefs.getString(key) ?? '[]') as List) Map<String, dynamic>.from(x as Map)];

Future<void> writeList(String key, List<Map<String, dynamic>> list) => prefs.setString(key, jsonEncode(list));

/// একই id থাকলে বদলায়, না থাকলে শুরুতে যোগ করে
Future<void> put(String key, Map<String, dynamic> row) {
  final list = readList(key);
  final i = list.indexWhere((x) => x['id'] == row['id']);
  if (i < 0) {
    list.insert(0, row);
  } else {
    list[i] = row;
  }
  return writeList(key, list);
}

Future<void> remove(String key, String id) => writeList(key, readList(key)..removeWhere((x) => x['id'] == id));

Future<void> saveMatch(MatchData m) => put('matches', {'id': m.id, 'tournament_id': m.tournament, 'data': m.toJson()});

List<MatchData> loadMatches({String? tournament}) => [
      for (final r in readList('matches'))
        if (tournament == null || r['tournament_id'] == tournament) MatchData.fromRow(r),
    ];

const _keys = ['teams', 'tournaments', 'matches'];

String backup() => jsonEncode({for (final k in _keys) k: readList(k)});

/// ভুল লেখা হলে কিছু না বদলে false দেয়
Future<bool> restore(String text) async {
  try {
    final j = jsonDecode(text) as Map;
    final lists = {for (final k in _keys) k: [for (final x in j[k] as List) Map<String, dynamic>.from(x as Map)]};
    lists['matches']!.forEach(MatchData.fromRow);
    for (final e in lists.entries) {
      await writeList(e.key, e.value);
    }
    return true;
  } catch (_) {
    return false;
  }
}
