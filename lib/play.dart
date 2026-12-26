import 'dart:convert';
import 'dart:math';
import 'package:flutter/material.dart';
import 'match.dart';
import 'store.dart';
import 'ui.dart';

class NewMatch extends StatefulWidget {
  const NewMatch({super.key});
  @override
  State<NewMatch> createState() => _NewMatchState();
}

class _NewMatchState extends State<NewMatch> {
  List<Map<String, dynamic>> teams = [], tours = [];
  Map<String, dynamic>? a, b;
  String? tournament;
  int overs = 10;
  bool? aWonToss;
  bool loading = true;

  @override
  void initState() {
    super.initState();
    load();
  }

  Future<void> load() async {
    try {
      final t = await db.from('teams').select().eq('owner', uid!).order('name');
      final r = await db.from('tournaments').select().eq('owner', uid!);
      // ইন্টারনেট ছাড়া ম্যাচ শুরু করতে কপি রাখা
      await prefs.setString('teams', jsonEncode(t));
      teams = t;
      tours = r;
    } catch (_) {
      teams = [for (final x in jsonDecode(prefs.getString('teams') ?? '[]') as List) Map<String, dynamic>.from(x as Map)];
    }
    if (mounted) setState(() => loading = false);
  }

  void start(bool bat) {
    final winner = aWonToss! ? a! : b!;
    final loser = aWonToss! ? b! : a!;
    final first = bat ? winner : loser, second = bat ? loser : winner;
    final m = MatchData(
      id: newId(),
      owner: uid!,
      a: first['name'] as String,
      b: second['name'] as String,
      playersA: List<String>.from(first['players'] as List),
      playersB: List<String>.from(second['players'] as List),
      overs: overs,
      tournament: tournament,
    );
    saveMatch(m);
    Navigator.pushReplacement(context, MaterialPageRoute(builder: (_) => Scoring(m)));
  }

  Widget pick(String label, Map<String, dynamic>? value, void Function(Map<String, dynamic>?) set) => DropdownButton<Map<String, dynamic>>(
        isExpanded: true,
        hint: Text(label),
        value: value,
        items: [for (final t in teams) DropdownMenuItem(value: t, child: Text(t['name'] as String))],
        onChanged: (v) => setState(() {
          set(v);
          aWonToss = null;
        }),
      );

  @override
  Widget build(BuildContext context) {
    final ok = a != null && b != null && a!['name'] != b!['name'];
    return Screen('নতুন ম্যাচ', children: [
      if (loading) const LinearProgressIndicator(),
      if (!loading && teams.length < 2) const Box(child: Text('আগে "দল" পেজে অন্তত দুটি দল যোগ করুন।')),
      pick('প্রথম দল', a, (v) => a = v),
      pick('দ্বিতীয় দল', b, (v) => b = v),
      DropdownButton<String?>(
        isExpanded: true,
        value: tournament,
        items: [
          const DropdownMenuItem<String?>(value: null, child: Text('টুর্নামেন্ট ছাড়া')),
          for (final t in tours) DropdownMenuItem<String?>(value: t['id'] as String, child: Text(t['name'] as String)),
        ],
        onChanged: (v) => setState(() => tournament = v),
      ),
      heading('ওভার'),
      Wrap(spacing: 8, children: [
        for (final o in [2, 5, 6, 8, 10, 15, 20, 50]) ChoiceChip(label: Text(bn(o)), selected: overs == o, onSelected: (_) => setState(() => overs = o)),
      ]),
      BigButton('কয়েন ছুড়ুন', Icons.monetization_on, ok && aWonToss == null ? () => setState(() => aWonToss = Random().nextBool()) : null),
      if (ok) TextButton(onPressed: () => setState(() => aWonToss = true), child: Text('মাঠে টস হয়েছে: ${a!['name']} জিতেছে')),
      if (ok) TextButton(onPressed: () => setState(() => aWonToss = false), child: Text('মাঠে টস হয়েছে: ${b!['name']} জিতেছে')),
      if (ok && aWonToss != null) ...[
        heading('টস জিতেছে ${(aWonToss! ? a! : b!)['name']}'),
        BigButton('আগে ব্যাটিং', Icons.sports_cricket, () => start(true)),
        BigButton('আগে বোলিং', Icons.sports_baseball, () => start(false)),
      ],
    ]);
  }
}

class Scoring extends StatefulWidget {
  final MatchData m;
  const Scoring(this.m, {super.key});
  @override
  State<Scoring> createState() => _ScoringState();
}

class _ScoringState extends State<Scoring> {
  MatchData get m => widget.m;
  String? bowler;
  bool synced = true, wheel = false, busy = false;

  Future<void> save() async {
    final ok = await saveMatch(m);
    if (mounted) setState(() => synced = ok);
  }

  Future<T?> choose<T>(String title, Map<String, T> options) => showDialog<T>(
        context: context,
        builder: (c) => SimpleDialog(title: Text(title), children: [
          for (final e in options.entries) SimpleDialogOption(onPressed: () => Navigator.pop(c, e.value), child: Text(e.key, style: const TextStyle(fontSize: 18))),
        ]),
      );

  Future<double?> direction() => showDialog<double>(
        context: context,
        builder: (c) => AlertDialog(
          title: const Text('শট কোন দিকে গেল?'),
          content: GestureDetector(
            onTapUp: (d) => Navigator.pop(c, atan2(d.localPosition.dy - 120, d.localPosition.dx - 120)),
            child: const SizedBox(width: 240, height: 240, child: CustomPaint(painter: Wheel([]))),
          ),
        ),
      );

  Future<void> ball(int type, int runs) async {
    if (busy) return;
    busy = true;
    try {
      var how = '';
      double? angle;
      final s = m.innings(m.no);
      final bowlers = m.players(1 - m.no);
      final last = m.log[m.no].isEmpty ? null : m.log[m.no].last.bowler;
      var who = s.newOver ? bowler : last;
      if (who == null || (!s.newOver && bowler != null)) who = bowler ?? who;
      if (who == null) {
        who = await choose('বোলার বেছে নিন', {for (final p in bowlers) if (p != last) p: p});
        if (who == null) return;
      }
      if (type == wide || type == noBall || type == bye || type == legBye) {
        final r = await choose(type == bye || type == legBye ? 'কত রান?' : 'অতিরিক্ত কত রান?', {
          for (final n in [0, 1, 2, 3, 4, 6])
            if (n > 0 || type == wide || type == noBall) bn(n): n,
        });
        if (r == null) return;
        runs = r;
      }
      if (type == wicket) {
        final h = await choose('কীভাবে আউট?', {
          for (final x in ['বোল্ড', 'ক্যাচ', 'এলবিডব্লিউ', 'স্টাম্পড', 'রান আউট', 'রান আউট (নন-স্ট্রাইকার)', 'হিট উইকেট']) x: x,
        });
        if (h == null) return;
        how = h;
      }
      if (wheel && runs > 0 && (type == run || type == noBall)) angle = await direction();
      if (!mounted) return;
      setState(() {
        m.log[m.no].add(Delivery(type, runs: runs, bowler: who!, how: how, angle: angle));
        bowler = null;
      });
      await save();
    } finally {
      busy = false;
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = m.innings(m.no);
    final done = m.over(m.no);
    final names = m.players(m.no);
    Widget key(String text, int type, int runs, [Color color = navy]) => FilledButton(
          style: FilledButton.styleFrom(padding: EdgeInsets.zero, backgroundColor: color, foregroundColor: color == gold ? navy : Colors.white),
          onPressed: done ? null : () => ball(type, runs),
          child: FittedBox(child: Text(text, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold))),
        );
    return Screen(
      m.team(m.no),
      head: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text(bn('${s.total}/${s.wickets}'), style: const TextStyle(fontSize: 48, fontWeight: FontWeight.bold)),
        Text('ওভার ${s.overText}'),
        Text(m.status, style: const TextStyle(color: gold)),
      ]),
      children: [
        if (!synced) BigButton('সার্ভারে যায়নি, ফোনে আছে। আবার পাঠান', Icons.cloud_off, save),
        Box(
          child: table([
            ['ব্যাটার', 'রান', 'বল'],
            for (final i in [s.striker, s.other])
              if (s.bats[i]?.out == null) ['${names[i]}${i == s.striker ? ' *' : ''}', bn(s.bats[i]?.runs ?? 0), bn(s.bats[i]?.balls ?? 0)],
          ]),
        ),
        Wrap(spacing: 8, runSpacing: 6, children: [for (final d in s.thisOver) Chip(label: Text(d.label))]),
        TextButton.icon(
          icon: const Icon(Icons.sports_baseball),
          label: Text('বোলার: ${bowler ?? (s.newOver ? 'বেছে নিন' : m.log[m.no].last.bowler)}'),
          onPressed: () async {
            final last = m.log[m.no].isEmpty ? null : m.log[m.no].last.bowler;
            final v = await choose('বোলার', {for (final p in m.players(1 - m.no)) if (!s.newOver || p != last) p: p});
            if (v != null && mounted) setState(() => bowler = v);
          },
        ),
        GridView.count(
          padding: EdgeInsets.zero,
          crossAxisCount: 4,
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          mainAxisSpacing: 8,
          crossAxisSpacing: 8,
          childAspectRatio: 1.5,
          children: [
            for (final r in [0, 1, 2, 3]) key(bn(r), run, r),
            key('৪', run, 4, green),
            key('৫', run, 5),
            key('৬', run, 6, gold),
            key('আউট', wicket, 0, red),
            key('ওয়াইড', wide, 0, teal),
            key('নো বল', noBall, 0, teal),
            key('বাই', bye, 0, teal),
            key('লেগ বাই', legBye, 0, teal),
          ],
        ),
        SwitchListTile(title: const Text('শটের দিক রাখুন (ওয়াগন হুইল)'), value: wheel, onChanged: (v) => setState(() => wheel = v)),
        TextButton.icon(
          onPressed: m.log[m.no].isEmpty
              ? null
              : () {
                  setState(() {
                    m.log[m.no].removeLast();
                    bowler = null;
                  });
                  save();
                },
          icon: const Icon(Icons.undo),
          label: const Text('শেষ বল বাতিল'),
        ),
        if (done && m.no == 0)
          BigButton('দ্বিতীয় ইনিংস শুরু', Icons.play_arrow, () {
            setState(() {
              m.no = 1;
              bowler = null;
            });
            save();
          }),
        BigButton('স্কোরকার্ড', Icons.table_chart, () => open(context, Scorecard(m, local: true))),
      ],
    );
  }
}

/// দর্শকের জন্য সার্ভার থেকে লাইভ আপডেট
class Scorecard extends StatefulWidget {
  final MatchData m;
  final bool local;
  const Scorecard(this.m, {super.key, this.local = false});
  @override
  State<Scorecard> createState() => _ScorecardState();
}

class _ScorecardState extends State<Scorecard> {
  late final Stream<List<Map<String, dynamic>>>? stream =
      widget.local || widget.m.finished ? null : db.from('matches').stream(primaryKey: ['id']).eq('id', widget.m.id);

  @override
  Widget build(BuildContext context) => StreamBuilder<List<Map<String, dynamic>>>(
        stream: stream,
        builder: (context, snap) {
          final rows = snap.data;
          final m = rows == null || rows.isEmpty ? widget.m : MatchData.fromRow(rows.first);
          return Screen('স্কোরকার্ড', head: Text(m.status), children: [
            if (snap.hasError) const Text('লাইভ আপডেট বন্ধ। ইন্টারনেট দেখুন।'),
            for (var n = 0; n <= m.no; n++) ...card(m, n),
          ]);
        },
      );

  List<Widget> card(MatchData m, int n) {
    final s = m.innings(n);
    final names = m.players(n);
    return [
      heading('${m.team(n)}  ${bn('${s.total}/${s.wickets}')} (${s.overText})'),
      Box(
        child: table([
          ['ব্যাটিং', 'রান', 'বল', '৪', '৬'],
          for (final e in s.bats.entries)
            ['${names[e.key]}${e.value.out == null ? '' : '\n${e.value.out}'}', bn(e.value.runs), bn(e.value.balls), bn(e.value.fours), bn(e.value.sixes)],
          ['অতিরিক্ত', bn(s.extras), '', '', ''],
        ]),
      ),
      Box(
        child: table([
          ['বোলিং', 'ওভার', 'রান', 'উই.'],
          for (final e in s.bowls.entries) [e.key, e.value.overs, bn(e.value.runs), bn(e.value.wickets)],
        ]),
      ),
      if (s.perOver.isNotEmpty)
        Box(
          child: Column(children: [
            const Text('ওভারপ্রতি রান'),
            SizedBox(
              height: 140,
              child: Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
                for (final r in s.perOver)
                  Expanded(
                    child: Column(mainAxisAlignment: MainAxisAlignment.end, children: [
                      FittedBox(child: Text(bn(r))),
                      Container(height: 100 * r / max(1, s.perOver.reduce(max)), margin: const EdgeInsets.symmetric(horizontal: 1), color: green),
                    ]),
                  ),
              ]),
            ),
          ]),
        ),
      if (s.shots.isNotEmpty)
        Box(
          child: Column(children: [
            const Text('ওয়াগন হুইল'),
            SizedBox(width: 240, height: 240, child: CustomPaint(painter: Wheel([for (final x in s.shots) (x.$2, x.$3)]))),
          ]),
        ),
    ];
  }
}

class Wheel extends CustomPainter {
  final List<(int, double)> shots;
  const Wheel(this.shots);
  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero);
    final r = size.width / 2;
    canvas.drawCircle(c, r, Paint()..color = const Color(0xFF5C9C6E));
    canvas.drawRect(Rect.fromCenter(center: c, width: 16, height: 48), Paint()..color = const Color(0xFFD9C08C));
    for (final s in shots) {
      final length = r * (s.$1 >= 4 ? 1 : .3 + s.$1 * .18);
      canvas.drawLine(
          c,
          c + Offset(cos(s.$2), sin(s.$2)) * length,
          Paint()
            ..strokeWidth = 2.5
            ..color = s.$1 == 6 ? gold : (s.$1 == 4 ? navy : Colors.white));
    }
  }

  @override
  bool shouldRepaint(covariant Wheel old) => true;
}
