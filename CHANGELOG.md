# Changelog

## Changed: Synergy 1.1.5-Beta.4-pre.4

Changes since **1.1.5-Beta.4-pre.3**.

### Stiger Tailor and communities

- At **40 familiarity**, choose **Invite to move in** on the Stiger Tailor’s wheel. She can follow you across dimensions. Set up a loom and three regular or trapped pillows on the same floor within five blocks of it. Keep the work area, pillows and paths at block light 7 or higher, then choose **Confirm move**.
- The tailor leaves a message on the clipboard in her old hut. You can move her again or send her home. If you remove her loom, she pauses new orders until you replace it.
- When the tailor uses silk from your **fatal absorption** to finish a promised outfit, the finished piece bears your player name.
- Community leaders now recognize when you already share their species or have a different form. If you borrowed your form from their community, you can ask them to reverse it.

### Traps and crafting

- Right-click a placed **Pillow** with a latex flask to make a **Trapped Pillow**, or use a **Latex Lily Cat** flask on a lily pad to make a **Trapped Lily Pad**. You get the empty flask back.
- **Trapped Pillows** made with a fallen partner’s sample can revive them by assimilating a humanoid or their bonded owner. Both traps return the unused sample if another player triggers the transfur.
- **Standing Bird Perches** and **Horizontal Bird Perches** are now craftable. Pick up a feather to unlock both recipes.

### Compatibility

- Added support for **Vic’s Point Blank 2.2.0**. Gunfire alerts nearby latex creatures, suppressors shorten the alert range, and pursuers stop dodging while you reload. Both hands, hitscan weapons and projectiles are supported.

## Changed: Synergy 1.1.5-Beta.4-pre.3

Changes since **1.1.5-Beta.4-pre.2**.

### Outfits and perks

- Added the **Ranger Outfit** (`ranger_outfit`) with full multi-body fitting (bipeds, females, bears, four-armed forms, taurs, legless and tail-legged forms wearing the upper jacket and hat, and juveniles wearing the hat only), a hand-drawn 16×16 item icon, and an armor-stand display in **Canopy Villages**.
- Added dedicated utility perks and tooltip descriptions across all nine Synergy outfits:
  - **Trailcloth Outfit**: Above −40 local trust, Hyena camp residents leave you alone unless provoked or betrayed.
  - **Aviator Outfit**: Active flight, hovering and aerial sprints cost 10% less hunger.
  - **Forest Canopy Outfit**: Raises base transfur progress per latex-tipped arrow from 8 to 9.
  - **Desert Nomad Outfit**: Walk and sprint 10% faster on sand and red sand.
  - **Cave Miner Outfit**: Mine stone and ores 8% faster with a suitable tool (also applies to companion and Changed Addon mining AI).
  - **Field Coat**: Attacks inflict 10% less transfur progress.
  - **Burrow Shawl**: Freeze 50% more slowly in powder snow.
  - **Ranger Outfit**: Climb ladders and vines 25% faster.
  - **Honey Vest Outfit**: Bottle honey or shear honeycomb without angering bees.

### Exploration and worldgen

- Added **Soul Dojo** (`soul_dojo`, with optional Farmer's Delight variant) generating in **Soul Sand Valleys**, protected against overhead lava springs and basalt pillars.
- Restored **Infuser** recipe book unlocks and variant categories for all 19 Synergy transfur recipes.

### Species behavior, companions and combat

- Wild **Latex Brown Bears** now seek out nearby hives to feed on honey, and **Latex Silk Moths** visit nearby light sources more reliably.
- Updated wild **Latex Dragonfly** color variation and localized Nether species names (**Latex Crimson Nekomata** and **Latex Warped Kitsune**).
- Fixed fighting back after escaping a hostile grab being miscounted as unprovoked aggression, and aligned **friendly takeover** dialogue and release cues.
- Fixed **bond token** gift classification so ordinary gifts reaching 60 familiarity aren't prematurely treated as token hand-ins, and declined tokens no longer trigger betrayal dialogue.
- Fixed perched **Latex Crow** sleep poses leaking onto other birds, fixed partial-form player rendering on Changed Addon models, and fixed **Native Origin** spawn search for general Light forms such as **Latex Human** without a dedicated biome.

### Compatibility

- Added a Forge coremod so **Changed Addon Plus 2.9.9** finds the sleep screen cleanly alongside **Time Stop - Sakuya Izayoi 1.1.0**, resolving the `stopSettingSleepScreenWhenCuddling` startup error on Forge 47.4.28.

## Changed: Synergy 1.1.5-Beta.4-pre.2

Changes since **1.1.5-Beta.4-pre.1.5**.

### New forms and Nether encounters

- Added **Latex Crimson Cats** in Crimson Forests and **Latex Warped Foxes** in Warped Forests, each with male and female forms, synthesizer recipes, spawn eggs, dedicated Nether loot tables, halved fire damage, Piglin/Zombified Piglin neutrality and a chance to spawn wearing golden armor.
- Added independent **Crimson Forest** and **Warped Forest** Light reputation regions with rival alliance limits; raising either faction to 70+ starts capping the other.
- Selecting a **Latex Crimson Cat** or **Latex Warped Fox** in **Native Origin** now spawns you safely in your home Nether forest and returns you there when respawning without a bed or respawn anchor, falling back to the Overworld if no safe site is found.
- Added **Crimson Abode** in Crimson Forests and **Inverted Crib** in Warped Forests (with optional Farmer's Delight variants), protected from natural terrain intrusion and nearby huge-fungus overlap.
- Added the **Crimson Hostess** and **Warped Hermit** story NPCs with branching, expressive conversations in English, Simplified Chinese and Russian, cross-references unlocked after meeting both residents, and forced-suit / punitive-takeover interactions on the Warped Hermit.

### Exploration

- Protected **Area Zero**'s subterranean chambers from natural terrain and feature intrusion while keeping outer hillside terrain natural.

### Companions, grabs and outposts

- Aligned **Story NPC grabs** with normal Changed grabs: locked story holds now lock the player's camera and rotation cleanly (while keeping companion bed-carry free look), tick hold physics and arm animations smoothly on clients even without Changed Addon, dismount riders beforehand and keep the NPC facing smoothly ahead.
- Fixed outpost and camp latex creatures failing to reach campfires during **Cooking** tasks and returning raw food with a "working station cannot be reached" report.
- Fixed forced shared-body grabs failing on story NPCs such as the **Warped Hermit** due to combat target filtering.

### Models, visuals and loot

- **Latex Lily Cats** now use the vertical-tail swimming animation for worn armor on both male and female forms.
- Closed the thigh-to-hip seam on **Latex Manul** models while preserving their original UVs.
- Fixed **Cave Miner Outfit** body pieces disappearing in inventory previews, fixed overlapping dynamic light sources (Cave Miner headlamps and Firefly glow) fighting over the same block, and fixed lower-body rendering on four-armed forms wearing the **Desert Outfit**.
- Added missing entity loot tables for **Latex Lily Cats**, **Latex Cattails** and **Latex Fireflies**, and gave **Latex Dragonflies** and **Latex Gray Foxes** dedicated species drops.
- Aligned **Exoskeleton** eligibility strictly to the 24 standard bipedal Synergy forms (adding Silk Moths, Dragonflies and Fireflies; excluding oversized Brown Bears and wing-armed Eagle Owls), and fixed missing Curios, hunter-archetype and regional reputation tags (including Jerboa Superb Warfare support).

## Changed: Synergy 1.1.5-Beta.4-pre.1.5

Changes since **1.1.5-Beta.4-pre.1**.

### Companions and outposts

- Fixed friendly play hugs making transformed players briefly appear human in a friend's arms and causing the grab progress bar to flicker.
- Fixed the relationship wheel ignoring commands such as **Establish camp** and **Ask for help**. The outpost menu now refreshes correctly.
- Latex creatures stand back up after leaving low passages, even if their movement was interrupted under a low ceiling.

### Exploration

- Restored missing container loot in newly generated **Area Zero**, **Burrow**, **Desert Refuge**, **Lush Cabin**, **Red Lab Tower**, **The Shoal** and **Water Tower** structures.

### Models and visuals

- **Latex Ducks** now spread their wings at shoulder height while gliding.
- Improved **Latex Firefly** glow with shader packs that could light up the surroundings while leaving the body and first-person arms dark.
- Updated hand and foot textures across Synergy forms, corrected the orientation of **Spidtaur** hands and feet, and refined the closed eyes of **Spidtaurs** and **Swordfish**.

### Compatibility

- Added support for **Changed Addon Plus 2.9.9** while retaining **2.9.2c** support. Updated creature calls and Curios slots for newly added and renamed forms, including the Biosynth Snow Leopards, Luminara Crystal Beings and Phoenix Fox Hybrid.

## Changed: Synergy 1.1.5-Beta.4-pre.1

Changes since **1.1.5-Beta.3-hotfix.1**.

### New forms and abilities

- **Latex Lily Cats** and **Latex Cattails** live in swamps. Both move faster while wading. A Lily Cat’s leaf lifts away from its face when it dives.
- **Latex Fireflies** can switch their glow between blinking, steady light and off. They have six extra jumps.
- **Latex Dragonflies** spawn in swamps and jungles. They can fly, hover, glide and make six extra jumps. Your hair color sets their markings and wing colors.
- **Latex Ducks** spawn on beaches and in swamps. They combine crow flight and gliding with an otter’s swimming speed and air supply, and have three extra jumps. Ducks and Dragonflies beat their wings when jumping mid-glide.
- **Latex Brown Bears** spawn in forests and share the Grizzly’s strength and toggleable claws. With claws extended, they can mine bare-handed at iron-tool level at the cost of hunger.
- Added a **female Latex Silk Moth** and updated the original moth’s textures. The synthesizer now lets you choose either sex for Silk Moths and the five new paired species.

### Exploration and equipment

- **Area Zero** generates in snowy taigas when **Create** is installed. Open containment to meet **Subject X-112**. Records found around the facility unlock new questions. You can also borrow X-112’s form, switch back or try sharing their body.
- Look for **Beehives** in forests and flower forests, **Canopy Villages** in jungles and bamboo jungles, and **Container Cabins** and **Marsh Cabins** in swamps and mangrove swamps.
- Added the **Honey Vest Outfit** with a flower crown. Synergy outfits no longer have crafting recipes. Visit the **Stiger Tailor** or earn clothing from community leaders.
- Exoskeletons now fit only standard bipedal Synergy forms.

### Traps and combat

- **Trapped Lily Pads** can transfur creatures touching them or swimming underneath. Craft one with a lily pad and a Lily Cat flask, or use **Infuse Lily Pad** as a Lily Cat. A pad made from a fallen bonded Lily Cat’s sample can revive that partner by assimilating a humanoid or its owner.
- **White Latex Pillars** now pin human players by default. Struggle free using the movement prompts or get rescued before a pursuer grabs you. Servers can adjust escape difficulty, alerts, re-grab immunity and passive transfur, or restore Changed’s original pillar behavior.
- Hostile latex creatures can grab human targets at close range even without **Changed Addon**.
- Fixed player replication attacks turning into absorption against zombies, skeletons and other mindless targets. The default absorption rule still applies to NPCs.
- Sword sweeps now spare protected latex creatures from both damage and knockback.

### Relationships and companions

- At **50 familiarity**, a non-organic latex creature can reverse your latex coating. Bonded companions can still help regardless of familiarity.
- Right-click the voluntary transfur option to request a **friendly takeover** without spending a bond token. If the creature refuses to release you, you can ask again after a short wait.
- The relationship roster now shows who is wearing or controlling a latex body. Untranslated calls vary by species, while human-like forms such as Latex Humans and partial wolves speak directly.
- Fallen **player outpost members** keep their roster slots and return home after three minutes. Bonded revivals no longer duplicate dropped Curios equipment.
- Improved travel through fence gates, trapdoors and ladder hatches. Creatures close gates and hatches after passing through, and can find their way down from attics more reliably.
- Temporary suits and fatal transformations no longer grant telepathy. With **TrueTransfur 2.1+**, retrying after Mind Loss restores your native birth form, and temporary suits are protected from sanity episodes and pulls into the Void.

## 1.1.5-Beta.3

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

## 1.1.5-Beta.3-pre.4

### New Content and Mechanics

* **Latex Cervine Fusion Taur**: Added male and female **Latex Cervine Fusion Taur** (`latex_cervine_fusion_taur`, `latex_cervine_fusion_taur_female`) with custom model/textures, fusion recipes, rideable taur camera offset and chest-pack support, spawn eggs, and mob-level fusion initiation.
* **Trapped Pillows**: Added 16 dyeable **Trapped Pillow** blocks (`*_trapped_pillow`) crafted with latex flasks, dripping species-primary-colored latex particles, soaking seated human players before reverting to regular pillows, and preserving NBT through loot tables and dyeing.
* **Stiger Tailor Story NPC**: Expanded the **Stiger Hut** resident into a full branching story NPC with world-shared familiarity and dialogue memory across huts, clothing commission routes, Hardcore two-stage lethal confirmations, forced non-`KeepConsciousness` fatal absorption cutscenes, instant-release player-control absorption, friendly takeovers, mandatory-choice ESC enforcement, and a Stiger-trapped black pillow inside the hut.
* **Pursuit Atonement & Permanent Transfur Option**: Added 256-value valuable-item atonement tribute (`ATONE`) during minimum-reputation pursuit takeovers, optional TrueTransfur permanent transfur risk rule and voluntary permanent-transfur confirmation, and camp bed designations.
* **Bonded Revival Across Non-Player Media**: Extended bonded revival to Stasis Chambers, dropped/placed syringes, and Dark Latex Mask blocks/wearers with multi-beat humanoid transfur pacing and completion audio.

### Polish, Audit Fixes, and Simplifications

* **Friendly Hug & Chase-Play Escalation**: Unified "Play together" friendly hugs, Stiger hugs, and chase-game caught hugs onto the upright player friendly-hug pose, with probabilistic non-organic latex friendly-takeover escalation (guaranteed immediate release on request).
* **Audit & Lifecycle Hardening**: Fixed Stiger Tailor NPC recovery across server stop/chunk unload/logout, `PLAYER_CONTROL_ABSORB` persisted storage and wheel sync, `ATONE` tribute atomicity and free-negotiation bypass prevention, `PlayerRelationshipMenu` server/client opening-data parity, `/untf` Synergy bonded-suit separation, `NativeClothingInventory` iterator slot-shrink dirty tracking, `TrappedPillowBlock` loot-table preservation, and multi-path code deduplication.

## 1.1.5-Beta.3-pre.3

### Species and Clothing

* **Latex Manuls and Latex Gray Foxes**: Added male and female **Latex Manuls** (`latex_manul`, `latex_manul_female`) and **Latex Gray Foxes** (`latex_gray_fox`, `latex_gray_fox_female`) with native origins, spawn eggs, dialogue themes, and adapted facial layers.
* **Burrow Shawl**: Added fitted `burrow_shawl` outerwear across Manul, Gray Fox, female, and bipedal cuts; split the raised face gaiter (`Head`) from the stationary neck/shoulder shawl (`Torso`) so head movement does not clip.
* **Placeable Dark Latex Mask Block**: Added flat 16-angle placement for `changed:dark_latex_mask` and `changed_synergy:repaired_dark_latex_mask` on Sneak + Right-Click while preserving item NBT, with empty-hand equip (human) or pickup (transfurred).

### Communities and World Generation

* **The Burrow, The Shoal, and Stiger Hut**: Added the underground **Burrow** community (`manul_chief`, `gray_fox_chief`), the ocean **Shoal** community (`shoal_chief`), and the deep-cave **Spidtaur Hut** (`stiger_hut`) small camp with built-in resident and supply chest.
* **Farmer's Delight Optional Structure Variants**: Split `burrow_fd`, `point_prometheus_fd`, and `the_shoal_fd` so worlds without Farmer's Delight load clean vanilla/Changed structure replacements, alongside **Point Prometheus** and **Lush Cabin** refinements.

### AI, Takeover, and Visual Fixes

* **Wrapped Pursuit & Takeover**: Fixed pursuit squads flickering between aggressive and passive and stalling near ~3 blocks when chasing players wrapped inside a bonded pet; direct takeover surrender in friendly or confinement takeovers now grants `+12` affinity (punitive takeovers excluded).
* **Navigation, Farming & Bonds**: Generalized latex crouching traversal for narrow two-block doorways/passages, added crop-harvest break particles, fixed third-person head-pat animation display, suppressed false greetings during bonded merges, and granted initial relationships to new latex entities spawned by player assimilation.

## 1.1.5-Beta.3-pre.1

### Species and Forms

* **Latex Spidtaur**: Added the subterranean **Latex Spidtaur** form naturally spawning in Lush Caves. Features charged jumping, taur saddle riding, aviator gear compatibility, native clothing support, and fully grounded sleeping poses on beds.
* **Partial Pure White Latex Wolf**: Added the **Partial Pure White Latex Wolf** (pure_white_latex_wolf_partial) with seamless classic and slim player skin blending, adapted glowing-eye layers, Pure White vision and adaptation integration, native Origin selection, spawn egg, crafting recipe, and direct speech dialogue support.

### Communities and World Generation

* **Lush Cabin underground community and Caretaker**: Added the **Lush Cabin** subterranean household in Lush Caves, led by the **Caretaker** alongside five cabin residents. Features complete English, Simplified Chinese, and Russian branching dialogue trees, shared and private storage ownership, and **Lush Cabin Explorer Maps** obtainable from watchtowers and lush-cave dungeon chests.
* **Glow berry harvesting for camp residents**: Built-in community and camp residents now reliably gather ripe glow berries from overhead vines without disturbing or mining adjacent cave ores.
* **Clearer camp leave warnings**: Updated departure confirmation dialogues across all five community leaders (Weaver, Matriarch, Archivist, Pathfinder, and Caretaker) to explicitly clarify that leaving a household revokes any borrowed reversible camp transformation.
* **Updated Desert Refuge disc log**: Replaced the optical disc found within the Desert Refuge stasis bay with the revised **Subject X-1221** laboratory incident report.

### Player Outposts

* **Guided camp Build mode**: Added an interactive **Build** button in the Player Outpost management screen. Players can enter an in-world placement mode, cycle facility palettes (storage, bed, rest point, campfire, composter), place blocks directly drawn from inventory or linked outpost chests, and automatically link them to camp routines.

### Companions, AI, and Compatibility

* **Follower hazard avoidance and rescue**: Bonded companions and social followers now pathfind around fire, lava, and dangerous blocks. If trapped inside hazards or catching fire, they quickly teleport to safe ground while automatically extinguishing flames.
* **Native pet menu and suit release fixes**: Separating from voluntary companion suit-ups no longer triggers emergency-rescue cooldowns, ensuring native Shift + empty-hand pet interactions (such as Changed Addon's Experiment 002 re-merge) remain accessible. Suit carrier physics and collision now cleanly reset upon dismounting.
* **Separation of combat holds and friendly hugs**: Entering friendly-hug mode alone no longer freezes regular combat grabs against datapack humanoids; only confirmed active hugs hold targets peacefully.
* **Reputation-aware rival dialogue**: Faction creatures kept neutral through positive player reputation no longer greet or react to pats with rival-hostile voice cues.
* **3D Skin Layers first-person synchronization**: Added first-person arm model synchronization with **3D Skin Layers**, ensuring partial sleeve layers and player skin dimensions display properly in first person alongside third-person torso and thigh layer meshes.

## 1.1.5-Beta.2-hotfix.2

### Communities and Story NPCs

- Story NPCs now return to their original home, or the nearest safe spot inside their building, one minute after confirmed death or unexpected removal. Existing generated structures restore missing Story NPC records when the structure-start chunk loads.
- Built-in residents in main communities and smaller camps return after three and five minutes respectively. Relationships, personal requests and bound outfits persist without duplicating drops. Residents recruited as companions or assigned to a player outpost leave the camp respawn pool.
- Protected Story NPCs and built-in camp residents from involuntary fusion or assimilation that would erase them.
- Clarified resident language-barrier prompts and removed the repeated “ask the Chief” option loop.

### Client and Interface

- Added a separate Facility HUD option for hiding persistent room and zone information while retaining biome-entry subtitles.

### World Generation, Stability and Performance

- Fixed server stalls when approaching community structures by deferring camp and sleep initialization outside entity-join hooks and avoiding recursive chunk updates.
- Extended bounded, cached explorer-map searches to the Forest Treehouse and Hyena's Hideout.
- Added final biome checks at placement elevation for community structures.

## 1.1.5-Beta.2-hotfix.1

- Added dialogue-triggered reversible rite reversal with community Chiefs, using a Chief holding-reversal sequence matching the radial wheel. Leaving or losing community membership also automatically reverts any borrowed reversible camp form.
- Excluded community Chiefs (**Weaver**, **Matriarch**, **Archivist**, and **Pathfinder**) from the **Play** interaction option in the radial wheel as well as autonomous peer play interactions with players and other latex residents.
- Fixed Story NPCs sliding or wandering away mid-conversation; NPCs now remain stationary throughout active dialogue.
- Added `/changedsynergy telepathy inspect|grant|revoke <player>` operator commands to inspect or manage permanent latex telepathic network understanding.
- Optimized `/locate structure` performance by pre-checking anchor biomes before terrain sampling, reducing clearing check density, and relaxing terrain slope thresholds on the **Forest Treehouse** and **Hyena's Hideout**, preventing severe server-thread freezes during structure lookup.

## 1.1.5-Beta.2



### Communities and NPCs



- Join a **Forest Treehouse**, **Hyena's Hideout**, **Observatory** or **Desert Refuge** as your home community. Each household has its own membership and **local trust**, separate from regional reputation and personal affection. Leaving or changing homes preserves your relationships and local records.

- Meet the Silk Moth **Weaver**, Hyena **Matriarch**, Eagle Owl **Archivist** and Jerboa **Pathfinder**, with branching conversations based on their journals and surroundings. The green laboratory's **Researcher** also tells his story. Dialogue and community reactions are available in English, Simplified Chinese and Russian, with hand-drawn species-colored frames, paced speech, emotional text and understood private thoughts.

- Join in your current body or choose a reversible or permanent transformation ritual. **Permanent rituals require TrueTransfur and a second confirmation**, and grant Native Origin latex identity. Ordinary reversal is blocked; authorized Native Origin re-selection can return you to human. Reversible rituals retain reversal eligibility with TT installed.

- Help through conversation: donate supplies, fulfill community or personal requests, tend crops, protect residents and share meals. Residents can approach and ask to talk. There is no attendance requirement or penalty for declining a request or spending time away. High local trust unlocks the community's outfit.

- Main communities use dedicated **Community Supplies** chests for donations, food and gathered resources. Personal requests go directly to their owner. Marked private storage remains private to members, with witnessed warnings and trust penalties for repeated searching; books and other readable story media remain open to visitors.

- Residents gather, farm, hunt suitable prey, eat together and sleep in available beds or perches within their home, including sleeping places you add. They stay near their community. Joining introduces the residents and marks campmates in the relationship roster; ordinary residents can also become bonded companions, with both identities shown.

- Chiefs offer human visitors a temporary respite from their household's transfur pursuit, allowing safe introductions. Fixed characters retain their home duties and return after confirmed death or disappearance, preserving relationships and story progress. They cannot become bonded followers or be taken over.



### Species and clothing



- Added male and female **Latex Spotted Hyenas**, with playable origins, natural spawns, responsive ears and matching transfur items. They belong to the jungle and savanna population, with camp residents elsewhere. Their diet includes bones, leather and suitable brewing ingredients for temporary benefits.

- Added the mountain **Latex Eagle Owl**, with gliding, extra jumps and wing beats, toggleable night vision, 270-degree head tracking and talon-based aerial grabbing. It sees in monochrome, regaining color on full-moon nights or through lowered Aviator goggles. It supports Addon Plus's existing **Wing Flap** ability.

- Added the desert **Latex Jerboa**, a smaller, fragile but quick species with responsive ears, a playable origin and matching transfur items. **Jerboas and Muntjacs** can charge a higher jump by holding jump, with a horse-style charge meter and protection from the charged jump's own landing damage; extra drops still hurt.

- Added the **Trailcloth**, **Aviator**, **Ranger** and **Wayfarer** outfits, with recipes and fitting for different body shapes and human skins. Wayfarer automatically uses its Pathfinder cut on Jerboas. Aviator goggles can be raised or lowered, and Trailcloth and Aviator can use either inner or outer clothing slots. Updated Synergy female bodies and their fitted clothing.

- With **Curios** installed, players and creatures use real Curios clothing slots and storage, replacing the original clothing interface while retaining native restrictions, visibility controls and style switching. Existing equipped clothes migrate automatically; the original interface remains available without Curios.

- Added standing and horizontal two-block **bird perches**, sleeping one or two eligible birds. They work in communities and can be bound to player camps. Eagle Owls sleep by day and are active at night; perch sleep uses third person. Synergy creatures close their eyes while sleeping.



### Exploration



- Added **Forest Treehouses**, **Forest Watchtowers** including a birch variant, **Hyena's Hideout**, three smaller hyena camps and the mountain **Observatory**, built by **Crossader**. Treehouses and watchtowers generate in forests, hideouts in savannas, and observatories in **Snowy Slopes and Grove**. Small hyena camps serve tropical, plains and snowy regions.

- Added the rare **Desert Refuge**, a subterranean community beneath surface ruins, plus **Oasis** camps in deserts and **Muddy Campsites** on badlands red-sand lowlands. These structures include residents, supplies, sleeping places and authored discoveries.

- Explorer maps to the main communities can appear in selected biome-related loot chests and watchtowers. Smaller camps retain their own residents, supplies and routines without separate Chief admission or remote inventory sharing.

- Rebalanced White Latex Forest and Dark Latex Plains generation, and restored surface features in White Latex Lakes and Dark Latex Lakes. Wild orange trees follow normal terrain placement rules; latex players can harvest fruiting leaves with an empty hand, and harvested fruit can regrow.



### Social play and camp behavior



- Added **Forgive** to transfur negotiation, granting affection and ending the negotiation while keeping the current body. Absorbed individuals retain their identity and relationships for separation with Addon Plus's Diffusion Syringe; ordinary assimilation creates a fresh creature.

- Player **hypnosis is now a toggle**. Press once to keep using the existing ability, then press again to stop. The icon distinguishes physically holding the key from leaving the ability active after release.

- Merged desert and badlands regional affiliation into **Arid areas**, retaining their reputation consequences and rivalries. Local communities continue to manage membership and trust independently.

- Added **No Civilization Mode**, through configuration and the `changedSynergyNoCivilizationMode` game rule, for survival-focused packs that want individual friendship and bonding without positive regional reputation advantages or newly established wild outposts.

- Outpost workers organize deposits around matching supplies and use suitable overflow storage. Bonded companions support **Assign Seat**. Creatures that use doors can also open wooden trapdoors and fence gates.



### Interface and important fixes



- Replaced the **Native Origin archive** with hand-drawn pixel artwork and authored Crisscross notes. Wheels with more than eight entries scroll through additional choices; **Shift + scroll** switches paired wheels. Added optional native-player animal calls and human-start TT Instinct access.

- Fixed human-start transformed players being unable to establish bonds, organic creatures pursuing neutral transformed players solely for their form, and the infection bar remaining full after a companion's release or revival.

- Guards respond to nearby visible hostile monsters, combat no longer repeatedly stalls, and pursuers retain players they are carrying. Escaping a grab no longer counts as an attack that rallies unrelated nearby latexes; ordinary hostile escape penalties remain.

- Friendly play hugs and core companion grabbing, rescue and evacuation work independently of **Changed Addon Plus**. Updated current **TrueTransfur 2.x** compatibility. Fixed Swordfish transformation crashes involving **Entity Model Features / Fresh Moves**, Swordfish Rush startup crashes reported with **RosmontisLib**.



Servers and clients should both update to **1.1.5-Beta.2**. New structure layouts and resident rosters apply to newly generated or placed structures; existing saved buildings are not overwritten. Community gameplay guides are available in English and Chinese.

## 1.1.5-Beta.1

### Interface and controls

- Added spring animations to interface transitions, radial wheels and the ability HUD, with a client setting to reduce motion.
- The ability wheel supports tap-to-open/click-to-select and hold-to-aim/release-to-select. Both player wheels have mouse-driven tilt, animated highlights and paging. Players can move, jump, crouch and sprint while holding a wheel, and switch between ability and relationship wheels with the scroll wheel.
- Redesigned relationship and social panels with species-themed artwork, readable text and faction-colored labels. Panels fade in and out while the wheel moves between its central and side positions.
- Updated outpost management and creature inventories with vanilla-style frames, member lists, item slots and a clearer Work Cargo section.
- Notes, clipboards and disc-writing screens resize to fit their content, retaining readable text and visible buttons. Long documents can scroll without text spilling outside the panel.
- Updated the mod icon to the Silk Moth artwork.

### New species

- Added **Latex Silk Moth**, a four-armed forest species with natural spawns, a playable origin, a spawn egg and matching transfur syringes, flasks and arrows. **Spin Silk** consumes food energy to produce four string. Idle moths prefer safe light sources while avoiding fire, lava and lit campfires. Their origin dossier includes a Crisscross log note.
- Added **Latex Swordfish**, an open-ocean aquatic species with natural deep-ocean spawns, a playable origin, a spawn egg and matching transfur items. **Swordfish Rush** works underwater, costs food energy and launches at Riptide II speed, with a straight swimming pose, body rotation, particles and Riptide sound. Contact damage ignores half the target's armor. NPCs can repeat the rush on a four-second cooldown, and fatal rushes have their own death message. Corrected natural spawning without making Swordfish disproportionately common.
- Added male and female **Latex Muntjac**, belonging to the jungle population, with natural jungle spawns, playable origins, spawn eggs and matching transfur items. The synthesizer selects the sex of Muntjac transfur items.
- Milk Puddings and Feral Sharks remain wanderers rather than receiving provider, scout or guard jobs.

### Social interaction and games

- Idle latex creatures can interact with one another, exchange pats and emotes, and invite nearby non-hostile creatures to play. Personality affects their preferences, and familiar playmates are favored. Combat, work, rescue and player commands take priority.
- **Play together** can start a chase while retaining its hypnosis-practice and random friendly-hug outcomes. Crouch to chase or jump to run; the runner has a three-second head start. Players see a countdown, distance bar and remaining time. A player chaser catches their friend by getting close and right-clicking. Starting early ends the round; quickly pressing crouch three times leaves it.
- Chase games support land and aquatic creatures, including NPC pairs and underwater player games. Catches can end in a harmless short hug; unsuccessful chases lead to encouragement. Added separate settings for automatic interactions, chase games, catch hugs, game duration and automatic chase cooldown.
- Added **Friendly hug** mode to the player's existing grab ability, toggled by right-clicking its wheel option. It can hold humans, humanoid monsters, latex creatures and transformed players without damage, transfur, absorption or wrapping. Manual release and player escape remain available, and hostile targets retain their hostility. Forms without grabbing do not gain the ability.
- Friendly hugs include two pup carry styles and tailored poses for small feral forms, Feral Sharks, Milk Puddings and Headless Knights. Added matching arm movement for Swordfish and Muntjac forms.
- Fixed missing arm-grab escape QTEs, lingering held poses and released targets snapping back into a hug. Friendly releases end the held-key action and apply a two-second recapture cooldown.
- Fixed holding the human pat key repeatedly triggering dialogue and social reactions, including Addon Plus's pat key.
- Partial Dark Latex Wolves, Partial Snow Leopards and Latex Humans can speak without translation or telepathy. Hypno Cats' direct understanding applies during hypnosis and its result dialogue.

### Bonds, factions and companions

- Established acquaintances can offer confirmed voluntary transfur without requiring Close friendship or a bond token. The first successful voluntary transfur grants a substantial affection bonus and has corresponding creature dialogue.
- Restored Addon Plus latex-totem protection when Keep Conscious is disabled. A totem can prevent fatal punitive takeover and let the player claim the carrier's body, with corresponding reactions.
- Non-bonded takeover offers **Give up completely**, followed by a separate confirmation. The carrier reacts and says farewell. Fatal consciousness loss gradually covers the screen in the carrier's theme color, with time for the dialogue to finish before death.
- Bonded companions reliably intervene after excessive witnessed killings of their kin. Human players receive confinement takeover; transformed players are carried away without changing species. Organic bonds use the same safe carry. Escaping fatal punitive takeover no longer grants a temporary ceasefire, and tolerated bare-handed interruptions no longer provoke nearby compatriots.
- Restored peaceful relations between Dark and White latex, including transformed players and Instinct bodies. Separate settings control faction peace and protection from the opposite faction's environmental latex hazards.
- Injured bonded and friendly creatures can eat food from their own inventory to recover. Food choice considers injury severity, nutrition, saturation and useful effects, reserving golden apples for serious injuries. Critically injured bonds still prioritize wrapping their player. Added an independent auto-eating setting.
- Added `/changedsynergy bond revive` for operators to restore a deceased companion beside its player.
- Added companion boarding for boats, minecarts and modded seats, including a multi-seat **Call aboard** action, generic passenger support and optional Superb Warfare compatibility. Social wheels offer a dismount action, and **Travel together** recalls nearby seated friends.
- Fixed player-controlled bonded wraps producing wandering chatter or taking items intended for the player. Restored Pure White eye adaptation while wrapped, and corrected bonded pets addressing their player as a partner.
- Fixed villagers fleeing transformed players and iron golems attacking them solely for their species when peaceful village relations are enabled, including the nearby-player detection crash.
- Improved navigation around upright trapdoors and limited door-crouching to low facility doorways. Fixed piglins repeatedly losing their target around wrapped players and toggle crouch preventing taur riding.
- Form changes, including native gender switching, preserve transfur negotiation. Leaving initial origin selection with Esc chooses human; cancelling optional reselection keeps the existing identity.
- Added client settings to hide untranslated animal-call text and native TrueTransfur players' overhead nameplates. Understood dialogue remains available.

### Outposts and structures

- Restored access to wild-outpost storage at every reputation level, retaining witnessed warnings, reputation costs and guard reactions.
- Displaced workers and guards no longer repeatedly attempt expensive return routes. Player-camp assignments remain separate from wild-community jobs, and blocked deliveries retain their cargo.
- Added naturally generated aquatic laboratories and white, red and green laboratory towers, **built by Crossader**. Green laboratories generate in jungle, sparse jungle and bamboo jungle. The structures include loot, inhabitants, traps, books, notes, discs and password clues.
- Added advancements for chase games, companion boarding, silk production, Swordfish Rush, laboratory exploration, voluntary transfur and latex-totem takeover reversal.

### Mod compatibility

- Player-outpost workers support **Sophisticated Storage**, including upgraded capacities and storage filters. Both halves of wild-community double chests share ownership and witnessed-access reactions. Includes contributions from **Kodyris**.
- Added **3D Skin Layers** support for Latex Human, Partial Dark Latex Wolf and Addon Plus's Partial Snow Leopard, including classic and slim skins.
- Fixed **TaCZ Additions** cancelling gunfire while the player controls a bonded wrap, and Addon Plus's **Latex Solvent** enchantment failing on weapons wielded by latex creatures.
- With **Changed Vanilla**, creatures with a trusted Familiar relationship stop assimilating animals, including while their friend is offline.
- TrueTransfur integration targets **2.x**; compatibility with **1.0.1** is no longer maintained.

## 1.1.4-hotfix.2

- Fixed player/wild outpost spacing ignoring server settings when establishing a player camp, inconsistent distance boundaries, and existing camps being rejected after spacing changes.
- Outpost gathering assignments now show each creature's target resources in the roster and main/backup work controls.
- Added a server setting to disable organic-transfur reversal after sleeping independently of other reversal methods.
- Added a server setting to disable the low-health ceasefire in fights between non-rival latex creatures, independently of bonded-companion safety.
- Fixed creatures continuing to attack or pursue a player during the transfur animation. The creature responsible now ends the completed conflict without erasing faction reputation.
- Fixed missing Dark latex NPCs and inert player-body duplicates after involuntary transfur death. Death leaves one independent NPC of the resulting species, without automatically assigning the player's name.
- Fixed friendly transfur being described as retaliation because of attacks on other creatures, concluded conflicts or unrelated pursuit assignments.
- Fixed successful transfur negotiation failing to unlock direct right-click interaction. Successful restoration now establishes an initial acquaintance with the negotiating creature.
- Fixed White latex coverings on ordinary blocks being ignored as home territory by Pure White adaptation.
- Fixed Pure White adaptation changing the original species or body. Away adaptation now reveals individual eyes on Pure White Wolves, pups, Cerberuses and Bloodcell Wolves, including players in Instinct mode. Cerberus heads can have distinct, stable eye colours and styles.
- Corrected the Pure White pup's eye position, including when turning its head.
- Fixed chosen spawn personalities being replaced by random traits, including Playful and Polite after reloading.
- Fixed Playful and Polite behavior traits being hidden in relationship information.
- Fixed alignment of the grab-escape QTE, contact-roster header controls and icons inside radial-wheel frames.
- Fixed ability-wheel icons disappearing or shifting outside their frames, including White latex forms.
- Fixed the camp-invitation wheel tooltip displaying untranslated keys.
- Fixed small creatures, including baby zombies, appearing near the carrier's feet instead of in its arms during a grab.
- Fixed the permanent-outcome escape warning displaying a translation key instead of its description.
- Added the bonded companion's death dimension and coordinates to death notifications, including notifications received after logging back in.
- Added the companion's localized species after its name in the latex sample tooltip.
- Fixed forced transfur bypassing Changed's Keep Conscious rule. With the rule disabled, involuntary transfur causes death instead of takeover; confirmed voluntary transfur and protective wrapping remain safe.
- Fixed quadrupedal armour duplication when human riders right-click leggings or boots, including Creative mode and full inventories.
- Fixed Diffusion Syringes creating an extra creature instead of separating the player from the original carrier, including borrowed takeover control and double-headed Yufeng wrapping.
- Fixed repeated firework boosts failing while wrapped by a flying companion, including Red Dragons.
- Fixed environmental transfur affecting players inside a takeover, including latex puddles and dropped syringes.
- Fixed following companions refusing to teleport while targeting distant or unreachable enemies.
- Corrected dialogue spelling, grammar, punctuation and placeholders, including community revisions and the latest updates from Goldfinder's PR #13.

## 1.1.4

**TrueTransfur integration:** Changed: Synergy 1.1.4 pairs with **TrueTransfur 2.0.0** for native latex origins, roleplay and Instinct-mode social interactions. Backward compatibility with **1.0.1** is retained; the expanded Instinct features require 2.0.0. TrueTransfur remains optional for other Synergy features.

Changes since **1.1.3**, including the features introduced during Alpha and Beta testing. This release focuses on **TrueTransfur integration**, native latex roleplay, friendship progression, and expanded player camps and travelling crews.

Thank you to everyone who tested the mod, reported problems and shared ideas after 1.1.3. Special thanks to Nic, Crossader and Sword for their dialogue and localization contributions, and to TrueTransfur's author for collaboration, testing and Russian localization!

### Native latex origins and TrueTransfur

- Begin as a human or a native latex creature with TrueTransfur, including eligible juvenile and fusion forms. Supports TrueTransfur **2.0.0**, with backward compatibility for **1.0.1**; TrueTransfur remains optional for other Synergy features.
- Native players belong to their species' faction, begin at Recognized standing and receive greetings from compatriots. Their origin, citizenship and permanent creature identity persist through death and rejoining.
- Birth placement searches for safe territory suited to the chosen species, including previously unloaded terrain. If no suitable home is found, choose another species or approve a safe birthplace near world spawn.
- The **Starting Origin Selection** gamerule controls this mode. While enabled, TrueTransfur's permanent-identity features apply only to native players; disabling it restores TrueTransfur's normal applicability. Ordinary Changed transformations remain intact under either policy.
- A default-off **Human-Origin Instinct Control** setting lets ordinarily transformed human-origin players use TrueTransfur 2.0's Instinct mode without granting permanent identity, lethal reversal, native rebirth or native roleplay features.
- TrueTransfur 2.0's visible Instinct body represents the real player for social interaction, companion following, combat and faction reputation. The hidden technical player is ignored by creature AI. The visible body has no persistent nameplate, duplicate NPC identity or wild-community membership.
- Native players are protected from hostile secondary transfur. A separate setting can extend this protection to other transformed players, causing enemies to attack instead. Attacking or killing native players can affect faction standing, with its own gamerule and self-defense exemption.
- Operators can inspect origins or reopen selection with `/changedsynergy origin`. Optional re-selection can be cancelled with Escape; choosing human safely restores the human body. Players are protected from mob targeting while selecting.
- A default-off option adds eligible playable forms from other installed mods. Servers can disable individual starting forms; bosses and unsuitable special forms remain excluded, and existing origins are preserved.

### Native identity, player friendship and roleplay

- Native players receive a persistent creature name from their species' naming pool. Change it through the relationship wheel or `/changedsynergy social name`; account names, UUIDs and permissions remain unchanged.
- A six-expression wheel lets native players show short-lived expressions on their visible body in either control mode. Relationship-wheel navigation hints share one line, and the chat-mode switch stays beneath command suggestions.
- Native players can speak through nearby floating dialogue or switch to normal global chat. Role speech follows the same understanding rules as NPC dialogue: listeners who cannot understand the species hear creature sounds, while the speaker sees their original message. Clients with floating dialogue disabled receive the corresponding text in chat.
- Right-click a player or their Instinct body to greet, pat, transfer a gift or invite them to walk together. Player friendship requires mutual consent, has shared familiarity, and remains separate from NPC bonds. Gifts still transfer during familiarity cooldowns.
- Confirmed friends' walking invitations are accepted automatically in Instinct mode; strangers need consent. Manually controlled players retain control and see the inviter highlighted. Either side can end the arrangement.
- With TrueTransfur 2.0, under server PvP and alliance rules, an eligible native Instinct player can pursue a hostile human using ordinary Changed transfur attacks. Only completed transfur progress and physical contact permit temporary takeover; approaching the human alone does not capture them.
- The human can negotiate or attempt WASD escape. Timed release, control-mode changes and interrupted sessions release them safely at the current location, without permanent transformation. Other latex creatures cannot attack or recapture a contained human, and release grants a protection period.
- Fixed camera crashes when entering Instinct, including Latex Human forms.
- Human takeover countdowns keep their top-centre position and time/outcome text, using Changed's release-bar appearance and the captor's species colour. Instinct captors also see the native release bar above their own hotbar.
- Players can look around freely in third person during takeover while first-person view follows the carrier. Temporary suits remain synchronized throughout movement, and Instinct pursuit retains continuous melee behavior at close range. Worn exoskeleton controllers follow terrain with collision, falling and native jumps, without pausing at each path node.

### Archive character selection

- Replaced initial selection with an animated archive adapted from the author's Godot UI: a human record and five creature sections, White, Dark, Variant, Organic and Aquatic. The welcome page introduces **Synergy × TrueTransfur** together.
- Species cards show portraits from their actual models. Dossiers include body parameters, faction and rival faction, plus a rotatable, zoomable paper doll with a crouching pose. The human record uses the player's account and skin.
- Added animated page turns, paper-corner navigation, keyboard controls and Minecraft book sounds. Long localized confirmations and birthplace notices can be scrolled while their action buttons stay visible.
- A note on the archive's opening cover offers a fully random origin, including human. Each creature section also offers a random species from that section. Both use the visible, server-approved catalog and respect form restrictions.
- Male and female Phage Wolves belong to the Dark faction and appear in its archive section. Dossiers show the species' actual regional faction and opposition.

### Friends and bonds

- Friendship now progresses through initial familiarity, a deliberate first gift and continued interaction. Before acquaintance, ordinary affection stops at **8**; a suitable wheel gift at that point establishes the relationship and gives the creature a name.
- Patting, direct feeding and shared activities gain affection through a shared **60-second cooldown**. After acquaintance, each accepted wheel gift refills an **8-point care allowance**. Talking, repeated encounters and return pats retain their reactions and memories without granting affection.
- Wheel gifts have an independent **five-minute cooldown** and accept one item: ordinary gifts grant +2, preferred gifts +4 and Golden Oranges +6. Direct feeding remains separate and can heal during affection cooldowns. Rejected gifts are not consumed.
- First bonds require **60 affection** and a species-themed token: Dark Latex Crystal Fragments, Quartz, Amethyst Shard, Golden Apple or Heart of the Sea. The wheel explains the item, quantity and eligibility rules. Human players then confirm voluntary transfur; native and permanently transformed TrueTransfur players can bond without changing bodies or factions.
- Unused tokens persist while players are offline or creatures are unloaded and can be withdrawn. Ending a bond through the roster or commands preserves friendship, name, affection and memories. Former companions can reunite without another token.
- Adult **Playful** friends below Close affection may occasionally attempt friendly transfur. A light bare-handed warning interrupts the attempt without reputation loss. Playful and Polite are mutually exclusive behavior traits; other personality traits determine dialogue.
- Native pet relationships bypass ordinary acquaintance and token requirements. Tamed Dark Latex pups retain proper owner recognition when growing up, and Addon Exp2 companions enter the relationship system without extra gifts. Juveniles retain their age restrictions.
- Feline creatures accept raw and cooked cod or salmon, including without Addon Plus. Suitable direct feeding and a trusted friend's mediation can restore peace after hostility, without erasing faction reputation or relationship history.
- Added advancements for bond tokens, reuniting and settling a Playful friend's attempt, plus English and Simplified Chinese social guides.

### Player camps and working residents

- Establish camps around a campfire; existing bell-founded camps remain supported. The relationship wheel offers **Establish Camp**, **Link Facility** or **Invite to Camp** when aimed at an appropriate target. New invitations require Close friendship.
- `outpost link` identifies the targeted facility automatically. Multiple beds are assigned separately at night; pillows, office chairs and tall cardboard boxes are separate rest points. Residents use them during downtime and leave promptly for work or orders.
- Updated camp management with reliable individual and team follow, wait, return and retreat orders for residents, guards, suppliers and travelling crew. Hovering over a member's name shows its current coordinates, or its last known location when unloaded.
- Suppliers can perform gathering, hunting, farming, cooking or hauling, with a main and backup job. Real products are kept in accessible **Work Cargo**, preserved when delivery is blocked, and returned to linked containers. Chest visits have opening and closing animations and sounds.
- Farmers harvest mature crops, replant the same crop and compost surplus seeds when appropriate. Farmer's Delight cabbage, onions, tomatoes and rice are supported. Farmers collect batches before unloading and store produce before resting, including the bone meal produced by composting. Stored bone meal can then be used to grow immature crops.
- Cooks collect ingredients from storage and use all four campfire slots, including raw fish and food-only furnace recipes. Haulers collect leftover cooking outputs, combat loot and other loose items, batching collections before delivery. Servers can exclude specific items from hauling.
- Farming, hunting, gathering and hauling can use marked work areas up to **64 blocks** from camp. Unmarked hauling covers **32 blocks** around the camp. Workers stay near assigned areas during idle periods.
- Shared meals gather residents safely around the campfire, preferring nearby linked rest points. Members animate eating food from their own inventory, collect a serving from storage if needed, then rest briefly before resuming duties.
- Work, meals, sleep, combat and movement orders have coordinated priorities. Non-guard workers retaliate when attacked instead of abandoning tasks to initiate fights; guards retain their defense role. Sleeping residents do not pat players or give social reactions.
- Camps default to **16 members** and **six travelling crew**, configurable up to 64 and 32. Existing settings and memberships are preserved. Provisioners resume trading after leaving camp, retaining their used trade limits.
- Added camp advancements for establishing a home, receiving deliveries and sharing meals. With TrueTransfur installed, native origins and body-preserving bonds have their own advancements. Updated the English camp guide and in-game command help.

### Travelling crews and companion work

- Assign **Combat**, **Mining**, **Gathering** or **Hunting** through camp management or `outpost crew`. Gathering jobs follow at a looser distance, finish nearby work before catching up, and respond to danger and recall orders. They follow the owner's visible TrueTransfur body when applicable.
- Miners work through exposed, reachable ore veins, including newly exposed ore. Gatherers harvest reachable orange-tree fruit, sweet berries and glow berries while preserving regrowth. Hunters pursue eligible adult food animals and collect the actual kill drops; babies, pets and other protected animals are excluded.
- Work uses all six cargo slots and matching partial stacks. Full bags pause new collection while members continue following, and supplies are unloaded when the crew returns near camp storage. Stationary suppliers and travelling gatherers have independent work slots.
- Added travelling-work controls and an ore blocklist. Searches and pathfinding are local and bounded; crews do not dig tunnels, load distant chunks or remain behind indefinitely.
- Companion mining uses pickaxe material, Efficiency, Fortune and Silk Touch. Fishing uses Lure and Luck of the Sea. Suitable player-supplied tools in the creature's inventory take priority over default tools and lose durability normally.
- Combat assistance respects player alliances, target filters and the owner's actual visible body. Companions do not treat unprovoked neutral creatures as hostile monsters. Friendly transport grabs do not provoke rescue attacks, and wait orders and Never Attack are respected by automatic protection.

### Abilities, takeover and creature ecology

- Dark and White latex are now peaceful competitors. NPCs and players in opposite latex forms, including TrueTransfur Instinct bodies, no longer become enemies on sight. Faction-alliance competition remains, and genuine aggression, theft or hostile standing can still provoke a response.

- Hypnotic creature players and human players share a PvP hypnosis QTE, with the same presentation and movement-key controls on both sides. Player contests last longer than NPC contests; a human's pat prevents the hypnotist from adding control for three seconds.
- Pure White players adapt their appearance and vision outside their territory while retaining their species, abilities and faction. The existing regional-adaptation setting controls this behavior.
- Transformed players have third-person pat animations where their model supports them. Models without usable arms safely skip the animation; feral NPCs, Milk Puddings and quadrupedal pups do not pat players back.
- Companion wrapping and rescue work without Addon Plus, including organic emergency evacuation. Release protection prevents repeated rewrapping. Bonded-kin confinement requires physical reach and cannot begin through walls or floors; ordinary takeover carriers retain their navigation and permitted combat behavior.
- Creature players can manually release wrapped creatures through Changed's grab controls. Human takeover releases stay near the carrier rather than unexpectedly returning to spawn. Organic creatures retain low physical swipe damage against humans and ordinary damage against creature players.
- Organic creatures no longer continue attacking friendly kin after completing transfur. Accepted peace and negotiated release consistently end the current pursuit, including wild cache guards. Fresh player aggression can renew temporary grudges; the creature's own attacks cannot. Calming one player does not cancel a separate fight with another.
- Superb Warfare vehicle occupants cannot be grabbed or wrapped, while pursuit can continue after they enter a vehicle.
- Superb Warfare suppressors reduce the distance at which latex creatures hear gunshots and use the same reduced-alert behavior as suppressed TaCZ shots.
- Placed soup cans and Addon's stackable drinks, including Snepsi and Foxta, can be taken one at a time with an empty hand.
- Ordinary Synergy creatures remain on Peaceful difficulty; bosses and excluded species keep their existing behavior. Dark and White territories spawn their intended adult species as well as pups, and Latex Pup Crystals retain their faction-aware contact transfur damage.
- Tamed and bonded companions remain outside autonomous wild communities. **Mysterious Foraging Spot** is earned by opening a container at any wild outpost.

### Settings, localization and server support

- Applied the latest Russian localization contributed by TrueTransfur's author, including updated interface text and localized creature names.

- Updated compatibility with **Changed Extras 1.1.8b**: unrelated wild creatures retain its smart AI, while camp members, companions and TrueTransfur Instinct players retain their own behavior and orders. Camp members keep their jobs and assigned beds when their owner sleeps; idle pets outside camps retain Extras' normal cuddling. **Artist** is excluded from Synergy social systems, camp recruitment and origin selection like other bosses.

- Added compatibility with **Changed: Survive Protocol 1.2.0** for temporary takeover and confirmed origin re-selection, preserving its ordinary infection rules. Nether releases choose safe locations below the bedrock roof.
- Configuration is organized into **Server Settings**, **World Rules** and **Client Visuals**. Gameplay settings show authoritative server values; operators can manage categories, defaults, ranges and descriptions through configuration commands and edit Synergy gamerules in their own tab.
- Added controls for relationship growth, tokens, Playful behavior, telepathy, native role speech, Instinct-player takeover, camp limits and work restrictions. An independent option disables new autonomous wild outposts while preserving existing outposts and player camps.
- Player camps have a configurable buffer against new wild outposts, separate from wild-outpost spacing. It defaults to 48 blocks and does not move existing outposts.
- **Self-Defense Penalty Protection**, enabled by default, exempts legitimate self-defense from faction and bonded-kin penalties. Relationship debugging defaults to the creature under the crosshair and the executing player, with explicit administrator targets; `relationship establish` creates a maximum-affection friendship.
- Added Russian localization from TrueTransfur's author, the community White-faction rewrite and the Organic dialogue pack in English, Spanish and Simplified Chinese. Corrected Chinese Black/White latex terminology and updated English and Chinese social and settings guides.
- Improved server behavior around wild communities, outpost placement, blocked routes and resource searches. Exp009 lightning and aquatic-outpost searches avoid forcing unvisited chunks to load; large searches are spread across bounded batches.
- Added a compatibility workaround for JEI 15.70.0.221 mouse hit-testing, covering both screen rendering and keyboard/mouse input, including chat and recipe screens. JEI remains optional.
- Fixed "Invalid player data" disconnects when transformed players rejoin existing worlds, preserving their saved form and valid absorption-negotiation state.
- Addressed dedicated-server Exp009 and biome failures, startup compatibility without Addon Plus, grab/QTE crashes, repeated transfur cleanup and spectator wheel lockups. Relationship wheels support left/right navigation when more options are available.

Use the same **1.1.4** build on the server and clients. TrueTransfur 2.0.0 also requires its declared **Mixin Args** dependency; the supplied TrueTransfur 1.0.1 release does not. Thank you again to every tester, writer, translator and player who sent feedback. Include your mod list and `latest.log` when reporting a reproducible problem.

## 1.1.3

Thank you to everyone who tested the mod, reported problems, and shared ideas for this update. Special thanks to Nic, Crossader, and Sword for their dialogue contributions!

### Player outposts

- Players can establish an outpost around a bell, link storage and beds, invite trusted adult creatures, and assign residents, guards, suppliers, and a following crew.
- Suppliers gather resources suited to their species and faction and deliver them to the outpost. Residents can use linked beds, including hive pillows for latex bees.

### Takeover and combat

- Takeovers offer one chance to negotiate release. Friendly and confinement takeovers eventually release the player; aggression at Distrusted standing can end in a permanent merge, while Hostile punitive takeover can end in death.
- Ordinary confinement has its own dialogue, and a refused release request extends its timer. A configurable prone period follows waking from a failed escape.
- Escaping a grab no longer counts as an unprovoked attack or costs faction reputation. If another creature takes over a grabbed player, the earlier grab and its escape prompt end.
- Pursuit squads move at a normal pace. They can appear in any dimension by default; a setting can restrict them to the Overworld. Another option limits companion combat assistance to hostile monsters involved in the player's fight.
- Creature transfur method can be set to native, random, assimilation, absorption, or eligible takeover behavior.

### Companions and interactions

- Bonded rescue wrapping and organic emergency evacuation can be disabled. Aquatic friends can shelter players after drowning damage.
- Bonded companions' tolerance for same-faction kills depends on affection; their form-reversal option appears only for forms of the same faction.
- Patting different body areas can prompt different reactions, with an eight-second cooldown between body-part lines. Alpha creatures stop leaping after a grab and can settle onto the ground when resting together.
- Bonded companions drop equipped armor and weapons on death. Revived companions no longer regain items dropped on death; species using Synergy's fallback inventory now drop its stored items too.

### Trading, dialogue, and compatibility

- Exhausted trades can no longer be refreshed through Shift-click trading and reopening the screen.
- Bonded Changed Vanilla creatures no longer try to infect animals. Suppressed TaCZ and Superb Warfare shots no longer prompt gunshot dialogue.
- Updated Light- and Dark-faction dialogue and improved missing-line handling so untranslated keys do not appear as speech. Newer takeover and patting lines have also been rewritten in English and Chinese.
- Changed Addon's hazard suit again blocks assimilation while still allowing absorption.
- Fixed a game freeze when Exp009's thunder dash or an Alpha's leap is used during voluntary suiting.
- With TrueTransfur 1.0.1 installed, temporary companion wraps end without making the player permanently transfurred. Companions still refuse unsafe reversal of a genuinely permanent form with dedicated dialogue.

Thank you again to every tester, writer, translator, and player who sent feedback! Please include your mod list and latest.log when reporting a reproducible problem.

## 0.1.2

Thank you to everyone who tested the builds after 0.1.1, reported problems, shared ideas, and helped shape this update!

Special thanks to Nic for contributing the personality dialogue rewrite and to Crossader for contributing the special-mechanics dialogue rewrite. We also thank both of them for their localization work. This release includes contributed German and Spanish lines.

These are the player-facing changes since 0.1.1.

## Companions and relationships

- Revival now extends to bonded, non-organic latex creatures beyond dark latex. A fallen companion can leave an identity-bearing latex sample. Use it in the Latex Infuser with that species' recipe to make a syringe or flask, then transfur to help rebuild the companion.
- Repaired Dark Latex Masks now use Changed's original mask transfur behavior when worn, including gradual progress and a completed transformation.
- Completing a bonded companion revival now awards the **I'll Be Back** advancement.
- Added an optional Multiple Bonds setting. Voluntary transfur remains available even when an existing bond prevents a new one.
- Added Rest Together. Bonded companions can rest nearby or lead the player to a usable bed and sleep together at a walking pace while the player remains free to look around.
- Tamed juvenile pets keep their ordinary pet behavior and cannot use bonded-companion wrapping until they mature.
- Aquatic companions can now be told to Wait on Shore.
- Bonded companions may confine an owner who repeatedly kills members of their species, with personality-dependent responses.
- The relationship roster now supports left and right page navigation, shows last known locations, and allows confirmed relationship removal even when a creature is unloaded.
- Players can retrieve an equipped melee weapon from a friend or companion.

## Social interaction and transfur

- Patting now has smooth mouse-wheel speed control through both the H key and radial menu, speed-dependent reactions, and a third-person arm animation for players and Changed creatures. The arm raises and lowers smoothly.
- Before telepathy is unlocked, creatures use species-based vocalizations. Reptile-like species can chirp, tweet, or hiss according to their mood.
- Some aggressive creatures can be reasoned with without immediately becoming friendly. An appeal may make them hesitate, show mercy, or briefly lose their momentum.
- Negotiation's next-step suggestion can be hidden in settings. When shown, it can be mistaken; offering suitable food makes it more reliable.
- Added an optional setting to vary qualifying encounters between assimilation and absorption.
- Exoskeleton takeover now displays a scrolling status log beside the player view.
- Native fusion now takes priority when takeover or hostile grab behavior could otherwise interrupt it. Creatures keep a stable fusion approach through brief target changes instead of repeatedly restarting.

## Territories and communities

- Provisioners can establish outposts in suitable Changed ruins and other non-facility structures. Latex bees also have a hive-themed outpost inside their hive.
- Indoor and hive outposts now use physical orange piles. Orange leaves regrow after harvest; players can shear fruiting leaves for dropped oranges or take oranges from a pile by hand.
- Restored additional white and dark territory buildings and latex pools, and expanded the creatures that can appear in white territory.
- White-faction reputation protection now covers the appropriate white-latex environmental hazards. White-latex creatures merge into and emerge from valid surfaces within their territory, with updated liquid effects.
- Improved Badlands creature activity and navigation around laboratory tables. A client setting can remove Pure White visual overlays.

## Trading and compatibility

- Reworked provisioner trades around oranges, berries, and species-appropriate fish. Materials, community-stock-backed exchanges, and relationship-gated collectibles use the familiar villager trading interface. Used-up offers no longer refresh when the screen is reopened.
- Added a configurable peace rule between Synergy creatures and villagers, wandering traders, iron golems, and other tagged village civilians and protectors.
- With Changed Vanilla installed, creatures in territories that respect a human player are less likely to turn nearby animals into new threats to that player.
- Added optional Domestication Innovation compatibility for owned companions, including pet equipment, beds, recall, and owner-alliance behavior.

## Server administration

- Dedicated-server operators can inspect and change gameplay, AI, and performance settings with `/changedsynergy config`. Multiplayer clients no longer present local copies of those settings as the server's configuration.
- Operators can use `/changedsynergy spawn <creature_id> <personality>` to generate a creature with a chosen dominant personality.
- Added an optional Independent Faction Reputation setting that removes rival-faction reputation penalties and allows simultaneous alliances with every faction.

## Stability

- Fixed packaged-client startup failures in repaired-mask rendering and Rest Together camera behavior.

Thank you again to everyone who tested, translated, reported bugs, or shared feedback. Please back up important worlds before updating and include your mod list and `latest.log` when reporting a reproducible problem.

## 0.1.1

Thank you to everyone who tested this update, shared ideas, reported problems, and provided feedback. Your help has shaped these systems and made this release possible.

### Body takeover

- Expanded body takeover into a complete sequence covering observation, temporary control, escape attempts, sleep, and safe release. Movement, combat, item use, and abilities are validated by the server while the carrier is in control.
- Added a separate takeover path for the Exoskeleton while preserving its original movement behavior and speed.
- Added the default-off **Transfur After Sleep** option. When enabled, the player and carrier merge into one individual: the player continues in the carrier's form with its eye appearance and name until returning to human form.
- Added **Ordinary Transfur Reversal**, which can disable Synergy's negotiated, companion, and sleep-based reversal mechanics without affecting takeover separation or Changed's recovery commands.
- Improved overlapping captures and multi-creature encounters. A completed takeover ends any previous grab, and nearby latex creatures disengage from the player and carrier when takeover begins.

### Bonded companions

- Added a revival process for bonded dark latex creatures. A fallen companion leaves behind a Broken Dark Latex Mask, which can be repaired at a crafting table with four Dark Latex Crystal Fragments. Wearing the repaired mask and undergoing transfur allows the player to help reconstruct the companion's body.
- Broken and repaired revival masks have a glowing item outline for easier identification, while their tooltips retain the bonded companion's information.
- Added the configurable **Protective Release Requests** system. After repeatedly rescuing an owner who keeps entering dangerous situations, companions with certain personalities may require several release requests before ending their protection.

### Equipment and interaction

- Friends and bonded creatures can now be equipped with suitable armor and melee weapons. Supported weapons include swords, axes, tridents, and modded items with valid main-hand attack damage.
- Preserved the original Dark Latex Wolf Pup radial menu and its functions while applying Synergy's radial-menu effects.
- Provisioners can exchange supplies with trusted players through the social wheel. Offers use the community's real generated and delivered stock, retain a proportional reserve, and report when no surplus is available instead of opening an empty exchange.
- Outpost caches now serve as protected community stores: non-allies obtain supplies through provisioner exchanges, while allied players retain direct shared access.

### Creature ecology

- Adult Pure White Latex Wolves can adapt into male White Latex Wolves when they remain far from the White Latex Forest, then return to their Pure White form inside the biome. Their identity, relationships, equipment, and Pure White faction allegiance are preserved, and the relationship manager marks the adapted form.
- Added a configuration option for the Pure White Latex Wolf adaptation mechanic.

### Performance and diagnostics

- Reworked AI scheduling for areas containing many latex creatures. Social, community, hunting, and work decisions are distributed across ticks, while distant idle creatures perform optional updates less frequently.
- Added a soft latex-AI time budget that can defer noncritical background work under server load while keeping combat, following, and companion safety responsive.
- Added a dedicated **Performance and Diagnostics** configuration section with live client FPS, server tick time, latex-AI time, active creature count, deferred-work readings, and several diagnostic switches with performance-impact descriptions.

### Commands and information

- Reorganized `/changedsynergy` into clearer command branches with clickable help.
- `/changedsynergy reputation` now displays the player's faction standings and current regional Light-faction reputation.
- `/changedsynergy relationship` opens the full relationship manager, while the existing management commands remain available.

### Compatibility and stability

- Added optional compatibility with Changed Extras 1.1.4-beta3b. Changed Extras may retain control of unrelated wild-creature AI, while friends, bonded companions, takeover carriers, and pursuit members use Synergy's relationship-aware behavior. Its target selection now respects Synergy relationships, truces, and creature alliances.
- Fixed a production Forge startup failure in Changed-creature AI timing and hardened takeover input mappings for packaged installations.

Thank you again to every tester and to everyone who offered suggestions, criticism, reports, and other feedback throughout development. Your time and attention continue to make Changed: Synergy better.

## 0.1.1-beta.2

- Added an `OrdinaryTransfurReversal` configuration option. Disabling it removes Synergy's negotiated, bonded-companion, and sleep-based transfur reversal while preserving takeover separation and Changed's `/untf` and `/untransfur` recovery commands.

## 0.1.1-beta.1

- Removed retaliation negotiations. Absorption caused by the player's aggression, cache defense, or a faction pursuit now resolves exclusively as punitive body takeover when the takeover system is enabled; stale retaliation claims from older saves are retired instead of reopening the negotiation UI.
- Replaced Exoskeleton takeover's custom random translation with paths selected by Changed's native `ExoskeletonWanderGoal`. A controlling Exoskeleton wanders only, never seeks a charger while worn, and now drives walking speed, body facing, and the transformed model's walk animation instead of visibly sliding.
- Fixed repeated boundary hits being misclassified as harmless warnings, which allowed punitive absorptions to fall through to negotiation instead of starting body takeover.
- Locked camera rotation while control belongs to an absorber or forced Exoskeleton. Ordinary takeover continues to use Changed's native suited-grab position and camera handoff; mechanical takeover now drives the worn body through short server-validated movements instead of only immobilizing it.
- Forced Exoskeleton takeover no longer releases in response to ordinary or otherwise lethal incoming damage. Sleeping controllers are restored outside the player's immediate wake area, while ordinary carriers must also leave a minimum separation around a sleeping player's safe release point.
- Hypnotic creatures can communicate intelligibly with humans before telepathy is unlocked, for both ordinary dialogue and contextual feedback. This does not unlock telepathy for other creatures or override disabled dialogue and excluded species.
- Removed takeover duration and sleep countdowns from the HUD and communication menu. Falling asleep now closes a soft-edged blackout inward from the screen edges; essential interaction prompts and recovery feedback remain.
- Made active body takeover mutually exclusive with absorption negotiation and stale friendly-wrapping synchronization. Observation now uses the carrier camera without automatically opening a menu, and restores the previous camera on borrowed control, release, or disconnect.
- Reused Synergy's active hypnosis-induction visual for Exoskeleton takeover with alternating yellow/pink frames, rather than the post-hypnosis Mesmerized effect. Mechanical recovery explicitly removes remaining worn equipment, synchronizes accessory slots, and verifies human restoration before completing the session.
- Fixed a production-only startup crash in takeover input validation: removed an unmapped shadow field and supplied the SRG names for all seven server packet handlers. Development startup alone did not expose this packaging error.
- Hardened takeover recovery: failed equipment release retains recovery state, reconnects use the same validated release path, and cross-dimension recovery no longer reuses coordinates from another dimension. Safe positions account for the restored form; interrupted sessions no longer grant emergency healing.
- Separated recorded player-initiated attacks from general hostility when deciding punitive takeover eligibility. Fixed mechanical-takeover synchronization between different players and aligned borrowed-control restrictions with server-side native ability checks.
- Added the first implementation of temporary body takeover after qualifying involuntary absorption. Punitive encounters and Competitive creatures can retain control while the player remains alive inside Changed's native wrapping state.
- Added server-authoritative takeover phases for observing, requesting brief control, a single escape attempt, sleep recovery, timed release, and emergency separation. Player movement, combat, item, container, and ability inputs are validated on the server while control is locked.
- Added an independent Exoskeleton/Benign takeover branch with no social negotiation, borrowed control, or escape attempt; it uses its own timed sleep recovery and yellow/pink visual treatment.
- Added safe takeover cleanup for death, respawn cloning, logout, dimension changes, carrier loss, stale carrier reloads, disabled configuration, and server shutdown. Successful ordinary breakouts grant the new Localhost Breakout advancement; orange compensation remains limited to eligible non-hostile sleep outcomes and leaves a nearby pile when protected placement permits, with item delivery as a fallback.
- Added takeover configuration, HUD and interaction screens, network synchronization, contextual English and Simplified Chinese feedback, and persistence/recovery data. This implementation remains pending full in-game and multiplayer acceptance testing before release.
- Synchronized substantive Simplified Chinese dialogue revisions back into natural English while retaining intentionally locale-specific lines.
- Added seven non-recursive reputation rivalries: Dark/White, Mountain/Cave, Aquatic/Desert, Forest/Badlands, Taiga/Jungle, Swamp/Savanna, and Plains/Snowy. Positive alliance gains can end a rival alliance while preserving friendly standing; peaceful interactions can change allegiance without attacking anyone. Existing conflicting alliances are reconciled deterministically.
- Reworked Friends in Every Corner to require simultaneous Respect (40+) with White, Dark, Aquatic and all 14 Light regional groups, rather than incompatible universal alliances. Updated allied achievement descriptions in both languages and retained saved achievement IDs.
- Added a one-second initial reaction window to ordinary hostile player grapples and slightly increased their damage cooldown multiplier (4/3 to 1.5). Organic bite/claw/pin pulses are two ticks farther apart. NPC-target damage, friendly wrapping, negotiated release, and secondary-transfur completion timers are unchanged.
- Added separate client-side height offsets for dialogue popups and scrolling dialogue, including in-game settings and screen-bound clamping. Defaults preserve the previous layout.
- Close-tier friends can open the creature inventory from the social wheel without becoming its owner. Access is revalidated for inventory actions; another player's exclusive companion remains protected, and concurrent viewers are prevented.
- Added limited human boundary reactions: up to two light, bare-handed hits during an initial approach make ordinary creatures back away for 30 seconds. Heavy hits, weapons and repeated hits provoke retaliation. Competitive creatures treat the gesture as a challenge and gain a temporary hostile-grab attempt bonus instead. Context-specific English and Chinese dialogue distinguishes each response.
- Added optional faction pursuit squads at -100 reputation, with a warning, 2–3 members, safe loaded-area spawning, a ten-minute player-wide cooldown, and a three-minute pursuit limit. Squads respect Peaceful difficulty, disabled mob spawning and post-transfur truces; reinforcements do not provide ordinary death loot or XP. Added faction-specific arrival lines and stand-down/withdrawal feedback.
- The enforced post-transfur damage lock also applies to human players captured after recently attacking that faction. Light boundary gestures do not count as initiating aggression.
- Extended post-transfur and negotiated-release faction grace from one minute to three minutes.
- After a successful involuntary secondary transfur, the player cannot damage members of the source faction for three minutes. Attacking cannot break this enforced truce; its expiry is preserved through player cloning and reconnects. Native decision callbacks and both Addon secondary-transfur paths apply the same protection.
- Voluntary transfur now requires the highest friendship tier (Close), checked both when showing the option and again on selection/confirmation.

- Added collision recovery after negotiated release and temporary wrapping. Released creatures refresh their bounds and, when embedded in a block, move to a checked nearby surface, including slabs and stairs.
- Restored absorbers refresh their actual body dimensions before a safe release position is selected.
- Sneak-right-click a friend or bonded creature while holding armor to equip one item into an empty, compatible slot. This interaction takes priority over taur riding and configuration, including when the armor is refused.
- Sneak-right-click a friend or bonded creature with a melee weapon to place one item in its empty main hand. Swords, axes, tridents, and modded weapons with positive main-hand attack damage are supported; ranged weapons and shields keep their normal interactions.
- Armor fitting follows Changed's body-shape, form-fitting enchantment, and item-specific restrictions, shared with the bonded inventory screen.
- Creatures already wearing equipment in any armor slot no longer inherit armor from absorbed mobs. Weapons are unaffected, and queued transfers recheck the creature's current equipment before applying.

## 0.1.0

The first stable release of Changed: Synergy builds on the RC1 stability, compatibility, and movement work, with a final round of social, riding, and quality-of-life fixes.

### Changed Vanilla compatibility

- Added official optional compatibility with **Changed Vanilla 1.0.1**.
- Changed Vanilla creatures now receive appropriate Synergy factions and species roles.
- Natural and converted Changed Vanilla creatures can participate correctly in identity, relationship, community, and companion systems.
- Preserved Changed Vanilla's dedicated zombie and skeleton conversions even when Synergy's mindless-mob transfur option is disabled.

### Stability fixes

- Fixed ticking-entity crashes caused by modifying AI goal selectors while they were being processed.
- Added a safe end-of-tick queue for Addon Plus goal changes and inherited equipment updates.
- Improved equipment inheritance when a creature absorbs an equipped mob.
- Community membership is now saved, restored, and merged correctly.
- Improved cleanup of stale wrapping and temporary transfur states after player death, cloning, and respawning.
- Provisioners now reliably put away temporary fishing rods, pickaxes, and navigation items when gathering is completed or interrupted.

### Companion movement

- Added shared land-and-water navigation for bonded and friendly followers.
- Fixed aquatic companions swimming in place when attempting to follow a player on land.
- Aquatic creatures can now locate nearby shorelines and leave the water to approach their owner.
- Added stalled-path detection and safe recovery for following, social approaches, rescue behavior, and emergency wrapping.
- Improved bonded rescue behavior when an owner is grabbed or otherwise unreachable.
- Bonded creatures attempting to prevent their owner's transfur now approach at a normal running speed instead of moving unnaturally fast.
- Other urgent rescue situations retain their faster emergency movement.

### Final release improvements

- Friendly, non-hostile latex creatures near a bed no longer trigger Minecraft's “monsters nearby” sleep restriction.
- Added automatic sideways seating for players riding supported taur creatures.
  - The camera now follows the sideways pose and uses a collision-safe offset to keep the taur's head from blocking the rider's view.
  - The pose and camera handling work for both human and transfurred player models.
- Added a **Pat Pacification** configuration option.
  - Disabling it prevents pats from stopping pursuit or creating a temporary ceasefire.
  - Ordinary pat reactions and relationship progress remain available.
- Dead latex creatures are now removed promptly from player contact lists.
- Wild latex sharks, milk puddings, and headless knights can now participate in Synergy's social systems.
  - They remain excluded from Synergy's grab mechanics.

### Compatibility and networking

- Improved Changed Addon Plus goal installation and removal safety.
- Updated compatibility documentation and optional dependency metadata.
- Uses the updated 0.1.0 release-line network protocol. Clients and servers must use compatible Synergy builds.

### Supported versions

- Minecraft 1.20.1
- Forge 47.4.x
- Changed 0.15.7
- Changed Addon Plus 2.9.2c or Changed Additions 0.1.0-V4-Fix (optional)
- Changed Vanilla 1.0.1 (optional)

Thank you to everyone in the **Changed: Synergy Discord server** who tested development builds, reproduced bugs, shared logs and crash reports, and helped polish this release.

As always, back up important worlds before updating and report reproducible issues with the relevant crash report or `latest.log`.

## 0.1.0-beta.3

Beta 3 focuses on provisioner reliability, community and facility stability, reverse-transfur fixes, radial-menu animation improvements, and expanded Golden Orange compatibility.

### Added

- Added the **Allow Mindless Mob Transfur** configuration option.
  - When enabled, latex creatures can fully transfur mindless mobs such as zombies and skeletons.
  - Disabled by default; mindless mobs will continue to be absorbed to reduce the number of persistent entities created.
- Added full Golden Orange compatibility for both **Changed Addon Plus** and **Changed Additions**.
  - Golden Oranges can be given as enhanced gifts.
  - They provide additional friendship and faction-reputation benefits.
  - They can be used as improved food offerings during negotiations.
  - Receiving creatures gain temporary regeneration, absorption, and movement-speed effects.

### Provisioners and resource gathering

- Increased the priority of provisioner work and resource delivery.
- Provisioners carrying resources will no longer be repeatedly interrupted by:
  - Idle and comfort behavior
  - Social approaches
  - Player-following behavior
  - Companion fallback work
  - Other low-priority routines
- Provisioners now resume delivery after combat or temporary path interruption.
- Added distance-aware delivery time limits, allowing provisioners to complete longer return journeys.
- Added temporary resource claims so multiple provisioners do not target the same dropped item or fish.
- Resource and fishing claims are now released correctly when a task is canceled or completed.
- Gathering and fishing behavior now respects the `mobGriefing` gamerule.
- Improved handling of fishing results so valid cargo is retained and unused catches are returned to the world.
- Provisioner cargo, resource origin, hunting cooldown, facility assignment, and storage memory are now preserved when a creature changes form.
- Improved container insertion:
  - Container slot restrictions are now respected.
  - Container stack-size limits are handled correctly.
  - Containers are only marked as changed when an item was actually inserted.

### Facility provisioners

- Facility populations now use stable colored-section assignments.
- Transition rooms no longer cause adjacent facility populations to merge or switch identities.
- Facility provisioners now remain within their assigned section while patrolling.
- Provisioners can locate the correct work room even if they spawned elsewhere in the same facility section.
- Improved facility storage discovery and reuse.
- Remembered storage containers are no longer discarded merely because their chunks are temporarily unloaded.
- Provisioners carrying cargo may return through transition spaces after being displaced by combat.
- Increased the number of facility path candidates considered when searching for a valid route.
- Maintenance-section provisioners no longer search for nonexistent gathering resources, but may still occasionally offer fish products to friendly humans.

### Communities and outposts

- Fixed multiple provisioners near the same gathering area creating or retaining separate community records for one physical outpost.
- Communities sharing the same compatible cache are now merged into one authoritative record.
- Added persistent community aliases so unloaded creatures remain connected after duplicate communities are merged.
- Added migration handling for older community records and regional identifiers.
- Stabilized Light faction regional identities, including cave and Deep Dark detection.
- Facility community identity is now preserved when combat pushes a creature across a section boundary.
- Existing outpost blueprints are now authoritative and cannot be replaced by a visiting creature from another regional population.
- Fixed established outposts repeatedly changing between forest, cave, or other regional layouts.
- Improved cache validation when an outpost or storage chunk is temporarily unloaded.
- Improved habitat validation for existing outposts.

### Reverse transfur

- Fixed cases where a latex creature would grab the player briefly, release them immediately, and fail to reverse the transfur.
- Fixed reverse transfur becoming unreliable when Changed Addon Plus was installed.
- A successful negotiation is now treated as committed even if the Addon grab animation loses its target.
- Pending reverse-transfur completion is now recovered correctly after skipped ticks, chunk unloading, or server restarts.
- Failed presentation animations no longer restore old negotiation progress after success has already been confirmed.

### Radial menus

- Radial menus can now reverse directly from their current opening progress when closed early.
- Closing a partially opened wheel no longer forces it to finish opening first.
- The relationship information panel now remains stationary while fading during a switch to the ability wheel.

### Compatibility and documentation

- Updated Changed Addon Plus and Changed Additions compatibility documentation to describe Golden Orange support.
- Updated the README and third-party notices to reflect the expanded integrations.

### Notes

This is still a beta release. Back up important worlds before updating.

Please include your `latest.log`, exact mod versions, and installed optional integrations when reporting reproducible issues.

## 0.1.0-beta.2

Second public beta update.

- Reworked reverse transfur recovery for assimilation, absorption and fusion, including safer source restoration and interrupted-session cleanup.
- Prevented release from wrapping or absorption while airborne or near hostile non-latex mobs; release becomes available again once the area is safe.
- Added controlled gliding for winged latex creatures using their native flight animation.
- Fixed provisioners failing to resume resource delivery after combat.
- Kept the final orange in a placed orange pile so the pile remains available for restocking.
- Added a minimum spacing claim around community outposts to prevent adjacent settlements from replacing or crowding one another.
- Added basic Changed Additions compatibility and documented the optional integration.
- Excluded Addon boss entities and Foxyas from Synergy social, relationship, hypnosis and companion systems.

## 0.1.0-beta.1

First public beta candidate.

- Added persistent creature identities, personalities, social memory, friendship and voluntary bonds.
- Added social, relationship and companion wheels with animated transitions.
- Added contextual English and Simplified Chinese dialogue, emotes and configurable telepathy presentation.
- Added faction reputation, territory presentation, white hive cooperation and relationship-aware combat safety.
- Kept friendship recoverable at low faction standing, with reduced gains and continued progress from repeated peaceful interaction.
- Added negotiation for involuntary assimilation, absorption and fusion, with motive- and personality-dependent choices.
- Added grab and hypnosis QTE work, swimming pursuit, firearm reactions, disguise behavior and organic combat rules.
- Added creature roles, resource gathering, fishing, hunting, outposts, guards, gifts and environment interactions.
- Added optional Changed Addon Plus integration and basic Changed Additions compatibility.
- Added accessibility and visual work for wrapping, organic assimilation and pure white forms.

This list describes the public baseline rather than every development revision.
