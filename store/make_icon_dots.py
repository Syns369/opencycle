"""Rewrite the 28 icon dots in the logo and both launcher drawables.

Day 1 at the top, clockwise, like the ring on the home screen: period days 1-5 in
red (big dot = day 1), fertile window in green around the bottom (big dot at the
bottom). Dots are as big as they can be without touching (2.4, big 2.9).
Usage: python store/make_icon_dots.py
"""
import math
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RED = set(range(0, 5))
GREEN = set(range(11, 17))  # same as the original logo and the films
BIG = (0, 14)

FILES = {
    "docs/assets/logo.svg": ("fill", "#B23A5B", "#6FA493", "#DCCFC8"),
    "app/src/main/res/drawable/ic_launcher_foreground.xml": ("android:fillColor", "#B23A5B", "#6FA493", "#DCCFC8"),
    "app/src/main/res/drawable/ic_launcher_monochrome.xml": ("android:fillColor", "#FFFFFFFF", "#FFFFFFFF", "#80FFFFFF"),
}


def dot(i):
    a = math.radians(-90 + i * 360 / 28)
    cx, cy = 54 + 24 * math.cos(a), 54 + 24 * math.sin(a)
    r = 2.9 if i in BIG else 2.4
    return f"M{cx - r:.2f},{cy:.2f}a{r},{r} 0 1,0 {2 * r:.1f},0a{r},{r} 0 1,0 -{2 * r:.1f},0z"


for rel, (attr, red, green, grey) in FILES.items():
    path = ROOT / rel
    text = path.read_text(encoding="utf-8")
    count = [0]

    def rep(m):
        i = count[0]
        count[0] += 1
        col = red if i in RED else green if i in GREEN else grey
        return f'{attr}="{col}" {m.group(1)}="{dot(i)}"'

    text = re.sub(attr + r'="#\w+" (d|android:pathData)="M[^"]+"', rep, text)
    path.write_text(text, encoding="utf-8", newline="")
    print(rel, count[0])
