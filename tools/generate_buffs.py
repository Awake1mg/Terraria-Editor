#!/usr/bin/env python3
"""Build app/assets/buffs.js from local Terraria metadata.

Usage:
  python tools/generate_buffs.py <Il2CppDumper dump.cs> <TEdit zh-Hans.json>

The dump's `class BuffID` gives the numeric constants (game metadata). TEdit's
zh-Hans.json provides keyed Chinese names/descriptions under "buffs" (MS-PL).
Only the two-column display mapping is written; see THIRD_PARTY_NOTICES.md.
"""
import json
import re
import sys
from pathlib import Path


def main() -> int:
    if len(sys.argv) != 3:
        print(__doc__)
        return 2
    dump = Path(sys.argv[1]).read_text(encoding="utf-8")
    start = dump.index("public class BuffID //")
    end = dump.find("\npublic class ", start + 20)
    block = dump[start:end]
    pairs = [(int(value), name) for name, value in
             re.findall(r"public const int (\w+) = (\d+);", block)]
    loc = json.loads(Path(sys.argv[2]).read_text(encoding="utf-8")).get("buffs", {})
    mapping = {}
    for value, key in sorted(pairs):
        entry = loc.get(key)
        if not isinstance(entry, dict):
            continue
        name = entry.get("name")
        if not name or "{$" in name or str(name).startswith("ItemName."):
            continue
        mapping[str(value)] = {
            "name": name,
            "desc": entry.get("description", ""),
            "key": key,
        }
    out = Path(__file__).resolve().parents[1] / "app" / "assets" / "buffs.js"
    out.write_text(
        "window.TERRARIA_BUFFS=" + json.dumps(mapping, ensure_ascii=False,
                                              separators=(",", ":")) + ";\n",
        encoding="utf-8",
    )
    print(f"Wrote {out}: {len(mapping)} buffs")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
