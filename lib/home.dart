import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:supabase_flutter/supabase_flutter.dart';
import 'match.dart';
import 'play.dart';
import 'store.dart';
import 'ui.dart';

/// সার্ভার থেকে তালিকা আনা: লোডিং, ভুল ও আবার চেষ্টা
class Load<T> extends StatefulWidget {
  final Future<T> Function() load;
  final List<Widget> Function(BuildContext, T, VoidCallback) builder;
  const Load(this.load, this.builder, {super.key});
  @override
  State<Load<T>> createState() => _LoadState<T>();
}

class _LoadState<T> extends State<Load<T>> {
  late Future<T> future = widget.load();
  void reload() {
    if (mounted) {
      setState(() {
        future = widget.load();
      });
    }
  }

  @override
  Widget build(BuildContext context) => FutureBuilder<T>(
        future: future,
        builder: (c, s) {
          if (s.connectionState != ConnectionState.done) return const Center(child: Padding(padding: EdgeInsets.all(24), child: CircularProgressIndicator()));
          if (s.hasError) return BigButton('ডেটা আনা যায়নি। আবার চেষ্টা করুন', Icons.refresh, reload);
          return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            ...widget.builder(c, s.data as T, reload),
            TextButton.icon(onPressed: reload, icon: const Icon(Icons.refresh), label: const Text('রিফ্রেশ')),
          ]);
        },
      );
}

bool needLogin(BuildContext context) {
  if (uid != null) return false;
  open(context, const Login());
  return true;
}

Future<bool> guard(BuildContext context, Future<void> Function() action) async {
  try {
    await action();
    return true;
  } on AuthException catch (e) {
    if (context.mounted) toast(context, e.message);
  } catch (_) {
    if (context.mounted) toast(context, 'কাজটি হয়নি। ইন্টারনেট দেখে আবার চেষ্টা করুন।');
  }
  return false;
}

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

class Login extends StatefulWidget {
  const Login({super.key});
  @override
  State<Login> createState() => _LoginState();
}

class _LoginState extends State<Login> {
  final email = TextEditingController(), password = TextEditingController(), name = TextEditingController();
  bool signup = false, busy = false;

  Future<void> submit() async {
    setState(() => busy = true);
    final ok = await guard(context, () async {
      if (signup) {
        final r = await db.auth.signUp(email: email.text.trim(), password: password.text, data: {'name': name.text.trim()});
        if (r.session == null) throw const AuthException('ইমেইল যাচাই করে লগইন করুন');
      } else {
        await db.auth.signInWithPassword(email: email.text.trim(), password: password.text);
      }
    });
    if (!mounted) return;
    setState(() => busy = false);
    if (ok) Navigator.pushAndRemoveUntil(context, MaterialPageRoute(builder: (_) => const Shell()), (_) => false);
  }

  @override
  Widget build(BuildContext context) => Screen(signup ? 'নতুন অ্যাকাউন্ট' : 'লগইন', head: const Stadium(url: loginImage, height: 130), children: [
        if (signup) TextField(controller: name, decoration: const InputDecoration(labelText: 'নাম')),
        TextField(controller: email, keyboardType: TextInputType.emailAddress, decoration: const InputDecoration(labelText: 'ইমেইল')),
        TextField(controller: password, obscureText: true, decoration: const InputDecoration(labelText: 'পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)')),
        BigButton(signup ? 'অ্যাকাউন্ট খুলুন' : 'লগইন', Icons.login, busy ? null : submit),
        TextButton(onPressed: () => setState(() => signup = !signup), child: Text(signup ? 'আগের অ্যাকাউন্টে লগইন' : 'নতুন অ্যাকাউন্ট খুলুন')),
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
        body: const [Matches(), Teams(), Tournaments(), Community(), Profile()][tab],
        bottomNavigationBar: NavigationBar(
          selectedIndex: tab,
          onDestinationSelected: (i) => setState(() => tab = i),
          destinations: const [
            NavigationDestination(icon: Icon(Icons.sports_cricket), label: 'ম্যাচ'),
            NavigationDestination(icon: Icon(Icons.shield), label: 'দল'),
            NavigationDestination(icon: Icon(Icons.emoji_events), label: 'টুর্নামেন্ট'),
            NavigationDestination(icon: Icon(Icons.groups), label: 'কমিউনিটি'),
            NavigationDestination(icon: Icon(Icons.person), label: 'প্রোফাইল'),
          ],
        ),
      );
}

Widget matchCard(BuildContext context, MatchData m, VoidCallback reload) => Box(
      child: InkWell(
        onTap: () async {
          await Navigator.push(context, MaterialPageRoute(builder: (_) => m.owner == uid && !m.finished ? Scoring(m) : Scorecard(m)));
          reload();
        },
        child: Column(children: [
          for (var i = 0; i < 2; i++)
            Row(children: [
              Crest(m.team(i)),
              Expanded(child: Text(m.team(i), style: const TextStyle(fontWeight: FontWeight.bold))),
              Text(bn('${m.innings(i).total}/${m.innings(i).wickets}')),
            ]),
          Text(m.status, style: const TextStyle(color: green)),
        ]),
      ),
    );

class Matches extends StatelessWidget {
  const Matches({super.key});
  @override
  Widget build(BuildContext context) => Screen('ম্যাচ', children: [
        Load<List<MatchData>>(loadMatches, (c, list, reload) => [
              BigButton('নতুন ম্যাচ', Icons.add_circle, () async {
                if (needLogin(c)) return;
                await Navigator.push(c, MaterialPageRoute(builder: (_) => const NewMatch()));
                reload();
              }),
              if (list.isEmpty) const Box(child: Text('এখনো কোনো ম্যাচ নেই।')),
              for (final m in list) matchCard(c, m, reload),
            ]),
      ]);
}

class Teams extends StatelessWidget {
  const Teams({super.key});

  Future<void> edit(BuildContext context, Map? team, VoidCallback reload) async {
    if (needLogin(context)) return;
    final v = await ask(context, 'দল', ['দলের নাম', 'খেলোয়াড় (প্রতি লাইনে একজন, ব্যাটিং ক্রমে)'],
        initial: team == null ? null : [team['name'] as String, (team['players'] as List).join('\n')], lines: 11);
    if (v == null || !context.mounted) return;
    final players = v[1].split('\n').map((x) => x.trim()).where((x) => x.isNotEmpty).toList();
    if (v[0].isEmpty || players.length < 2 || players.length > 11 || players.toSet().length != players.length) {
      toast(context, 'দলের নাম আর ২ থেকে ১১ জন আলাদা খেলোয়াড় দিন');
      return;
    }
    await guard(context, () => db.from('teams').upsert({if (team != null) 'id': team['id'], 'name': v[0], 'players': players}));
    reload();
  }

  @override
  Widget build(BuildContext context) => Screen('আমার দল', children: [
        if (uid == null)
          BigButton('লগইন করুন', Icons.login, () => open(context, const Login()))
        else
          Load<List<Map<String, dynamic>>>(() => db.from('teams').select().eq('owner', uid!).order('name'), (c, list, reload) => [
                BigButton('দল যোগ করুন', Icons.group_add, () => edit(c, null, reload)),
                for (final t in list) person(t['name'] as String, '${bn((t['players'] as List).length)} জন খেলোয়াড়', onTap: () => edit(c, t, reload)),
              ]),
      ]);
}

class Tournaments extends StatelessWidget {
  const Tournaments({super.key});
  @override
  Widget build(BuildContext context) => Screen('টুর্নামেন্ট', children: [
        Load<List<Map<String, dynamic>>>(() => db.from('tournaments').select().order('created_at', ascending: false).limit(100), (c, list, reload) => [
              BigButton('টুর্নামেন্ট তৈরি', Icons.add, () async {
                if (needLogin(c)) return;
                final v = await ask(c, 'নতুন টুর্নামেন্ট', ['নাম']);
                if (v == null || v[0].isEmpty || !c.mounted) return;
                await guard(c, () => db.from('tournaments').insert({'name': v[0]}));
                reload();
              }),
              for (final t in list) person(t['name'] as String, 'পয়েন্ট টেবিল ও ম্যাচ', onTap: () => open(c, Points(t['id'] as String, t['name'] as String))),
            ]),
      ]);
}

class Points extends StatelessWidget {
  final String id, name;
  const Points(this.id, this.name, {super.key});
  @override
  Widget build(BuildContext context) => Screen(name, children: [
        Load<List<MatchData>>(() => loadMatches(tournament: id), (c, list, reload) => [
              Box(
                child: table([
                  ['দল', 'ম্যা', 'জ', 'হা', 'পয়েন্ট', 'NRR'],
                  for (final r in pointsTable(list)) [r.name, bn(r.played), bn(r.won), bn(r.lost), bn(r.points), bn(r.nrr.toStringAsFixed(2))],
                ]),
              ),
              for (final m in list) matchCard(c, m, reload),
            ]),
      ]);
}

class Community extends StatelessWidget {
  const Community({super.key});

  Future<List<Map<String, dynamic>>> posts() async {
    final blocked = prefs.getStringList('blocked') ?? [];
    final rows = await db.from('posts').select().order('created_at', ascending: false).limit(100);
    return rows.where((r) => !blocked.contains(r['owner'])).toList();
  }

  @override
  Widget build(BuildContext context) => Screen('কমিউনিটি', children: [
        Load<List<Map<String, dynamic>>>(posts, (c, list, reload) => [
              BigButton('পোস্ট দিন', Icons.edit, () async {
                if (needLogin(c)) return;
                final v = await ask(c, 'প্রতিপক্ষ, আম্পায়ার বা মাঠ', ['শিরোনাম', 'যোগাযোগ নম্বর (সবাই দেখবে)', 'বিস্তারিত'], lines: 4);
                if (v == null || v[0].isEmpty || !c.mounted) return;
                await guard(c, () => db.from('posts').insert({'kind': 'general', 'title': v[0], 'contact': v[1], 'body': v[2]}));
                reload();
              }),
              for (final p in list)
                Box(
                  child: ListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text(p['title'] as String),
                    subtitle: Text('${p['body']}\n${p['contact']}'),
                    trailing: PopupMenuButton<String>(
                      onSelected: (x) async {
                        if (x == 'block') {
                          await prefs.setStringList('blocked', [...?prefs.getStringList('blocked'), p['owner'] as String]);
                        } else {
                          if (needLogin(c)) return;
                          final ok = await guard(c, () => x == 'delete' ? db.from('posts').delete().eq('id', p['id'] as String) : db.from('reports').insert({'post_id': p['id']}));
                          if (ok && x == 'report' && c.mounted) toast(c, 'রিপোর্ট জমা হয়েছে');
                        }
                        reload();
                      },
                      itemBuilder: (_) => [
                        if (p['owner'] == uid)
                          const PopupMenuItem(value: 'delete', child: Text('মুছুন'))
                        else ...const [
                          PopupMenuItem(value: 'report', child: Text('রিপোর্ট করুন')),
                          PopupMenuItem(value: 'block', child: Text('এই ব্যবহারকারীকে ব্লক করুন')),
                        ],
                      ],
                    ),
                  ),
                ),
            ]),
      ]);
}

class Profile extends StatelessWidget {
  const Profile({super.key});

  Future<void> delete(BuildContext context) async {
    final yes = await showDialog<bool>(
      context: context,
      builder: (c) => AlertDialog(
        title: const Text('অ্যাকাউন্ট মুছবেন?'),
        content: const Text('আপনার দল, ম্যাচ ও পোস্ট স্থায়ীভাবে মুছে যাবে।'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c, false), child: const Text('বাতিল')),
          TextButton(onPressed: () => Navigator.pop(c, true), child: const Text('মুছুন', style: TextStyle(color: red))),
        ],
      ),
    );
    if (yes != true || !context.mounted) return;
    final ok = await guard(context, () async {
      await db.rpc('delete_account');
      await prefs.remove('pending');
      await db.auth.signOut(scope: SignOutScope.local);
    });
    if (ok && context.mounted) restart(context);
  }

  void restart(BuildContext context) => Navigator.pushAndRemoveUntil(context, MaterialPageRoute(builder: (_) => const Shell()), (_) => false);

  @override
  Widget build(BuildContext context) => Screen('প্রোফাইল', children: [
        if (uid == null)
          BigButton('লগইন বা অ্যাকাউন্ট খুলুন', Icons.login, () => open(context, const Login()))
        else
          person((db.auth.currentUser?.userMetadata?['name'] as String?)?.trim().isNotEmpty == true ? db.auth.currentUser!.userMetadata!['name'] as String : 'খেলোয়াড়', db.auth.currentUser?.email ?? ''),
        BigButton('লিডারবোর্ড ও খেলোয়াড়', Icons.leaderboard, () => open(context, const Leaderboard())),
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
        if (privacyUrl.isNotEmpty)
          person('প্রাইভেসি পলিসি', 'লিংক কপি করতে চাপুন', onTap: () {
            Clipboard.setData(const ClipboardData(text: privacyUrl));
            toast(context, 'লিংক কপি হয়েছে');
          }),
        if (uid != null) ...[
          BigButton('লগআউট', Icons.logout, () async {
            if (await guard(context, () => db.auth.signOut()) && context.mounted) restart(context);
          }),
          TextButton(onPressed: () => delete(context), child: const Text('অ্যাকাউন্ট মুছুন', style: TextStyle(color: red))),
        ],
      ]);
}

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
        Load<List<MatchData>>(loadMatches, (c, matches, reload) {
          final list = careers(matches)..sort((a, b) => bowling ? b.wickets - a.wickets : b.runs - a.runs);
          return [
            const Text('সাম্প্রতিক ২০০ ম্যাচের হিসাব'),
            for (final p in list.take(50))
              person(p.name, p.team, end: bn(bowling ? p.wickets : p.runs), onTap: () => showDialog<void>(
                    context: c,
                    builder: (_) => AlertDialog(
                      title: Text(p.name),
                      content: Text('ম্যাচ ${bn(p.matches)}\nরান ${bn(p.runs)}\nসর্বোচ্চ ${bn(p.best)}\nগড় ${p.average}\nস্ট্রাইক রেট ${p.strikeRate}\nউইকেট ${bn(p.wickets)}'),
                    ),
                  )),
          ];
        }),
      ]);
}
