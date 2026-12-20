"""Import Latex Firefly (male & female) bbmodels and layered textures into Synergy.

Generates unlit base textures (emissive organ pixels darkened to ~28% brightness) alongside
opaque, translucent-wing, and emissive textures so the Bioluminescence ability cleanly dims
the glowing body organs when OFF or during BLINK troughs.

Usage:
  python tools/import_latex_firefly_models.py "D:/Minecraft Mods/outputs/latex-firefly-20261218"
"""
from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))
import import_latex_lily_cat_models as lily_importer  # noqa: E402
from import_latex_lily_cat_models import copy_file  # noqa: E402

FIREFLY_REQUIRED_BONES = {
    "Head",
    "Hair",
    "LeftAntennaMotion",
    "LeftAntenna",
    "LeftAntennaTipMotion",
    "RightAntennaMotion",
    "RightAntenna",
    "RightAntennaTipMotion",
    "Torso",
    "LeftArm",
    "LeftArm2",
    "RightArm",
    "RightArm2",
    "LeftWing",
    "LeftWingPivot",
    "LeftWingFlap",
    "LeftWing2",
    "LeftWingPivot2",
    "LeftWing2Flap",
    "RightWing",
    "RightWingPivot",
    "RightWingFlap",
    "RightWing2",
    "RightWingPivot2",
    "RightWing2Flap",
    "Tail",
    "TailPrimary",
    "TailSecondary",
    "LeftLeg",
    "LeftLowerLeg",
    "LeftFoot",
    "LeftPad",
    "RightLeg",
    "RightLowerLeg",
    "RightFoot",
    "RightPad",
}

UNLIT_BRIGHTNESS_SCALE = 0.28

# Zero-thickness (depth = 0) wing blade quads in FireflyModelLayers emit both North (u..u+w)
# and South (u+w..u+2w) coplanar faces at identical Z. Because PlayerModel / entityTranslucent
# render with NO_CULL, painting both faces causes violent Z-fighting between opposite normals.
# Clearing the North UV rects (matching Changed's LatexBee single-face wing convention) leaves
# one crisp double-sided quad per wing blade with zero overlap.
ZERO_DEPTH_WING_NORTH_RECTS = (
    (64, 45, 5, 9),  # RightWingMain
    (64, 55, 4, 1),  # RightWingTip
    (75, 45, 5, 9),  # LeftWingMain
    (75, 55, 4, 1),  # LeftWingTip
    (86, 45, 5, 7),  # RightWing2Main
    (86, 53, 4, 1),  # RightWing2Tip
    (97, 45, 5, 7),  # LeftWing2Main
    (97, 53, 4, 1),  # LeftWing2Tip
)


def strip_zero_depth_wing_north_faces(path: Path) -> str:
    img = Image.open(path).convert("RGBA")
    px = img.load()
    for u, v, w, h in ZERO_DEPTH_WING_NORTH_RECTS:
        for y in range(v, v + h):
            for x in range(u, u + w):
                px[x, y] = (0, 0, 0, 0)
    img.save(path)
    return hashlib.sha256(path.read_bytes()).hexdigest()


def build_unlit_texture(opaque_path: Path, emissive_path: Path, dest_path: Path) -> str:
    opaque = Image.open(opaque_path).convert("RGBA")
    emissive = Image.open(emissive_path).convert("RGBA")
    assert opaque.size == emissive.size, f"Texture size mismatch: {opaque.size} vs {emissive.size}"
    w, h = opaque.size
    out = opaque.copy()
    op_px = out.load()
    em_px = emissive.load()
    dimmed = 0
    for y in range(h):
        for x in range(w):
            er, eg, eb, ea = em_px[x, y]
            if ea > 0:
                r, g, b, a = op_px[x, y]
                if a > 0:
                    # Heavily dim luminance while keeping subtle warm desaturated unlit organ tone
                    lum = 0.299 * r + 0.587 * g + 0.114 * b
                    nr = max(14, int(round((r * 0.65 + lum * 0.35) * UNLIT_BRIGHTNESS_SCALE)))
                    ng = max(12, int(round((g * 0.62 + lum * 0.38) * UNLIT_BRIGHTNESS_SCALE)))
                    nb = max(10, int(round((b * 0.55 + lum * 0.45) * UNLIT_BRIGHTNESS_SCALE)))
                    op_px[x, y] = (nr, ng, nb, a)
                    dimmed += 1
    assert dimmed > 0, f"No overlapping emissive pixels dimmed for {dest_path.name}"
    dest_path.parent.mkdir(parents=True, exist_ok=True)
    out.save(dest_path)
    return hashlib.sha256(dest_path.read_bytes()).hexdigest()


def main() -> None:
    if len(sys.argv) < 2:
        raise SystemExit("Usage: python tools/import_latex_firefly_models.py <output-folder>")
    folder = Path(sys.argv[1])
    bb_dir = folder / "bbmodel"
    tex_dir = folder / "textures"
    bb_dest = ROOT / "Blockbench Models"
    tex_dest = ROOT / "src/main/resources/assets/changed_synergy/textures"

    models = [
        ("male", "LatexFireflyUnified.bbmodel"),
        ("female", "LatexFireflyFemaleUnified.bbmodel"),
    ]
    bodies: dict[str, str] = {}
    reports: dict[str, dict] = {}
    lily_importer.REQUIRED = FIREFLY_REQUIRED_BONES
    for method, filename in models:
        src = bb_dir / filename
        copy_file(src, bb_dest / filename)
        bodies[method], reports[method] = lily_importer.convert(src)

    copy_textures = [
        "latex_firefly_male_opaque.png",
        "latex_firefly_male_translucent.png",
        "latex_firefly_male_emissive.png",
        "latex_firefly_female_opaque.png",
        "latex_firefly_female_translucent.png",
        "latex_firefly_female_emissive.png",
    ]
    tex_hashes = {name: copy_file(tex_dir / name.replace("_male_", "_"), tex_dest / name)
                  for name in copy_textures}
    tex_hashes["latex_firefly_male_unlit.png"] = build_unlit_texture(
        tex_dir / "latex_firefly_opaque.png",
        tex_dir / "latex_firefly_emissive.png",
        tex_dest / "latex_firefly_male_unlit.png",
    )
    tex_hashes["latex_firefly_female_unlit.png"] = build_unlit_texture(
        tex_dir / "latex_firefly_female_opaque.png",
        tex_dir / "latex_firefly_female_emissive.png",
        tex_dest / "latex_firefly_female_unlit.png",
    )
    for wing_tex in (
        "latex_firefly_male_opaque.png",
        "latex_firefly_male_unlit.png",
        "latex_firefly_male_translucent.png",
        "latex_firefly_female_opaque.png",
        "latex_firefly_female_unlit.png",
        "latex_firefly_female_translucent.png",
    ):
        tex_hashes[wing_tex] = strip_zero_depth_wing_north_faces(tex_dest / wing_tex)

    code = f"""package net.parkabird.changedsynergy.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Generated by tools/import_latex_firefly_models.py; original pivots and UVs retained. */
public final class FireflyModelLayers {{
    private FireflyModelLayers() {{}}

    public static LayerDefinition male() {{
{bodies['male']}
    }}

    public static LayerDefinition female() {{
{bodies['female']}
    }}
}}
"""
    target = ROOT / "src/main/java/net/parkabird/changedsynergy/client/model/FireflyModelLayers.java"
    target.write_text(code, encoding="utf-8")
    print(json.dumps({"models": reports, "textures": len(tex_hashes), "java": str(target)}, indent=2))


if __name__ == "__main__":
    main()
