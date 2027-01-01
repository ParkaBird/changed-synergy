"""Build canopy_village_fd.nbt and FD-free canopy_village.nbt from the authored template.

Applies natural-camp alignment and jungle terrain integration:
1. Strips baked flat-ground wild flora (grass, tall grass, flowers, melons, detached ground bushes)
   and the stray dirt block at (17, 2, 9) so real jungle terrain and vegetation remain intact.
2. Omits exterior air blocks (keeping interior headroom around floors, stairs, beds, farms,
   climbing ropes, and entities) so hillside terrain and surrounding jungle trees are never sheared.
3. Shares only the campfire double chest. The supply deck chests are ordinary loot.
   All barrels and bedroom chests remain private.
4. Strips foreign mod entity tags (structure_gel, BalmData, CitadelData, curios:inventory).
5. Places the Ranger and five residents in both variants.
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
from nbtlib import Byte, Compound, Int, List, String

ROOT = Path(__file__).resolve().parents[1]
STRUCT_DIR = ROOT / "src/main/resources/data/changed_synergy/structures"

PUBLIC_STORAGE_MARKER = "ChangedSynergyPublicStorage"
PUBLIC_CHEST_POSITIONS = {(33, 31, 25), (34, 31, 25)}
LOOT_CHEST_POSITIONS = {(6, 10, 6), (6, 10, 7), (13, 10, 9)}

CURATED_LOOT: dict[tuple[int, int, int], str] = {
    (6, 10, 6): "changed_synergy:chests/canopy_village_pantry",
    (13, 10, 9): "changed_synergy:chests/canopy_village_supplies",
    (6, 10, 9): "changed_synergy:chests/canopy_village_supplies",
    (24, 11, 22): "changed_synergy:chests/canopy_village_supplies",
    (13, 16, 21): "changed_synergy:chests/canopy_village_supplies",
    (38, 17, 36): "changed_synergy:chests/canopy_village_pantry",
    (3, 21, 39): "changed_synergy:chests/canopy_village_supplies",
    (8, 35, 21): "changed_synergy:chests/canopy_village_cache",
    (11, 35, 18): "changed_synergy:chests/canopy_village_pantry",
    (16, 35, 18): "changed_synergy:chests/canopy_village_pantry",
}

WILD_GROUND_FLORA = {
    "minecraft:grass",
    "minecraft:tall_grass",
    "minecraft:fern",
    "minecraft:large_fern",
    "minecraft:dandelion",
    "minecraft:poppy",
    "minecraft:cornflower",
    "minecraft:azure_bluet",
    "minecraft:melon",
}

PURE_NATURE_BLOCKS = {
    "minecraft:air",
    "minecraft:cave_air",
    "minecraft:structure_void",
    "minecraft:jungle_leaves",
    "minecraft:vine",
    "minecraft:bamboo",
    "minecraft:cocoa",
    "minecraft:jungle_log",
}

STRAY_POSITIONS = {(17, 2, 9)}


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


def find_detached_ground_bush_cells(grid: dict[tuple[int, int, int], str]) -> set[tuple[int, int, int]]:
    """Find connected components of jungle_leaves (and stray dirt on top) whose max Y <= 2."""
    visited: set[tuple[int, int, int]] = set()
    removable: set[tuple[int, int, int]] = set(STRAY_POSITIONS)
    for pos, name in grid.items():
        if name != "minecraft:jungle_leaves" or pos[1] > 2 or pos in visited:
            continue
        comp: list[tuple[int, int, int]] = []
        queue = deque([pos])
        visited.add(pos)
        max_y = pos[1]
        touches_structure = False
        while queue:
            cx, cy, cz = queue.popleft()
            comp.append((cx, cy, cz))
            max_y = max(max_y, cy)
            for dx, dy, dz in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
                npos = (cx + dx, cy + dy, cz + dz)
                nname = grid.get(npos, "minecraft:air")
                if nname == "minecraft:jungle_leaves" and npos not in visited:
                    visited.add(npos)
                    queue.append(npos)
                elif nname not in (
                    "minecraft:air",
                    "minecraft:jungle_leaves",
                    "minecraft:jungle_log",
                    "minecraft:vine",
                    "minecraft:bamboo",
                    "minecraft:dirt",
                ) and nname not in WILD_GROUND_FLORA:
                    touches_structure = True
        if max_y <= 2 and not touches_structure:
            removable.update(comp)
    return removable


def compute_keep_air(
    sx: int,
    sy: int,
    sz: int,
    grid: dict[tuple[int, int, int], str],
    entities: list,
) -> set[tuple[int, int, int]]:
    """Return air coordinates required for interior headroom, walkways, stairs, ropes, and entities."""
    keep: set[tuple[int, int, int]] = set()

    def add_box(x0: int, x1: int, y0: int, y1: int, z0: int, z1: int) -> None:
        for x in range(max(0, x0), min(sx, x1 + 1)):
            for y in range(max(0, y0), min(sy, y1 + 1)):
                for z in range(max(0, z0), min(sz, z1 + 1)):
                    keep.add((x, y, z))

    structural_cols: dict[tuple[int, int], list[int]] = {}
    for (x, y, z), name in grid.items():
        if name in PURE_NATURE_BLOCKS:
            continue
        structural_cols.setdefault((x, z), []).append(y)
        # Keep playable headroom above every structural/floor/furniture block
        add_box(x, x, y + 1, y + 4, z, z)
        # Keep climbing ropes, doors, gates, stairs, and entrance steps clear horizontally
        if (
            "rope" in name
            or "ladder" in name
            or "door" in name
            or "gate" in name
            or "stair" in name
            or (y <= 3 and ("slab" in name or "fence" in name))
        ):
            add_box(x - 1, x + 1, y, y + 2, z - 1, z + 1)

    # Keep enclosed interior room heights clear between structural floor & roof
    for (x, z), ys in structural_cols.items():
        ys.sort()
        for a, b in zip(ys, ys[1:]):
            if 1 < b - a <= 7:
                for yy in range(a + 1, b):
                    keep.add((x, yy, z))

    # Keep entity spaces (paintings & armor stand) clear
    for e in entities:
        bx, by, bz = map(int, e["blockPos"])
        add_box(bx - 2, bx + 2, by, by + 2, bz - 2, bz + 2)

    return keep


def apply_storage_and_loot(tpl: nbt.File) -> tuple[int, int, int]:
    palette = tpl["palette"]
    public_count = 0
    loot_count = 0
    cleared_count = 0
    found_loot_positions: set[tuple[int, int, int]] = set()
    found_chests: set[tuple[int, int, int]] = set()

    for b in tpl["blocks"]:
        pos = tuple(map(int, b["pos"]))
        name = str(palette[int(b["state"])]["Name"])
        if pos in PUBLIC_CHEST_POSITIONS or pos in LOOT_CHEST_POSITIONS:
            assert name == "minecraft:chest", f"Expected chest at {pos}, got {name}"
            found_chests.add(pos)
            public_count += int(pos in PUBLIC_CHEST_POSITIONS)

        if name not in ("minecraft:chest", "minecraft:barrel"):
            continue
        be = b.get("nbt")
        if not isinstance(be, Compound):
            be = Compound({"id": String(name), "Items": List[Compound]()})
            b["nbt"] = be
        if pos in CURATED_LOOT:
            be["LootTable"] = String(CURATED_LOOT[pos])
            be.pop("LootTableSeed", None)
            be["Items"] = List[Compound]()
            found_loot_positions.add(pos)
            loot_count += 1
        else:
            if "LootTable" in be:
                be.pop("LootTable", None)
                be.pop("LootTableSeed", None)
                cleared_count += 1

    assert found_chests == PUBLIC_CHEST_POSITIONS | LOOT_CHEST_POSITIONS, f"Check chest layout: {found_chests}"
    assert found_loot_positions == set(CURATED_LOOT.keys()), (
        f"Missing curated loot positions: {set(CURATED_LOOT.keys()) - found_loot_positions}"
    )
    return public_count, loot_count, cleared_count


def convert_to_non_fd(fd_tpl: nbt.File) -> nbt.File:
    tpl = deepcopy(fd_tpl)
    palette = [deepcopy(p) for p in tpl["palette"]]
    state_idx = {state_key(p): i for i, p in enumerate(palette)}

    def ensure(name: str, props: dict[str, str] | None = None) -> int:
        st = make_state(name, props)
        k = state_key(st)
        if k not in state_idx:
            state_idx[k] = len(palette)
            palette.append(st)
        return state_idx[k]

    for b in tpl["blocks"]:
        old = palette[int(b["state"])]
        name = str(old["Name"])
        if not name.startswith("farmersdelight:"):
            continue
        props = {str(k): str(v) for k, v in old.get("Properties", {}).items()}
        x, y, z = map(int, b["pos"])

        if name == "farmersdelight:rope":
            # Both rope columns sit immediately south of jungle_log trunks at z=8.
            b["state"] = Int(ensure("minecraft:ladder", {"facing": "south", "waterlogged": "false"}))
            b.pop("nbt", None)
        elif name == "farmersdelight:onions":
            b["state"] = Int(ensure("minecraft:carrots", {"age": props.get("age", "7")}))
            b.pop("nbt", None)
        elif name == "farmersdelight:cabbages":
            b["state"] = Int(ensure("minecraft:potatoes", {"age": props.get("age", "7")}))
            b.pop("nbt", None)
        elif name == "farmersdelight:tomatoes":
            age = str(min(3, int(props.get("age", "3"))))
            b["state"] = Int(ensure("minecraft:beetroots", {"age": age}))
            b.pop("nbt", None)
        elif name in ("farmersdelight:full_tatami_mat", "farmersdelight:half_tatami_mat"):
            b["state"] = Int(ensure("minecraft:yellow_carpet"))
            b.pop("nbt", None)
        elif name == "farmersdelight:canvas_rug":
            b["state"] = Int(ensure("minecraft:white_carpet"))
            b.pop("nbt", None)
        elif name == "farmersdelight:bamboo_basket":
            b["state"] = Int(ensure("minecraft:barrel", {"facing": "up", "open": "false"}))
            b["nbt"] = Compound({"id": String("minecraft:barrel"), "Items": List[Compound]()})
        elif name in ("farmersdelight:cabbage_crate", "farmersdelight:tomato_crate", "farmersdelight:carrot_crate"):
            b["state"] = Int(ensure("minecraft:barrel", {"facing": "north", "open": "false"}))
            b["nbt"] = Compound({"id": String("minecraft:barrel"), "Items": List[Compound]()})
        elif name in ("farmersdelight:onion_crate", "farmersdelight:beetroot_crate"):
            rot = "0" if (x + z) % 2 == 0 else "8"
            b["state"] = Int(ensure("changed:cardboard_box_small", {"rotation": rot, "waterlogged": "false"}))
            b.pop("nbt", None)
        elif name == "farmersdelight:stove":
            b["state"] = Int(
                ensure("minecraft:smoker", {"facing": props.get("facing", "south"), "lit": props.get("lit", "true")})
            )
            b["nbt"] = Compound(
                {
                    "id": String("minecraft:smoker"),
                    "BurnTime": nbt.Short(0),
                    "CookTime": nbt.Short(0),
                    "CookTimeTotal": nbt.Short(0),
                    "Items": List[Compound](),
                    "RecipesUsed": Compound(),
                }
            )
        elif name == "farmersdelight:cooking_pot":
            b["state"] = Int(ensure("minecraft:cauldron"))
            b.pop("nbt", None)
        elif name == "farmersdelight:cutting_board":
            b["state"] = Int(ensure("minecraft:spruce_pressure_plate", {"powered": "false"}))
            b.pop("nbt", None)
        elif name == "farmersdelight:skillet":
            b["state"] = Int(ensure("minecraft:heavy_weighted_pressure_plate", {"powered": "false"}))
            b.pop("nbt", None)
        elif name == "farmersdelight:gleaming_salad_block":
            b["state"] = Int(ensure("changed:canned_soup", {"cans": "4", "waterlogged": "false"}))
            b.pop("nbt", None)
        else:
            raise ValueError(f"Unhandled FD block in canopy_village: {name}")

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


def mark_storage(tpl: nbt.File) -> None:
    # Run on the final palette: the FD-free version substitutes barrels for some furniture.
    for block in tpl["blocks"]:
        name = str(tpl["palette"][int(block["state"])]["Name"])
        if name not in ("minecraft:chest", "minecraft:barrel"):
            continue
        pos = tuple(map(int, block["pos"]))
        be = block.setdefault("nbt", Compound({"id": String(name)}))
        flags = be.setdefault("ForgeData", Compound())
        if pos in PUBLIC_CHEST_POSITIONS:
            flags.pop("ChangedSynergyPrivate", None)
            flags[PUBLIC_STORAGE_MARKER] = Byte(1)
            be["CustomName"] = String(json.dumps({"translate": "container.changed_synergy.community_supplies"}))
            continue
        flags.pop(PUBLIC_STORAGE_MARKER, None)
        if pos in LOOT_CHEST_POSITIONS:
            flags.pop("ChangedSynergyPrivate", None)
            flags.pop("ChangedSynergyStructureStorage", None)
            if not flags:
                be.pop("ForgeData", None)
            if "CustomName" in be and json.loads(be["CustomName"]) == {"translate": "container.changed_synergy.community_supplies"}:
                be.pop("CustomName")
            continue
        flags["ChangedSynergyPrivate"] = Byte(1)


def equip_ranger_display(tpl: nbt.File) -> None:
    stands = [e["nbt"] for e in tpl["entities"] if tuple(e["blockPos"]) == (17, 35, 19)
              and e["nbt"]["id"] == "changed:biped_armor_stand"]
    if len(stands) != 1:
        raise ValueError("Expected one biped armor stand in the top room")
    stand = stands[0]
    stand["Invulnerable"] = Byte(1)
    stand["ShowArms"] = Byte(1)
    stand["DisabledSlots"] = Int(4144959)
    stand.setdefault("ForgeData", Compound())["ChangedSynergyDisplayOnly"] = Byte(1)
    stand.setdefault("ChangedAccessorySlots", Compound())["changed:body"] = Compound({
        "id": String("changed_synergy:ranger_outfit"), "Count": Byte(1)
    })


def place_residents(tpl: nbt.File) -> None:
    # Feet are centered over full planks or the upper surface of a slab.
    residents = (
        ("changed_synergy:latex_muntjac_male",   (12, 35, 21),   45),  # upper suite
        ("changed:latex_red_panda",              (31, 31, 22),  -90),  # campfire
        ("changed:latex_mimic_plant",            (33, 27, 30),    0),  # edge of the crop plot
        ("changed:latex_watermelon_cat",         (10, 10,  6),  135),  # supplies
        ("changed_synergy:latex_dragonfly_male", (18, 23, 36),   90),  # bamboo walkway
        ("changed_synergy:latex_muntjac_female", (25, 11, 25),  155),  # yellow beds
    )
    key = "ChangedSynergyStructureResident"
    entities = tpl["entities"]
    # Each resident is a different species/sex. Moving a station must update the original entity.
    existing = {}
    for entity in entities:
        tag = entity["nbt"]
        if tag.get("ForgeData", {}).get(key, {}).get("Template") == "canopy_village":
            if tag["id"] in existing:
                raise ValueError(f"Duplicate canopy resident: {tag['id']}")
            existing[tag["id"]] = entity
    for kind, (x, y, z), yaw in residents:
        chief = kind == "changed_synergy:latex_muntjac_male"
        pos = List[nbt.Double]([x + .5, y, z + .5])
        entity = existing.get(kind)
        if entity is None:
            resident = Compound({
                "Template": String("canopy_village"), "Size": deepcopy(tpl["size"]),
                "Camp": Byte(1), "Character": Byte(chief),
                "Outfit": String("changed_synergy:ranger_outfit" if chief else ""),
            })
            flags = Compound({key: resident, "ChangedSynergyLightReputationGroup": String("jungle")})
            tag = Compound({"id": String(kind), "PersistenceRequired": Byte(1), "ForgeData": flags})
            if chief:
                tag["CustomName"] = String('{"translate":"npc.changed_synergy.canopy_village_chief.title"}')
            else:
                flags["ChangedSynergyRandomStructureEyes"] = Byte(1)
            entity = Compound({"nbt": tag})
            entities.append(entity)
        tag = entity["nbt"]
        flags = tag["ForgeData"]
        if chief:  # StoryNpcService applies the Ranger's fixed eye preset.
            flags.pop("ChangedSynergyRandomStructureEyes", None)
        entity["blockPos"] = List[Int]([x, y, z])
        entity["pos"] = pos
        tag["Pos"] = deepcopy(pos)
        tag["Rotation"] = List[nbt.Float]([yaw, 0])
        flags[key]["LocalPos"] = deepcopy(pos)
        flags[key]["Yaw"] = nbt.Float(yaw)


def place_ranger_documents(tpl: nbt.File) -> None:
    log = """CANOPY PATROL LOG — ENTRY 412
A heavy monsoon struck the village overnight. We noticed the south bridge railing loose by two pegs; currently tightened before noon.
Cocoa pods on the lower entrance trunk are ripening fast. Remind the youngsters to harvest before parrots strip the lot.
Lower bamboo shoots pushed right through the dorm floorboards again. Trimmed them back.
Side note: Forty years as a human ranger and I could barely climb two flights of fire-tower stairs by the end. Climbed the whole canopy twice before breakfast today and my knees didn't pop once. Still miss a proper mug of black coffee, though."""
    receipt = """CAVE TAILOR CUSTOM ORDER — PAID IN FULL
1x Forest-Green Ranger Tunic (reinforced sleeves, gold chevrons)
1x Wide-Brimmed Hat (custom antler & ear cutouts — extra neat!)
1x Canvas Bedroll Harness & Canteen Strap
Total: 6 Emeralds :)
Pleasure doing business with you, Mr. Grumpy! Drop by the caves anytime for a free fitting!!
[Scribbled in heavy dark ink at the bottom:]
GOOD STITCHING. TERRIBLE MANNERS.
NEXT ORDER: LEAVE EMERALDS ON LOWER STEP #3. DO NOT LET HIM UP THE BRIDGE."""
    blocks = {tuple(b["pos"]): b for b in tpl["blocks"]}
    palette = tpl["palette"]
    desk = blocks[12, 36, 29]
    wall = blocks[18, 36, 20]
    if palette[desk["state"]]["Name"] != "changed:clipboard" or desk["nbt"].get("Text") not in ("", log):
        raise ValueError("Expected the Ranger's desk clipboard")
    if (palette[blocks[19, 36, 20]["state"]]["Name"] != "minecraft:bamboo_block"
            or palette[wall["state"]]["Name"] not in ("minecraft:air", "changed:note")
            or wall.get("nbt", {}).get("Text", "") not in ("", receipt)):
        raise ValueError("Expected a free wall beside the Ranger's armor stand")
    desk["nbt"]["Text"] = String(log)
    note = make_state("changed:note", {"facing": "west"})
    if note not in palette:
        palette.append(note)
    wall["state"] = Int(palette.index(note))
    wall["nbt"] = Compound({"id": String("changed:text_block_entity"), "Text": String(receipt)})


def write_nbt(tpl: nbt.File, dest: Path) -> None:
    mark_storage(tpl)
    equip_ranger_display(tpl)
    place_residents(tpl)
    place_ranger_documents(tpl)
    buf = io.BytesIO()
    tpl.write(buf)
    dest.write_bytes(gzip.compress(buf.getvalue(), mtime=0))


def main() -> None:
    if len(sys.argv) < 2:
        raise SystemExit("Usage: python tools/deploy_canopy_village.py <path-to-canopy_village.nbt>")
    src = Path(sys.argv[1])
    tpl = nbt.load(src)
    sx, sy, sz = map(int, tpl["size"])
    palette = tpl["palette"]

    # Build initial grid & strip wild y=0..1 flora + detached ground bushes + stray dirt
    raw_grid = {tuple(map(int, b["pos"])): str(palette[int(b["state"])]["Name"]) for b in tpl["blocks"]}
    detached_bushes = find_detached_ground_bush_cells(raw_grid)

    stripped_flora = 0
    cleaned_grid: dict[tuple[int, int, int], str] = {}
    kept_blocks: list[Compound] = []
    for b in tpl["blocks"]:
        pos = tuple(map(int, b["pos"]))
        name = str(palette[int(b["state"])]["Name"])
        if pos in detached_bushes or (pos[1] <= 1 and name in WILD_GROUND_FLORA):
            stripped_flora += 1
            continue
        cleaned_grid[pos] = name
        kept_blocks.append(b)

    keep_air = compute_keep_air(sx, sy, sz, cleaned_grid, list(tpl.get("entities", [])))

    final_blocks: list[Compound] = []
    omitted_air = 0
    retained_air = 0
    for b in kept_blocks:
        pos = tuple(map(int, b["pos"]))
        name = str(palette[int(b["state"])]["Name"])
        if name in ("minecraft:air", "minecraft:cave_air", "minecraft:structure_void"):
            if pos in keep_air:
                final_blocks.append(b)
                retained_air += 1
            else:
                omitted_air += 1
            continue
        final_blocks.append(b)

    tpl["blocks"] = List[Compound](final_blocks)
    clean_entities(tpl)
    public_count, loot_count, cleared_count = apply_storage_and_loot(tpl)
    compact_palette(tpl)

    fd_dest = STRUCT_DIR / "canopy_village_fd.nbt"
    base_dest = STRUCT_DIR / "canopy_village.nbt"
    write_nbt(tpl, fd_dest)

    base_tpl = convert_to_non_fd(tpl)
    write_nbt(base_tpl, base_dest)

    print(
        json.dumps(
            {
                "size": [sx, sy, sz],
                "stripped_flora_and_bushes": stripped_flora,
                "omitted_exterior_air": omitted_air,
                "retained_interior_air": retained_air,
                "final_fd_blocks": len(tpl["blocks"]),
                "final_base_blocks": len(base_tpl["blocks"]),
                "public_chests": public_count,
                "curated_loot_containers": loot_count,
                "cleared_extra_loot": cleared_count,
                "fd_bytes": fd_dest.stat().st_size,
                "base_bytes": base_dest.stat().st_size,
            },
            indent=2,
        )
    )


if __name__ == "__main__":
    main()
