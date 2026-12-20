"""Import Latex Lily Cat (male/female × revealed/covered) bbmodels and textures into Synergy.

Usage:
  python tools/import_latex_lily_cat_models.py "D:/Minecraft Mods/outputs/latex-swamp-lily-cat-20261216"
"""
from __future__ import annotations

import hashlib
import json
import math
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
from import_spotted_hyena_models import number, vector  # noqa: E402

TAIL_JOINTS = {
    "TailPrimary",
    "TailSecondary",
    "TailTertiary",
    "TailQuaternary",
}
REQUIRED = {
    "Head",
    "Torso",
    "LeftArm",
    "RightArm",
    "LeftLeg",
    "RightLeg",
    "LeftLowerLeg",
    "RightLowerLeg",
    "LeftFoot",
    "RightFoot",
    "LeftPad",
    "RightPad",
    "Tail",
    "TailPrimary",
    "TailSecondary",
    "TailTertiary",
    "TailQuaternary",
    "LeftEar",
    "RightEar",
}


def sanitize_var(raw: str, used: set[str]) -> str:
    base = re.sub(r"[^A-Za-z0-9_]", "_", raw)
    if not base or base[0].isdigit():
        base = "bone_" + base
    candidate = base
    n = 2
    while candidate in used:
        candidate = f"{base}_{n}"
        n += 1
    used.add(candidate)
    return candidate


def convert(source: Path) -> tuple[str, dict]:
    data = json.loads(source.read_text(encoding="utf-8"))
    assert data["meta"]["model_format"] == "modded_entity" and data["modded_entity_flip_y"]
    groups = {g["uuid"]: g for g in data["groups"]}
    cubes = {c["uuid"]: c for c in data["elements"]}
    lines = [
        "        MeshDefinition mesh = new MeshDefinition();",
        "        PartDefinition root = mesh.getRoot();",
    ]
    count = 0
    names: set[str] = set()
    used_vars: set[str] = {"mesh", "root"}

    def visit(nodes, parent_var, pivot):
        nonlocal count
        for node in nodes:
            if isinstance(node, dict):
                group = groups[node["uuid"]]
                if not group.get("export", True):
                    continue
                name = group["name"]
                assert name not in names, f"duplicate bone in {source.name}: {name}"
                names.add(name)
                var_name = sanitize_var(name, used_vars)
                origin = group.get("origin", [0, 0, 0])
                offset = [pivot[0] - origin[0], pivot[1] - origin[1], origin[2] - pivot[2]]
                rotation = group.get("rotation", [0, 0, 0])
                angles = [
                    math.radians(-rotation[0]),
                    math.radians(-rotation[1]),
                    math.radians(rotation[2]),
                ]
                tail_joint = name in TAIL_JOINTS
                lines.append(
                    f'        PartDefinition {var_name} = {parent_var}.addOrReplaceChild("{name}", '
                    f"CubeListBuilder.create(), PartPose.offsetAndRotation("
                    f"{vector(offset + ([0, 0, 0] if tail_joint else angles))}));"
                )
                content_var = var_name
                if tail_joint:
                    bind_name = name + "_bind_r1"
                    content_var = sanitize_var(bind_name, used_vars)
                    lines.append(
                        f'        PartDefinition {content_var} = {var_name}.addOrReplaceChild("{bind_name}", '
                        f"CubeListBuilder.create(), PartPose.offsetAndRotation("
                        f"{vector([0, 0, 0] + angles)}));"
                    )
                visit(node.get("children", []), content_var, origin)
            else:
                cube = cubes[node]
                if not cube.get("export", True):
                    continue
                assert cube["type"] == "cube" and cube.get("box_uv", data["meta"]["box_uv"])
                assert cube.get("stretch", [1, 1, 1]) == [1, 1, 1]
                count += 1
                name = f"cube_{count}_r1"
                origin = cube.get("origin", pivot)
                offset = [pivot[0] - origin[0], pivot[1] - origin[1], origin[2] - pivot[2]]
                rotation = cube.get("rotation", [0, 0, 0])
                angles = [
                    math.radians(-rotation[0]),
                    math.radians(-rotation[1]),
                    math.radians(rotation[2]),
                ]
                low, high = cube["from"], cube["to"]
                box = [origin[0] - high[0], origin[1] - high[1], low[2] - origin[2]] + [
                    high[i] - low[i] for i in range(3)
                ]
                uv = cube.get("uv_offset", [0, 0])
                mirror = ".mirror()" if cube.get("mirror_uv", False) else ""
                lines.append(
                    f'        {parent_var}.addOrReplaceChild("{name}", CubeListBuilder.create()'
                    f".texOffs({uv[0]}, {uv[1]}){mirror}"
                    f".addBox({vector(box)}, new CubeDeformation({number(cube.get('inflate', 0))})), "
                    f"PartPose.offsetAndRotation({vector(offset + angles)}));"
                )

    visit(data["outliner"], "root", [0, 24, 0])
    assert REQUIRED <= names, f"missing bones in {source.name}: {REQUIRED - names}"
    width, height = data["resolution"]["width"], data["resolution"]["height"]
    lines.append(f"        return LayerDefinition.create(mesh, {width}, {height});")
    report = {
        "source": source.name,
        "sha256": hashlib.sha256(source.read_bytes()).hexdigest(),
        "cubes": count,
        "bones": len(names),
        "resolution": [width, height],
    }
    return "\n".join(lines), report


def copy_file(src: Path, dest: Path) -> str:
    dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(src, dest)
    return hashlib.sha256(dest.read_bytes()).hexdigest()


def main() -> None:
    folder = Path(sys.argv[1])
    bb_dir = folder / "bbmodel"
    tex_dir = folder / "textures"
    bb_dest = ROOT / "Blockbench Models"
    tex_dest = ROOT / "src/main/resources/assets/changed_synergy/textures"

    models = [
        ("maleRevealed", "LatexSwampLilyCatRevealedUnified.bbmodel"),
        ("maleCovered", "LatexSwampLilyCatCoveredUnified.bbmodel"),
        ("femaleRevealed", "LatexSwampLilyCatFemaleRevealedUnified.bbmodel"),
        ("femaleCovered", "LatexSwampLilyCatFemaleCoveredUnified.bbmodel"),
    ]
    bodies: dict[str, str] = {}
    reports: dict[str, dict] = {}
    for method, filename in models:
        src = bb_dir / filename
        copy_file(src, bb_dest / filename)
        bodies[method], reports[method] = convert(src)

    texture_map = {
        "latex_swamp_lily_cat_revealed.png": "latex_lily_cat_male_revealed.png",
        "latex_swamp_lily_cat_revealed_emissive.png": "latex_lily_cat_male_revealed_emissive.png",
        "latex_swamp_lily_cat_covered.png": "latex_lily_cat_male_covered.png",
        "latex_swamp_lily_cat_covered_emissive.png": "latex_lily_cat_male_covered_emissive.png",
        "latex_swamp_lily_cat_female_revealed.png": "latex_lily_cat_female_revealed.png",
        "latex_swamp_lily_cat_female_revealed_emissive.png": "latex_lily_cat_female_revealed_emissive.png",
        "latex_swamp_lily_cat_female_covered.png": "latex_lily_cat_female_covered.png",
        "latex_swamp_lily_cat_female_covered_emissive.png": "latex_lily_cat_female_covered_emissive.png",
    }
    tex_hashes = {
        dest_name: copy_file(tex_dir / src_name, tex_dest / dest_name)
        for src_name, dest_name in texture_map.items()
    }

    code = f"""package net.parkabird.changedsynergy.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Generated by tools/import_latex_lily_cat_models.py; original pivots and UVs retained. */
public final class LilyCatModelLayers {{
    private LilyCatModelLayers() {{}}

    public static LayerDefinition maleRevealed() {{
{bodies['maleRevealed']}
    }}

    public static LayerDefinition maleCovered() {{
{bodies['maleCovered']}
    }}

    public static LayerDefinition femaleRevealed() {{
{bodies['femaleRevealed']}
    }}

    public static LayerDefinition femaleCovered() {{
{bodies['femaleCovered']}
    }}
}}
"""
    target = ROOT / "src/main/java/net/parkabird/changedsynergy/client/model/LilyCatModelLayers.java"
    target.write_text(code, encoding="utf-8")
    print(json.dumps({"models": reports, "textures": len(tex_hashes), "java": str(target)}, indent=2))


if __name__ == "__main__":
    main()
