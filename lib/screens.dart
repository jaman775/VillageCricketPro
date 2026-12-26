import 'dart:math';
import 'package:flutter/material.dart';
import 'main.dart';
import 'match.dart';
import 'ui.dart';

// ১. স্প্ল্যাশ
class Splash extends StatelessWidget {
  const Splash({super.key});
  @override
  Widget build(BuildContext context) => Scaffold(
        backgroundColor: navy,
        body: Container(
          decoration: const BoxDecoration(gradient: LinearGradient(colors: [navy, teal, Color(0xFF0B5C43)], begin: Alignment.topCenter, end: Alignment.bottomCenter)),
          child: SafeArea(
            child: LayoutBuilder(
              builder: (_, box) => SingleChildScrollView(
                child: Column(children: [
                  SizedBox(height: box.maxHeight * .08),
                  const Ball(150),
                  const SizedBox(height: 16),
                  const Text('মাঠস্কোর', style: TextStyle(color: Colors.white, fontSize: 50, fontWeight: FontWeight.bold)),
                  const Text('পাড়ার ম্যাচেরও থাকুক পুরো স্কোরকার্ড', style: TextStyle(color: Colors.white, fontSize: 17)),
                  Stadium(url: splashImage, height: box.maxHeight * .32),
                  Padding(
                    padding: const EdgeInsets.all(26),
                    child: FilledButton(
                      style: FilledButton.styleFrom(backgroundColor: gold, foregroundColor: navy, minimumSize: const Size.fromHeight(54)),
                      onPressed: () => Navigator.pushReplacement(context, MaterialPageRoute(builder: (_) => const Login())),
                      child: const Text('শুরু করুন', style: TextStyle(fontSize: 19)),
                    ),
                  ),
                ]),
              ),
            ),
          ),
        ),
      );
}

// ২. লগইন (ডেমো)
class Login extends StatelessWidget {
  const Login({super.key});
  @override
  Widget build(BuildContext context) => Screen('লগইন', head: const Stadium(url: loginImage, height: 160), children: [
        heading('আপনার মোবাইল নম্বর দিন'),
        const TextField(keyboardType: TextInputType.phone, decoration: InputDecoration(prefixText: '+৮৮০ ', prefixIcon: Icon(Icons.phone), border: OutlineInputBorder())),
        const SizedBox(height: 10),
        const Text('ডেমো সংস্করণ: কোনো কোড পাঠানো হয় না।'),
        BigButton('প্রবেশ করুন', Icons.login, () => Navigator.pushReplacement(context, MaterialPageRoute(builder: (_) => const Shell()))),
      ]);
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
        body: [const Home(), const Matches(), const Tournament(), const Community(), const Profile()][tab],
        bottomNavigationBar: NavigationBar(
          selectedIndex: tab,
          onDestinationSelected: (i) => setState(() => tab = i),
          destinations: const [
            NavigationDestination(icon: Icon(Icons.home_outlined), selectedIcon: Icon(Icons.home), label: 'হোম'),
            NavigationDestination(icon: Icon(Icons.sports_cricket), label: 'ম্যাচ'),
            NavigationDestination(icon: Icon(Icons.emoji_events_outlined), selectedIcon: Icon(Icons.emoji_events), label: 'টুর্নামেন্ট'),
            NavigationDestination(icon: Icon(Icons.groups_outlined), selectedIcon: Icon(Icons.groups), label: 'কমিউনিটি'),
            NavigationDestination(icon: Icon(Icons.person_outline), selectedIcon: Icon(Icons.person), label: 'প্রোফাইল'),
          ],
        ),
      );
}

class LiveCard extends StatelessWidget {
  const LiveCard({super.key});
  @override
  Widget build(BuildContext context) => Live((context, m) {
        Widget side(int i) {
          final s = m.innings(i);
          return Expanded(
            child: Column(children: [
              Crest(m.team(i), size: 56),
              Text(m.team(i), textAlign: TextAlign.center),
              Text(bn('${s.total}/${s.wickets}'), style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold)),
            ]),
          );
        }

        return GestureDetector(
          onTap: () => open(context, const Scoring()),
          child: Container(
            margin: const EdgeInsets.only(bottom: 12),
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(borderRadius: BorderRadius.circular(20), gradient: const LinearGradient(colors: [navy, Color(0xFF0F6B50)])),
            child: DefaultTextStyle.merge(
              style: const TextStyle(color: Colors.white),
              child: Column(children: [
                const Align(alignment: Alignment.centerLeft, child: Text('● চলতি ম্যাচ', style: TextStyle(color: gold))),
                Row(children: [side(0), const Text('VS', style: TextStyle(color: gold, fontSize: 22, fontWeight: FontWeight.bold)), side(1)]),
                const SizedBox(height: 8),
                LinearProgressIndicator(value: (m.innings(m.no).balls / (m.overs * 6)).clamp(0.0, 1.0), color: gold, backgroundColor: Colors.white24),
                const SizedBox(height: 8),
                Text(m.status),
              ]),
            ),
          ),
        );
      });
}

// ৩. হোম
class Home extends StatelessWidget {
  const Home({super.key});
  @override
  Widget build(BuildContext context) {
    Widget quick(IconData icon, String text, Widget page) => Expanded(
          child: Box(
            child: InkWell(
              onTap: () => open(context, page),
              child: Column(children: [Icon(icon, color: green, size: 28), FittedBox(child: Text(text))]),
            ),
          ),
        );
    return Screen('স্বাগতম, রাকিব', head: const Text('আজ খেলার দিন'), children: [
      const LiveCard(),
      Row(children: [
        quick(Icons.add_circle, 'নতুন ম্যাচ', const NewMatch()),
        quick(Icons.group_add, 'দল', const Squad('ঢাকা টাইগার্স')),
        quick(Icons.leaderboard, 'লিডারবোর্ড', const Leaderboard()),
        quick(Icons.settings, 'সেটিংস', const Settings()),
      ]),
      heading('আসন্ন ম্যাচ (নমুনা)'),
      person('টাইগার্স বনাম কিংস', '১ জানুয়ারি, সকাল ৮টা'),
    ]);
  }
}

// ৪. ম্যাচ তালিকা
class Matches extends StatelessWidget {
  const Matches({super.key});
  @override
  Widget build(BuildContext context) => Screen('ম্যাচ', children: [
        const LiveCard(),
        BigButton('স্কোরকার্ড', Icons.table_chart, () => open(context, const Scorecard())),
        BigButton('ম্যাচ বিশ্লেষণ', Icons.bar_chart, () => open(context, const Analysis())),
        BigButton('নতুন ম্যাচ', Icons.add, () => open(context, const NewMatch())),
        heading('শেষ হওয়া ম্যাচ (নমুনা)'),
        person('গুলশান ঈগলস', 'উত্তরা কিংসের বিপক্ষে ৫ উইকেটে জয়ী'),
      ]);
}

// ৫. নতুন ম্যাচ
class NewMatch extends StatefulWidget {
  const NewMatch({super.key});
  @override
  State<NewMatch> createState() => _NewMatchState();
}

class _NewMatchState extends State<NewMatch> {
  final a = TextEditingController(text: 'ঢাকা টাইগার্স');
  final b = TextEditingController(text: 'মিরপুর ওয়ারিয়র্স');
  int overs = 5;

  @override
  void dispose() {
    a.dispose();
    b.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Screen('নতুন ম্যাচ', children: [
        TextField(controller: a, decoration: const InputDecoration(labelText: 'প্রথম দল', prefixIcon: Icon(Icons.shield), border: OutlineInputBorder())),
        const SizedBox(height: 12),
        TextField(controller: b, decoration: const InputDecoration(labelText: 'দ্বিতীয় দল', prefixIcon: Icon(Icons.shield_outlined), border: OutlineInputBorder())),
        heading('ওভার'),
        Wrap(spacing: 8, children: [
          for (final o in [2, 5, 10, 20]) ChoiceChip(label: Text(bn(o)), selected: overs == o, onSelected: (_) => setState(() => overs = o)),
        ]),
        BigButton('টস করুন', Icons.monetization_on, () {
          final x = a.text.trim(), y = b.text.trim();
          if (x.isEmpty || y.isEmpty || x == y) {
            toast(context, 'দুটি আলাদা দলের নাম দিন');
            return;
          }
          open(context, Toss(x, y, overs));
        }),
      ]);
}

// ৬. দল
class Squad extends StatelessWidget {
  final String team;
  const Squad(this.team, {super.key});
  @override
  Widget build(BuildContext context) => Screen(team, children: [
        for (var i = 0; i < 11; i++) person(squad(team)[i], i == 0 ? 'অধিনায়ক' : 'খেলোয়াড়', onTap: () => open(context, Profile(name: squad(team)[i]))),
      ]);
}

// ৭. টস
class Toss extends StatefulWidget {
  final String a, b;
  final int overs;
  const Toss(this.a, this.b, this.overs, {super.key});
  @override
  State<Toss> createState() => _TossState();
}

class _TossState extends State<Toss> {
  int? winner;
  double turns = 0;

  void start(bool bat) {
    final w = winner == 0 ? widget.a : widget.b;
    final l = winner == 0 ? widget.b : widget.a;
    current.value = newMatch(bat ? w : l, bat ? l : w, widget.overs);
    Navigator.pushReplacement(context, MaterialPageRoute(builder: (_) => const Scoring()));
  }

  @override
  Widget build(BuildContext context) => Screen('টস', children: [
        const SizedBox(height: 20),
        Center(
          child: AnimatedRotation(
            turns: turns,
            duration: const Duration(milliseconds: 900),
            curve: Curves.easeOut,
            child: Container(
              width: 160,
              height: 160,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                border: Border.all(color: Colors.white, width: 6),
                gradient: const RadialGradient(center: Alignment(-.3, -.4), colors: [Color(0xFFFFF0A8), Color(0xFFF2B431), Color(0xFFA86B00)]),
                boxShadow: const [BoxShadow(color: Color(0x66A86B00), blurRadius: 24, offset: Offset(0, 10))],
              ),
              child: const Icon(Icons.sports_cricket, size: 70, color: navy),
            ),
          ),
        ),
        const SizedBox(height: 20),
        BigButton('কয়েন ছুড়ুন', Icons.refresh, winner != null ? null : () => setState(() {
          turns += 4;
          winner = randomSide();
        })),
        if (winner != null) ...[
          Center(child: heading('টস জিতেছে ${winner == 0 ? widget.a : widget.b}')),
          BigButton('আগে ব্যাটিং', Icons.sports_cricket, () => start(true)),
          BigButton('আগে বোলিং', Icons.sports_baseball, () => start(false)),
        ],
      ]);
}

// ৮. লাইভ স্কোরিং
class Scoring extends StatelessWidget {
  const Scoring({super.key});
  @override
  Widget build(BuildContext context) => Live((context, m) {
        final s = m.innings(m.no);
        final over = m.inningsOver;
        final names = squad(m.team(m.no));
        Widget key(String text, Delivery d, [Color color = navy]) => FilledButton(
              style: FilledButton.styleFrom(backgroundColor: color, foregroundColor: color == gold ? navy : Colors.white, shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16))),
              onPressed: over ? null : () => m.add(d),
              child: FittedBox(child: Text(text, style: const TextStyle(fontSize: 23, fontWeight: FontWeight.bold))),
            );
        return Screen(
          m.team(m.no),
          head: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(bn('${s.total}/${s.wickets}'), style: const TextStyle(fontSize: 52, fontWeight: FontWeight.bold)),
            Text('ওভার ${s.overText}'),
            Text(m.status, style: const TextStyle(color: gold)),
          ]),
          children: [
            Box(
              child: table([
                ['ব্যাটার', 'রান', 'বল'],
                for (final i in [s.striker, s.other])
                  ['${names[i]}${i == s.striker ? ' *' : ''}', bn(s.runs[i]), bn(s.faced[i])],
              ]),
            ),
            Wrap(spacing: 6, runSpacing: 6, children: [
              for (final x in s.thisOver)
                CircleAvatar(backgroundColor: x == 'W' ? red : (x == '৪' || x == '৬' ? gold : Colors.white), child: Text(x, style: const TextStyle(color: navy))),
            ]),
            const SizedBox(height: 10),
            GridView.count(
              padding: EdgeInsets.zero,
              crossAxisCount: 3,
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              mainAxisSpacing: 8,
              crossAxisSpacing: 8,
              childAspectRatio: 1.9,
              children: [
                for (final r in [0, 1, 2, 3]) key(bn(r), Delivery(Kind.run, r)),
                key('৪', const Delivery(Kind.run, 4), green),
                key('৬', const Delivery(Kind.run, 6), gold),
                key('আউট', const Delivery(Kind.wicket), red),
                key('ওয়াইড', const Delivery(Kind.wide), teal),
                key('নো বল', const Delivery(Kind.noBall), teal),
              ],
            ),
            TextButton.icon(onPressed: m.log[m.no].isEmpty ? null : m.undo, icon: const Icon(Icons.undo), label: const Text('শেষ বল বাতিল')),
            if (over && m.no == 0) BigButton('দ্বিতীয় ইনিংস শুরু', Icons.play_arrow, m.nextInnings),
            BigButton('স্কোরকার্ড', Icons.table_chart, () => open(context, const Scorecard())),
          ],
        );
      });
}

// ৯. স্কোরকার্ড
class Scorecard extends StatelessWidget {
  const Scorecard({super.key});
  @override
  Widget build(BuildContext context) => Live((context, m) => Screen('স্কোরকার্ড', children: [
        for (var n = 0; n <= m.no; n++) ...card(m, n),
      ]));

  List<Widget> card(MatchData m, int n) {
    final s = m.innings(n);
    final bats = squad(m.team(n));
    final bowls = squad(m.team(1 - n));
    final extras = s.total - s.runs.fold<int>(0, (a, b) => a + b);
    return [
      heading('${m.team(n)}  ${bn('${s.total}/${s.wickets}')} (${s.overText})'),
      Box(
        child: table([
          ['ব্যাটিং', 'রান', 'বল'],
          for (var i = 0; i < 11; i++)
            if (s.faced[i] > 0) ['${bats[i]}${s.out[i] ? ' (আউট)' : ''}', bn(s.runs[i]), bn(s.faced[i])],
          ['অতিরিক্ত', bn(extras), ''],
        ]),
      ),
      Box(
        child: table([
          ['বোলিং', 'ওভার', 'রান', 'উই.'],
          for (var i = 0; i < 4; i++)
            if (s.bowlBalls[i] > 0 || s.bowlRuns[i] > 0)
              [bowls[10 - i], bn('${s.bowlBalls[i] ~/ 6}.${s.bowlBalls[i] % 6}'), bn(s.bowlRuns[i]), bn(s.bowlWickets[i])],
        ]),
      ),
    ];
  }
}

// ১০. বিশ্লেষণ
class Analysis extends StatelessWidget {
  const Analysis({super.key});
  @override
  Widget build(BuildContext context) => Live((context, m) => Screen('ম্যাচ বিশ্লেষণ', children: [
        for (var n = 0; n <= m.no; n++) ...[
          heading('${m.team(n)}: ওভারপ্রতি রান'),
          Box(child: chart(m.innings(n).perOver)),
        ],
      ]));

  Widget chart(List<int> runs) {
    if (runs.isEmpty) return const Text('প্রথম বল হলে চার্ট দেখা যাবে।');
    final top = max(1, runs.reduce(max));
    return SizedBox(
      height: 180,
      child: Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
        for (final r in runs)
          Expanded(
            child: Column(mainAxisAlignment: MainAxisAlignment.end, children: [
              FittedBox(child: Text(bn(r))),
              Container(
                height: 140 * r / top,
                margin: const EdgeInsets.symmetric(horizontal: 1),
                decoration: const BoxDecoration(gradient: LinearGradient(colors: [gold, green], begin: Alignment.topCenter, end: Alignment.bottomCenter)),
              ),
            ]),
          ),
      ]),
    );
  }
}

// ১১. প্রোফাইল (নমুনা পরিসংখ্যান)
class Profile extends StatelessWidget {
  final String name;
  const Profile({super.key, this.name = 'রাকিব'});
  @override
  Widget build(BuildContext context) => Screen('খেলোয়াড় প্রোফাইল', children: [
        person(name, 'পরিসংখ্যানগুলো নমুনা'),
        GridView.count(
          padding: EdgeInsets.zero,
          crossAxisCount: 2,
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          childAspectRatio: 1.7,
          children: [
            for (final x in const [['ম্যাচ', '৪২'], ['রান', '১২৪০'], ['গড়', '৩৪.৪'], ['স্ট্রাইক রেট', '১৩২.৫']])
              Box(child: Column(children: [Text(x[0]), Expanded(child: FittedBox(child: Text(x[1])))])),
          ],
        ),
        BigButton('সেটিংস', Icons.settings, () => open(context, const Settings())),
      ]);
}

// ১২. টুর্নামেন্ট
class Tournament extends StatelessWidget {
  const Tournament({super.key});
  @override
  Widget build(BuildContext context) => Screen('বিজয় কাপ (নমুনা)', children: [
        Box(
          child: table(const [
            ['দল', 'ম্যা', 'জ', 'হা', 'পয়েন্ট'],
            ['ঢাকা টাইগার্স', '৪', '৩', '১', '৬'],
            ['গুলশান ঈগলস', '৪', '৩', '১', '৬'],
            ['মিরপুর ওয়ারিয়র্স', '৪', '২', '২', '৪'],
            ['উত্তরা কিংস', '৪', '০', '৪', '০'],
          ]),
        ),
        BigButton('লিডারবোর্ড', Icons.leaderboard, () => open(context, const Leaderboard())),
      ]);
}

// ১৩. লিডারবোর্ড
class Leaderboard extends StatelessWidget {
  const Leaderboard({super.key});
  @override
  Widget build(BuildContext context) {
    Widget step(String rank, String name, String runs, double h, Color c) => Expanded(
          child: Column(children: [
            CircleAvatar(backgroundColor: gold, child: Text(name.characters.first, style: const TextStyle(color: navy))),
            Text(name, style: const TextStyle(fontWeight: FontWeight.bold)),
            Text('$runs রান'),
            Container(
              height: h,
              margin: const EdgeInsets.symmetric(horizontal: 4),
              alignment: Alignment.center,
              decoration: BoxDecoration(color: c, borderRadius: const BorderRadius.vertical(top: Radius.circular(14))),
              child: Text(rank, style: const TextStyle(color: Colors.white, fontSize: 30, fontWeight: FontWeight.bold)),
            ),
          ]),
        );
    return Screen('লিডারবোর্ড (নমুনা)', children: [
      Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
        step('২', 'রাকিব', '১৯৮', 90, const Color(0xFF8FA6BC)),
        step('১', 'সাব্বির', '২১৪', 130, const Color(0xFFEDAA1C)),
        step('৩', 'ফয়সাল', '১৬৫', 65, const Color(0xFFB9733F)),
      ]),
      const SizedBox(height: 12),
      person('ইমরান', 'ঢাকা টাইগার্স', end: '১৪২'),
      person('আরিফ', 'মিরপুর ওয়ারিয়র্স', end: '১২০'),
    ]);
  }
}

// ১৪. কমিউনিটি
class Community extends StatelessWidget {
  const Community({super.key});
  @override
  Widget build(BuildContext context) {
    void demo() => toast(context, 'ডেমো: অনলাইন সার্ভার যুক্ত হলে কাজ করবে');
    return Screen('কমিউনিটি', children: [
      person('প্রতিপক্ষ চাই', 'বনানী স্টার্স, শুক্রবার সকাল', onTap: demo),
      person('আম্পায়ার', 'করিম উদ্দিন, মিরপুর', onTap: demo),
      person('বসিলা মাঠ', 'ঘণ্টা ভিত্তিক বুকিং', onTap: demo),
    ]);
  }
}

// ১৫. সেটিংস
class Settings extends StatelessWidget {
  const Settings({super.key});
  @override
  Widget build(BuildContext context) => Screen('সেটিংস', children: [
        Box(
          child: ValueListenableBuilder<bool>(
            valueListenable: dark,
            builder: (_, d, __) => SwitchListTile(title: const Text('ডার্ক মোড'), value: d, onChanged: (v) => dark.value = v),
          ),
        ),
        person('ভাষা', 'বাংলা'),
      ]);
}
