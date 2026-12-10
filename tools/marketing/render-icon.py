"""Render the Phone Server icon as PNGs (site/img) from the same geometry as
docs/logo/phone-server-mark.svg.

Run from the repository root: python tools/marketing/render-icon.py
Only Pillow is needed; the SVG, the Android vector and `app/src/main/assets/favicon.svg` stay the
sources of truth.
"""
from pathlib import Path
from PIL import Image, ImageDraw

BASE = 256  # geometry is always drawn in the 256-unit space, then resized
SS = 4  # supersample for clean small icons
GREEN = "#7ee787"
DARK = "#0d1117"
PHONE = "#1b222c"
SPEAKER = "#3a4454"


def canvas():
    return Image.new("RGBA", (BASE * SS, BASE * SS), (0, 0, 0, 0))


def box(coords):
    return tuple(round(v * SS) for v in coords)


def rounded(img, coords, radius, fill=None, outline=None, width=0):
    ImageDraw.Draw(img).rounded_rectangle(
        box(coords), radius=radius * SS, fill=fill, outline=outline,
        width=round(width * SS))


def stroke(img, points, width, colour):
    """A rounded polyline: the roof and the signal arcs are strokes, not a font."""
    d = ImageDraw.Draw(img)
    pts = [(round(x * SS), round(y * SS)) for x, y in points]
    d.line(pts, fill=colour, width=round(width * SS), joint="curve")
    r = width * SS / 2
    for x, y in (pts[0], pts[-1]):
        d.ellipse([x - r, y - r, x + r, y + r], fill=colour)


def arc(img, centre, radius, start, end, width, colour):
    cx, cy = (round(v * SS) for v in centre)
    r = radius * SS
    ImageDraw.Draw(img).arc(
        [cx - r, cy - r, cx + r, cy + r], start=start, end=end,
        fill=colour, width=round(width * SS))


def icon(size):
    img = canvas()
    rounded(img, (0, 0, 256, 256), 56, fill=DARK)
    # Phone that serves.
    rounded(img, (58, 14, 198, 242), 30, fill=PHONE, outline=GREEN, width=6)
    rounded(img, (70, 36, 186, 220), 14, fill=DARK)
    rounded(img, (112, 23, 144, 28), 2.5, fill=SPEAKER)
    # Serving: signal arcs over the roof (shallow SVG arcs, round caps).
    arc(img, (128, 84.76), 26, 226.2, 313.8, 6, GREEN)
    d = ImageDraw.Draw(img)
    for x in (110, 146):
        d.ellipse([(x - 3) * SS, (66 - 3) * SS, (x + 3) * SS, (66 + 3) * SS], fill=GREEN)
    arc(img, (128, 85.8), 14, 224.4, 315.6, 6, GREEN)
    for x in (118, 138):
        d.ellipse([(x - 3) * SS, (76 - 3) * SS, (x + 3) * SS, (76 + 3) * SS], fill=GREEN)
    # Home: roof and two server units.
    stroke(img, [(86, 126), (128, 92), (170, 126)], 9, GREEN)
    rounded(img, (94, 130, 162, 160), 6, fill=GREEN)
    rounded(img, (94, 166, 162, 196), 6, fill=GREEN)
    for y in (145, 181):
        for x in (106, 118):
            d.ellipse([(x - 4) * SS, (y - 4) * SS, (x + 4) * SS, (y + 4) * SS], fill=DARK)
        rounded(img, (128, y - 3, 152, y + 3), 3, fill=DARK)
    return img.resize((size, size), Image.LANCZOS)


def main():
    out = Path("site/img")
    out.mkdir(parents=True, exist_ok=True)
    for name, size in [("icon-192.png", 192), ("icon-512.png", 512),
                       ("apple-touch-icon.png", 180), ("favicon-32.png", 32)]:
        icon(size).save(out / name)
        print(f"{out / name}: {size}x{size}")


if __name__ == "__main__":
    main()
