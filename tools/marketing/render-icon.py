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
GREEN_TOP = (139, 240, 168)
GREEN_BOTTOM = (52, 211, 153)
TILE_TOP = (18, 24, 32)
TILE_BOTTOM = (9, 13, 18)
PHONE = (27, 34, 44)
SCREEN = (11, 16, 21)
SPEAKER = (58, 68, 84)


def canvas():
    return Image.new("RGBA", (BASE * SS, BASE * SS), (0, 0, 0, 0))


def box(coords):
    return tuple(round(v * SS) for v in coords)


def gradient(size, top, bottom):
    """A vertical linear gradient between two RGB colours, [size] tall/wide."""
    mask = Image.linear_gradient("L").resize((size, size))
    top_img = Image.new("RGB", (size, size), top)
    bottom_img = Image.new("RGB", (size, size), bottom)
    return Image.composite(bottom_img, top_img, mask)


def paint(img, mask, colour):
    """Paints [colour] (RGB or a gradient Image) through an "L" mask onto [img]."""
    if isinstance(colour, Image.Image):
        rgb = colour.convert("RGB")
    else:
        rgb = Image.new("RGB", img.size, colour)
    img.paste(rgb, (0, 0), mask)


def mask_new():
    return Image.new("L", (BASE * SS, BASE * SS), 0)


def rounded_mask(mask, coords, radius, width=None):
    ImageDraw.Draw(mask).rounded_rectangle(box(coords), radius=radius * SS,
                                           outline=255 if width else None,
                                           fill=None if width else 255, width=round(width * SS) if width else 0)


def icon(size):
    img = canvas()
    # Tile: a warm-cool charcoal with a soft top light.
    tile = mask_new()
    ImageDraw.Draw(tile).rounded_rectangle(box((0, 0, 256, 256)), radius=56 * SS, fill=255)
    paint(img, tile, gradient(BASE * SS, TILE_TOP, TILE_BOTTOM))

    # Phone shell.
    body = mask_new()
    rounded_mask(body, (58, 14, 198, 242), 30)
    paint(img, body, PHONE)
    frame = mask_new()
    rounded_mask(frame, (58, 14, 198, 242), 30, width=6)
    paint(img, frame, gradient(BASE * SS, GREEN_TOP, GREEN_BOTTOM))

    # Screen (slightly inset) and speaker.
    screen = mask_new()
    rounded_mask(screen, (70, 36, 186, 220), 14)
    paint(img, screen, SCREEN)
    speaker = mask_new()
    rounded_mask(speaker, (112, 23, 144, 28), 2.5)
    paint(img, speaker, SPEAKER)

    accent = gradient(BASE * SS, GREEN_TOP, GREEN_BOTTOM)

    # Signal arcs above the roof.
    def arc(centre, radius, width):
        m = mask_new()
        r = radius * SS
        cx, cy = (round(v * SS) for v in centre)
        ImageDraw.Draw(m).arc([cx - r, cy - r, cx + r, cy + r], start=200, end=340,
                              fill=255, width=round(width * SS))
        paint(img, m, accent)

    arc((128, 90), 32, 7)
    arc((128, 90), 19, 7)

    # House: a roof outline over a body of two server units (the 1.0.16 shape, refined).
    roof = mask_new()
    dr = ImageDraw.Draw(roof)
    pts = [box((86, 128))[0:2], box((128, 94))[0:2], box((170, 128))[0:2]]
    dr.line(pts, fill=255, width=round(10 * SS), joint="curve")
    for (x, y) in (pts[0], pts[-1]):
        r = 5 * SS
        dr.ellipse([x - r, y - r, x + r, y + r], fill=255)
    paint(img, roof, accent)

    for y in (136, 172):
        unit = mask_new()
        rounded_mask(unit, (94, y, 162, y + 30), 7)
        paint(img, unit, accent)
        d = ImageDraw.Draw(img)
        for x in (106, 120):
            d.ellipse([(x - 4) * SS, (y + 11 - 4) * SS, (x + 4) * SS, (y + 11 + 4) * SS], fill=SCREEN)
        d.rounded_rectangle(box((132, y + 9, 154, y + 15)), radius=3 * SS, fill=SCREEN)

    return img.resize((size, size), Image.LANCZOS)


def main():
    out = Path("site/img")
    out.mkdir(parents=True, exist_ok=True)
    for name, size in [("icon-192.png", 192), ("icon-512.png", 512),
                       ("phone-server-mark-512.png", 512),
                       ("apple-touch-icon.png", 180), ("favicon-32.png", 32)]:
        icon(size).save(out / name)
        print(f"{out / name}: {size}x{size}")
    icon(256).save("tools/marketing/icon-preview.png")


if __name__ == "__main__":
    main()
