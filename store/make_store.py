"""Build the Play Store graphics into store/out/.

Usage: python store/make_store.py
Inputs: docs/assets/logo.svg, docs/assets/screens/*.png, fonts from the promo film.
Outputs: icon-512.png, feature-<lang>.png (1024x500), screens/<lang>/NN-<name>.png (1080x1920).
"""
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "store" / "out"
SCREENS = ROOT / "docs" / "assets" / "screens"
FONTS = Path("D:/VideoHub/films/opencycle-promo-en/assets/fonts")

BG = (251, 247, 243)
INK = (42, 34, 38)
PINK = (178, 58, 91)
MUTED = (110, 98, 104)

CAPTIONS = {
    "en": [
        ("home", "Honest predictions,", "a range, never a promise"),
        ("log", "Log your day", "in a few taps"),
        ("calendar", "Your whole cycle", "at a glance"),
        ("stats", "Statistics", "and a PDF report"),
        ("settings", "Encrypted backups", "that you control"),
        ("stats-dark", "Light and dark theme", "no internet, no account"),
    ],
    "fr": [
        ("home", "Des prévisions honnêtes,", "une fourchette, pas une promesse"),
        ("log", "Note ta journée", "en quelques gestes"),
        ("calendar", "Tout ton cycle", "d'un coup d'œil"),
        ("stats", "Statistiques", "et rapport PDF"),
        ("settings", "Sauvegardes chiffrées", "que tu gardes"),
        ("stats-dark", "Thème clair et sombre", "sans internet, sans compte"),
    ],
}

TAGLINE = {
    "en": ("Your cycle. Your phone.", "Nobody else."),
    "fr": ("Ton cycle. Ton téléphone.", "Personne d'autre."),
}
SUB = {
    "en": "Offline · No account · Open source",
    "fr": "Hors ligne · Sans compte · Open source",
}


def font(name, size, weight):
    f = ImageFont.truetype(str(FONTS / name), size)
    try:
        axes = f.get_variation_axes()
        f.set_variation_by_axes([weight] + [a["default"] for a in axes[1:]])
    except OSError:
        pass
    return f


def logo_dots():
    """(cx, cy, r, colour) in the SVG's 18..90 viewBox."""
    svg = (ROOT / "docs" / "assets" / "logo.svg").read_text()
    dots = []
    for colour, x, y, r in re.findall(r'fill="#(\w{6})" d="M([\d.]+),([\d.]+)a([\d.]+)', svg):
        rgb = tuple(int(colour[i:i + 2], 16) for i in (0, 2, 4))
        dots.append((float(x) + float(r), float(y), float(r), rgb))
    return dots


def draw_ring(img, cx, cy, size):
    """Draw the 28-dot logo centred on (cx, cy), `size` px for the 72-unit viewBox."""
    ss = 4
    layer = Image.new("RGBA", (size * ss, size * ss), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    k = size * ss / 72
    for x, y, r, rgb in logo_dots():
        x, y, r = (x - 18) * k, (y - 18) * k, r * k
        d.ellipse((x - r, y - r, x + r, y + r), fill=rgb)
    layer = layer.resize((size, size), Image.LANCZOS)
    img.alpha_composite(layer, (int(cx - size / 2), int(cy - size / 2)))


def icon():
    img = Image.new("RGBA", (512, 512), BG + (255,))
    draw_ring(img, 256, 256, 512)
    img.convert("RGB").save(OUT / "icon-512.png")


def feature(lang):
    img = Image.new("RGBA", (1024, 500), BG + (255,))
    draw_ring(img, 250, 250, 420)
    d = ImageDraw.Draw(img)
    x = 470
    d.text((x, 95), "OpenCycle", font=font("bricolage_grotesque.ttf", 92, 800), fill=INK)
    l1, l2 = TAGLINE[lang]
    big = 44 if lang == "en" else 40
    d.text((x, 228), l1, font=font("bricolage_grotesque.ttf", big, 700), fill=INK)
    d.text((x, 284), l2, font=font("bricolage_grotesque.ttf", big, 700), fill=PINK)
    d.text((x, 368), SUB[lang], font=font("dm_sans.ttf", 26, 500), fill=MUTED)
    img.convert("RGB").save(OUT / f"feature-{lang}.png")


def rounded(im, radius):
    mask = Image.new("L", im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, *im.size), radius, fill=255)
    out = im.convert("RGBA")
    out.putalpha(mask)
    return out


def screen(lang, idx, name, line1, line2):
    W, H = 1080, 1920
    img = Image.new("RGBA", (W, H), BG + (255,))
    d = ImageDraw.Draw(img)
    f1 = font("bricolage_grotesque.ttf", 76, 800)
    f2 = font("bricolage_grotesque.ttf", 56, 600)
    for text, f, y, col in ((line1, f1, 90, INK), (line2, f2, 185, PINK)):
        w = d.textlength(text, font=f)
        d.text(((W - w) / 2, y), text, font=f, fill=col)

    shot = Image.open(SCREENS / f"{name}.png")
    h = 1560
    w = round(shot.width * h / shot.height)
    shot = rounded(shot.resize((w, h), Image.LANCZOS), 44)
    x, y = (W - w) // 2, 310

    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + 16, x + w, y + h + 16), 44, fill=(60, 30, 40, 70))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(28)))
    img.alpha_composite(shot, (x, y))

    folder = OUT / "screens" / lang
    folder.mkdir(parents=True, exist_ok=True)
    img.convert("RGB").save(folder / f"{idx:02d}-{name}.png")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    icon()
    for lang, caps in CAPTIONS.items():
        feature(lang)
        for i, (name, a, b) in enumerate(caps, 1):
            screen(lang, i, name, a, b)
    print(f"Written to {OUT}")


if __name__ == "__main__":
    main()
