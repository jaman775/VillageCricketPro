import 'package:flutter/foundation.dart';

const squads = <String, List<String>>{
  'ঢাকা টাইগার্স': ['রাকিব', 'তানভীর', 'ইমরান', 'নাঈম', 'সোহেল', 'হাসিব', 'মাহিন', 'রিয়াদ', 'শুভ', 'পলাশ', 'জিসান'],
  'মিরপুর ওয়ারিয়র্স': ['সাব্বির', 'ফয়সাল', 'অনিক', 'রনি', 'তুষার', 'বাপ্পি', 'নয়ন', 'জুবায়ের', 'মাসুদ', 'আরিফ', 'ফাহিম'],
};

List<String> squad(String team) => squads[team] ?? List.generate(11, (i) => 'খেলোয়াড় ${bn(i + 1)}');

String bn(Object v) {
  const d = '০১২৩৪৫৬৭৮৯';
  return v.toString().replaceAllMapped(RegExp(r'[0-9]'), (m) => d[int.parse(m[0]!)]);
}

enum Kind { run, wide, noBall, wicket }

class Delivery {
  final Kind kind;
  final int runs;
  const Delivery(this.kind, [this.runs = 0]);
  bool get legal => kind == Kind.run || kind == Kind.wicket;
  String get label => switch (kind) {
        Kind.wide => 'Wd',
        Kind.noBall => 'Nb',
        Kind.wicket => 'W',
        Kind.run => bn(runs),
      };
}

class Innings {
  int total = 0, wickets = 0, balls = 0, striker = 0, other = 1;
  final runs = List<int>.filled(11, 0);
  final faced = List<int>.filled(11, 0);
  final out = List<bool>.filled(11, false);
  final bowlBalls = List<int>.filled(4, 0);
  final bowlRuns = List<int>.filled(4, 0);
  final bowlWickets = List<int>.filled(4, 0);
  final perOver = <int>[];
  List<String> thisOver = [];
  int _legalInOver = 0;

  Innings(List<Delivery> list) {
    var next = 2;
    for (final d in list) {
      if (_legalInOver == 6) {
        thisOver = [];
        _legalInOver = 0;
      }
      final over = balls ~/ 6;
      final bowler = over % 4;
      if (perOver.length <= over) perOver.add(0);
      thisOver.add(d.label);
      final r = d.legal ? d.runs : 1;
      total += r;
      perOver[over] += r;
      bowlRuns[bowler] += r;
      if (!d.legal) continue;
      balls++;
      _legalInOver++;
      bowlBalls[bowler]++;
      faced[striker]++;
      if (d.kind == Kind.wicket) {
        wickets++;
        bowlWickets[bowler]++;
        out[striker] = true;
        if (next < 11) striker = next++;
      } else {
        runs[striker] += d.runs;
        if (d.runs.isOdd) _swap();
      }
      if (balls % 6 == 0) _swap();
    }
  }

  void _swap() {
    final t = striker;
    striker = other;
    other = t;
  }

  String get overText => bn('${balls ~/ 6}.${balls % 6}');
}

class MatchData extends ChangeNotifier {
  String first, second;
  int overs;
  int no = 0;
  final log = <List<Delivery>>[[], []];
  MatchData(this.first, this.second, this.overs);

  Innings innings(int i) => Innings(log[i]);
  String team(int i) => i == 0 ? first : second;
  int get target => innings(0).total + 1;

  bool get inningsOver {
    final s = innings(no);
    return (no == 1 && s.total >= target) || s.wickets == 10 || s.balls >= overs * 6;
  }

  String get status {
    final s = innings(no);
    if (no == 0) return inningsOver ? 'ইনিংস শেষ। লক্ষ্য ${bn(target)}' : 'প্রথম ইনিংস, ${bn(overs)} ওভার';
    if (s.total >= target) return '$second ${bn(10 - s.wickets)} উইকেটে জয়ী';
    if (inningsOver) return s.total == target - 1 ? 'ম্যাচ টাই' : '$first ${bn(target - 1 - s.total)} রানে জয়ী';
    return '${bn(overs * 6 - s.balls)} বলে দরকার ${bn(target - s.total)} রান';
  }

  void add(Delivery d) {
    if (inningsOver) return;
    log[no].add(d);
    notifyListeners();
  }

  void undo() {
    if (log[no].isEmpty) return;
    log[no].removeLast();
    notifyListeners();
  }

  void nextInnings() {
    no = 1;
    notifyListeners();
  }
}

MatchData sampleMatch() {
  final m = MatchData('মিরপুর ওয়ারিয়র্স', 'ঢাকা টাইগার্স', 20);
  void fill(List<Delivery> list, List<int> overs, Set<int> wicketOvers) {
    for (var o = 0; o < overs.length; o++) {
      var left = overs[o];
      for (var b = 0; b < 6; b++) {
        final r = left >= 4 ? 4 : left;
        left -= r;
        list.add(b == 5 && wicketOvers.contains(o) ? const Delivery(Kind.wicket) : Delivery(Kind.run, r));
      }
    }
  }

  fill(m.log[0], [...List.filled(16, 8), ...List.filled(4, 7)], {1, 3, 6, 9, 12, 15, 18});
  fill(m.log[1], [6, 9, 4, 12, 7, 8, 5, 11, 6, 10, 7, 9, 5, 8], {2, 6, 12});
  m.log[1].addAll(const [Delivery(Kind.run, 1), Delivery(Kind.run, 4)]);
  m.no = 1;
  return m;
}

final current = ValueNotifier<MatchData>(sampleMatch());
