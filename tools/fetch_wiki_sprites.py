#!/usr/bin/env python3
"""Fetch the offline item-sprite cache from the Chinese Terraria Wiki.

Usage:
  python tools/fetch_wiki_sprites.py <TEdit items.json> [--proxy URL] [--no-download]

<items.json> is TEdit's MS-PL item metadata (src/TEdit.Terraria/Data/items.json).
Only the English item names are used to ask the Terraria Wiki API for
File:<name>.png. The API returns the canonical CDN URL; this script downloads
that exact file and stores it as app/assets/spr_<numeric item id>.png (or .gif).

The icons are from https://terraria.wiki.gg/zh/ and are licensed CC BY-NC-SA
4.0. They are cached for a non-commercial fan tool; see THIRD_PARTY_NOTICES.md,
LICENSES/Terraria-Wiki-CC-BY-NC-SA-4.0.txt and tools/wiki_sprite_index.json.
The top-level flat names are deliberate: Android WebView on the test device
only serves top-level file:///android_asset images, and our WebViewClient maps
https://appassets.local/spr_<id>.<ext> to the same AssetManager files.

Requires `requests` (pip install requests). The proxy flag is optional and is
only used for the HTTPS requests made by this maintainer script.
"""
from __future__ import annotations

import argparse
import json
import sys
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import requests
import urllib3

urllib3.disable_warnings()
API = "https://terraria.wiki.gg/zh/api.php"
UA = "TerrariaEditorAssetFetcher/1.1 (offline editor sprite cache)"
ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "assets"
INDEX = ROOT / "tools" / "wiki_sprite_index.json"


def make_session(proxy: str | None) -> requests.Session:
    s = requests.Session()
    s.verify = False
    if proxy:
        s.proxies = {"https": proxy, "http": proxy}
    s.headers["User-Agent"] = UA
    s.headers["Referer"] = "https://terraria.wiki.gg/zh/"
    return s


def query_metadata(session: requests.Session, items: list[dict]) -> dict:
    by_title: dict[str, dict] = {}
    for start in range(0, len(items), 50):
        chunk = items[start:start + 50]
        titles = "|".join("File:" + it["name"].strip() + ".png" for it in chunk)
        params = {
            "action": "query", "format": "json", "redirects": "1",
            "titles": titles, "prop": "imageinfo", "iiprop": "url|size|mime",
        }
        for attempt in range(5):
            try:
                r = session.get(API, params=params, timeout=35)
                if r.status_code == 200:
                    break
                last = f"HTTP {r.status_code}"
            except Exception as exc:  # pragma: no cover - network dependent
                last = str(exc)
            time.sleep(1.2 * (attempt + 1))
        else:
            print(f"WARN: chunk at {start} failed: {last}", file=sys.stderr)
            continue
        for page in r.json().get("query", {}).get("pages", {}).values():
            if "imageinfo" in page:
                by_title[page["title"]] = page["imageinfo"][0]
        if start % 500 == 0:
            print(f"queried {start} .. {start + len(chunk)}; files {len(by_title)}", flush=True)
    return by_title


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("items_json", type=Path)
    parser.add_argument("--proxy", default=None)
    parser.add_argument("--no-download", action="store_true")
    args = parser.parse_args()

    items = json.loads(args.items_json.read_text(encoding="utf-8"))
    session = make_session(args.proxy)
    by_title = query_metadata(session, items)
    ASSETS.mkdir(parents=True, exist_ok=True)

    index_rows = []
    mapping: dict[str, str] = {}
    missing = []
    for item in sorted(items, key=lambda it: int(it["id"])):
        name = item["name"].strip()
        info = (by_title.get("File:" + name + ".png")
                or by_title.get("File:" + name[0].upper() + name[1:] + ".png"))
        if not info:
            missing.append([int(item["id"]), name])
            continue
        ext = ".gif" if info.get("mime") == "image/gif" or ".gif" in info["url"].lower() else ".png"
        filename = f"spr_{int(item['id'])}{ext}"
        mapping[str(int(item["id"]))] = filename
        index_rows.append({
            "id": int(item["id"]), "name": name,
            "file": info.get("descriptionurl", "").rsplit("/", 1)[-1],
            "width": info.get("width"), "height": info.get("height"),
            "url": info["url"],
        })
    INDEX.write_text(json.dumps({
        "source": "https://terraria.wiki.gg/zh/",
        "license": "CC BY-NC-SA 4.0",
        "sprites": index_rows, "missing": missing,
    }, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    (ASSETS / "sprites.js").write_text(
        "window.TERRARIA_SPRITES=" + json.dumps(mapping, separators=(",", ":")) + ";\n",
        encoding="utf-8")
    print(f"resolved {len(index_rows)} / {len(items)}; missing {len(missing)}; files {len(mapping)}")
    if args.no_download:
        return 0

    local = threading.local()
    def get_session():
        if not hasattr(local, "session"):
            local.session = make_session(args.proxy)
        return local.session

    def fetch(row):
        ext = ".gif" if row["url"].lower().split("?")[0].endswith(".gif") else ".png"
        target = ASSETS / (f"spr_{row['id']}" + ext)
        if target.exists() and target.stat().st_size > 0:
            return "cached"
        for attempt in range(4):
            try:
                r = get_session().get(row["url"], timeout=25)
                if r.status_code == 200 and r.content:
                    target.write_bytes(r.content)
                    return "ok"
            except Exception:
                pass
            time.sleep(0.5 * (attempt + 1))
        return "failed"

    counts = {"ok": 0, "cached": 0, "failed": 0}
    with ThreadPoolExecutor(max_workers=10) as pool:
        futures = [pool.submit(fetch, row) for row in index_rows]
        for index, future in enumerate(as_completed(futures), 1):
            counts[future.result()] += 1
            if index % 500 == 0:
                print(index, counts, flush=True)
    print("download", counts)
    return 0 if counts["failed"] == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main())
