# Changed: Synergy 1.1.5-Beta.3-pre.4

### New Content and Mechanics

* **Latex Cervine Fusion Taur**: Added male and female **Latex Cervine Fusion Taur** (`latex_cervine_fusion_taur`, `latex_cervine_fusion_taur_female`) with custom model/textures, fusion recipes, rideable taur camera offset and chest-pack support, spawn eggs, and mob-level fusion initiation.
* **Trapped Pillows**: Added 16 dyeable **Trapped Pillow** blocks (`*_trapped_pillow`) crafted with latex flasks, dripping species-primary-colored latex particles, soaking seated human players before reverting to regular pillows, and preserving NBT through loot tables and dyeing.
* **Stiger Tailor Story NPC**: Expanded the **Stiger Hut** resident into a full branching story NPC with world-shared familiarity and dialogue memory across huts, clothing commission routes, Hardcore two-stage lethal confirmations, forced non-`KeepConsciousness` fatal absorption cutscenes, instant-release player-control absorption, friendly takeovers, mandatory-choice ESC enforcement, and a Stiger-trapped black pillow inside the hut.
* **Pursuit Atonement & Permanent Transfur Option**: Added 256-value valuable-item atonement tribute (`ATONE`) during minimum-reputation pursuit takeovers, optional TrueTransfur permanent transfur risk rule and voluntary permanent-transfur confirmation, and camp bed designations.
* **Bonded Revival Across Non-Player Media**: Extended bonded revival to Stasis Chambers, dropped/placed syringes, and Dark Latex Mask blocks/wearers with multi-beat humanoid transfur pacing and completion audio.

### Polish, Audit Fixes, and Simplifications

* **Friendly Hug & Chase-Play Escalation**: Unified "Play together" friendly hugs, Stiger hugs, and chase-game caught hugs onto the upright player friendly-hug pose, with probabilistic non-organic latex friendly-takeover escalation (guaranteed immediate release on request).
* **Audit & Lifecycle Hardening**: Fixed Stiger Tailor NPC recovery across server stop/chunk unload/logout, `PLAYER_CONTROL_ABSORB` persisted storage and wheel sync, `ATONE` tribute atomicity and free-negotiation bypass prevention, `PlayerRelationshipMenu` server/client opening-data parity, `/untf` Synergy bonded-suit separation, `NativeClothingInventory` iterator slot-shrink dirty tracking, `TrappedPillowBlock` loot-table preservation, and multi-path code deduplication.
