"""Trim rectangular ground padding and exterior air boxes from swamp camp templates.

Keeps every structural block, floor, wall sign, decoration, container, and interior headroom,
while omitting outer rectangular grass_block corners and exterior air so container_cabins and
marsh_cabin sit organically in swamp / mangrove_swamp shorelines without box cutouts.
"""
from __future__ import annotations

import gzip
import io
from pathlib import Path

import nbtlib as nbt
from nbtlib import Compound, Int, List

ROOT = Path(__file__).resolve().parents[1]
STRUCT_DIR = ROOT / "src/main/resources/data/changed_synergy/structures"

WILD_FLORA = {
    "minecraft:grass",
    "minecraft:tall_grass",
    "minecraft:fern",
    "minecraft:large_fern",
    "minecraft:dandelion",
    "minecraft:poppy",
    "minecraft:blue_orchid",
}

NATURAL_GROUND = {
    "minecraft:grass_block",
    "minecraft:dirt",
    "minecraft:coarse_dirt",
    "minecraft:mud",
    "minecraft:rooted_dirt",
}


def compact_palette(tpl: nbt.File) -> None:
    old_palette = tpl["palette"]
    used = sorted({int(b["state"]) for b in tpl["blocks"]})
    remap = {old_i: new_i for new_i, old_i in enumerate(used)}
    tpl["palette"] = List[Compound]([old_palette[i] for i in used])
    for b in tpl["blocks"]:
        b["state"] = Int(remap[int(b["state"])])


def trim_template(path: Path, show_map: bool = False) -> dict:
    tpl = nbt.load(path)
    sx, sy, sz = map(int, tpl["size"])
    pal = tpl["palette"]
    grid = {tuple(map(int, b["pos"])): str(pal[int(b["state"])]["Name"]) for b in tpl["blocks"]}

    # Core ground-contact footprint columns: only blocks actually resting on y=0
    # (structural blocks at y == 1, or crafted floor blocks like planks at y == 0).
    # Roof eaves high up at y >= 3 should NOT force rectangular grass_block pads underneath!
    core_cols: set[tuple[int, int]] = set()
    for (x, y, z), name in grid.items():
        if name in ("minecraft:air", "minecraft:cave_air", "minecraft:structure_void"):
            continue
        if y == 0:
            if name not in NATURAL_GROUND and name not in WILD_FLORA:
                core_cols.add((x, z))
        elif y == 1:
            if name not in WILD_FLORA:
                core_cols.add((x, z))

    # Organic ground silhouette: ground-contact core + fill small enclosed 1-2 block pockets;
    # keep grass_block strictly under ground-contact structures and courtyard interiors,
    # letting natural swamp mud/grass/water touch walls and eaves organically!
    keep_ground_cols: set[tuple[int, int]] = set(core_cols)
    changed = True
    while changed:
        changed = False
        for x in range(sx):
            for z in range(sz):
                if (x, z) in keep_ground_cols:
                    continue
                nbrs = sum(1 for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (x + dx, z + dz) in keep_ground_cols)
                if nbrs >= 3:
                    keep_ground_cols.add((x, z))
                    changed = True

    # Determine interior/playable air coordinates to keep
    keep_air: set[tuple[int, int, int]] = set()
    for x, z in keep_ground_cols:
        # Clear 4 blocks above kept ground/courtyard
        for yy in range(1, min(sy, 5)):
            keep_air.add((x, yy, z))
    col_struct_ys: dict[tuple[int, int], list[int]] = {}
    for (x, y, z), name in grid.items():
        if name in ("minecraft:air", "minecraft:cave_air", "minecraft:structure_void") or name in WILD_FLORA:
            continue
        if y == 0 and (x, z) not in keep_ground_cols:
            continue
        col_struct_ys.setdefault((x, z), []).append(y)
        for yy in range(y + 1, min(sy, y + 5)):
            keep_air.add((x, yy, z))
    for (x, z), ys in col_struct_ys.items():
        ys.sort()
        for a, b in zip(ys, ys[1:]):
            if 1 < b - a <= 8:
                for yy in range(a + 1, b):
                    keep_air.add((x, yy, z))

    new_blocks: list[Compound] = []
    removed_ground = 0
    removed_flora = 0
    removed_air = 0
    for b in tpl["blocks"]:
        x, y, z = map(int, b["pos"])
        name = str(pal[int(b["state"])]["Name"])
        if y == 0 and (x, z) not in keep_ground_cols and name in NATURAL_GROUND:
            removed_ground += 1
            continue
        if y >= 1 and (x, z) not in keep_ground_cols and name in WILD_FLORA:
            removed_flora += 1
            continue
        if name in ("minecraft:air", "minecraft:cave_air", "minecraft:structure_void"):
            if (x, y, z) not in keep_air:
                removed_air += 1
                continue
        new_blocks.append(b)

    tpl["blocks"] = List[Compound](new_blocks)
    compact_palette(tpl)

    buf = io.BytesIO()
    tpl.write(buf)
    path.write_bytes(gzip.compress(buf.getvalue(), mtime=0))

    if show_map:
        kept_y0 = {(int(b["pos"][0]), int(b["pos"][2])) for b in new_blocks if int(b["pos"][1]) == 0}
        print(f"--- {path.name} trimmed y=0 silhouette ({len(kept_y0)}/{sx * sz} cells) ---")
        for z in range(sz):
            row = "".join("#" if (x, z) in core_cols else ("o" if (x, z) in kept_y0 else ".") for x in range(sx))
            print(f"z={z:2d}: {row}")

    return {
        "file": path.name,
        "kept_ground": len(keep_ground_cols),
        "total_xz": sx * sz,
        "removed_ground": removed_ground,
        "removed_flora": removed_flora,
        "removed_air": removed_air,
        "final_blocks": len(new_blocks),
    }


def main() -> None:
    for fn, show in (("container_cabins.nbt", True), ("container_cabins_fd.nbt", False), ("marsh_cabin.nbt", True)):
        stats = trim_template(STRUCT_DIR / fn, show_map=show)
        print(stats)


if __name__ == "__main__":
    main()
