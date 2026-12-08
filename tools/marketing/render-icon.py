"""Render the Phone Server icon as PNGs (site/img) from the same geometry as assets/favicon.svg.

Run from the repository root: python tools/marketing/render-icon.py
Only Pillow is needed; the SVG and the Android vector stay the sources of truth.
"""
from pathlib import Path
from PIL import Image, ImageDraw

SIZE = 256
BASE = SIZE  # geometry is always drawn in the 256-unit space, then resized
SS = 4  # supersample for clean small icons


def canvas(size):
    return Image.new("RGBA", (BASE * SS, BASE * SS), (0, 0, 0, 0))


def gradient(size, top, bottom):
    """Diagonal gradient, drawn once at the working resolution."""
    img = Image.new("RGBA", (BASE * SS, BASE * SS))
    d = ImageDraw.Draw(img)
    n = BASE * SS
    for i in range(n * 2):
        t = i / (n * 2 - 1)
        colour = tuple(round(top[c] + (bottom[c] - top[c]) * t) for c in range(3)) + (255,)
        d.line([(i, 0), (0, i)], fill=colour, width=1)
        d.line([(n, i), (i, n)], fill=colour, width=1)
    return img


def box(coords, scale):
    return tuple(round(v * scale) for v in coords)


def rounded(img, coords, radius, fill=None, outline=None, width=0):
    d = ImageDraw.Draw(img)
    d.rounded_rectangle(box(coords, SS), radius=radius * SS, fill=fill, outline=outline, width=round(width * SS))


def masked(shape_fn, size, fill_img):
    mask = Image.new("L", (BASE * SS, BASE * SS), 0)
    shape_fn(mask)
    out = Image.new("RGBA", mask.size, (0, 0, 0, 0))
    out.paste(fill_img, (0, 0), mask)
    return out


def stroke(img, points, width, fill_img):
    """A rounded polyline filled with a gradient (the MA monogram is strokes, not a font)."""
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    pts = [(round(x * SS), round(y * SS)) for x, y in points]
    d.line(pts, fill="#ffffff", width=round(width * SS), joint="curve")
    r = width * SS / 2
    for x, y in (pts[0], pts[-1]):
        d.ellipse([x - r, y - r, x + r, y + r], fill="#ffffff")
    img.paste(fill_img, (0, 0), layer.split()[3])


def icon(size):
    img = canvas(size)
    bg = gradient(size, (15, 27, 48), (7, 13, 24))
    accent = gradient(size, (90, 169, 255), (46, 230, 176))
    img.alpha_composite(masked(lambda m: ImageDraw.Draw(m).rounded_rectangle(
        [0, 0, BASE * SS, BASE * SS], radius=60 * SS, fill=255), size, bg))

    rounded(img, (62, 26, 194, 230), 30, fill="#0a1424")
    outline = Image.new("RGBA", img.size, (0, 0, 0, 0))
    rounded(outline, (62, 26, 194, 230), 30, outline="#ffffff", width=8)
    img.paste(accent, (0, 0), outline.split()[3])

    rounded(img, (106, 38, 150, 45), 3.5, fill="#33425e")
    stroke(img, [(82, 150), (82, 96), (106, 124), (130, 96), (130, 150)], 13, accent)
    stroke(img, [(140, 150), (157, 96), (174, 150)], 13, accent)
    stroke(img, [(146, 132), (168, 132)], 13, accent)
    rounded(img, (112, 190, 144, 199), 4.5, fill="#2ee6b0")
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
