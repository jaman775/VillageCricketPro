"""লোগো, আইকন ও খালি-পাতার ছবি (সবই PNG/WebP)। চালান: python3 tools/render_assets.py"""
import os, math
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
RES = os.path.join(ROOT, 'app/src/main/res')
INK, LIME, WHITE = (16, 33, 26, 255), (190, 242, 92, 255), (255, 255, 255, 255)
S = 4  # সুপারস্যাম্পল

def bezier(p, n=200):
    return [tuple(sum(math.comb(3, i)*(1-t)**(3-i)*t**i*p[i][k] for i in range(4)) for k in (0, 1)) for t in (j/n for j in range(n+1))]

def stroke(d, pts, w, fill):
    d.line(pts, fill=fill, width=int(w), joint='curve')
    for x, y in (pts if len(pts) > 20 else [pts[0], *pts[1:-1], pts[-1]]):
        d.ellipse((x-w/2, y-w/2, x+w/2, y+w/2), fill=fill)

def mark(size, color):
    """বল, মাঝে বাঁকা সেলাই, আর ছয়টি ফোঁড় = এক ওভারের ছয় বল"""
    n = size*S
    im = Image.new('L', (n, n)); d = ImageDraw.Draw(im)
    d.ellipse((n*.04, n*.04, n*.96, n*.96), fill=255)
    seam = bezier([(n*.83, n*.05), (n*.36, n*.24), (n*.74, n*.70), (n*.17, n*.95)])
    stroke(d, seam, n*.052, 0)
    for i in range(6):
        k = int(len(seam)*(.14 + i*.145))
        (x, y), (x2, y2) = seam[k], seam[min(k+4, len(seam)-1)]
        ux, uy = x2-x, y2-y; L = math.hypot(ux, uy); nx, ny = -uy/L, ux/L
        for side in (-1, 1):
            stroke(d, [(x+nx*side*n*.062, y+ny*side*n*.062), (x+nx*side*n*.125, y+ny*side*n*.125)], n*.034, 0)
    out = Image.new('RGBA', (n, n), color); out.putalpha(im)
    return out.resize((size, size), Image.LANCZOS)

# ---- আইকন: ২৪ ঘরের গ্রিডে সমান রেখা ----
def icon(name, px=96):
    n = px*S; u = n/24; w = 1.8*u
    a = Image.new('L', (n, n)); d = ImageDraw.Draw(a)
    P = lambda pts: [(x*u, y*u) for x, y in pts]
    def line(*pts): stroke(d, P(pts), w, 255)
    def circle(x, y, r, fill=False):
        box = ((x-r)*u-w/2, (y-r)*u-w/2, (x+r)*u+w/2, (y+r)*u+w/2)
        if fill: d.ellipse(box, fill=255)
        else: d.ellipse(box, outline=255, width=int(w))
    def rect(x1, y1, x2, y2, r=2): d.rounded_rectangle((x1*u-w/2, y1*u-w/2, x2*u+w/2, y2*u+w/2), r*u, outline=255, width=int(w))
    def arc(x, y, r, s, e): d.arc(((x-r)*u-w/2, (y-r)*u-w/2, (x+r)*u+w/2, (y+r)*u+w/2), s, e, fill=255, width=int(w))
    if name == 'matches':
        circle(12, 12, 9); stroke(d, bezier([(16*u, 4*u), (8*u, 8*u), (16*u, 16*u), (8*u, 20*u)]), w, 255)
    elif name == 'team':
        circle(9, 8, 3.3); arc(9, 20, 6.2, 180, 360); circle(17, 9.5, 2.4); arc(17, 20, 4.4, 270, 360)
    elif name == 'trophy':
        line((7, 4), (17, 4), (17, 9)); arc(12, 9, 5, 0, 180); line((7, 9), (7, 4)); arc(7, 7, 3, 90, 270); arc(17, 7, 3, 270, 90); line((12, 14), (12, 19)); line((8, 20), (16, 20))
    elif name == 'stats':
        line((5, 20), (5, 13)); line((12, 20), (12, 4)); line((19, 20), (19, 9))
    elif name == 'settings':
        for y, x in ((6, 15), (12, 8), (18, 13)):
            line((3, y), (x-3, y)); line((x+3, y), (21, y)); circle(x, y, 2.2)
    elif name == 'plus': line((12, 5), (12, 19)); line((5, 12), (19, 12))
    elif name == 'minus': line((5, 12), (19, 12))
    elif name == 'chevron': line((9, 5), (16, 12), (9, 19))
    elif name == 'back': line((15, 4), (7, 12), (15, 20))
    elif name == 'share': line((12, 3), (12, 15)); line((8, 7), (12, 3), (16, 7)); line((8, 11), (5, 11), (5, 21), (19, 21), (19, 11), (16, 11))
    elif name == 'chart': line((3, 3), (3, 21), (21, 21)); line((7, 16), (11, 11), (14, 14), (20, 7))
    elif name == 'card': rect(5, 3, 19, 21, 2.5); line((9, 8), (15, 8)); line((9, 12), (15, 12)); line((9, 16), (12, 16))
    elif name == 'undo': line((9, 5), (4, 10), (9, 15)); line((4, 10), (14, 10)); arc(14, 15, 5, 270, 90); line((14, 20), (10, 20))
    elif name == 'more':
        for x in (5, 12, 19): circle(x, 12, .7, True)
    out = Image.new('RGBA', (n, n), WHITE); out.putalpha(a)
    return out.resize((px, px), Image.LANCZOS)

def empty(kind, px=360):
    """খালি পাতার শান্ত রেখাচিত্র (অ্যাপে রং বসে)"""
    n = px*S; a = Image.new('L', (n, n)); d = ImageDraw.Draw(a)
    d.ellipse((n*.08, n*.08, n*.92, n*.92), fill=28)
    big = icon(kind, px//2*S//S).resize((n//2, n//2), Image.LANCZOS).getchannel('A')
    a.paste(big.point(lambda v: v*230//255), (n//4, n//4), big)
    for x, y, r in ((.82, .2, .025), (.15, .72, .018), (.88, .66, .012)):
        d.ellipse(((x-r)*n, (y-r)*n, (x+r)*n, (y+r)*n), fill=150)
    out = Image.new('RGBA', (n, n), WHITE); out.putalpha(a)
    return out.resize((px, px), Image.LANCZOS)

def app_icon(size=1024):
    bg = Image.new('RGBA', (size, size), INK)
    m = mark(int(size*.62), LIME); o = (size-m.width)//2; bg.alpha_composite(m, (o, o))
    return bg

def save(im, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if path.endswith('.webp'): im.save(path, 'WEBP', lossless=True, method=6)
    else: im.save(path, optimize=True)

ICONS = ['matches', 'team', 'trophy', 'stats', 'settings', 'plus', 'minus', 'chevron', 'back', 'share', 'chart', 'card', 'undo', 'more']

if __name__ == '__main__':
    d = f'{RES}/drawable-nodpi'
    for k in ICONS: save(icon(k), f'{d}/ic_{k}.webp')
    for k in ('matches', 'team', 'trophy', 'stats'): save(empty(k), f'{d}/empty_{k}.webp')
    save(mark(432, WHITE), f'{d}/logo_mark.webp')
    fg = Image.new('RGBA', (432, 432)); fg.alpha_composite(mark(220, LIME), (106, 106)); save(fg, f'{d}/ic_launcher_fg.webp')
    full = app_icon()
    m = Image.new('L', (4096, 4096)); ImageDraw.Draw(m).rounded_rectangle((0, 0, 4095, 4095), 920, fill=255)
    rounded = full.copy(); rounded.putalpha(m.resize((1024, 1024), Image.LANCZOS))
    for k, z in dict(mdpi=48, hdpi=72, xhdpi=96, xxhdpi=144, xxxhdpi=192).items():
        save(rounded.resize((z, z), Image.LANCZOS), f'{RES}/mipmap-{k}/ic_launcher.png')
    save(full, f'{ROOT}/brand/app-icon-1024.png'); save(mark(1024, INK), f'{ROOT}/brand/logo-dark.png'); save(mark(1024, LIME), f'{ROOT}/brand/logo-lime.png')
