# Changed: Synergy 1.1.5-Beta.3

### Communities, Facilities, and Story NPCs

- Added **Point Prometheus**, a new snowy-plains facility and community led by the **Supervisor** (`latex_grizzly`), complete with residents, **Field Coat** and **Cave Miner Outfit** progression, **Point Prometheus Explorer Maps**, and **Surveillance Cameras**.
- Added four new camps and communities, with branching conversations in English, Simplified Chinese, and Russian:
  - **Lush Cabin**: A subterranean Lush Caves household led by the **Caretaker** (`latex_spidtaur`) and five residents, with shared/private storage and **Lush Cabin Explorer Maps** found in watchtowers and lush-cave dungeon chests.
  - **The Burrow**: An underground cold-biome community in snowy plains, snowy taiga, and groves led by the **Steward** (`latex_manul`) and **Lookout** (`latex_gray_fox_female`), with **Burrow Explorer Maps**.
  - **The Shoal**: An ocean community led by **The Scavenger** (`latex_swordfish`), with **The Shoal Explorer Maps** appearing in shipwrecks, ocean ruins, and watchtowers.
  - **Spidtaur Hut**: A deep-cave camp home to the **Tailor** (`latex_stiger`) Story NPC and a Stiger-trapped black pillow. Build shared world-wide familiarity across huts, commission tailored **Cave Miner Outfits** and **Field Coats**, take friendly or fatal absorption routes (with two-stage Hardcore lethal confirmations), or try on a Stiger-controlled suit with immediate release on request.
- Added optional **Farmer's Delight** structure variants for **Point Prometheus**, **Lush Cabin**, **The Burrow**, and **The Shoal** with clean vanilla/Changed replacements when Farmer's Delight is absent, and updated the **Desert Refuge** stasis bay with the revised **Subject X-1221** optical disc log.
- Story NPCs and built-in camp residents now reliably return to their home (or nearest safe spot) after confirmed death or unexpected disappearance without duplicating drops, stay stationary while speaking with you, and remain protected from involuntary assimilation. Leaving or losing community membership automatically reverts any borrowed reversible camp transformation, and Chiefs can reverse reversible rites directly through conversation.

### Species, Forms, and Clothing

- Added the **Latex Grizzly** (`latex_grizzly`), a heavy taiga bear form with Crocodile-scale health, stronger melee and knockback poise, and the toggleable **Grizzly Claws** ability for bare-handed iron-tier mining and claw strength (bare-handed mining drains hunger).
- Added male and female **Latex Manuls**, with human-scale health, thicker fur armor, powder-snow walking, immunity to fall damage and sweet berry bush thorns, a rare orange coat variant, and taiga/snowy/windswept spawns. Their **Crouch Rest** ability lets you coil your tail around your feet while crouching to root in place and slowly regenerate until you stand, toggle it off, or take damage.
- Added male and female **Latex Gray Foxes**, with purple-fox attributes, powder-snow walking, reactive ears, and taiga/snowy spawns.
- Added the subterranean **Latex Spidtaur**, spawning naturally in Lush Caves with cobweb passage immunity (including for transfurred players and TrueTransfur Instinct), taur saddle riding, aviator gear and native clothing support, and grounded bed sleeping poses. **Muntjac, Jerboa, and Spidtaur** charged jumps now charge while crouching and cancel when standing up.
- Added the **Partial Pure White Latex Wolf** (`pure_white_latex_wolf_partial`), featuring classic/slim skin blending, adapted glowing-eye layers, Pure White vision and adaptation integration, a Native Origin entry, spawn egg, crafting recipe, and direct speech dialogue.
- Added male and female **Latex Cervine Fusion Taurs** (`latex_cervine_fusion_taur`, `latex_cervine_fusion_taur_female`) with custom models, fusion recipes, taur riding camera and chest-pack support, spawn eggs, and mob-level fusion initiation.
- Added infusion recipes for **Latex Manul**, **Latex Gray Fox**, **Latex Silk Moth**, and **Latex Swordfish**.
- Added three new outfits with multi-body tailoring:
  - **Field Coat** (`field_coat`): Adult-only research parka that can be fastened or unfastened by right-clicking while equipped, tailored for bipedal, female, and Grizzly forms (upper-only on legless, tail-legged, and taur bodies).
  - **Cave Miner Outfit** (`cave_miner_outfit`): Right-click while equipped to toggle its moving headlamp and lantern light; juveniles wear only the headlamp, and non-spidtaur quadrupeds wear only the upper vest.
  - **Burrow Shawl** (`burrow_shawl`): Worn in the neck slot; right-click while equipped to pull it up around the collar or drape it open, tailored across Manul, Gray Fox, female, and bipedal cuts while leaving shirt and pants slots free.

### Exploration, Blocks, and Player Outposts

- Added 16 dyeable **Trapped Pillows** (`*_trapped_pillow`) crafted with latex flasks. They drip latex in the trapped species' color, apply puddle-strength (`6.0F`) transfur progress with matching visual goo color when a human sits on them, revert to normal pillows once triggered, and preserve their contents when broken or dyed.
- Added flat 16-angle placement for **Dark Latex Masks** and **Repaired Dark Latex Masks** by Sneaking + Right-Clicking on a block, preserving mask NBT and allowing quick equip (humans) or pickup (transfurred).
- Added the wall-mounted **Surveillance Camera** (`surveillance_camera`) block with a rotating gimbal head.
- Added guided **Build** mode to the Player Outpost management screen: select facilities (storage, bed, rest point, campfire, composter) and place them directly from your inventory or linked outpost chests with automatic routine linking and camp bed designations.

### Social Play, Takeover, and Survival Rules

- Added **Atonement Tribute** (`ATONE`) during minimum-reputation pursuit takeovers, allowing you to offer 256 points of valuable items to settle the pursuit.
- Added an optional **permanent transfur** confirmation choice during involuntary takeovers and the `changedSynergyPermanentTransfurRisk` TrueTransfur permanent-transfur risk rule.
- Extended **bonded revival** beyond player bodies to Stasis Chambers, dropped/placed syringes, and Dark Latex Mask blocks/wearers.
- Friendly **"Play together"** hugs, Stiger hugs, and caught **chase-game** hugs now use the upright friendly-hug pose, with a chance for non-organic latexes to playfully escalate into a friendly takeover (with immediate release on request). Creatures gently hugged or put down by a player in friendly-hug mode now respond with voiced, relationship-aware dialogue and emotes.
- Direct surrender in friendly or confinement takeovers now grants `+12` affinity (punitive takeovers excluded). Hostile pursuit squads no longer flicker or stall near wrapped players, and creatures resume direct pursuit instead of strafing sideways when a firearm-wielding player is reloading (**TACZ** / **Superb Warfare**) or aiming away.
- Added `/changedsynergy telepathy inspect|grant|revoke <player>` commands for managing permanent latex telepathic network understanding.

### Datapacks, Interface, and Compatibility Fixes

- Added declarative datapack support for custom **Story NPCs** (`story_npcs`), **Quests** (`story_quests`), and **Clues** (`story_clues`), with live `/reload` diagnostics and `/changedsynergy story` operator commands for modpack and map authors.
- Added a separate **Facility HUD** option to hide persistent room/zone overlays while keeping biome-entry subtitles.
- Added **FTB Ranks** (and other prefix/rank mod) compatibility so player nicknames from Synergy roleplay, merged identities, and TrueTransfur preserve rank prefixes, colors, and hover/click formatting.
- Added **3D Skin Layers** first-person arm synchronization for partial skin layers and player sleeve proportions.
- Fixed scripted grab transfur progress resetting between pulses, legacy transfur overlays flashing wrong/bystander colors, erroneous transfur-hurt audio during secondary holds on already-transfurred players, and Stiger player-control release failing with false "space too tight" errors.
- Generalized 2-block crouch passage navigation, improved companion hazard avoidance and fire rescue, kept native Shift + empty-hand pet interactions accessible after voluntary suit-up, and hardened `/untf` bonded-suit separation.

Servers and clients should both update to **1.1.5-Beta.3**. New structures and resident rosters apply to newly generated or placed structures; existing saved buildings are not overwritten.
