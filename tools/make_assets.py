#!/usr/bin/env python3
"""Generate launcher icons, TV banner and splash artwork for AnimeKompi.

Usage: python3 tools/make_assets.py
Needs Pillow. Source branding (site logo) lives in tools/branding/.
"""
import math
import os
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(ROOT)
RES = os.path.join(PROJECT, "app", "src", "main", "res")
BRAND = os.path.join(ROOT, "branding")

BG_TOP = (30, 29, 42, 255)
BG_BOTTOM = (15, 14, 21, 255)
GREEN = (41, 160, 59, 255)
GREEN_LIGHT = (64, 200, 86, 255)
WHITE = (246, 247, 250, 255)
MUTED = (161, 161, 170, 255)

FONT_HEAVY = ("/System/Library/Fonts/Avenir Next.ttc", 8)      # Avenir Next Heavy
FONT_BOLD = ("/System/Library/Fonts/Avenir Next.ttc", 0)       # Avenir Next Bold
FONT_ROUND = ("/System/Library/Fonts/Supplemental/Arial Rounded Bold.ttf", 0)


def font(spec, size):
    path, index = spec
    return ImageFont.truetype(path, size, index=index)


def vertical_gradient(size, top, bottom):
    w, h = size
    img = Image.new("RGBA", size)
    px = img.load()
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(4))
        for x in range(w):
            px[x, y] = c
    return img


def radial_glow(size, center, radius, color, alpha=110):
    w, h = size
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    px = layer.load()
    cx, cy = center
    for y in range(h):
        for x in range(w):
            d = math.hypot(x - cx, y - cy)
            if d < radius:
                a = int(alpha * (1 - d / radius) ** 2)
                px[x, y] = (color[0], color[1], color[2], a)
    return layer.filter(ImageFilter.GaussianBlur(radius * 0.08))


def rounded_mask(size, radius):
    mask = Image.new("L", size, 0)
    d = ImageDraw.Draw(mask)
    d.rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return mask


def circle_mask(size):
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, size[0] - 1, size[1] - 1), fill=255)
    return mask


def play_triangle(draw, cx, cy, size, fill, round_radius=None):
    """Draw a right-pointing play triangle centred on (cx, cy)."""
    h = size * 0.86
    w = size * 0.74
    pts = [(cx - w * 0.42, cy - h / 2), (cx - w * 0.42, cy + h / 2), (cx + w * 0.58, cy)]
    draw.polygon(pts, fill=fill)
    if round_radius:
        # soften the corners with small circles
        for (x, y) in pts:
            draw.ellipse((x - round_radius, y - round_radius, x + round_radius, y + round_radius), fill=fill)


def draw_foreground(size, scale=1.0, mark_only=True):
    """Transparent foreground artwork: white A + green play button."""
    s = 432
    big = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(big)

    # Letter "A"
    f = font(FONT_HEAVY, 232)
    bbox = d.textbbox((0, 0), "A", font=f)
    tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
    ax = (s - tw) / 2 - bbox[0]
    ay = 96 - bbox[1]
    # soft drop shadow
    sh = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    ImageDraw.Draw(sh).text((ax, ay + 10), "A", font=f, fill=(0, 0, 0, 150))
    big.alpha_composite(sh.filter(ImageFilter.GaussianBlur(9)))
    d.text((ax, ay), "A", font=f, fill=WHITE)

    # Green play badge under the A
    bx, by, br = s / 2, 318, 62
    d.ellipse((bx - br, by - br + 8, bx + br, by + br + 8), fill=(0, 0, 0, 130))
    big = big.filter(ImageFilter.GaussianBlur(0.01)) if False else big
    d.ellipse((bx - br, by - br, bx + br, by + br), fill=GREEN)
    d.ellipse((bx - br + 5, by - br + 5, bx + br - 5, by + br - 5), outline=GREEN_LIGHT, width=4)
    play_triangle(d, bx + 5, by, 64, WHITE, round_radius=5)

    if scale != 1.0:
        inner = big.resize((int(s * scale), int(s * scale)), Image.LANCZOS)
        big = Image.new("RGBA", (s, s), (0, 0, 0, 0))
        off = ((s - inner.size[0]) // 2, (s - inner.size[1]) // 2)
        big.alpha_composite(inner, off)
    target = (size, size) if size != s else (s, s)
    return big.resize(target, Image.LANCZOS) if size != s else big


def draw_icon(size, round_icon=False):
    s = 864  # 2x supersample of 432 design grid
    bg = Image.new("RGBA", (s, s), BG_TOP)
    grad = vertical_gradient((s, s), BG_TOP, BG_BOTTOM)
    bg.alpha_composite(grad)
    bg.alpha_composite(radial_glow((s, s), (s * 0.5, s * 0.86), s * 0.62, GREEN, 96))
    bg.alpha_composite(radial_glow((s, s), (s * 0.16, s * 0.12), s * 0.45, (90, 120, 255), 34))
    fg = draw_foreground(s)
    bg.alpha_composite(fg)
    mask = circle_mask((s, s)) if round_icon else rounded_mask((s, s), int(s * 0.225))
    out = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    out.paste(bg, (0, 0), mask)
    return out.resize((size, size), Image.LANCZOS)


def draw_banner():
    w, h = 1280, 720
    bg = vertical_gradient((w, h), (22, 21, 32, 255), (12, 11, 18, 255))
    bg.alpha_composite(radial_glow((w, h), (w * 0.5, h * 1.02), w * 0.55, GREEN, 84))
    bg.alpha_composite(radial_glow((w, h), (w * 0.08, h * 0.08), w * 0.42, (60, 110, 255), 40))

    logo = Image.open(os.path.join(BRAND, "logo.png")).convert("RGBA")
    target_w = 850
    logo = logo.resize((target_w, int(logo.height * target_w / logo.width)), Image.LANCZOS)
    # small soft shadow under the logo
    sh = Image.new("RGBA", logo.size, (0, 0, 0, 0))
    alpha = logo.split()[3].point(lambda a: int(a * 0.55))
    sh.putalpha(alpha)
    lx = (w - logo.width) // 2
    ly = 200
    bg.alpha_composite(sh.filter(ImageFilter.GaussianBlur(10)), (lx, ly + 10))
    bg.alpha_composite(logo, (lx, ly))

    d = ImageDraw.Draw(bg)
    tag = "Nonton & Download Anime Subtitle Indonesia"
    f = font(FONT_BOLD, 36)
    tw = d.textlength(tag, font=f)
    d.text(((w - tw) / 2, 468), tag, font=f, fill=MUTED)

    pill = "ANDROID  •  HP & STB / ANDROID TV"
    fp = font(FONT_HEAVY, 28)
    pw = d.textlength(pill, font=fp)
    px0 = (w - pw) / 2 - 34
    py0 = 548
    d.rounded_rectangle((px0, py0, px0 + pw + 68, py0 + 64), radius=32, fill=(41, 160, 59, 56), outline=GREEN, width=3)
    d.text(((w - pw) / 2, py0 + 13), pill, font=fp, fill=(224, 247, 228, 255))
    return bg.convert("RGB").resize((640, 360), Image.LANCZOS)


def save(img, relpath, optimize=True):
    path = os.path.join(RES, relpath)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=optimize)
    print("wrote", os.path.relpath(path, PROJECT), img.size)


def main():
    densities = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for dpi, px in densities.items():
        save(draw_icon(px, False), f"mipmap-{dpi}/ic_launcher.png")
        save(draw_icon(px, True), f"mipmap-{dpi}/ic_launcher_round.png")
        fg_px = px * 108 // 48  # 108dp adaptive foreground
        save(draw_foreground(fg_px), f"mipmap-{dpi}/ic_launcher_foreground.png")

    # TV banner: 320x180dp -> 640x360px at xhdpi.
    save(draw_banner(), "drawable-xhdpi/app_banner.png")

    # Android 12+ splash icon: 288dp canvas (artwork sits inside the inner safe circle).
    save(draw_foreground(1152), "drawable-xxxhdpi/ic_splash_logo.png")

    # Classic splash / error artwork: 180dp mark.
    save(draw_foreground(720, scale=0.95), "drawable-xxxhdpi/splash_logo.png")


if __name__ == "__main__":
    main()
