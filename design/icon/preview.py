import cairosvg, io, os, math
from PIL import Image, ImageDraw, ImageFont
D = os.path.dirname(os.path.abspath(__file__))
def render(svgfile, px):
    return Image.open(io.BytesIO(cairosvg.svg2png(url=os.path.join(D, svgfile), output_width=px, output_height=px))).convert("RGBA")
def mask(img, kind):
    s = img.size[0]; m = Image.new("L", (s * 4, s * 4), 0); d = ImageDraw.Draw(m)
    if kind == "circle": d.ellipse([0, 0, s * 4 - 1, s * 4 - 1], fill=255)
    elif kind == "squircle":
        n = 5.0; pts = []
        for i in range(720):
            a = 2 * math.pi * i / 720; c, sn = math.cos(a), math.sin(a)
            x = abs(c) ** (2 / n) * (1 if c >= 0 else -1); y = abs(sn) ** (2 / n) * (1 if sn >= 0 else -1)
            pts.append(((x + 1) * s * 2, (y + 1) * s * 2))
        d.polygon(pts, fill=255)
    elif kind == "rounded": d.rounded_rectangle([0, 0, s * 4 - 1, s * 4 - 1], radius=s * 4 * 0.22, fill=255)
    m = m.resize((s, s), Image.LANCZOS); out = Image.new("RGBA", (s, s), (0, 0, 0, 0)); out.paste(img, (0, 0), m); return out
def adaptive(px):
    # adaptive icon: 108dp layer, visible 72dp viewport (crop the middle 2/3)
    big = render("icon_full.svg", int(px * 1.5)); o = int(px * 0.25)
    return big.crop((o, o, o + px, o + px))
def board(path, wall=(32, 34, 40)):
    W, H = 1500, 980; b = Image.new("RGBA", (W, H), wall + (255,)); d = ImageDraw.Draw(b)
    x = 40
    for k in ("circle", "squircle", "rounded"):
        b.alpha_composite(mask(adaptive(300), k), (x, 40)); x += 340
    # themed (monochrome) preview
    fg = adaptive(300); r, g, bb, a = fg.split()
    lum = fg.convert("L").point(lambda v: 255 if v > 128 else 0)
    th = Image.new("RGBA", (300, 300), (214, 227, 255, 255)); ink = Image.new("RGBA", (300, 300), (24, 46, 92, 255))
    th.paste(ink, (0, 0), lum); b.alpha_composite(mask(th, "circle"), (x, 40))
    # launcher sizes at 1:1 (mdpi..xxxhdpi), on dark and light wallpapers
    x = 40; y = 400
    for px in (48, 72, 96, 144, 192):
        b.alpha_composite(mask(adaptive(px), "circle"), (x, y)); x += px + 30
    light = Image.new("RGBA", (W, 260), (236, 232, 226, 255)); b.alpha_composite(light, (0, 640)); x = 40
    for px in (48, 72, 96, 144, 192):
        b.alpha_composite(mask(adaptive(px), "squircle"), (x, 670)); x += px + 30
    b.alpha_composite(render("icon_full.svg", 512).resize((420, 420), Image.LANCZOS), (1040, 400))
    b.save(path)
if __name__ == "__main__":
    import sys; board(sys.argv[1] if len(sys.argv) > 1 else os.path.join(D, "preview.png"))
