"""Render the Cellar icon as PNGs (site/img) from the same geometry as
docs/logo/phone-server-mark.svg.

Run from the repository root: python tools/marketing/render-icon.py
Only Pillow is needed; the SVG, the Android vector and `app/src/main/assets/favicon.svg` stay the
sources of truth.
"""
from pathlib import Path
from PIL import Image, ImageDraw

BASE = 256  # geometry is always drawn in the 256-unit space, then resized
SS = 4  # supersample for clean small icons
AMBER = "#e9b872"
DARK = "#120d09"
PHONE = "#1b1410"
SPEAKER = "#4a4034"


def canvas():
    return Image.new("RGBA", (BASE * SS, BASE * SS), (0, 0, 0, 0))


def box(coords):
    return tuple(round(v * SS) for v in coords)


def rounded(img, coords, radius, fill=None, outline=None, width=0):
    ImageDraw.Draw(img).rounded_rectangle(
        box(coords), radius=radius * SS, fill=fill, outline=outline,
        width=round(width * SS))


def stroke(img, points, width, colour):
    """A rounded polyline: the arch sides are strokes, not a font."""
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
    # Phone that keeps the cellar.
    rounded(img, (58, 14, 198, 242), 30, fill=PHONE, outline=AMBER, width=6)
    rounded(img, (70, 36, 186, 220), 14, fill=DARK)
    rounded(img, (112, 23, 144, 28), 2.5, fill=SPEAKER)
    # Cellar: an arched doorway (two sides and a half-circle top).
    stroke(img, [(98, 204), (98, 154)], 9, AMBER)
    stroke(img, [(158, 154), (158, 204)], 9, AMBER)
    arc(img, (128, 154), 30, 180, 360, 9, AMBER)
    # Wine rack: two shelves with three bottles between them.
    rounded(img, (106, 151, 150, 160), 4.5, fill=AMBER)
    rounded(img, (106, 180, 150, 189), 4.5, fill=AMBER)
    d = ImageDraw.Draw(img)
    for x in (114, 128, 142):
        d.ellipse([(x - 4.5) * SS, (168 - 4.5) * SS, (x + 4.5) * SS, (168 + 4.5) * SS], fill=DARK)
    return img.resize((size, size), Image.LANCZOS)


def main():
    out = Path("site/img")
    out.mkdir(parents=True, exist_ok=True)
    for name, size in [("icon-192.png", 192), ("icon-512.png", 512),
                       ("phone-server-mark-512.png", 512),
                       ("apple-touch-icon.png", 180), ("favicon-32.png", 32)]:
        icon(size).save(out / name)
        print(f"{out / name}: {size}x{size}")


if __name__ == "__main__":
    main()
