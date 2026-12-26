import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'match.dart';
import 'play.dart';
import 'store.dart';
import 'ui.dart';

Future<List<String>?> ask(BuildContext context, String title, List<String> labels, {List<String>? initial, int lines = 1}) async {
  final fields = [for (var i = 0; i < labels.length; i++) TextEditingController(text: initial?[i] ?? '')];
  return showDialog<List<String>>(
    context: context,
    builder: (c) => AlertDialog(
      title: Text(title),
      content: SingleChildScrollView(
        child: Column(mainAxisSize: MainAxisSize.min, children: [
          for (var i = 0; i < labels.length; i++)
            TextField(controller: fields[i], minLines: 1, maxLines: i == labels.length - 1 ? lines : 1, decoration: InputDecoration(labelText: labels[i])),
        ]),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(c), child: const Text('বাতিল')),
        FilledButton(onPressed: () => Navigator.pop(c, [for (final f in fields) f.text.trim()]), child: const Text('সেভ')),
      ],
    ),
  );
}

class Splash extends StatelessWidget {
  const Splash({super.key});
  @override
  Widget build(BuildContext context) => Scaffold(
        backgroundColor: navy,
        body: SafeArea(
          child: LayoutBuilder(
            builder: (_, box) => SingleChildScrollView(
              child: Column(children: [
                SizedBox(height: box.maxHeight * .1),
                const Ball(150),
                const Text('মাঠস্কোর', style: TextStyle(color: Colors.white, fontSize: 48, fontWeight: FontWeight.bold)),
                const Text('পাড়ার ম্যাচেরও থাকুক পুরো স্কোরকার্ড', style: TextStyle(color: Colors.white)),
                Stadium(url: splashImage, height: box.maxHeight * .34),
                Padding(
                  padding: const EdgeInsets.all(24),
                  child: BigButton('শুরু করুন', Icons.sports_cricket, () => Navigator.pushReplacement(context, MaterialPageRoute(builder: (_) => const Shell()))),
                ),
              ]),
            ),
          ),
        ),
      );
}

class Shell extends StatefulWidget {
  const Shell({super.key});
  @override
  State<Shell> createState() => _ShellState();
}

class _ShellState extends State<Shell> {
  int tab = 0;
  @override
  Widget build(BuildContext context) => Scaffold(
        body: const [Matches(), Teams(), Tournaments(), Leaderboard(), Profile()][tab],
        bottomNavigationBar: NavigationBar(
          selectedIndex: tab,
          onDestinationSelected: (i) => setState(() => tab = i),
          destinations: const [
            NavigationDestination(icon: Icon(Icons.sports_cricket), label: 'ম্যাচ'),
            NavigationDestination(icon: Icon(Icons.shield), label: 'দল'),
            NavigationDestination(icon: Icon(Icons.emoji_events), label: 'টুর্নামেন্ট'),
            NavigationDestination(icon: Icon(Icons.leaderboard), label: 'পরিসংখ্যান'),
            NavigationDestination(icon: Icon(Icons.menu), label: 'আরও'),
          ],
        ),
      );
}


class Matches extends StatefulWidget {
  const Matches({super.key});
  @override
  State<Matches> createState() => _MatchesState();
}

class _MatchesState extends State<Matches> {
  void reload() {
    if (mounted) setState(() {});
  }

  Future<void> add() async {
    await Navigator.push(context, MaterialPageRoute(builder: (_) => const NewMatch()));
    reload();
  }

  @override
  Widget build(BuildContext context) {
    final all = loadMatches();
    List<Widget> page(Iterable<MatchData> list) => [
          if (list.isEmpty) const Box(child: Text('এখানে কোনো ম্যাচ নেই।')),
          for (final m in list) matchCard(context, m, reload),
        ];
    return Stack(children: [
      TabScreen('মাঠস্কোর', tabs: const ['চলছে', 'শেষ', 'সব'], pages: [
        page(all.where((m) => !m.finished)),
        page(all.where((m) => m.finished)),
        page(all),
      ]),
      Positioned(
        right: 16,
        bottom: 16,
        child: FloatingActionButton.extended(
          backgroundColor: bar,
          foregroundColor: Colors.white,
          onPressed: add,
          icon: const Icon(Icons.add),
          label: const Text('নতুন ম্যাচ'),
        ),
      ),
    ]);
  }
}

Widget matchCard(BuildContext context, MatchData m, VoidCallback reload) {
  Widget row(int i) {
    final s = m.innings(i);
    final batted = i <= m.no;
    final faded = m.winner != null && m.winner != m.team(i);
    final style = TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: faded ? Colors.grey : null);
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(children: [
        Crest(m.team(i), size: 26),
        const SizedBox(width: 8),
        Expanded(child: Text(m.team(i), overflow: TextOverflow.ellipsis, style: style)),
        if (batted) Text('${bn('${s.total}-${s.wickets}')} (${s.overText})', style: style),
      ]),
    );
  }

  final named = readList('tournaments').where((t) => t['id'] == m.tournament);
  return Box(
    child: InkWell(
      onTap: () async {
        await Navigator.push(context, MaterialPageRoute(builder: (_) => m.finished ? Scorecard(m) : Scoring(m)));
        reload();
      },
      onLongPress: () async {
        if (!await confirm(context, 'এই ম্যাচটি মুছবেন?')) return;
        await remove('matches', m.id);
        reload();
      },
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text('${named.isEmpty ? 'প্রীতি ম্যাচ' : named.first['name']}, ${bn(m.overs)} ওভার', style: const TextStyle(color: Colors.grey, fontSize: 12)),
        const SizedBox(height: 4),
        row(0),
        row(1),
        const SizedBox(height: 4),
        Text(m.status, style: TextStyle(color: m.finished ? const Color(0xFF1565C0) : red)),
      ]),
    ),
  );
}

class Teams extends StatefulWidget {
  const Teams({super.key});
  @override
  State<Teams> createState() => _TeamsState();
}

class _TeamsState extends State<Teams> {
  Future<void> edit(Map<String, dynamic>? team) async {
    final v = await ask(context, 'দল', ['দলের নাম', 'খেলোয়াড় (প্রতি লাইনে একজন, ব্যাটিং ক্রমে)'],
        initial: team == null ? null : [team['name'] as String, (team['players'] as List).join('\n')], lines: 11);
    if (v == null || !mounted) return;
    final players = v[1].split('\n').map((x) => x.trim()).where((x) => x.isNotEmpty).toList();
    if (v[0].isEmpty || players.length < 2 || players.length > 11 || players.toSet().length != players.length) {
      toast(context, 'দলের নাম আর ২ থেকে ১১ জন আলাদা খেলোয়াড় দিন');
      return;
    }
    await put('teams', {'id': team?['id'] ?? newId(), 'name': v[0], 'players': players});
    if (mounted) setState(() {});
  }

  @override
  Widget build(BuildContext context) => Screen('আমার দল', children: [
        BigButton('দল যোগ করুন', Icons.group_add, () => edit(null)),
        for (final t in readList('teams')) person(t['name'] as String, '${bn((t['players'] as List).length)} জন খেলোয়াড়', onTap: () => edit(t)),
      ]);
}

class Tournaments extends StatefulWidget {
  const Tournaments({super.key});
  @override
  State<Tournaments> createState() => _TournamentsState();
}

class _TournamentsState extends State<Tournaments> {
  @override
  Widget build(BuildContext context) => Screen('টুর্নামেন্ট', children: [
        BigButton('টুর্নামেন্ট তৈরি', Icons.add, () async {
          final v = await ask(context, 'নতুন টুর্নামেন্ট', ['নাম']);
          if (v == null || v[0].isEmpty) return;
          await put('tournaments', {'id': newId(), 'name': v[0]});
          if (mounted) setState(() {});
        }),
        for (final t in readList('tournaments')) person(t['name'] as String, 'পয়েন্ট টেবিল ও ম্যাচ', onTap: () => open(context, Points(t['id'] as String, t['name'] as String))),
      ]);
}

class Points extends StatefulWidget {
  final String id, name;
  const Points(this.id, this.name, {super.key});
  @override
  State<Points> createState() => _PointsState();
}

class _PointsState extends State<Points> {
  @override
  Widget build(BuildContext context) {
    final list = loadMatches(tournament: widget.id);
    return Screen(widget.name, children: [
      Box(
        child: table([
          ['দল', 'ম্যা', 'জ', 'হা', 'পয়েন্ট', 'NRR'],
          for (final r in pointsTable(list)) [r.name, bn(r.played), bn(r.won), bn(r.lost), bn(r.points), bn(r.nrr.toStringAsFixed(2))],
        ]),
      ),
      for (final m in list)
        matchCard(context, m, () {
          if (mounted) setState(() {});
        }),
    ]);
  }
}

class Profile extends StatelessWidget {
  const Profile({super.key});

  @override
  Widget build(BuildContext context) => Screen('আরও', children: [
        Box(
          child: ValueListenableBuilder<bool>(
            valueListenable: dark,
            builder: (_, d, __) => SwitchListTile(
              title: const Text('ডার্ক মোড'),
              value: d,
              onChanged: (v) {
                dark.value = v;
                prefs.setBool('dark', v);
              },
            ),
          ),
        ),
        BigButton('ব্যাকআপ কপি করুন', Icons.copy, () async {
          await Clipboard.setData(ClipboardData(text: backup()));
          if (context.mounted) toast(context, 'কপি হয়েছে। কোথাও পেস্ট করে রাখুন।');
        }),
        BigButton('ব্যাকআপ ফিরিয়ে আনুন', Icons.restore, () async {
          if (!await confirm(context, 'এখনকার সব ডেটা ব্যাকআপ দিয়ে বদলে যাবে। চালিয়ে যাবেন?')) return;
          final data = await Clipboard.getData('text/plain');
          final ok = await restore(data?.text ?? '');
          if (context.mounted) toast(context, ok ? 'ডেটা ফিরেছে' : 'ক্লিপবোর্ডে সঠিক ব্যাকআপ নেই');
        }),
      ]);
}

Future<bool> confirm(BuildContext context, String text) async =>
    await showDialog<bool>(
      context: context,
      builder: (c) => AlertDialog(content: Text(text), actions: [
        TextButton(onPressed: () => Navigator.pop(c, false), child: const Text('না')),
        TextButton(onPressed: () => Navigator.pop(c, true), child: const Text('হ্যাঁ')),
      ]),
    ) ==
    true;

class Leaderboard extends StatefulWidget {
  const Leaderboard({super.key});
  @override
  State<Leaderboard> createState() => _LeaderboardState();
}

class _LeaderboardState extends State<Leaderboard> {
  bool bowling = false;
  @override
  Widget build(BuildContext context) => Screen('লিডারবোর্ড', children: [
        Wrap(spacing: 8, children: [
          ChoiceChip(label: const Text('রান'), selected: !bowling, onSelected: (_) => setState(() => bowling = false)),
          ChoiceChip(label: const Text('উইকেট'), selected: bowling, onSelected: (_) => setState(() => bowling = true)),
        ]),
        Builder(builder: (c) {
          final list = careers(loadMatches())..sort((a, b) => bowling ? b.wickets - a.wickets : b.runs - a.runs);
          return Column(children: [
            for (final p in list.take(50))
              person(p.name, p.team, end: bn(bowling ? p.wickets : p.runs), onTap: () => open(c, PlayerPage(p.team, p.name))),
          ]);
        }),
      ]);
}
