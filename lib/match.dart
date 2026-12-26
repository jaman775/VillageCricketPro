const run = 0, wide = 1, noBall = 2, bye = 3, legBye = 4, wicket = 5;

String bn(Object v) {
  const d = '০১২৩৪৫৬৭৮৯';
  return v.toString().replaceAllMapped(RegExp(r'[0-9]'), (m) => d[int.parse(m[0]!)]);
}

class Delivery {
  final int type, runs;
  final String bowler, how;
  final double? angle;
  const Delivery(this.type, {this.runs = 0, this.bowler = '', this.how = '', this.angle});
  bool get legal => type != wide && type != noBall;
  int get total => runs + (legal ? 0 : 1);
  String get label => switch (type) {
        wide => 'Wd${runs > 0 ? '+${bn(runs)}' : ''}',
        noBall => 'Nb${runs > 0 ? '+${bn(runs)}' : ''}',
        bye => 'B${bn(runs)}',
        legBye => 'Lb${bn(runs)}',
        wicket => 'W',
        _ => bn(runs),
      };
  Map<String, dynamic> toJson() => {'t': type, 'r': runs, 'b': bowler, 'h': how, if (angle != null) 'a': angle};
  factory Delivery.fromJson(Map j) => Delivery(j['t'] as int,
      runs: j['r'] as int, bowler: j['b'] as String, how: (j['h'] ?? '') as String, angle: (j['a'] as num?)?.toDouble());
}

class Bat {
  int runs = 0, balls = 0, fours = 0, sixes = 0;
  String? out;
}

class Bowl {
  int balls = 0, runs = 0, wickets = 0;
  String get overs => bn('${balls ~/ 6}.${balls % 6}');
}

/// একটি বলের পুরো তথ্য
class BallEvent {
  final int over, ball, batter, score, wickets;
  final int? outBatter;
  final Delivery d;
  const BallEvent(this.over, this.ball, this.batter, this.score, this.wickets, this.outBatter, this.d);
  String get number => bn('$over.$ball');

  /// ব্যাট থেকে আসা রান
  int get batRuns => d.type == run || d.type == noBall ? d.runs : 0;

  String get result => switch (d.type) {
        wicket => 'আউট, ${d.how}',
        wide => 'ওয়াইড, ${bn(d.total)} রান',
        noBall => 'নো বল, ${bn(d.total)} রান',
        bye => 'বাই ${bn(d.runs)} রান',
        legBye => 'লেগ বাই ${bn(d.runs)} রান',
        _ => d.runs == 4 ? 'চার' : (d.runs == 6 ? 'ছক্কা' : (d.runs == 0 ? 'কোনো রান নেই' : '${bn(d.runs)} রান')),
      };
}

class Innings {
  final List<String> players;
  int total = 0, wickets = 0, balls = 0, extras = 0;
  int striker = 0, other = 1;
  final bats = <int, Bat>{};
  final bowls = <String, Bowl>{};
  final perOver = <int>[];
  final shots = <(int, int, double)>[]; // ব্যাটার, রান, কোণ
  List<Delivery> thisOver = [];
  final events = <BallEvent>[];

  Innings(List<Delivery> log, this.players) {
    var next = 2;
    var legal = 0;
    bats[0] = Bat();
    bats[1] = Bat();
    for (final d in log) {
      if (legal == 6) {
        thisOver = [];
        legal = 0;
      }
      final over = balls ~/ 6;
      while (perOver.length <= over) {
        perOver.add(0);
      }
      thisOver.add(d);
      total += d.total;
      perOver[over] += d.total;
      final batter = striker;
      final ballNo = legal + 1;
      int? outBatter;
      final bat = bats[striker]!;
      final bowl = bowls.putIfAbsent(d.bowler, Bowl.new);
      final offBat = d.type == run || d.type == noBall;
      if (offBat) {
        bat.runs += d.runs;
        if (d.runs == 4) bat.fours++;
        if (d.runs == 6) bat.sixes++;
        if (d.angle != null) shots.add((striker, d.runs, d.angle!));
      }
      extras += d.total - (offBat ? d.runs : 0);
      if (d.type != bye && d.type != legBye) bowl.runs += d.total;
      if (d.type != wide) bat.balls++;
      if (d.legal) {
        balls++;
        legal++;
        bowl.balls++;
      }
      if (d.type == wicket) {
        wickets++;
        final nonStriker = d.how == 'রান আউট (নন-স্ট্রাইকার)';
        final gone = nonStriker ? other : striker;
        bats[gone]!.out = d.how;
        outBatter = gone;
        if (!d.how.startsWith('রান আউট')) bowl.wickets++;
        if (next < players.length) {
          if (nonStriker) {
            other = next;
          } else {
            striker = next;
          }
          bats[next++] = Bat();
        }
      } else if (d.runs.isOdd) {
        _swap();
      }
      events.add(BallEvent(over, ballNo, batter, total, wickets, outBatter, d));
      if (d.legal && balls % 6 == 0) _swap();
    }
  }

  void _swap() {
    final t = striker;
    striker = other;
    other = t;
  }

  bool get newOver => balls % 6 == 0 && (thisOver.isEmpty || thisOver.where((d) => d.legal).length == 6);
  String get overText => bn('${balls ~/ 6}.${balls % 6}');
}

class MatchData {
  final String id, a, b;
  final List<String> playersA, playersB;
  final int overs;
  String? tournament;
  String owner;
  int no = 0;
  final List<List<Delivery>> log;

  MatchData({required this.id, required this.a, required this.b, required this.playersA, required this.playersB, required this.overs, this.tournament, this.owner = '', List<List<Delivery>>? log})
      : log = log ?? [[], []];

  String team(int i) => i == 0 ? a : b;
  List<String> players(int i) => i == 0 ? playersA : playersB;
  Innings innings(int i) => Innings(log[i], players(i));
  int get target => innings(0).total + 1;

  bool allOut(Innings s) => s.wickets >= s.players.length - 1;

  bool over(int i) {
    final s = innings(i);
    return (i == 1 && s.total >= target) || allOut(s) || s.balls >= overs * 6;
  }

  bool get finished => no == 1 && over(1);

  /// null = টাই বা খেলা শেষ হয়নি
  String? get winner {
    if (!finished) return null;
    final t = innings(1).total;
    if (t >= target) return b;
    return t == target - 1 ? null : a;
  }

  String get status {
    final s = innings(no);
    if (no == 0) return over(0) ? 'ইনিংস শেষ। লক্ষ্য ${bn(target)}' : 'প্রথম ইনিংস, ${bn(overs)} ওভার';
    if (!finished) return '${bn(overs * 6 - s.balls)} বলে দরকার ${bn(target - s.total)} রান';
    if (winner == null) return 'ম্যাচ টাই';
    if (winner == b) return '$b ${bn(players(1).length - 1 - s.wickets)} উইকেটে জয়ী';
    return '$a ${bn(target - 1 - s.total)} রানে জয়ী';
  }

  Map<String, dynamic> toJson() => {
        'a': a,
        'b': b,
        'pa': playersA,
        'pb': playersB,
        'overs': overs,
        'no': no,
        'log': [for (final l in log) [for (final d in l) d.toJson()]],
      };

  factory MatchData.fromRow(Map row) {
    final j = row['data'] as Map;
    return MatchData(
      id: row['id'] as String,
      owner: (row['owner'] ?? '') as String,
      tournament: row['tournament_id'] as String?,
      a: j['a'] as String,
      b: j['b'] as String,
      playersA: List<String>.from(j['pa'] as List),
      playersB: List<String>.from(j['pb'] as List),
      overs: j['overs'] as int,
      log: [for (final l in j['log'] as List) [for (final d in l as List) Delivery.fromJson(d as Map)]],
    )..no = j['no'] as int;
  }
}

class TeamRow {
  final String name;
  int played = 0, won = 0, lost = 0, points = 0, scored = 0, faced = 0, given = 0, bowled = 0;
  TeamRow(this.name);
  double get nrr => (faced == 0 ? 0 : scored * 6 / faced) - (bowled == 0 ? 0 : given * 6 / bowled);
}

List<TeamRow> pointsTable(List<MatchData> matches) {
  final rows = <String, TeamRow>{};
  for (final m in matches.where((m) => m.finished)) {
    for (var i = 0; i < 2; i++) {
      final row = rows.putIfAbsent(m.team(i), () => TeamRow(m.team(i)));
      final mine = m.innings(i), theirs = m.innings(1 - i);
      row.played++;
      if (m.winner == null) {
        row.points++;
      } else if (m.winner == m.team(i)) {
        row.won++;
        row.points += 2;
      } else {
        row.lost++;
      }
      row.scored += mine.total;
      row.faced += m.allOut(mine) ? m.overs * 6 : mine.balls;
      row.given += theirs.total;
      row.bowled += m.allOut(theirs) ? m.overs * 6 : theirs.balls;
    }
  }
  return rows.values.toList()..sort((x, y) => x.points != y.points ? y.points - x.points : y.nrr.compareTo(x.nrr));
}

class Career {
  final String name, team;
  int matches = 0, runs = 0, balls = 0, outs = 0, best = 0, wickets = 0;
  Career(this.name, this.team);
  String get average => outs == 0 ? '-' : bn((runs / outs).toStringAsFixed(1));
  String get strikeRate => balls == 0 ? '-' : bn((runs * 100 / balls).toStringAsFixed(1));
}

List<Career> careers(List<MatchData> matches) {
  final all = <String, Career>{};
  for (final m in matches) {
    Career get(int i, String name) => all.putIfAbsent('${m.team(i)}|$name', () => Career(name, m.team(i)));
    for (var i = 0; i < 2; i++) {
      for (final p in m.players(i)) {
        get(i, p).matches++;
      }
    }
    for (var i = 0; i <= m.no; i++) {
      final s = m.innings(i);
      if (s.balls == 0 && s.total == 0) continue;
      s.bats.forEach((index, bat) {
        final c = get(i, m.players(i)[index]);
        c.runs += bat.runs;
        c.balls += bat.balls;
        if (bat.out != null) c.outs++;
        if (bat.runs > c.best) c.best = bat.runs;
      });
      s.bowls.forEach((name, bowl) => get(1 - i, name).wickets += bowl.wickets);
    }
  }
  return all.values.toList();
}

/// বোলারের খাতায় যে রান যায় (বাই ও লেগ বাই বাদ)
int bowlerRuns(Delivery d) => d.type == bye || d.type == legBye ? 0 : d.total;

bool credited(BallEvent e) => e.d.type == wicket && !e.d.how.startsWith('রান আউট');

/// একই বোলারের ৬টি বৈধ বলের ওভার, কোনো রান ছাড়া
int maidens(Innings s, String bowler) {
  final overs = <int, List<BallEvent>>{};
  for (final e in s.events) {
    overs.putIfAbsent(e.over, () => []).add(e);
  }
  return overs.values
      .where((o) => o.where((e) => e.d.legal).length == 6 && o.every((e) => e.d.bowler == bowler && bowlerRuns(e.d) == 0))
      .length;
}

/// এক ম্যাচে একজন খেলোয়াড়ের ব্যাটিং ও বোলিং
class PlayerMatch {
  final MatchData m;
  final int side;
  final Bat? bat;
  final Bowl? bowl;
  PlayerMatch(this.m, this.side, this.bat, this.bowl);
  String get opponent => m.team(1 - side);

  /// ম্যাচের id তৈরির সময় থেকে তারিখ
  String get date {
    final t = int.tryParse(m.id);
    if (t == null || t < 1000000000000000) return '';
    final d = DateTime.fromMicrosecondsSinceEpoch(t);
    return bn('${d.day}/${d.month}/${d.year}');
  }
}

List<PlayerMatch> playerHistory(List<MatchData> matches, String team, String name) {
  final list = <PlayerMatch>[];
  for (final m in matches) {
    for (var side = 0; side < 2; side++) {
      if (m.team(side) != team) continue;
      final index = m.players(side).indexOf(name);
      if (index < 0) continue;
      Bat? bat;
      if (side <= m.no && m.log[side].isNotEmpty) bat = m.innings(side).bats[index];
      Bowl? bowl;
      if (1 - side <= m.no) bowl = m.innings(1 - side).bowls[name];
      list.add(PlayerMatch(m, side, bat, bowl));
    }
  }
  return list;
}

/// অনেক ম্যাচের যোগফল
class Summary {
  int matches = 0, innings = 0, runs = 0, balls = 0, outs = 0, fours = 0, sixes = 0, best = 0;
  int bowled = 0, given = 0, wickets = 0;

  Summary(Iterable<PlayerMatch> list) {
    for (final p in list) {
      matches++;
      final b = p.bat;
      if (b != null) {
        innings++;
        runs += b.runs;
        balls += b.balls;
        fours += b.fours;
        sixes += b.sixes;
        if (b.out != null) outs++;
        if (b.runs > best) best = b.runs;
      }
      bowled += p.bowl?.balls ?? 0;
      given += p.bowl?.runs ?? 0;
      wickets += p.bowl?.wickets ?? 0;
    }
  }

  String _ratio(num top, num bottom) => bottom == 0 ? '-' : bn((top / bottom).toStringAsFixed(1));
  String get average => _ratio(runs, outs);
  String get strikeRate => _ratio(runs * 100, balls);
  String get overs => bn('${bowled ~/ 6}.${bowled % 6}');
  String get economy => _ratio(given * 6, bowled);
  String get bowlingAverage => _ratio(given, wickets);
}
