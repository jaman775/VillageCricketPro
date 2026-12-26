import 'package:flutter/material.dart';

const navy = Color(0xFF071A33);
const teal = Color(0xFF0B4650);
const green = Color(0xFF0B7A55);
const gold = Color(0xFFFFC53D);
const red = Color(0xFFD32F22);

// ছবির অনলাইন লিংক বসান। ফাঁকা থাকলে আঁকা স্টেডিয়াম দেখাবে।
const splashImage = '';
const loginImage = '';

void open(BuildContext c, Widget page) => Navigator.push(c, MaterialPageRoute(builder: (_) => page));

void toast(BuildContext c, String text) =>
    ScaffoldMessenger.of(c).showSnackBar(SnackBar(content: Text(text)));

class Ball extends StatelessWidget {
  final double size;
  const Ball(this.size, {super.key});
  @override
  Widget build(BuildContext context) => CustomPaint(size: Size(size, size), painter: _BallPainter());
}

class _BallPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size s) {
    final r = s.width / 2;
    final rect = Offset.zero & s;
    canvas.drawCircle(
        Offset(r, r),
        r,
        Paint()
          ..shader = const RadialGradient(center: Alignment(-.3, -.4), radius: .8, colors: [Color(0xFFFF7A5C), red, Color(0xFF6E120C)]).createShader(rect));
    final seam = Paint()
      ..color = const Color(0xFFFFF3D6)
      ..style = PaintingStyle.stroke
      ..strokeWidth = s.width * .018;
    for (final dx in [-.08, .08]) {
      canvas.drawPath(
          Path()
            ..moveTo(s.width * (.42 + dx), s.height * .06)
            ..quadraticBezierTo(s.width * (.82 + dx), r, s.width * (.42 + dx), s.height * .94),
          seam);
    }
  }

  @override
  bool shouldRepaint(covariant CustomPainter old) => false;
}

class Stadium extends StatelessWidget {
  final String url;
  final double height;
  const Stadium({super.key, this.url = '', this.height = 200});
  @override
  Widget build(BuildContext context) {
    final art = CustomPaint(painter: _StadiumPainter(), size: Size.infinite);
    return SizedBox(
      height: height,
      width: double.infinity,
      child: url.isEmpty ? art : Image.network(url, fit: BoxFit.cover, errorBuilder: (_, __, ___) => art),
    );
  }
}

class _StadiumPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size s) {
    canvas.clipRect(Offset.zero & s);
    final w = s.width, h = s.height;
    final p = Paint()..color = const Color(0xFF0B5C43);
    canvas.drawOval(Rect.fromCenter(center: Offset(w / 2, h), width: w * 1.4, height: h * .7), p);
    p.color = const Color(0xFF14805A);
    canvas.drawOval(Rect.fromCenter(center: Offset(w / 2, h), width: w * .9, height: h * .42), p);
    p.color = const Color(0xFFE4C989);
    canvas.drawPath(
        Path()
          ..moveTo(w * .46, h * .8)
          ..lineTo(w * .54, h * .8)
          ..lineTo(w * .61, h)
          ..lineTo(w * .39, h)
          ..close(),
        p);
    for (final x in [w * .12, w * .88]) {
      p.color = const Color(0x18FFF4C2);
      canvas.drawPath(
          Path()
            ..moveTo(x, h * .18)
            ..lineTo(x - 70, h)
            ..lineTo(x + 70, h)
            ..close(),
          p);
      p.color = const Color(0xFFA9C7D9);
      canvas.drawRect(Rect.fromLTWH(x - 2, h * .18, 4, h * .6), p);
      p.color = const Color(0xFFFFF4C2);
      canvas.drawRRect(RRect.fromRectAndRadius(Rect.fromCenter(center: Offset(x, h * .18), width: 34, height: 18), const Radius.circular(3)), p);
    }
    p.color = Colors.white;
    for (final dx in [-7.0, 0.0, 7.0]) {
      canvas.drawRect(Rect.fromLTWH(w / 2 + dx - 1.5, h * .7, 3, h * .11), p);
    }
  }

  @override
  bool shouldRepaint(covariant CustomPainter old) => false;
}

class Crest extends StatelessWidget {
  final String team;
  final double size;
  const Crest(this.team, {super.key, this.size = 36});
  @override
  Widget build(BuildContext context) {
    const colors = [Color(0xFFF2B431), Color(0xFF4C8DF6), Color(0xFF9B6BF2), Color(0xFF2CC6A0), Color(0xFFF2664B)];
    final color = colors[team.runes.fold<int>(0, (a, b) => a + b) % colors.length];
    return SizedBox(
      width: size,
      height: size,
      child: Stack(alignment: Alignment.center, children: [
        Icon(Icons.shield, size: size, color: color),
        Text(team.isEmpty ? '?' : team.characters.first, style: TextStyle(color: navy, fontSize: size * .36, fontWeight: FontWeight.bold)),
      ]),
    );
  }
}

const bar = Color(0xFF00836A);

class TopBar extends StatelessWidget implements PreferredSizeWidget {
  final String title;
  final List<String> tabs;
  const TopBar(this.title, {super.key, this.tabs = const []});
  @override
  Size get preferredSize => Size.fromHeight(kToolbarHeight + (tabs.isEmpty ? 0 : 46));
  @override
  Widget build(BuildContext context) => AppBar(
        backgroundColor: bar,
        foregroundColor: Colors.white,
        title: Text(title, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 20)),
        bottom: tabs.isEmpty
            ? null
            : TabBar(
                isScrollable: tabs.length > 4,
                tabAlignment: tabs.length > 4 ? TabAlignment.start : TabAlignment.fill,
                labelColor: Colors.white,
                unselectedLabelColor: Colors.white70,
                indicatorColor: Colors.white,
                indicatorWeight: 3,
                tabs: [for (final t in tabs) Tab(text: t)],
              ),
      );
}

class TabScreen extends StatelessWidget {
  final String title;
  final List<String> tabs;
  final List<List<Widget>> pages;
  const TabScreen(this.title, {super.key, required this.tabs, required this.pages});
  @override
  Widget build(BuildContext context) => DefaultTabController(
        length: tabs.length,
        child: Scaffold(
          appBar: TopBar(title, tabs: tabs),
          body: TabBarView(children: [for (final p in pages) ListView(padding: const EdgeInsets.all(8), children: p)]),
        ),
      );
}

class Screen extends StatelessWidget {
  final String title;
  final Widget? head;
  final List<Widget> children;
  const Screen(this.title, {super.key, this.head, required this.children});
  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: TopBar(title),
        body: ListView(padding: const EdgeInsets.all(8), children: [
          if (head != null)
            Container(
              padding: const EdgeInsets.all(14),
              margin: const EdgeInsets.only(bottom: 8),
              color: const Color(0xFF4A4A4A),
              child: DefaultTextStyle.merge(style: const TextStyle(color: Colors.white), child: head!),
            ),
          ...children,
        ]),
      );
}

class Box extends StatelessWidget {
  final Widget child;
  const Box({super.key, required this.child});
  @override
  Widget build(BuildContext context) => Card(
        elevation: .5,
        margin: const EdgeInsets.only(bottom: 8),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(6)),
        child: Padding(padding: const EdgeInsets.all(12), child: child),
      );
}

Widget heading(String t) => Padding(
      padding: const EdgeInsets.symmetric(vertical: 8),
      child: Text(t, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
    );

Widget person(String name, String sub, {String? end, VoidCallback? onTap}) => Box(
      child: InkWell(
        onTap: onTap,
        child: Row(children: [
          CircleAvatar(backgroundColor: gold, child: Text(name.characters.first, style: const TextStyle(color: navy, fontWeight: FontWeight.bold))),
          const SizedBox(width: 12),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(name, style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
              Text(sub),
            ]),
          ),
          if (end != null) Text(end, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.bold)),
        ]),
      ),
    );

Widget table(List<List<String>> rows, {void Function(int row)? onTap}) => Table(
      columnWidths: const {0: FlexColumnWidth(3)},
      children: [
        for (var i = 0; i < rows.length; i++)
          TableRow(children: [
            for (var j = 0; j < rows[i].length; j++)
              InkWell(
                onTap: onTap == null || i == 0 ? null : () => onTap(i),
                child: Padding(
                  padding: const EdgeInsets.symmetric(vertical: 9),
                  child: Text(rows[i][j],
                      textAlign: j == 0 ? TextAlign.left : TextAlign.right,
                      style: TextStyle(
                        fontWeight: i == 0 ? FontWeight.bold : FontWeight.normal,
                        color: onTap != null && i > 0 && j == 0 ? const Color(0xFF1565C0) : null,
                      )),
                ),
              ),
          ]),
      ],
    );

class BigButton extends StatelessWidget {
  final String text;
  final IconData icon;
  final VoidCallback? onTap;
  const BigButton(this.text, this.icon, this.onTap, {super.key});
  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(top: 6, bottom: 8),
        child: FilledButton.icon(
          style: FilledButton.styleFrom(backgroundColor: green, foregroundColor: Colors.white, minimumSize: const Size.fromHeight(52)),
          onPressed: onTap,
          icon: Icon(icon),
          label: Text(text, style: const TextStyle(fontSize: 17)),
        ),
      );
}

