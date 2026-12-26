import 'package:flutter_test/flutter_test.dart';
import 'package:mathscore/match.dart';

const d = Delivery.new;

void main() {
  test('স্ট্রাইক, অতিরিক্ত রান ও ওভার', () {
    final s = Innings([
      d(run, runs: 1, bowler: 'x'),
      d(wide, bowler: 'x'),
      d(noBall, runs: 4, bowler: 'x'),
      d(legBye, runs: 2, bowler: 'x'),
      d(wicket, how: 'বোল্ড', bowler: 'x'),
    ], ['a', 'b', 'c']);
    expect(s.total, 9);
    expect(s.balls, 3);
    expect(s.extras, 4);
    expect(s.bowls['x']!.runs, 7);
    expect(s.bowls['x']!.wickets, 1);
    expect(s.wickets, 1);
    expect(s.striker, 2);
    expect(s.bats[1]!.runs, 4);
    expect(s.events.map((e) => e.batter), [0, 1, 1, 1, 1]);
    expect(s.events.map((e) => e.ball), [1, 2, 2, 2, 3]);
    expect(s.events.last.outBatter, 1);
  });

  test('ফলাফল ও পয়েন্ট', () {
    final m = MatchData(id: '1', a: 'A', b: 'B', playersA: ['a', 'b'], playersB: ['c', 'd'], overs: 1);
    m.log[0].add(d(wicket, how: 'বোল্ড', bowler: 'c'));
    m.no = 1;
    m.log[1].add(d(run, runs: 4, bowler: 'a'));
    expect(m.finished, true);
    expect(m.winner, 'B');
    expect(pointsTable([m]).first.points, 2);
    final record = Summary(playerHistory([m], 'B', 'c'));
    expect(record.wickets, 1);
    expect(record.runs, 4);
    final back = MatchData.fromRow({'id': '1', 'data': m.toJson()});
    expect(back.status, m.status);
  });
}
