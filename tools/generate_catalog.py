#!/usr/bin/env python3
"""Build app/assets/catalog.js from TEdit's MS-PL-licensed game metadata.

Usage:
  python tools/generate_catalog.py <items.json> <prefixes.json> <zh-Hans.json>

The source metadata lives in TEdit/Terraria-Map-Editor under
src/TEdit.Terraria/Data. Only ID/name/max-stack data is transformed here.
The generated catalog is a derivative of that data and is distributed under
the Microsoft Public License (MS-PL); see THIRD_PARTY_NOTICES.md and LICENSES/.
"""
import json
import sys
from pathlib import Path


def main() -> int:
    if len(sys.argv) != 4:
        print(__doc__)
        return 2
    items_path, prefixes_path, locale_path = map(Path, sys.argv[1:])
    items = json.loads(items_path.read_text(encoding="utf-8"))
    prefixes = json.loads(prefixes_path.read_text(encoding="utf-8"))
    locale = json.loads(locale_path.read_text(encoding="utf-8"))
    zh_items = locale.get("items", {})
    zh_prefixes = locale.get("prefixes", {})

    item_rows = {}
    for item in items:
        item_id = int(item["id"])
        if item_id <= 0:
            continue
        key = item.get("key")
        name = zh_items.get(key) if key else None
        if not isinstance(name, str) or not name.strip() or "{$" in name:
            name = item.get("name") or key or f"Item {item_id}"
        max_stack = int(item.get("maxStackSize") or 9999)
        item_rows[item_id] = [item_id, name.strip(), max_stack]

    prefix_rows = {}
    for prefix in prefixes:
        prefix_id = int(prefix.get("id", 0))
        key = prefix.get("key")
        name = zh_prefixes.get(key) if key else None
        if not isinstance(name, str) or not name.strip():
            name = str(prefix.get("name", "")).strip()
        prefix_rows[prefix_id] = [prefix_id, name or ("无" if prefix_id == 0 else f"修饰词 {prefix_id}")]

    catalog = {
        "source": "TEdit/Terraria-Map-Editor (MS-PL), game metadata",
        "items": [item_rows[i] for i in sorted(item_rows)],
        "prefixes": [prefix_rows[i] for i in sorted(prefix_rows)],
        "maxItemId": max(item_rows),
        "maxPrefixId": max(prefix_rows),
    }
    out_path = Path(__file__).resolve().parents[1] / "app" / "assets" / "catalog.js"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(
        "window.TERRARIA_CATALOG=" + json.dumps(catalog, ensure_ascii=False, separators=(",", ":")) + ";\n",
        encoding="utf-8",
    )
    print(f"Wrote {out_path} ({out_path.stat().st_size} bytes): "
          f"{len(catalog['items'])} items, {len(catalog['prefixes'])} prefixes")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
