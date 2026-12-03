# Changed: Synergy 1.1.5-Beta.3

Changes since **1.1.5-Beta.2-hotfix.2**.

### Species, Forms, and Clothing

* **Latex Spidtaur**: Added male and female **Latex Spidtaur** forms spawning in Lush Caves with cobweb immunity (also for transfurred players and TrueTransfur Instinct), charged jumping while crouching, taur saddle riding, aviator gear and native clothing support, and grounded bed sleeping poses.
* **Partial Pure White Latex Wolf**: Added `pure_white_latex_wolf_partial` with classic/slim skin blending, glowing-eye layers, Pure White vision and adaptation integration, native Origin entry, spawn egg, crafting recipe, and direct speech dialogue.
* **Latex Manul**: Added male and female **Latex Manul** forms (`latex_manul`, `latex_manul_female`) with rare orange coat variants, powder-snow walking, fall-damage and sweet-berry-bush damage immunity (thick fur), taiga/snowy/windswept spawning, gendered infusion recipes, and the **Crouch Rest** tail-coiling regeneration ability.
* **Latex Gray Fox**: Added male and female **Latex Gray Fox** forms (`latex_gray_fox`, `latex_gray_fox_female`) with purple-fox stats, powder-snow walking, reactive ears, taiga/snowy spawning, and gendered infusion recipes.
* **Latex Cervine Fusion Taur**: Added male and female **Latex Cervine Fusion Taur** forms (`latex_cervine_fusion_taur`, `latex_cervine_fusion_taur_female`) with custom models and textures, taur riding camera and chest-pack support, spawn eggs, fusion recipes, and mob-level fusion initiation.
* **Burrow Shawl & Craftable Silk Moth / Swordfish Infusions**: Added fitted `burrow_shawl` outerwear (with independent `Head` gaiter and `Torso` shawl segments) plus infusion recipes for Latex Silk Moth and Latex Swordfish.

### Communities, Structures, and Story NPCs

* **Lush Cabin, The Burrow, and The Shoal**: Added the **Lush Cabin** subterranean community (`caretaker`), underground **Burrow** (`manul_chief`, `gray_fox_chief`), and ocean **Shoal** (`shoal_chief`), complete with branching dialogue in English, Simplified Chinese, and Russian, explorer maps, and optional Farmer's Delight structure variants (`burrow_fd`, `point_prometheus_fd`, `the_shoal_fd`) with vanilla/Changed fallbacks.
* **Stiger Hut & Stiger Tailor Story NPC**: Added the deep-cave **Spidtaur Hut** (`stiger_hut`) with a Stiger-trapped black pillow and expanded the **Stiger Tailor** into a branching Story NPC with world-shared familiarity and progress across huts, clothing commission routes, Hardcore lethal confirmations, forced non-`KeepConsciousness` fatal absorption cutscenes, instant-release player-control absorption, friendly takeovers, mandatory-choice ESC enforcement, and accurate primary-color grab transfur pacing.
* **Player Outpost Build Mode & Glow Berries**: Added an interactive **Build** placement mode in the Player Outpost UI for placing and auto-linking facilities, expanded camp bed designations, and enabled camp residents to harvest glow berries without mining adjacent ores.

### Gameplay, Hazards, and Interactions

* **Trapped Pillows**: Added 16 dyeable **Trapped Pillow** blocks (`*_trapped_pillow`) crafted with latex flasks; they emit species-colored latex drips, deal puddle-strength (`6.0F`) transfur progress with matching visual goo color while humans sit on them, revert to regular pillows when triggered, and retain NBT through drops and dyeing.
* **Placeable Dark Latex Mask Block**: Added flat 16-angle placement for `changed:dark_latex_mask` and `changed_synergy:repaired_dark_latex_mask` via Sneak + Right-Click while preserving NBT.
* **Player Friendly-Hug Reactions**: Added voiced, relationship-aware dialogue and emotes across all 5 faction styles in English, Simplified Chinese, and Russian when a player gently hugs or sets down a creature in friendly-hug mode.
* **Friendly-Hug & Chase-Play Takeover Escalation**: Aligned "Play together" holds, Stiger hugs, and caught chase-game hugs with the upright friendly-hug pose, with probabilistic non-organic latex friendly-takeover escalation and guaranteed immediate release on request.
* **Pursuit Atonement, Permanent Transfur Option, & Bonded Revival**: Added 256-value valuable-item atonement tribute (`ATONE`) during minimum-reputation pursuit takeovers, an optional permanent transfur confirmation and TrueTransfur permanent-risk rule, and extended bonded revival to Stasis Chambers, dropped/placed syringes, and Dark Latex Mask blocks/wearers.

### Datapacks & Tooling

* **Declarative Story Datapacks (`story_npcs`, `story_quests`, `story_clues`)**: Modpack and map authors can define custom Story NPCs (including compact `"dialogue": { "greeting": "..." }` shorthand, custom display names/colors, and attached quests), declarative quests with item/flag/NPC/advancement/dimension objectives and rewards, and custom story clue triggers, backed by per-file validation diagnostics and `/changedsynergy story` management commands.

### AI, Compatibility, and Fixes

* **Grab Transfur Progress, Hold Audio, & Story NPC Release**: Fixed scripted grab transfur progress resetting between pulses, prevented partial transfur overlays from retreating or inheriting nearby bystanders' colors, removed erroneous `TRANSFUR_HURT` sound pulses while holding already-transfurred players, and fixed Stiger Tailor player-control absorption release failing with false space-too-tight delays.
* **Firearm Evasion & Pillow Drip Shading**: Creatures now resume direct pursuit instead of strafing when a firearm-wielding player is reloading (TACZ / Superb Warfare) or aiming away, and fixed Trapped Pillow clinging latex drips shading darker before detaching.
* **Pursuit, Navigation & Companions**: Fixed pursuit flickering/stalling against wrapped players, generalized 2-block crouch passage navigation, fixed follower hazard rescue/disembarkation and native Shift + empty-hand pet interaction, added 3D Skin Layers first-person arm sync, preserved FTB Ranks and prefix-mod formatting alongside Synergy/TrueTransfur player nicknames, and hardened `/untf` bonded-suit separation and structure/NPC persistence.
