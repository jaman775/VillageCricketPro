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
  final teams = readList('teams'), tours = readList('tournaments');
  Map<String, dynamic>? a, b;
  String? tournament;
  int overs = 10;
  bool? aWonToss;

  void start(bool bat) {
    final winner = aWonToss! ? a! : b!;
    final loser = aWonToss! ? b! : a!;
    final first = bat ? winner : loser, second = bat ? loser : winner;
    final m = MatchData(
      id: newId(),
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
      if (teams.length < 2) const Box(child: Text('আগে "দল" পেজে অন্তত দুটি দল যোগ করুন।')),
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
  bool wheel = false, busy = false;

  Future<void> save() => saveMatch(m);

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
        BigButton('স্কোরকার্ড', Icons.table_chart, () => open(context, Scorecard(m))),
      ],
    );
  }
}

class Scorecard extends StatelessWidget {
  final MatchData m;
  const Scorecard(this.m, {super.key});

  @override
  Widget build(BuildContext context) => TabScreen('${m.a} বনাম ${m.b}', tabs: const [
        'লাইভ',
        'বল বাই বল',
        'স্কোরকার্ড',
        'ওভার',
        'তথ্য',
      ], pages: [
        live(),
        [for (var n = m.no; n >= 0; n--) ...commentary(n)],
        [for (var n = 0; n <= m.no; n++) ...card(context, m, n)],
        [for (var n = m.no; n >= 0; n--) ...overs(n)],
        [
          Box(
            child: table([
              ['ম্যাচ', ''],
              ['ওভার', bn(m.overs)],
              ['প্রথম ব্যাটিং', m.a],
              ['দ্বিতীয় ব্যাটিং', m.b],
            ]),
          ),
          for (var i = 0; i < 2; i++) Box(child: Text('${m.team(i)}: ${m.players(i).join(', ')}')),
        ],
      ]);

  List<Widget> live() {
    final s = m.innings(m.no);
    final names = m.players(m.no);
    final rate = s.balls == 0 ? 0.0 : s.total * 6 / s.balls;
    return [
      Box(
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          if (m.no == 1) Text('${m.a}  ${bn('${m.innings(0).total}-${m.innings(0).wickets}')}', style: const TextStyle(color: Colors.grey, fontSize: 18)),
          Text('${m.team(m.no)}  ${bn('${s.total}-${s.wickets}')} (${s.overText})', style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold)),
          Text('রান রেট: ${bn(rate.toStringAsFixed(2))}'),
          Text(m.status, style: TextStyle(color: m.finished ? const Color(0xFF1565C0) : red)),
        ]),
      ),
      if (!m.finished)
        Box(
          child: table([
            ['ব্যাটার', 'রান', 'বল', '৪', '৬'],
            for (final i in [s.striker, s.other])
              if (s.bats[i] != null && s.bats[i]!.out == null)
                ['${names[i]}${i == s.striker ? ' *' : ''}', bn(s.bats[i]!.runs), bn(s.bats[i]!.balls), bn(s.bats[i]!.fours), bn(s.bats[i]!.sixes)],
          ]),
        ),
      if (s.thisOver.isNotEmpty) Box(child: Text('সাম্প্রতিক: ${s.thisOver.map((d) => d.label).join('  ')}')),
    ];
  }

  List<Widget> overs(int n) {
    final groups = <List<Delivery>>[];
    var legal = 6;
    for (final d in m.log[n]) {
      if (legal == 6) {
        groups.add([]);
        legal = 0;
      }
      groups.last.add(d);
      if (d.legal) legal++;
    }
    return [
      heading(m.team(n)),
      for (var i = groups.length - 1; i >= 0; i--)
        Box(
          child: Row(children: [
            SizedBox(width: 70, child: Text('ওভার ${bn(i + 1)}\n${bn(groups[i].fold<int>(0, (a, d) => a + d.total))} রান')),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(groups[i].last.bowler, style: const TextStyle(fontWeight: FontWeight.bold)),
                Text(groups[i].map((d) => d.label).join('  ')),
              ]),
            ),
          ]),
        ),
    ];
  }

  List<Widget> commentary(int n) {
    final s = m.innings(n);
    return [
      heading(m.team(n)),
      if (s.events.isEmpty) const Box(child: Text('এখনো কোনো বল হয়নি।')),
      for (final e in s.events.reversed) ballTile(m, n, e, '${e.d.bowler} থেকে ${m.players(n)[e.batter]}'),
    ];
  }

  List<Widget> card(BuildContext context, MatchData m, int n) {
    final s = m.innings(n);
    final names = m.players(n);
    return [
      heading('${m.team(n)}  ${bn('${s.total}/${s.wickets}')} (${s.overText})'),
      const Padding(padding: EdgeInsets.all(4), child: Text('প্রতিটি বল দেখতে খেলোয়াড়ের নামে চাপুন', style: TextStyle(color: Colors.grey))),
      Box(
        child: table([
          ['ব্যাটিং', 'রান', 'বল', '৪', '৬', 'SR'],
          for (final e in s.bats.entries)
            [
              '${names[e.key]}\n${e.value.out ?? 'অপরাজিত'}',
              bn(e.value.runs),
              bn(e.value.balls),
              bn(e.value.fours),
              bn(e.value.sixes),
              e.value.balls == 0 ? '-' : bn((e.value.runs * 100 / e.value.balls).round()),
            ],
        ], onTap: (row) => batterSheet(context, m, n, s.bats.keys.elementAt(row - 1))),
      ),
      Box(child: Text('অতিরিক্ত: ${bn(s.extras)}')),
      Box(
        child: table([
          ['বোলিং', 'ওভার', 'মেডেন', 'রান', 'উই.', 'ইকো.'],
          for (final e in s.bowls.entries)
            [
              e.key,
              e.value.overs,
              bn(maidens(s, e.key)),
              bn(e.value.runs),
              bn(e.value.wickets),
              e.value.balls == 0 ? '-' : bn((e.value.runs * 6 / e.value.balls).toStringAsFixed(1)),
            ],
        ], onTap: (row) => bowlerSheet(context, m, n, s.bowls.keys.elementAt(row - 1))),
      ),
      if (s.wickets > 0)
        Box(
          child: table([
            ['উইকেট পতন', 'স্কোর', 'ওভার'],
            for (final e in s.events)
              if (e.outBatter != null) [names[e.outBatter!], bn('${e.score}-${e.wickets}'), e.number],
          ]),
        ),
      Box(
        child: table([
          ['জুটি', 'রান', 'বল'],
          for (final p in partnerships(s)) ['${bn(p.$1)} নম্বর জুটি', bn(p.$2), bn(p.$3)],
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

Widget ballTile(MatchData m, int n, BallEvent e, String title) => Box(
      child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
        SizedBox(width: 44, child: Text(e.number, style: const TextStyle(fontWeight: FontWeight.bold))),
        CircleAvatar(
          radius: 17,
          backgroundColor: e.d.type == wicket ? red : (e.batRuns == 4 || e.batRuns == 6 ? bar : const Color(0xFFDDDDDD)),
          child: FittedBox(child: Text(e.d.label, style: TextStyle(color: e.d.type == wicket || e.batRuns == 4 || e.batRuns == 6 ? Colors.white : navy))),
        ),
        const SizedBox(width: 10),
        Expanded(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(title),
            Text(e.result, style: const TextStyle(fontWeight: FontWeight.bold)),
            if (e.outBatter != null) Text('আউট: ${m.players(n)[e.outBatter!]}'),
            Text('স্কোর ${bn('${e.score}-${e.wickets}')}', style: const TextStyle(color: Colors.grey, fontSize: 12)),
          ]),
        ),
      ]),
    );

void sheet(BuildContext context, List<Widget> children) => showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      builder: (_) => FractionallySizedBox(heightFactor: .85, child: ListView(padding: const EdgeInsets.all(10), children: children)),
    );

/// একজন ব্যাটারের খেলা প্রতিটি বল
void batterSheet(BuildContext context, MatchData m, int n, int index) {
  final s = m.innings(n);
  final bat = s.bats[index]!;
  final faced = s.events.where((e) => e.batter == index && e.d.type != wide).toList();
  sheet(context, [
    heading(m.players(n)[index]),
    BigButton('সব ম্যাচের রেকর্ড', Icons.history, () => open(context, PlayerPage(m.team(n), m.players(n)[index]))),
    Text('${bn(bat.runs)} রান, ${bn(bat.balls)} বল, ডট ${bn(faced.where((e) => e.batRuns == 0).length)}'),
    Text([for (final r in [1, 2, 3, 4, 5, 6]) '${bn(r)} রান: ${bn(faced.where((e) => e.batRuns == r).length)} বার'].join(', ')),
    Text(bat.out ?? 'অপরাজিত'),
    const SizedBox(height: 8),
    for (var i = 0; i < faced.length; i++) ballTile(m, n, faced[i], 'বল ${bn(i + 1)}, বোলার ${faced[i].d.bowler}'),
  ]);
}

/// একজন বোলারের প্রতিটি ওভার ও বল
void bowlerSheet(BuildContext context, MatchData m, int n, String name) {
  final s = m.innings(n);
  final overs = <int, List<BallEvent>>{};
  for (final e in s.events.where((e) => e.d.bowler == name)) {
    overs.putIfAbsent(e.over, () => []).add(e);
  }
  sheet(context, [
    heading(name),
    BigButton('সব ম্যাচের রেকর্ড', Icons.history, () => open(context, PlayerPage(m.team(1 - n), name))),
    for (final o in overs.entries) ...[
      heading('ওভার ${bn(o.key + 1)}: ${bn(o.value.fold<int>(0, (a, e) => a + bowlerRuns(e.d)))} রান, ${bn(o.value.where(credited).length)} উইকেট'),
      for (final e in o.value) ballTile(m, n, e, 'ব্যাটার ${m.players(n)[e.batter]}'),
    ],
  ]);
}

/// (জুটির ক্রম, রান, বৈধ বল)
List<(int, int, int)> partnerships(Innings s) {
  final list = <(int, int, int)>[];
  var runs = 0, balls = 0;
  for (final e in s.events) {
    runs += e.d.total;
    if (e.d.legal) balls++;
    if (e.outBatter != null) {
      list.add((list.length + 1, runs, balls));
      runs = 0;
      balls = 0;
    }
  }
  if (balls > 0 || runs > 0) list.add((list.length + 1, runs, balls));
  return list;
}

/// খেলোয়াড়ের পুরো ট্র্যাক রেকর্ড
class PlayerPage extends StatefulWidget {
  final String team, name;
  const PlayerPage(this.team, this.name, {super.key});
  @override
  State<PlayerPage> createState() => _PlayerPageState();
}

class _PlayerPageState extends State<PlayerPage> {
  Widget matchRow(PlayerMatch p, List<Widget> lines) => Box(
        child: InkWell(
          onTap: () async {
            await Navigator.push(context, MaterialPageRoute(builder: (_) => Scorecard(p.m)));
            if (mounted) setState(() {});
          },
          child: SizedBox(
            width: double.infinity,
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text('বনাম ${p.opponent}', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
              Text('${p.date}  ${p.m.status}', style: const TextStyle(color: Colors.grey, fontSize: 12)),
              ...lines,
            ]),
          ),
        ),
      );

  @override
  Widget build(BuildContext context) {
    final list = playerHistory(loadMatches(), widget.team, widget.name);
    final all = Summary(list);
    final opponents = {for (final p in list) p.opponent};
    return TabScreen(widget.name, tabs: const ['সারাংশ', 'ব্যাটিং', 'বোলিং', 'প্রতিপক্ষ'], pages: [
      [
        heading(widget.team),
        Box(
          child: table([
            ['ব্যাটিং', ''],
            ['ম্যাচ', bn(all.matches)],
            ['ইনিংস', bn(all.innings)],
            ['রান', bn(all.runs)],
            ['বল', bn(all.balls)],
            ['সর্বোচ্চ', bn(all.best)],
            ['গড়', all.average],
            ['স্ট্রাইক রেট', all.strikeRate],
            ['৪ / ৬', '${bn(all.fours)} / ${bn(all.sixes)}'],
          ]),
        ),
        Box(
          child: table([
            ['বোলিং', ''],
            ['ওভার', all.overs],
            ['রান দিয়েছেন', bn(all.given)],
            ['উইকেট', bn(all.wickets)],
            ['ইকোনমি', all.economy],
            ['গড়', all.bowlingAverage],
          ]),
        ),
      ],
      [
        if (list.every((p) => p.bat == null)) const Box(child: Text('এখনো ব্যাটিং করেননি।')),
        for (final p in list)
          if (p.bat != null)
            matchRow(p, [
              Text('${bn(p.bat!.runs)} রান (${bn(p.bat!.balls)} বল), ৪: ${bn(p.bat!.fours)}, ৬: ${bn(p.bat!.sixes)}'),
              Text(p.bat!.out ?? 'অপরাজিত'),
            ]),
      ],
      [
        if (list.every((p) => p.bowl == null)) const Box(child: Text('এখনো বোলিং করেননি।')),
        for (final p in list)
          if (p.bowl != null)
            matchRow(p, [
              Text('${p.bowl!.overs} ওভার, ${bn(p.bowl!.runs)} রান, ${bn(p.bowl!.wickets)} উইকেট'),
            ]),
      ],
      [
        if (opponents.isEmpty) const Box(child: Text('এখনো কোনো ম্যাচ নেই।')),
        for (final team in opponents) opponent(team, Summary(list.where((p) => p.opponent == team))),
      ],
    ]);
  }

  Widget opponent(String team, Summary s) => Box(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Text('বনাম $team (${bn(s.matches)} ম্যাচ)', style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
          Text('ব্যাটিং: ${bn(s.runs)} রান, ${bn(s.balls)} বল, গড় ${s.average}, স্ট্রাইক রেট ${s.strikeRate}'),
          Text('বোলিং: ${s.overs} ওভার, ${bn(s.given)} রান, ${bn(s.wickets)} উইকেট, ইকোনমি ${s.economy}'),
        ]),
      );
}
