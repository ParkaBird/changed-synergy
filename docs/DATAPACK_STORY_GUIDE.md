# Story NPC, Quest & Clue Datapack Guide

Changed: Synergy supports **server-authoritative, locked-down declarative JSON definitions** in standard Minecraft datapacks (`data/<namespace>/...`). There is no runtime JavaScript or arbitrary command evaluation: malformed definitions fail gracefully with clear console and operator chat errors without crashing `/reload`.

---

## Folder Layout

Place JSON definitions inside your datapack under any namespace (`<ns>`):

```text
<world>/datapacks/<pack_name>/
├── pack.mcmeta
└── data/<ns>/
    ├── story_npcs/<npc_name>.json
    ├── story_quests/<quest_name>.json
    └── story_clues/<clue_name>.json
```

Run `/reload` in-game to digest updated definitions. Server-side definitions always take authority, and duplicate explicit `"id"` entries log a deterministic warning while letting the later sorted resource override safely.

To inspect loaded content or validation problems in-game (OP level 2+):

- `/changedsynergy story list [npcs|quests|clues]`
- `/changedsynergy story errors`
- `/changedsynergy story spawn <profile_id> [<pos>]`
- `/changedsynergy story bind <entity> <profile_id>`
- `/changedsynergy story unbind <entity>`
- `/changedsynergy story flag list|grant|revoke <player> [<flag>]`
- `/changedsynergy story quest list|start|complete|reset <player> [<quest_id>]`

---

## 1. Story NPCs (`story_npcs/*.json`)

### Minimal Quick-Start Shorthand

If `"nodes"` is omitted, you can supply a compact `"dialogue"` object (where `"greeting"` automatically compiles into `"root"`):

```json
{
  "id": "adapted:facility_technician",
  "name": "Facility Technician",
  "species": "changed:gas_wolf_male",
  "trait": "CALM",
  "background_color": "#384E5C",
  "foreground_color": "#9BE2FF",
  "shared_progress": true,
  "dialogue": {
    "greeting": "Welcome to the facility."
  },
  "quests": [
    "adapted:restore_auxiliary_power"
  ]
}
```

### Full NPC Schema

| Field | Type | Default | Notes |
| --- | --- | --- | --- |
| `id` | `namespace:path` string | File resource ID | Optional explicit profile ID. |
| `name` | string | Translation key | Literal name or translation key shown in nameplate & title. |
| `species` | `namespace:path` string | `""` | Entity ID (`ChangedEntity`) used by `/changedsynergy story spawn`. |
| `template` | string | `""` | Optional structure template name if tied to a generated structure. |
| `trait` | string | `"CURIOUS"` | One of `CreaturePersonality.Trait` (`CALM`, `CURIOUS`, `PLAYFUL`, `POLITE`, `CAUTIOUS`, etc.). |
| `chief` | boolean | `false` | Marks the NPC as a camp/faction chief role. |
| `shared_progress` | boolean | `false` | Share seen nodes across world instances of the same profile ID. |
| `background_color` | hex string / int | Species color | Optional dialogue box fill RGB (`"#RRGGBB"` or integer). |
| `foreground_color` | hex string / int | Species color | Optional dialogue frame/accent RGB. |
| `equipment` | string[] | `[]` | Up to 16 clothing/accessory item IDs equipped on initialization. |
| `quests` | string[] | `[]` | Up to 32 quest IDs offered/completed through this NPC's `root`/`return` menu. |
| `dialogue` | boolean \| object | `true` | `false` disables conversation UI; object compiles shorthand nodes. |
| `nodes` | object | — | Explicit conversation graph (must include `"root"` if dialogue is enabled). |

Each entry inside `"nodes"` contains `"lines"` (strings, `{ "text": "..." }`, or `{ "channel": "spoken"|"mental", "condition": "...", "parts": [...] }`) and optional `"choices"` (defaults to a single `Leave` button when omitted).

### Supported Conditions

- **Built-in state**: `always`, `chief`, `can_join`, `cannot_join`, `member`, `can_reversible`, `can_permanent`, `understands`, `stranger`, `human`, `transformed`, `day`, `night_human`, `night_transformed`, `human_join`, `transformed_join`, `hardcore`, `not_hardcore`, `high_familiarity`, `low_familiarity`
- **Flags & Clues**: `flag:<id>`, `!flag:<id>`, `clue:<id>`, `!clue:<id>`
- **Quests**: `quest_available:<quest_id>`, `quest_active:<quest_id>`, `quest_ready:<quest_id>`, `quest_completed:<quest_id>`
- **Inventory & Advancements**: `has_item:<item_id>`, `has_item:<item_id>:<count>`, `advancement:<advancement_id>`

### Supported Effects on Choices

- `none`, `close`
- `set_flag:<id>`, `clear_flag:<id>`
- `start_quest:<quest_id>`, `complete_quest:<quest_id>`
- `give_item:<item_id>[:<count>]`, `take_item:<item_id>[:<count>]` (max `64` per choice; `take_item` requires sufficient items and fails gracefully if missing)

---

## 2. Story Quests (`story_quests/*.json`)

```json
{
  "id": "adapted:restore_auxiliary_power",
  "title": "Restore Auxiliary Power",
  "description": "Bring 4 Redstone Blocks back to the technician.",
  "repeatable": false,
  "consume_items": true,
  "requires_flags": [],
  "requires_quests": [],
  "objectives": [
    { "type": "collect_item", "item": "minecraft:redstone_block", "count": 4 }
  ],
  "rewards": {
    "items": [
      { "item": "minecraft:emerald", "count": 3 }
    ],
    "flags": [ "adapted:power_restored" ],
    "familiarity": 15,
    "xp": 50
  },
  "dialogue": {
    "offer": "The backup generator is dead. Could you bring me 4 Redstone Blocks?",
    "accept_choice": "I'll find the blocks.",
    "accepted": "Great—I'll keep the terminal open until you get back.",
    "in_progress": "Still waiting on those 4 Redstone Blocks.",
    "complete_choice": "Here are the 4 Redstone Blocks.",
    "completed": "Auxiliary power is online! Take these supplies."
  }
}
```

### Supported Objective Types

- `collect_item`: `{ "type": "collect_item", "item": "<ns:item>", "count": 1..2304 }`
- `has_flag` / `has_clue`: `{ "type": "has_flag", "flag": "<flag_id>" }`
- `talk_to_npc`: `{ "type": "talk_to_npc", "npc": "<ns:npc_id>", "node": "root" }`
- `advancement`: `{ "type": "advancement", "advancement": "<ns:advancement>" }`
- `dimension`: `{ "type": "dimension", "dimension": "minecraft:overworld" }`

---

## 3. Story Clues & Triggers (`story_clues/*.json`)

Story clues unlock per-player flags automatically when players read matching books/lecterns/signs/computers/discs or interact with matching items:

```json
{
  "id": "adapted:reactor_log_read",
  "keywords": [ "auxiliary reactor offline", "sector 4 breach" ],
  "items": [ "adapted:reactor_keycard" ],
  "toast": "Discovered Clue: Reactor Log"
}
```

Once unlocked, reference the clue anywhere in `story_npcs` or `story_quests` via `clue:adapted:reactor_log_read` or `flag:adapted:reactor_log_read`.
