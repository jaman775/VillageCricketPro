import 'dart:convert';
import 'dart:math';
import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:supabase_flutter/supabase_flutter.dart';
import 'match.dart';

const supabaseUrl = String.fromEnvironment('SUPABASE_URL');
const supabaseKey = String.fromEnvironment('SUPABASE_KEY');
const privacyUrl = String.fromEnvironment('PRIVACY_URL');

SupabaseClient get db => Supabase.instance.client;
late SharedPreferences prefs;
final dark = ValueNotifier<bool>(false);

String? get uid => db.auth.currentUser?.id;

String newId() {
  final r = Random.secure();
  final b = List<int>.generate(16, (_) => r.nextInt(256));
  b[6] = (b[6] & 0x0f) | 0x40;
  b[8] = (b[8] & 0x3f) | 0x80;
  final h = b.map((x) => x.toRadixString(16).padLeft(2, '0')).join();
  return '${h.substring(0, 8)}-${h.substring(8, 12)}-${h.substring(12, 16)}-${h.substring(16, 20)}-${h.substring(20)}';
}

Map<String, dynamic> _row(MatchData m) => {
      'id': m.id,
      'owner': m.owner,
      'tournament_id': m.tournament,
      'data': m.toJson(),
      'finished': m.finished,
      'updated_at': DateTime.now().toUtc().toIso8601String(),
    };

/// ইন্টারনেট না থাকলে ম্যাচ ফোনে থাকে, পরে সার্ভারে যায়
Map<String, dynamic> _pending() => Map<String, dynamic>.from(jsonDecode(prefs.getString('pending') ?? '{}') as Map);

Future<void> _queue = Future.value();

Future<bool> saveMatch(MatchData m) {
  final row = _row(m);
  final done = _queue.then((_) async {
    final p = _pending()..[m.id] = row;
    await prefs.setString('pending', jsonEncode(p));
    return syncPending();
  });
  _queue = done.then((_) {}, onError: (_) {});
  return done;
}

Future<bool> syncPending() async {
  final p = _pending();
  var ok = true;
  for (final e in p.entries.toList()) {
    if ((e.value as Map)['owner'] != uid) continue;
    try {
      await db.from('matches').upsert(Map<String, dynamic>.from(e.value as Map)).timeout(const Duration(seconds: 8));
      p.remove(e.key);
    } catch (_) {
      ok = false;
    }
  }
  await prefs.setString('pending', jsonEncode(p));
  return ok;
}

Future<List<MatchData>> loadMatches({String? tournament, String? owner}) async {
  await syncPending();
  final rows = <String, Map>{};
  try {
    var q = db.from('matches').select();
    if (tournament != null) q = q.eq('tournament_id', tournament);
    if (owner != null) q = q.eq('owner', owner);
    for (final r in await q.order('updated_at', ascending: false).limit(200)) {
      rows[r['id'] as String] = r;
    }
  } catch (_) {
    if (_pending().isEmpty) rethrow;
  }
  for (final r in _pending().values) {
    final row = r as Map;
    if (tournament != null && row['tournament_id'] != tournament) continue;
    if (owner != null && row['owner'] != owner) continue;
    rows[row['id'] as String] = row;
  }
  return rows.values.map(MatchData.fromRow).toList();
}
