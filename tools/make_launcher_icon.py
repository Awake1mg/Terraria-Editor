"""Build the launcher icons from the supplied mountain background and Terraria's Colorful Wrench."""
from pathlib import Path

from PIL import Image, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
BACKGROUND = ROOT / "branding" / "ic_launcher_background.png"
WRENCH = ROOT / "app" / "assets" / "spr_3625.png"  # Terraria item 3625: 五彩扳手 / Colorful Wrench


def build_master() -> Image.Image:
    background = Image.open(BACKGROUND).convert("RGBA").resize((108, 108), Image.Resampling.LANCZOS)
    wrench = Image.open(WRENCH).convert("RGBA").resize((68, 68), Image.Resampling.LANCZOS)
    shadow_alpha = wrench.getchannel("A").filter(ImageFilter.GaussianBlur(2.0)).point(lambda v: int(v * 0.55))
    shadow = Image.new("RGBA", wrench.size, (5, 22, 28, 0))
    shadow.putalpha(shadow_alpha)
    x = y = (108 - 68) // 2
    background.alpha_composite(shadow, (x, y + 2))
    background.alpha_composite(wrench, (x, y))
    return background


def main() -> None:
    master = build_master()
    preview = master.resize((432, 432), Image.Resampling.NEAREST)
    preview.save(ROOT / "docs" / "screenshots" / "app-icon.png")
    for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        icon = master.resize((size, size), Image.Resampling.LANCZOS)
        icon.save(ROOT / "app" / "res" / f"mipmap-{density}" / "ic_launcher.png")
    print("Wrote launcher icons and docs/screenshots/app-icon.png")


if __name__ == "__main__":
    main()
