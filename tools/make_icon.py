#!/usr/bin/env python3
"""Draw the original pixel-tree launcher icon using Pillow (no external assets)."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
S = 1024


def main() -> None:
    bg = Image.new("RGBA", (S, S), "#0b2019")
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((170, 90, 854, 774), fill=(74, 220, 155, 150))
    glow = glow.filter(ImageFilter.GaussianBlur(135))
    bg.alpha_composite(glow)

    d = ImageDraw.Draw(bg)
    # subtle tile grid
    for i in range(0, S, 128):
        d.line((i, 0, i, S), fill=(190, 236, 211, 18), width=3)
        d.line((0, i, S, i), fill=(190, 236, 211, 18), width=3)

    def block(x, y, w, h, color, radius=24):
        d.rounded_rectangle((x, y, x + w, y + h), radius=radius, fill=color)

    # shadow
    d.ellipse((280, 814, 744, 878), fill=(0, 0, 0, 110))
    # trunk
    block(472, 520, 84, 332, "#9c6a3a", 22)
    block(495, 520, 28, 332, "#d59a51", 12)
    # foliage clusters, chunky pixel silhouette
    block(384, 156, 270, 112, "#226d56", 46)
    block(278, 230, 486, 160, "#2c8d6a", 52)
    block(228, 342, 576, 154, "#3ab27f", 58)
    block(294, 458, 452, 118, "#51c791", 50)
    block(390, 250, 100, 54, "#b2f7d4", 20)
    block(300, 364, 130, 62, "#9beec3", 24)
    block(592, 372, 112, 48, "#8ee6ba", 22)
    block(398, 472, 110, 50, "#baf9d8", 22)
    block(646, 274, 64, 56, "#78dba9", 20)
    # gold star on the canopy
    star = [(510, 182), (544, 256), (626, 266), (566, 324), (580, 402),
            (510, 364), (440, 402), (454, 324), (394, 266), (476, 256)]
    d.polygon(star, fill="#f5c96c")
    d.polygon([(510, 214), (529, 260), (578, 267), (542, 300), (552, 346),
               (510, 323), (468, 346), (478, 300), (442, 267), (491, 260)], fill="#ffe4a3")
    # little gold blocks in the trunk
    block(492, 662, 44, 44, "#f4c971", 10)
    block(492, 760, 44, 44, "#f4c971", 10)
    # floating pixels
    block(826, 180, 40, 40, "#f4c971", 8)
    block(872, 264, 22, 22, "#f4c971", 5)
    block(142, 552, 34, 34, "#67dca5", 8)
    block(174, 650, 18, 18, "#67dca5", 4)
    block(790, 742, 26, 26, "#67dca5", 6)

    bg = bg.resize((512, 512), Image.Resampling.LANCZOS)
    docs = ROOT / "docs"
    docs.mkdir(exist_ok=True)
    bg.save(docs / "icon-512.png")
    for name, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        folder = ROOT / "app" / "res" / f"mipmap-{name}"
        folder.mkdir(parents=True, exist_ok=True)
        bg.resize((size, size), Image.Resampling.LANCZOS).save(folder / "ic_launcher.png")
    print("Icons written.")


if __name__ == "__main__":
    main()
