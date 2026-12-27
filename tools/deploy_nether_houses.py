"""Build Nether small-camp templates (FD and FD-free) for inverted_crib and crimson_house.

Applies Nether terrain integration and camp alignment:
1. Trims rectangular 17x17 y=0 nylium/netherrack padding into an organic rounded footprint
   matching ground-contact structure, fences, doors, stairs, and nether wart patches.
2. Strips wild exterior Nether flora and omits exterior air blocks (retaining interior rooms,
   stairs, doorways, ladders, beds, and entity headroom) so Nether cliffs and huge fungi blend
   cleanly without rectangular box cutouts.
3. Cleans foreign mod entity tags (BalmData, CitadelData, structure_gel, curios, caelus) and
   stale UUID/Pos from biped armor stands while preserving their gold armor sets.
4. Marks one kitchen cabinet as Camp Supplies (ChangedSynergyPublicStorage + ChangedSynergyPrivate)
   and curates loot containers (1 nether_bridge chest + 1 bastion_hoglin_stable cabinet per house).
5. Produces both *_fd.nbt (with Farmer's Delight) and FD-free base *.nbt variants.

Usage:
  python tools/deploy_nether_houses.py --dojo <soul_dojo.nbt>
  python tools/deploy_nether_houses.py <inverted_crib.nbt> <crimson_house.nbt>
"""
from __future__ import annotations

from collections import deque
from copy import deepcopy
import gzip
import io
import json
import sys
from pathlib import Path

import nbtlib as nbt
from nbtlib import Byte, Compound, Double, Float, Int, List, String

ROOT = Path(__file__).resolve().parents[1]
STRUCT_DIR = ROOT / "src/main/resources/data/changed_synergy/structures"

PUBLIC_STORAGE_MARKER = "ChangedSynergyPublicStorage"
PRIVATE_STORAGE_MARKER = "ChangedSynergyPrivate"

NATURAL_GROUND = {
    "minecraft:warped_nylium",
    "minecraft:crimson_nylium",
    "minecraft:netherrack",
}

WILD_NETHER_FLORA = {
    "minecraft:warped_roots",
    "minecraft:crimson_roots",
    "minecraft:nether_sprouts",
    "minecraft:warped_fungus",
    "minecraft:crimson_fungus",
    "minecraft:twisting_vines",
    "minecraft:twisting_vines_plant",
}

AIR_NAMES = {"minecraft:air", "minecraft:cave_air", "minecraft:structure_void"}

SPECS = {
    "inverted_crib": {
        "public_store": (12, 3, 8),
        "loot_containers": {
            (5, 3, 12): "minecraft:chests/nether_bridge",
            (12, 3, 9): "minecraft:chests/bastion_hoglin_stable",
        },
        "empty_containers": {(12, 3, 10), (12, 3, 11)},
        "approach_cols": {(6, 1), (7, 1), (13, 2)},
        "cutting_board_fallback": "minecraft:warped_pressure_plate",
        "story_npc": {
            "profile": "changed_synergy:inverted_crib_resident",
            "species": "changed_synergy:latex_warped_fox_male",
            "title_key": "npc.changed_synergy.inverted_crib_resident.title",
            "pos": (6.5, 3.0, 6.5),
            "yaw": 180.0,
            "chest_armor": None,
        },
    },
    "crimson_house": {
        "public_store": (5, 1, 7),
        "loot_containers": {
            (3, 6, 6): "minecraft:chests/nether_bridge",
            (5, 1, 8): "minecraft:chests/bastion_hoglin_stable",
        },
        "empty_containers": set(),
        "approach_cols": {(7, 2), (8, 2), (9, 2)},
        "cutting_board_fallback": "minecraft:crimson_pressure_plate",
        "story_npc": {
            "profile": "changed_synergy:crimson_abode_resident",
            "species": "changed_synergy:latex_crimson_cat_female",
            "title_key": "npc.changed_synergy.crimson_abode_resident.title",
            "pos": (7.5, 1.0, 9.5),
            "yaw": 0.0,
            "chest_armor": "minecraft:golden_chestplate",
        },
        # Upstairs armor stand: chestplate is worn by Crimson Host, replace with leggings + helmet.
        "armor_stand_items": [
            None,
            "minecraft:golden_leggings",
            None,
            "minecraft:golden_helmet",
        ],
    },
}


def state_key(entry: Compound) -> str:
    name = str(entry["Name"])
    props = entry.get("Properties")
    if not props:
        return name
    items = sorted((str(k), str(v)) for k, v in props.items())
    return name + "[" + ",".join(f"{k}={v}" for k, v in items) + "]"


def make_state(name: str, props: dict[str, str] | None = None) -> Compound:
    st = Compound({"Name": String(name)})
    if props:
        st["Properties"] = Compound({k: String(v) for k, v in sorted(props.items())})
    return st


def compact_palette(tpl: nbt.File) -> None:
    old_palette = tpl["palette"]
    used = sorted({int(b["state"]) for b in tpl["blocks"]})
    remap = {old_i: new_i for new_i, old_i in enumerate(used)}
    tpl["palette"] = List[Compound]([old_palette[i] for i in used])
    for b in tpl["blocks"]:
        b["state"] = Int(remap[int(b["state"])])


def clean_entities(tpl: nbt.File) -> None:
    for e in tpl.get("entities", []):
        enbt = e.get("nbt")
        if not isinstance(enbt, Compound):
            continue
        enbt.pop("BalmData", None)
        enbt.pop("CitadelData", None)
        enbt.pop("UUID", None)
        enbt.pop("Pos", None)
        attrs = enbt.get("Attributes")
        if isinstance(attrs, List):
            cleaned_attrs = [
                a for a in attrs
                if isinstance(a, Compound) and str(a.get("Name", "")).startswith(("minecraft:", "forge:"))
            ]
            enbt["Attributes"] = List[Compound](cleaned_attrs)
        caps = enbt.get("ForgeCaps")
        if isinstance(caps, Compound):
            caps.pop("structure_gel:gel_entity", None)
            caps.pop("curios:inventory", None)
            if not caps:
                enbt.pop("ForgeCaps", None)
        fdata = enbt.get("ForgeData")
        if isinstance(fdata, Compound):
            fdata.pop("ChangedSynergyCuriosBacked", None)
            if not fdata:
                enbt.pop("ForgeData", None)


def embed_story_npc(tpl: nbt.File, name: str, spec: dict) -> None:
    npc_spec = spec.get("story_npc")
    if not npc_spec:
        return
    entities = tpl.get("entities")
    if not isinstance(entities, List):
        entities = List[Compound]()
        tpl["entities"] = entities
    # Remove any prior copy of this story NPC before embedding cleanly.
    kept = [
        e for e in entities
        if not (isinstance(e.get("nbt"), Compound)
                and (str(e["nbt"].get("ForgeData", {}).get("ChangedSynergyStoryNpc", {}).get("Profile", "")) == npc_spec["profile"]
                     or str(e["nbt"].get("id", "")) == npc_spec["species"]
                        and bool(e["nbt"].get("ForgeData", {}).get("ChangedSynergyStructureResident", {}).get("Character", 0))))
    ]
    x, y, z = npc_spec["pos"]
    yaw = float(npc_spec["yaw"])
    sx, sy, sz = map(int, tpl["size"])
    npc_nbt = Compound(
        {
            "id": String(npc_spec["species"]),
            "PersistenceRequired": Byte(1),
            "Rotation": List[Float]([Float(yaw), Float(0.0)]),
            "CustomName": String(json.dumps({"translate": npc_spec["title_key"]})),
            "ForgeData": Compound(
                {
                    "ChangedSynergyStructureEyesInitialized": Byte(1),
                    "ChangedSynergyStoryNpc": Compound(
                        {
                            "Profile": String(npc_spec["profile"]),
                        }
                    ),
                    "ChangedSynergyStructureResident": Compound(
                        {
                            "Template": String(name),
                            "LocalPos": List[Double]([Double(x), Double(y), Double(z)]),
                            "Size": List[Int]([Int(sx), Int(sy), Int(sz)]),
                            "Yaw": Float(yaw),
                            "Outfit": String(""),
                            "Camp": Byte(0),
                            "Character": Byte(1),
                            "ReserveOnly": Byte(0),
                        }
                    ),
                }
            ),
        }
    )
    chest_armor = npc_spec.get("chest_armor")
    if chest_armor:
        npc_nbt["ArmorItems"] = List[Compound](
            [
                Compound(),
                Compound(),
                Compound(
                    {
                        "id": String(chest_armor),
                        "Count": Byte(1),
                        "tag": Compound({"Damage": Int(0)}),
                    }
                ),
                Compound(),
            ]
        )
        npc_nbt["ArmorDropChances"] = List[Float]([Float(0.0), Float(0.0), Float(0.0), Float(0.0)])

    kept.append(
        Compound(
            {
                "pos": List[Double]([Double(x), Double(y), Double(z)]),
                "blockPos": List[Int]([Int(int(x)), Int(int(y)), Int(int(z))]),
                "nbt": npc_nbt,
            }
        )
    )
    tpl["entities"] = List[Compound](kept)


def apply_storage_and_loot(tpl: nbt.File, spec: dict) -> tuple[int, int, int]:
    pal = tpl["palette"]
    public_count = 0
    loot_count = 0
    emptied_count = 0
    pub_pos = spec["public_store"]
    loot_map: dict[tuple[int, int, int], str] = spec["loot_containers"]
    empty_set: set[tuple[int, int, int]] = spec["empty_containers"]

    for b in tpl["blocks"]:
        pos = tuple(map(int, b["pos"]))
        name = str(pal[int(b["state"])]["Name"])
        if "nbt" not in b:
            continue
        tag = b["nbt"]
        if isinstance(tag, Compound):
            tag.pop("ForgeCaps", None)
        if pos == pub_pos:
            be_id = "farmersdelight:cabinet" if name.startswith("farmersdelight:") else "minecraft:barrel"
            b["nbt"] = Compound(
                {
                    "id": String(be_id),
                    "Items": List[Compound](),
                    "CustomName": String('{"translate":"container.changed_synergy.camp_supplies"}'),
                    "ForgeData": Compound(
                        {
                            PUBLIC_STORAGE_MARKER: Byte(1),
                            PRIVATE_STORAGE_MARKER: Byte(1),
                        }
                    ),
                }
            )
            public_count += 1
        elif pos in loot_map:
            be_id = str(tag.get("id", "minecraft:chest"))
            b["nbt"] = Compound(
                {
                    "id": String(be_id),
                    "LootTable": String(loot_map[pos]),
                    "ForgeData": Compound(),
                }
            )
            loot_count += 1
        elif pos in empty_set:
            be_id = str(tag.get("id", "farmersdelight:cabinet"))
            b["nbt"] = Compound(
                {
                    "id": String(be_id),
                    "Items": List[Compound](),
                    "ForgeData": Compound(),
                }
            )
            emptied_count += 1

    assert public_count == 1, f"Expected 1 public store at {pub_pos}, found {public_count}"
    assert loot_count == len(loot_map), f"Expected {len(loot_map)} loot containers, found {loot_count}"
    return public_count, loot_count, emptied_count


def trim_organic_nether(tpl: nbt.File, spec: dict) -> dict:
    sx, sy, sz = map(int, tpl["size"])
    pal = tpl["palette"]
    grid = {tuple(map(int, b["pos"])): str(pal[int(b["state"])]["Name"]) for b in tpl["blocks"]}

    # Core ground-contact footprint: crafted floors / soul_sand at y=0, or non-flora blocks at y=1.
    natural_ground = NATURAL_GROUND.union(spec.get("padding", ()))
    core_cols: set[tuple[int, int]] = set(spec.get("approach_cols", set()))
    for (x, y, z), name in grid.items():
        if name in AIR_NAMES:
            continue
        if y == 0 and name not in natural_ground:
            core_cols.add((x, z))
        elif y == 1 and name not in WILD_NETHER_FLORA:
            core_cols.add((x, z))
        elif y in (2, 3) and name not in WILD_NETHER_FLORA and not name.endswith("_wart_block") and "vine" not in name:
            # Raised floors (like inverted_crib's y=2..3 chamber sitting on y=1 wart cap) stay grounded.
            core_cols.add((x, z))

    # Fill enclosed interior pockets iteratively (organic rounded hull, never a square slab).
    keep_ground_cols: set[tuple[int, int]] = set(core_cols)
    changed = True
    while changed:
        changed = False
        for x in range(sx):
            for z in range(sz):
                if (x, z) in keep_ground_cols:
                    continue
                nbrs = sum(
                    1 for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))
                    if (x + dx, z + dz) in keep_ground_cols
                )
                if nbrs >= 3:
                    keep_ground_cols.add((x, z))
                    changed = True

    # Interior & playable air:
    # 1. 3D enclosed interior (air unreachable from the 6 outer faces of the box)
    # 2. 2D per-slice enclosed interior (air inside walls on each horizontal slice y >= 1)
    # 3. 2D scanline interior (air strictly between walls along both X and Z on each slice y >= 1,
    #    catching open doorways/windows/stairwells without carving exterior corners)
    # 4. Vertical floor-to-roof interior (under overhanging roofs/porches/balconies)
    # 5. Headroom above kept ground, doors, stairs, ladders, furniture, and entities.
    def is_passable(pos: tuple[int, int, int]) -> bool:
        bn = grid.get(pos, "minecraft:air")
        return bn in AIR_NAMES or bn in WILD_NETHER_FLORA

    keep_air: set[tuple[int, int, int]] = set()

    # (1) 3D exterior flood-fill -> complement is enclosed interior
    outside_3d: set[tuple[int, int, int]] = set()
    q3: deque[tuple[int, int, int]] = deque()
    for x in range(sx):
        for y in range(sy):
            for z in range(sz):
                if x in (0, sx - 1) or y == sy - 1 or z in (0, sz - 1):
                    p = (x, y, z)
                    if is_passable(p) and p not in outside_3d:
                        outside_3d.add(p)
                        q3.append(p)
    while q3:
        cx, cy, cz = q3.popleft()
        for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            np = (cx + dx, cy + dy, cz + dz)
            if 0 <= np[0] < sx and 0 <= np[1] < sy and 0 <= np[2] < sz and np not in outside_3d and is_passable(np):
                outside_3d.add(np)
                q3.append(np)
    for x in range(sx):
        for y in range(1, sy):
            for z in range(sz):
                p = (x, y, z)
                if p not in outside_3d and grid.get(p) in AIR_NAMES:
                    keep_air.add(p)

    # (2) 2D per-slice flood-fill + (3) 2D cross-scanline interior
    for y in range(1, sy):
        outside_2d: set[tuple[int, int]] = set()
        q2: deque[tuple[int, int]] = deque()
        for x in range(sx):
            for z in range(sz):
                if x in (0, sx - 1) or z in (0, sz - 1):
                    if is_passable((x, y, z)) and (x, z) not in outside_2d:
                        outside_2d.add((x, z))
                        q2.append((x, z))
        while q2:
            cx, cz = q2.popleft()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, nz = cx + dx, cz + dz
                if 0 <= nx < sx and 0 <= nz < sz and (nx, nz) not in outside_2d and is_passable((nx, y, nz)):
                    outside_2d.add((nx, nz))
                    q2.append((nx, nz))
        row_bounds: dict[int, tuple[int, int]] = {}
        col_bounds: dict[int, tuple[int, int]] = {}
        for x in range(sx):
            for z in range(sz):
                if not is_passable((x, y, z)):
                    lo, hi = row_bounds.get(z, (x, x))
                    row_bounds[z] = (min(lo, x), max(hi, x))
                    clo, chi = col_bounds.get(x, (z, z))
                    col_bounds[x] = (min(clo, z), max(chi, z))
        for x in range(sx):
            for z in range(sz):
                if grid.get((x, y, z)) not in AIR_NAMES:
                    continue
                if (x, z) not in outside_2d:
                    keep_air.add((x, y, z))
                    continue
                rb = row_bounds.get(z)
                cb = col_bounds.get(x)
                if rb and cb and rb[0] < x < rb[1] and cb[0] < z < cb[1]:
                    keep_air.add((x, y, z))

    # (4) + (5) Headroom above kept ground, vertical floor-to-roof spans, doors/stairs/furniture/entities
    for x, z in keep_ground_cols:
        for yy in range(1, min(sy, 5)):
            keep_air.add((x, yy, z))

    col_struct_ys: dict[tuple[int, int], list[int]] = {}
    for (x, y, z), name in grid.items():
        if name in AIR_NAMES or name in WILD_NETHER_FLORA:
            continue
        if y == 0 and (x, z) not in keep_ground_cols:
            continue
        col_struct_ys.setdefault((x, z), []).append(y)
        if any(k in name for k in ("door", "gate", "stairs", "ladder", "bed", "chair", "table", "cabinet", "chest", "smoker", "carpeting")):
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    for yy in range(y, min(sy, y + 4)):
                        keep_air.add((x + dx, yy, z + dz))
        else:
            for yy in range(y + 1, min(sy, y + 4)):
                keep_air.add((x, yy, z))

    for (x, z), ys in col_struct_ys.items():
        ys.sort()
        for a, b in zip(ys, ys[1:]):
            if 1 < b - a <= 14:
                for yy in range(a + 1, b):
                    keep_air.add((x, yy, z))

    for e in tpl.get("entities", []):
        ep = e.get("blockPos")
        if ep and len(ep) == 3:
            ex, ey, ez = map(int, ep)
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    for yy in range(ey, min(sy, ey + 3)):
                        keep_air.add((ex + dx, yy, ez + dz))

    # Strip wild vines/flora that stand on trimmed ground outside keep_ground_cols.
    new_blocks: list[Compound] = []
    removed_ground = 0
    removed_flora = 0
    removed_air = 0
    for b in tpl["blocks"]:
        x, y, z = map(int, b["pos"])
        name = str(pal[int(b["state"])]["Name"])
        if y == 0 and (x, z) not in keep_ground_cols and name in natural_ground:
            removed_ground += 1
            continue
        if y >= 1 and (x, z) not in keep_ground_cols and name in WILD_NETHER_FLORA:
            removed_flora += 1
            continue
        if name in AIR_NAMES:
            if (x, y, z) not in keep_air:
                removed_air += 1
                continue
        new_blocks.append(b)

    tpl["blocks"] = List[Compound](new_blocks)
    return {
        "kept_ground": len(keep_ground_cols),
        "removed_ground": removed_ground,
        "removed_flora": removed_flora,
        "removed_air": removed_air,
        "final_blocks": len(new_blocks),
    }


def convert_to_non_fd(fd_tpl: nbt.File, spec: dict) -> nbt.File:
    tpl = deepcopy(fd_tpl)
    palette = list(tpl["palette"])
    key_to_idx = {state_key(st): i for i, st in enumerate(palette)}

    def ensure(name: str, props: dict[str, str] | None = None) -> int:
        st = make_state(name, props)
        k = state_key(st)
        if k not in key_to_idx:
            key_to_idx[k] = len(palette)
            palette.append(st)
        return key_to_idx[k]

    for b in tpl["blocks"]:
        st = palette[int(b["state"])]
        name = str(st["Name"])
        if not name.startswith("farmersdelight:"):
            continue
        props = {str(k): str(v) for k, v in st.get("Properties", {}).items()}
        if name in ("farmersdelight:warped_cabinet", "farmersdelight:crimson_cabinet"):
            b["state"] = Int(ensure("minecraft:barrel", {"facing": props.get("facing", "north"), "open": "false"}))
            if "nbt" in b and isinstance(b["nbt"], Compound):
                b["nbt"]["id"] = String("minecraft:barrel")
            else:
                b["nbt"] = Compound({"id": String("minecraft:barrel"), "Items": List[Compound](), "ForgeData": Compound()})
        elif name in ("farmersdelight:rope_fence", "farmersdelight:rope_fence_gate"):
            replacement = "minecraft:crimson_fence_gate" if name.endswith("_gate") else "minecraft:crimson_fence"
            b["state"] = Int(ensure(replacement, props))
        elif name == "farmersdelight:rope":
            # The rope runs up the east face of the dojo's solid west wall.
            b["state"] = Int(ensure("minecraft:ladder", {"facing": "east", "waterlogged": "false"}))
        elif name in ("farmersdelight:full_tatami_mat", "farmersdelight:half_tatami_mat"):
            carpet = "minecraft:white_carpet" if "full_" in name else "minecraft:light_gray_carpet"
            b["state"] = Int(ensure(carpet))
        elif name == "farmersdelight:cooking_pot":
            b["state"] = Int(ensure("minecraft:cauldron"))
            b.pop("nbt", None)
        elif name == "farmersdelight:skillet":
            b["state"] = Int(ensure("minecraft:heavy_weighted_pressure_plate", {"powered": "false"}))
            b.pop("nbt", None)
        elif name == "farmersdelight:cutting_board":
            b["state"] = Int(ensure(spec["cutting_board_fallback"], {"powered": "false"}))
            b.pop("nbt", None)
        elif name == "farmersdelight:honey_glazed_ham_block":
            b["state"] = Int(ensure("minecraft:cake", {"bites": "0"}))
            b.pop("nbt", None)
        else:
            raise ValueError(f"Unhandled Farmer's Delight block: {name}")

    tpl["palette"] = List[Compound](palette)
    compact_palette(tpl)

    for p in tpl["palette"]:
        assert "farmersdelight" not in str(p["Name"]), f"Leftover FD block: {p}"
    for b in tpl["blocks"]:
        if "nbt" in b:
            assert "farmersdelight" not in str(b["nbt"]), f"Leftover FD BE: {b}"
    for e in tpl.get("entities", []):
        assert "farmersdelight" not in str(e), f"Leftover FD entity: {e}"
    return tpl


def write_nbt(tpl: nbt.File, dest: Path) -> None:
    buf = io.BytesIO()
    tpl.write(buf)
    dest.write_bytes(gzip.compress(buf.getvalue(), mtime=0))


def update_armor_stands(tpl: nbt.File, spec: dict) -> None:
    items = spec.get("armor_stand_items")
    if not items:
        return
    updated = 0
    for e in tpl.get("entities", []):
        enbt = e.get("nbt")
        if not isinstance(enbt, Compound) or str(enbt.get("id", "")) != "changed:biped_armor_stand":
            continue
        enbt["ArmorItems"] = List[Compound](
            [
                Compound({"id": String(item_id), "Count": Byte(1), "tag": Compound({"Damage": Int(0)})})
                if item_id else Compound()
                for item_id in items
            ]
        )
        updated += 1
    assert updated == 1, f"Expected 1 biped armor stand to update, found {updated}"


def process_one(name: str, src: Path) -> dict:
    spec = SPECS[name]
    tpl = nbt.load(src)
    clean_entities(tpl)
    update_armor_stands(tpl, spec)
    embed_story_npc(tpl, name, spec)
    stats = trim_organic_nether(tpl, spec)
    pub, loot, emptied = apply_storage_and_loot(tpl, spec)
    compact_palette(tpl)

    fd_dest = STRUCT_DIR / f"{name}_fd.nbt"
    base_dest = STRUCT_DIR / f"{name}.nbt"
    write_nbt(tpl, fd_dest)

    base_tpl = convert_to_non_fd(tpl, spec)
    write_nbt(base_tpl, base_dest)

    stats.update(
        {
            "name": name,
            "public_stores": pub,
            "loot_containers": loot,
            "emptied_containers": emptied,
            "fd_blocks": len(tpl["blocks"]),
            "base_blocks": len(base_tpl["blocks"]),
            "fd_bytes": fd_dest.stat().st_size,
            "base_bytes": base_dest.stat().st_size,
        }
    )
    return stats


def deploy_dojo(src: Path) -> None:
    """Keep the unoccupied dojo's original loot, painting, baton stand and two wart plots."""
    tpl = nbt.load(src)
    if tuple(tpl["size"]) != (18, 15, 17):
        raise ValueError("Review the ladder wall and gate approach for the new dimensions")
    clean_entities(tpl)
    for entity in tpl["entities"]:
        tag = entity["nbt"]
        if tag["id"] == "minecraft:painting":
            # StructureNbtRebaser uses the local hanging anchor, not the exported world.
            for axis in "XYZ":
                tag.pop("Tile" + axis, None)
    spec = {
        "padding": {"minecraft:soul_soil", "minecraft:soul_sand"},
        "approach_cols": {(x, z) for x in range(14, 17) for z in range(7, 10)} | {(17, 8)},
        "cutting_board_fallback": "minecraft:crimson_pressure_plate",
    }
    stats = trim_organic_nether(tpl, spec)
    if all(c["Name"] == "changed:none" for c in tpl.get("latexCoverPalette", [])):
        tpl.pop("latexCovers", None)
        tpl.pop("latexCoverPalette", None)
    compact_palette(tpl)
    base = convert_to_non_fd(tpl, spec)
    write_nbt(base, STRUCT_DIR / "soul_dojo.nbt")
    write_nbt(tpl, STRUCT_DIR / "soul_dojo_fd.nbt")
    print(json.dumps(stats))


def main() -> None:
    if len(sys.argv) == 3 and sys.argv[1] == "--dojo":
        deploy_dojo(Path(sys.argv[2]))
        return
    if len(sys.argv) != 3:
        raise SystemExit("Usage: python tools/deploy_nether_houses.py <inverted_crib.nbt> <crimson_house.nbt>")
    reports = [
        process_one("inverted_crib", Path(sys.argv[1])),
        process_one("crimson_house", Path(sys.argv[2])),
    ]
    print(json.dumps(reports, indent=2))


if __name__ == "__main__":
    main()
