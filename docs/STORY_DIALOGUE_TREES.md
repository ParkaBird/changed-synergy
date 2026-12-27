# Changed: Synergy — English Dialogue Trees & Structure Lore

Complete English reference of all Story NPC dialogue trees, Natural Camp daily-life dialogue, and in-structure lore fragments (written books, compact discs, computer logs, clipboards, notes, and signs) in Changed: Synergy (`1.1.5-Beta.4-Alpha.1`), intended for direct editorial review and revision.
For non-tree personality chatter and mechanics/UI text, see [PERSONALITY_DIALOGUE_MATRIX.md](PERSONALITY_DIALOGUE_MATRIX.md) and [MECHANICS_DIALOGUE_AND_UI_CATALOG.md](MECHANICS_DIALOGUE_AND_UI_CATALOG.md).

## Legend

- **Spoken**: Audible NPC dialogue. **Thought**: Telepathic line shown when the player understands telepathy/latex speech.
- Conditions in parentheses (`human`, `transformed`, `clue:...`, `flag:...`, `can_join`, `member`, `stiger_earned:...`, etc.) gate that specific line or choice.
- Choices follow the format: `` `choice_id` [if: ... | requires: ... | effect: ...] -> `next_node` : Player prompt ``.
- First interaction opens `root`; subsequent interactions open `return` (when present). Natural camp chiefs also attach the shared camp-life menu (`camp_dialogue/common.json`) at runtime.
- **In-Structure Lore Fragments**: Exact English text extracted from each structure's `.nbt` (written books, compact discs, computer logs, clipboards, wall notes, signs, and named papers) plus structure-specific lore loot chests.

## Table of Contents

### Part 1 — Natural Camps (9 Profiles / 8 Camps + In-Camp Lore)
1. Hyena's Hideout — Matriarch (`hyena_chief`) + *Hyena's Diary*
2. Forest Treehouse — Weaver (`canopy_chief`) + Research Book & Clipboard
3. Observatory — Archivist (`observatory_chief`) + Journal & Note
4. Desert Refuge — Pathfinder & Residents (`desert_chief`) + X-1221 Disc & Clipboards
5. Lush Cabin — Caretaker & Residents (`cavern_chief`) + Note
6. Point Prometheus — Supervisor & Residents (`aec_chief`) + *AEC Lecture*, *New Latexes* & Notes
7. The Burrow — Steward (`manul_chief`)
8. The Burrow — Lookout & Residents (`gray_fox_chief`) + Burrow Rules, Computer & Disc
9. The Shoal — The Scavenger & Residents (`shoal_chief`) + Reef Salvage Disc & Notes

### Part 2 — Standalone Story Structures (5 Profiles + In-Structure Lore)
10. Inverted Crib — Warped Hermit (`inverted_crib_resident`)
11. Crimson Abode — Crimson Hostess (`crimson_abode_resident`)
12. Area Zero — Subject X-112 (`area_zero_x112`) + 19 Facility Books, Discs, Clipboards, Notes & Signs
13. Stiger Hut — Tailor (`stiger_tailor`)
14. Green Laboratory — Researcher (`lab_researcher`) + 9 Research Books, Disc, Clipboards & Notes

### Part 3 — Shared Natural Camp Daily-Life Dialogue
15. Camp Menu Choices, Status & Shared Notices (`camp.changed_synergy.*`)
16. Chief Daily-Life Voices (9 Chiefs)
17. Resident Daily-Life Voices (6 Resident Groups)

### Part 4 — Additional Camps & Exploration Structures (Lore Fragments Only)
18. Beehive (`beehive.nbt` — 13 Notes)
19. Birch Forest Watchtower (`forest_watchtower_birch.nbt` — *Sky & Earth Raise It No Monument*, 41 pages)
20. Red Lab Tower (`red_lab_tower.nbt` — 5 Notes & Clipboards)
21. Water Tower (`water_tower_changed.nbt` + `swordfish_research.json` — 15 Books, Discs, Notes & Clipboards)
22. White Lab Tower (`white_lab_tower.nbt` — 7 Notes & Clipboards)

### Part 5 — Story Clues & Residual Keys
23. Story Clues (`story_clues/*.json`), Shared NPC UI Prompts & Unreferenced Variants

---

# Part 1 — Natural Camps

## 1. Hyena's Hideout — Matriarch (`hyena_chief`)

Template: `hyena_hideout` | Species: `Spotted Hyena` | Trait: `PROTECTIVE` | Title: `Matriarch`
Camp-Life Voices: chief `matriarch`, residents `resident` (see Part 3)

### `root`

- **Spoken** (`human`): Well now—don't just stand out there in the tall grass where the night chill can catch you, human. Come in by the fire. Tell us, what brings you to our settlement below the stars?.
- **Thought** (`human`): (Skinny, Way too skinny! Looks like a plucked twig! Needs stew. Or a massive soup bone! Do we still have ribs in the chest?)
- **Spoken** (`transformed`): Hey there, traveler! We welcome new faces here with a pat or a classic greet. There's one rule to consider though: as long as you respect the folks resting under this roof, you're on friendly ground.
- **Thought** (`transformed`): (Oh, nice coat, and looks friendly too! Better not hog the best cushion by the roast.)

**Choices:**
- `hyena_chief_about` -> `about`: Are you the one in charge of this hideout?
- `hyena_chief_home` -> `home`: Why did your group choose to live out here without any machinery?
- `hyena_chief_past` [requires: `about`, `home`] -> `past`: I saw the diary near your bed. How long did it take you to find your people?
- `join_menu` [if: `stranger`] -> `enrol`: I'm looking for a camp to call home. Could I join your hideout?
- `membership` [if: `member`] -> `membership`: About living here…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `about`

- **Spoken**: You could say so. I keep an eye on the perimeter and make sure the storage chests stay stocked, the well has water for us to drink, and no filthy skeleton gets into the hut, if that's what you mean.
- **Spoken**: That said, nobody here needs a boss barking orders at them. We're just a pack of friendly hyenas who agreed on one simple goal: thrive, survive, and live.
- **Thought**: (And if a skeleton DOES show up, dibs on crunching the femur! Best sound in the world!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `home`

- **Spoken**: Don't get me wrong—some of us still remember the blessings those old devices gave us in the past; just remembering those clean heaters and automatic doors, ah… That makes me nostalgic. However, when we built this hideout and set up the smaller trail-camps down the road, we simply decided to leave most of that machinery behind. When you haul your own water from the well and stack your own firewood, you actually notice the people standing next to you. Fresh air and timber suit us better.
- **Thought**: (Plus automatic sliding doors always pinched my tail… Good riddance.)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `past`

- **Spoken**: Hey, how dare you peek into my diary! ...But truth be told, I can't even remember how much time has passed since the incident that made us what we are today. In the beginning, I roamed the wilds alone for so many days, weeks, months, years... wondering if there was anyone else out there just like me. Then, one by one, I found my peers, all transfurred as hyenas, just like me. We pitched these posts, hung the banners, and lit the center fire. Look around at us now—honestly, all I can say today is... Life cannot be better!
- **Thought**: (I literally put that diary on the desk at eye level so guests would read it. Totally worth it!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `enrol`

- **Spoken** (`transformed_join`): I only speak for our hideout here, not for every hyena roaming the savanna. But if you're willing to help tend the fire and watch your neighbors' backs, there's a cushion with your name on it.
- **Spoken** (`human_join`): You don't need spots or fangs to sit at our fire, friend. If you want to live here as a human, we'll gladly share our roof and keep the night critters off your back. Now, if you're asking to run with us in a Spotted Hyena body whether to borrow our senses for a while or to make a permanent change, I can help you with that too. That's totally up to you.
- **Spoken** (`cannot_join`): This is not the best time for you to join; I see a little bit of tension in the hideout right now. Let's give the neighbors a bit of room and, once everyone feels safe around you again, we can talk about you joining us.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: Count me in. Let's look out for this place together.
- `join_as_is` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. I'm ready to help keep the hideout running.
- `copy_form` [if: `human`] -> `explain_form`: What would changing into your form mean for me?
- `back` -> `root`: Something else…

### `explain_form`

- **Spoken**: Well, that depends. First, you won't forget who you are, nor sharing my latex would cause me any harm. Now, if we do a reversible transformation, you get to feel how tough and sure-footed a hyena frame is on the trails, and you can return to your human body whenever you choose. On the other hand, if you ask for a permanent transformation, then this spotted coat is yours to keep, permanently. Of course, you can also join us as a human as well. Choice is yours.

**Choices:**
- `confirm_copy` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Let's try the reversible transformation and join.
- `permanent_form` [if: `can_permanent`] -> `confirm_permanent`: I'm ready to make it permanent and join.
- `join_as_is` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. I'm ready to help keep the hideout running.
- `back` -> `root`: Something else…

### `welcome_human`

- **Spoken**: Glad to have you with us! There's a few blankets in the chest you can pick once the night arrives. And don't worry about the well; if you have problems collecting water, let us know and we'll help you out.
- **Thought**: (First order of business: fatten this human up with some proper campfire roast!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `welcome_latex`

- **Spoken**: Welcome to the hideout! It is nice to see a friendly face around here, and don't mind the laughing by the fire pit—that's just how we unwind after sunset.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `welcome_copy`

- **Spoken**: Ha! Look at those ears, and such spots! So, how does it feel? Sturdy, doesn't it? It takes a lot of heart to step out and become one of us just like that. Anyway, grab a spot by the fire, neighbor—you're home!
- **Thought**: (GREAT SPOTS! BIG EARS! Bet we could chew right through an iron gate now! Let's go celebrate with ribs!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `return`

- **Spoken** (`human`): Well now—don't just stand out there in the tall grass where the night chill can catch you. Come in by the fire. You've walked a long way on two feet without fur, traveler. What brings you back to our hideout? Need water or is it something else?
- **Thought** (`human`): (Why is that human still so skinny? Stew isn't going to be enough, we may need one or two whole cows!)
- **Spoken** (`transformed`): Hey there, traveler! Shake the dust off your paws and pull up a cushion by the fire. You know the rules: As long as you respect the folks resting under this roof, you're on friendly ground.
- **Thought** (`transformed`): (Good coat, and still doesn't look like trouble… Hope it doesn't take my favorite cushion.)

**Choices:**
- `hyena_chief_about` -> `about`: Are you the one in charge of this hideout?
- `hyena_chief_home` -> `home`: Why did your group choose to live out here without old-world machines?
- `hyena_chief_past` [requires: `about`, `home`] -> `past`: I saw the diary near your bed. How long did it take you to find your people?
- `join_menu` [if: `stranger`] -> `enrol`: I'm looking for a camp to call home. Could I join your hideout?
- `membership` [if: `member`] -> `membership`: About living here…
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `goodbye`

- **Spoken**: Safe trails! There'll be room by the fire when you come back.

**Choices:**
- `close` [effect: `close`] -> `root`: Safe travels.

### `confirm_permanent`

- **Spoken**: Let's do one last check before we start, friend. Making this permanent means this spotted coat will be yours for good— even if you leave the hideout, you won't get your human body again, and ordinary reversal methods won't work. You can still borrow the form temporarily instead, or keep your human body; your place by our fire doesn't depend on it. Are you sure you want the permanent change?

**Choices:**
- `confirm_permanent` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I understand and choose the permanent change.
- `reconsider` -> `explain_form`: Let me think it over again.

### `welcome_permanent`

- **Spoken**: Ha! Look at those ears, and such spots! So, how does it feel? Sturdy, doesn't it? It takes a lot of heart to step out and become one of us just like that. Anyway, grab a spot by the fire, neighbor—you're home!
- **Thought**: (GREAT SPOTS! BIG EARS! Bet we could chew right through an iron gate now! Let's go celebrate with ribs!)

**Choices:**
- `back` -> `root`: Let's talk about something else.
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### `membership`

- **Spoken**: You're part of our hideout household now. The shared supply chests and any open beds or cushions are free for you to use, just don't go checking other personal stuff, as those belong to their owners. If you ever need to hit the road again, you're free to go whenever you like—we'll remember the time we shared.

**Choices:**
- `leave_menu` [if: `member`] -> `confirm_leave`: I need to leave the hideout and move on.
- `back` -> `root`: Let's talk about something else.

### `confirm_leave`

- **Spoken**: All right. Before I cross your name off the hideout's shared supplies and sleeping places, are you sure? You can still drop by the fire to visit anytime, though if you only borrowed the hyena form here for the trail, walking away lets you step back out of it.

**Choices:**
- `confirm_leave` [if: `member` | effect: `leave`] -> `left`: Yes, I'm ready to move on.
- `back` -> `root`: Let's talk about something else.

### `left`

- **Spoken**: I've updated the list. Take care of yourself on the trails, friend. The time you spent with us by the fire still counts.

**Choices:**
- `back` -> `root`: Let's talk about something else.
- `goodbye` -> `goodbye`: Thanks for the fire. I'll be heading back out.

### In-Structure Lore Fragments (`hyena_hideout.nbt`, 1 items)

#### 1. [Book] — "Hyena's Diary" (by Oroshiagito) [4 pages] (`entity:minecraft:item_frame`)

**Page 1:**
> I can't remember exactly how much time has passed since the incident that led us... To be what we are today.
>
> However, this doesn't mean things have been bad. On the contrary...

**Page 2:**
> After roaming the world for so many days, weeks, months, years... I was to find many of my peers, and we all agree to achieve one goal:
>
> Thrive, survive, and live.

**Page 3:**
> We also decided to leave behind most -if not all- technology, although some of us still remember the blessings that those devices gave us in the past...

**Page 4:**
> In any case, all I can say today is...
>
> Life cannot be better!

## 2. Forest Treehouse — Weaver (`canopy_chief`)

Template: `forest_treehouse` | Species: `Silk Moth` | Trait: `CALM` | Title: `Weaver`
Camp-Life Voices: chief `weaver`, residents `resident` (see Part 3)

### `root`

- **Spoken** (`human`): Oh… Isn't it the human everyone has been talking about? Welcome to the canopy. Take a breath if the climb tired you; the stairs wind quite a way up from the roots.
- **Thought** (`human`): (Only two arms? How do they hold a teacup AND scratch their ear at the same time? Oh, not again! don't stare at the lamp… Don't stare at the lamp!)
- **Spoken** (`transformed`): Ah, a visitor I see! Come in out of the breeze. The upper platform holds the afternoon warmth longer than the branches below, and there is plenty of room by the loom.
- **Thought** (`transformed`): (Good, another fuzzy neighbor. Hope they didn't track tree sap onto the red rug.)

**Choices:**
- `canopy_chief_about` -> `about`: Who are you? Do you look after this treehouse?
- `canopy_chief_home` -> `home`: Who else lives in this tree, and how do you all get along?
- `canopy_chief_past` [requires: `about`, `home`] -> `past`: I saw the journal on your lectern. What do you think really happened to the world?
- `join_menu` [if: `stranger`] -> `enrol`: Do you have room in the treehouse for another neighbor?
- `membership` [if: `member`] -> `membership`: About living here…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `about`

- **Spoken**: People here call on me when the roof leaks or when the loom tangles, mostly because having four hands makes sorting thread a little easier. Before the incident that changed us, I worked in the old facility underground. Now I keep the notes on the lectern and mend what needs mending.
- **Thought**: (Four hands is great until you need four sleeves… Knitting four sleeves takes forever.)

**Choices:**
- `voices` -> `voices`: Your clipboard says the Silk Moth is a friend you can rely on. What does that mean?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `voices`

- **Spoken**: It is hard to describe if you have only ever had one voice in your head. I still remember who I was before, from every habit to every old worry.
  Yet this body wasn't mine to begin with, and sometimes I hear the Latex Silk Moth's own instinctual voice, gently suggesting what to do and what not to do.
  At first that felt strange. Now, it is like sharing a quiet room with a sensible friend. We have a very peaceful agreement.
  Though... I can only speak for myself. Every person settles into their shape differently.
- **Thought**: (Right now the moth voice is suggesting I eat that wool tapestry… I'm telling it no, Mostly no…)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `home`

- **Spoken**: It is a mixed household. A few other Silk Moths share the upper boughs with me, while the deer, the squirrels, and our skunk neighbor prefer the lower platforms near the campfire. And right beneath the roots, we built a beehive with sleeping places for the Bees. Naturally, the tree takes care of us, and we take care of the tree.
- **Thought**: (Just don't startle the skunk near the stairs! We had to air out the lower trunk for a week…)

**Choices:**
- `furniture` -> `furniture`: Where did the furniture and that box of crayons come from?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `furniture`

- **Spoken**: A few of us explored a bit of our old facility a while back. We didn't go looking for grand machinery—just brought back some basic items, like a chair, some clipboards, and a few small items for comfort and decoration. A wooden floor feels much more homier with a rug, don't you agree?
- **Thought**: (Spinning in the swivel chair with four arms out is objectively the best part of my day!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `past`

- **Spoken**: Many of my former colleagues—who are goo now, just like me—still ask that exact question whenever they sit by the fire below. They wonder what actually happened at the end of the incident, and whether baseline humanity still exists somewhere as we knew it.
  I cannot answer for certain. I don't know if whole human cities survived, or if the world beyond our forest looks anything like the maps we used to draw.
  That is why I keep writing at the lectern. Even if we don't know the whole story, someone ought to record that we are still here... thriving and fighting, to stay alive.
- **Thought**: (Deep philosophical speech: nailed it. Now if only I could remember where I put my spare spool of yarn…)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `enrol`

- **Spoken** (`transformed_join`): So you want to stay with us? There is always another branch for someone willing to sweep the leaves and mind the trees. I only speak for our little household here in the trunk, mind you. But if you want a quiet neighborly roof, you are welcome.
- **Spoken** (`human_join`): You are very welcome to stay with us just as you are. Acceptance into our treehouse never requires a new body. Though, if you are ever curious what it feels like to be a Silk Moth, I can offer you that form, either as a temporary, reversible experience or as a permanent life.
- **Spoken** (`cannot_join`): Things are still a little unsettled up here, so I can't offer you a place in the treehouse just yet. Give our neighbors some space for now—once everyone feels at ease around you again, we can talk about you moving in.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: I'd be glad to share the chores and live here.
- `join_as_is` [if: `human_join` | effect: `join`] -> `welcome_human`: I'd like to live here as a human and help look after the tree.
- `copy_form` [if: `human`] -> `explain_form`: What would changing into your form mean for me?
- `back` -> `root`: Something else…

### `explain_form`

- **Spoken**: Well, first and foremost, you won't lose your memories, and sharing my latex does not diminish or consume me either, although you may hear the Silk Moth's gentle instinct alongside your own thoughts, and adjusting to four arms may take a couple days. If we keep it reversible, it is simply a borrowed coat you can step out of whenever you wish. If you choose to make it permanent, you will remain a Silk Moth for good. And if you prefer to stay human, my welcome does not change a bit.

**Choices:**
- `confirm_copy` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Let's try the reversible transformation and join.
- `permanent_form` [if: `can_permanent`] -> `confirm_permanent`: I'm ready to make it permanent and join.
- `join_as_is` [if: `human_join` | effect: `join`] -> `welcome_human`: I'd like to live here as a human and help look after the tree.
- `back` -> `root`: Something else…

### `welcome_human`

- **Spoken**: Then welcome home, neighbor! Mind your head near the beehive stairs downstairs, and if you ever want a woven blanket for the night breeze, just ask.
- **Thought**: (Yay! someone tall enough to reach the top shelf without knocking things over with their wings!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `welcome_latex`

- **Spoken**: Then welcome to the boughs! You'll get used to the rhythm here in no time.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `welcome_copy`

- **Spoken**: There now... take a slow breath and let your upper and lower arms settle. Can you feel the air moving through your wings? As you can see, every thought you brought in is still right where you left it, and now you have a friend sharing this quietness with you. Welcome to the treehouse, neighbor!
- **Thought**: (SO FLUFFY! Look at those wings! Ten out of ten! Let's go stare at the porch lantern for an hour!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `return`

- **Spoken** (`human`): Oh… Welcome back to the canopy, human! Take a breath if the climb tired you; the stairs wind quite a way up from the roots.
- **Thought** (`human`): (I still don't understand how can he live with just two arms… Oh, the lamp… Is shiny…)
- **Spoken** (`transformed`): Ah, I see you're back to us. Come in out of the breeze. The upper platform holds the afternoon warmth longer than the branches below, and there is plenty of room by the loom.
- **Thought** (`transformed`): (Good, another fuzzy neighbor. Hope they didn't track tree sap onto the red rug.)

**Choices:**
- `canopy_chief_about` -> `about`: Who are you? Do you look after this treehouse?
- `canopy_chief_home` -> `home`: Who else lives in this tree, and how do you all get along?
- `canopy_chief_past` [requires: `about`, `home`] -> `past`: I saw the journal on your lectern. What do you think really happened to the world?
- `join_menu` [if: `stranger`] -> `enrol`: Do you have room in the treehouse for another neighbor?
- `membership` [if: `member`] -> `membership`: About living here…
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `goodbye`

- **Spoken**: Mind that low branch on your way down. If the night turns cold, come back for a blanket.

**Choices:**
- `close` [effect: `close`] -> `root`: Safe travels.

### `confirm_permanent`

- **Spoken**: Before I share this form, I want to make sure this is truly what you want. A permanent transformation means this Silk Moth body will be yours for good, and ordinary reversal methods won't bring your human body back.
  You can still choose the reversible experience instead, or stay just as you are—there is a place for you in the treehouse either way.
  Are you sure you want to become a Silk Moth permanently?

**Choices:**
- `confirm_permanent` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I understand and choose the permanent change.
- `reconsider` -> `explain_form`: Let me think it over again.

### `welcome_permanent`

- **Spoken**: There now... take a slow breath and let your upper and lower arms settle. Can you feel the air moving through your wings? Are you still feeling like yourself in there? Hope the change sits gently with you. Welcome to the treehouse, neighbor!
- **Thought**: (SO FLUFFY! Look at those wings! Ten out of ten! Let's go stare at the porch lantern for an hour!)

**Choices:**
- `back` -> `root`: Let's talk about something else.
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### `membership`

- **Spoken**: You're part of our treehouse household now. Shared supplies and unoccupied beds are open to our neighbors, while personal belongings stay with their keepers. You're free to leave whenever you need to—don't worry, we'll remember the time we spent together with us.

**Choices:**
- `leave_menu` [if: `member`] -> `confirm_leave`: I need to leave this household and move on.
- `back` -> `root`: Let's talk about something else.

### `confirm_leave`

- **Spoken**: All right. Before I take your name off our shared supplies and sleeping places, are you sure? You're welcome to visit us back anytime, though moving out may make any temporary shape you borrowed from us slip right off.

**Choices:**
- `confirm_leave` [if: `member` | effect: `leave`] -> `left`: Yes, I'm ready to move on.
- `back` -> `root`: Let's talk about something else.

### `left`

- **Spoken**: Okay, we understand. Take care of yourself out there, friend. The time you spent with us in the branches still means a lot.

**Choices:**
- `back` -> `root`: Let's talk about something else.
- `goodbye` -> `goodbye`: I'll let you get back to your weaving.

### In-Structure Lore Fragments (`forest_treehouse.nbt`, 2 items)

#### 1. [Book] [13 pages] (`minecraft:lectern@[11, 29, 18]`)

**Page 1:**
> Research No. 1
>
> Who I am.

**Page 2:**
> I have been transfurred into a Latex Silk Moth after the incident that affected all the world.
>
> I still remember who I am, yet it is a strange feeling to be in a

**Page 3:**
> body that is not yours to begin with.

**Page 4:**
> Sometimes, I hear the voice of the Latex Silk Moth, suggesting me what to do and what not to do. 
>
> Even with that, we have been in a very peaceful agreement. Some

**Page 5:**
> latex beasts even decided to join us and live together.

**Page 6:**
> We decided to inhabit a massive tree, as it has provided us refuge and food for so many years.
>
> It's like a latex symbiotic relationship: the tree take care of us,

**Page 7:**
> and we take care of the tree.

**Page 8:**
> "What actually happened?"
>
> Many of my colleages, who are just goo like me, still make the question.
>
> Moreover, they still wonder if humanity still exists as we knew

**Page 9:**
> it...

**Page 10:**
> I cannot answer for certain if there are humans out there, or what actually happened. 
>
> However, for the time being, I'll be keeping record of anything that happened

**Page 11:**
> after the incident, while also sharing that...

**Page 12:**
> We are still here, 
>
> Thriving and fighting,
>
> To stay alive.

**Page 13:**
> PD: We decided to explore a bit our old facility, and brought back a few items for comfort and decoration.

#### 2. [Clipboard] (`changed:clipboard@[13, 30, 19]`)

> The Latex Silk Moth is not an enemy...
>
> It is a friend I can rely on.

## 3. Observatory — Archivist (`observatory_chief`)

Template: `observatory` | Species: `Eagle Owl` | Trait: `CURIOUS` | Title: `Archivist`
Camp-Life Voices: chief `archivist`, residents `resident` (see Part 3)

### `root`

- **Spoken** (`day`): Mmm... five more minutes, the aurora hasn't faded yet— HOO—! Oh, pardon me! Forgive my manners. I keep a nocturnal schedule up here as an owl, and the midday sun makes me terribly drowsy. Let me put the kettle on.
- **Thought** (`day`): (TOO BRIGHT! TURN OFF THE SUN! Who left the sun on? Need tea… Need mouse… Wait, no, tea.)
- **Spoken** (`night_human`): HOO! —AHEM! Good evening, traveler. And here I promised myself in my notebook that I would keep practicing my consonants so I wouldn't hoot at a guest! Word reached the telepathic network that a baseline human had walked out of that ancient complex alive... Is that truly you?
- **Thought** (`night_human`): (Don't hoot… Don't hoot! You practiced this all week! Damn it, I hooted right in their face! Act dignified… Straighten the waistcoat.)
- **Spoken** (`night_transformed`): Good evening, traveler. The highland sky is remarkably clear tonight, isn't it? Sounds like a great night to watch the stars!
- **Thought** (`night_transformed`): (Cold talons, pretty sky. Please don't touch the telescope lens with those sticky paws.)

**Choices:**
- `observatory_chief_about` -> `about`: What do you do up here on the mountain?
- `observatory_chief_neighbors` -> `neighbors`: Tell me about the camp and the others living around the observatory.
- `observatory_chief_observations` [requires: `about`, `neighbors`] -> `observations`: I read the notebook by your bed and perch—about Spacecraft No. 4 and the rumors.
- `join_menu` [if: `stranger`] -> `enrol`: Do you have room at the Observatory Camp for another neighbor?
- `membership` [if: `member`] -> `membership`: About living here…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `about`

- **Spoken**: I keep records of the sky, oil the dome's brass gears so the frost doesn't seize them, and brew tea for whoever climbs the mountain paths. Huh, now that I think about it, it is interesting that, even though I have a bed, I always end up waking up on that perch in my room. I guess old habits and owl instincts are a funny pair.
- **Thought**: (Mattresses are flat. How does anyone grip a flat rectangle with talons? Perch is ten times better!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `neighbors`

- **Spoken**: We are a small mountain household—a couple Yuins, a Blue Wolf, one Pink Wyvern, and myself, all living within the dome and the annex, while sharing some meals by the campfire outside. On clear nights, two of the youngsters love to scramble up onto the domed roof to keep watch with me, and even watch at the starry night until morning.
- **Thought**: (They think the Pink Wyvern is Pink and the Blue Wolf is Blue. Without my goggles on, everyone here is just different shades of grey fluff…)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `observations`

- **Spoken**: Ah, my November and December entries. Yes—in the early hours of November second, I caught the reflected glint of Spacecraft No. 4 passing three degrees south of Orion's Belt. From what my lens can measure, it is holding its course and right on schedule.
  Where it is ultimately bound, or how life looks aboard it now, I cannot tell you; the light reaching my telescope is already several years old.
- **Thought**: (Still flying straight. Good for them. Glad I'm down here with a kettle instead of stuck in a tin can…)

**Choices:**
- `old_note` -> `old_note`: What about the old note saying 'Never forget… November 1st 2026'?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `old_note`

- **Spoken**: I found that slip tucked here long ago, and I left it untouched. I don't know who wrote it, or what November first meant to them back in 2026. A good archivist doesn't invent answers just to fill a blank page—sometimes the most respectful thing we can do is keep the note dry.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `enrol`

- **Spoken** (`transformed_join`): I only speak for our little camp around the dome, not the whole mountain range. But we are always glad for another lantern-holder. The paths get snowy, and good neighbors make the winter short.
- **Spoken** (`human_join`): You are welcome at our campfire and inside the annex just as you are. If you want to join us as a human, you're welcome to do so; having someone with human fingers to help calibrate the smaller brass fine-adjustment screws would honestly be a blessing! That said, if you wish to experience the night sky through an Eagle Owl's eyes either as a temporary, reversible flight or a permanent change, I can share my form with you, provided the consequences are completely clear first.
- **Spoken** (`cannot_join`): The camp is still a little unsettled at the moment, so I cannot offer you a place at the observatory just yet. Give our neighbors on the ridge some space for now—once everyone feels comfortable around you again, we can talk about you staying.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: I'd love to stay and help look after the observatory.
- `join_as_is` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. I'd be happy to help with the instruments and camp chores.
- `copy_form` [if: `human`] -> `explain_form`: "Consequences"? What do you mean by that?
- `back` -> `root`: Something else…

### `explain_form`

- **Spoken**: For starters, you won't forget who you are; your memories will be intact. Also, this won't hurt me at all, so don't worry about it. However, an Eagle Owl's eyes trade away color vision in exchange for extraordinary nocturnal sensitivity. Without an Aviator Outfit equipped with color-correcting goggles —like the pair I am wearing right now, you will see the world entirely in crisp monochrome. A reversible transformation lets you borrow this feathered form and its night sight while keeping the ability to return to your human body. A permanent transformation makes this owl body yours forever. And if you prefer to decline both, then I don't mind sharing a coup of tea with a friendly human.

**Choices:**
- `confirm_copy` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Let's try the reversible transformation and join.
- `permanent_form` [if: `can_permanent`] -> `confirm_permanent`: I'm ready to make it permanent and join.
- `join_as_is` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. I'd be happy to help with the instruments and camp chores.
- `back` -> `root`: Something else…

### `welcome_human`

- **Spoken**: Splendid! Help yourself to a tent by the fire or a warm corner in the annex—and if you see the youngsters climbing the dome roof at midnight, do remind them not to lean on the main lens housing.
- **Thought**: (YES! Opposable thumbs with fingernails! Finally someone who can pick up dropped brass washers off the floor!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `welcome_latex`

- **Spoken**: Welcome to the Observatory Camp, neighbor. The upstairs perch has a wonderful view of the starry night whenever you want a quiet hour.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `welcome_copy`

- **Spoken**: There we are... mind your ear-tufts in the doorway, and look up at the sky now. Everything is in shades of silver and grey without color vision, yet the starlight is fifty times brighter, isn't it? We will get you fitted with an Aviator Outfit and goggles soon so you can see the greens and violets of the aurora again.
- **Thought**: (Everything is grey! Wait… where did my colors go?! Oh right, goggles! Also, did a mouse just rustle under the snow three hundred yards away?!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `return`

- **Spoken** (`day`): Mmm... five more minutes, the aurora hasn't faded yet— Hoo—! Oh, pardon me! Forgive my manners. I keep a nocturnal schedule up here as an owl, and the midday sun makes me terribly drowsy. Let me put the kettle on.
- **Thought** (`day`): (TOO BRIGHT! TURN OFF THE SUN! Who left the sun on? Need tea… Need mouse… Wait, no, tea.)
- **Spoken** (`night_human`): Hoo! —Ahem. Good evening, traveler. And here I promised myself in my notebook that I would keep practicing my consonants so I wouldn't hoot at a guest! Word reached the telepathic network that a baseline human had walked out of that ancient complex alive... Is that truly you?
- **Thought** (`night_human`): (Don't hoot… Don't hoot! You practiced this all week! Damn it, I hooted right in their face! Act dignified… Straighten the waistcoat.)
- **Spoken** (`night_transformed`): Good evening, traveler. Mind the frost on the balcony steps—the highland sky is remarkably clear tonight.
- **Thought** (`night_transformed`): (Cold talons, pretty sky. Please don't touch the telescope lens with sticky paws.)

**Choices:**
- `observatory_chief_about` -> `about`: What do you do up here on the mountain?
- `observatory_chief_neighbors` -> `neighbors`: Tell me about the camp and the others living around the observatory.
- `observatory_chief_observations` [requires: `about`, `neighbors`] -> `observations`: I read the notebook by your bed and perch—about Spacecraft No. 4 and the rumors.
- `join_menu` [if: `stranger`] -> `enrol`: Do you have room at the Observatory Camp for another neighbor?
- `membership` [if: `member`] -> `membership`: About living here…
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `goodbye`

- **Spoken**: Clear skies, traveler. Mind the frost on the steps, and keep your lantern dry.

**Choices:**
- `close` [effect: `close`] -> `root`: Safe travels.

### `confirm_permanent`

- **Spoken**: Let us be completely sure before we begin. A permanent change leaves you with this feathered body and its monochrome sight for good; ordinary reversal methods cannot restore your human body. Goggles will bring back the colors, but they do not undo the transformation itself.
  You may still choose a reversible experience instead, or join us just as you are.
  Do you want to make the Eagle Owl form permanent?

**Choices:**
- `confirm_permanent` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I understand and choose the permanent change.
- `reconsider` -> `explain_form`: Let me think it over again.

### `welcome_permanent`

- **Spoken**: There we are... mind your ear-tufts in the doorway, and look up at the sky now. Everything is in shades of silver and grey without color vision, yet the starlight is fifty times brighter, isn't it? We will get you fitted with an Aviator Outfit and goggles soon so you can see the greens and violets of the aurora again.
- **Thought**: (Everything is grey! Wait… where did my colors go?! Oh right, goggles! Also, did a mouse just rustle under the snow three hundred yards away?!)

**Choices:**
- `back` -> `root`: Let's talk about something else.
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### `membership`

- **Spoken**: You're part of our observatory household now. Shared supplies and unoccupied beds or perches are open to our neighbors, while personal belongings stay with their keepers. You're free to leave whenever you need to—we'll remember the watches we shared.

**Choices:**
- `leave_menu` [if: `member`] -> `confirm_leave`: I need to leave the observatory household and move on.
- `back` -> `root`: Let's talk about something else.

### `confirm_leave`

- **Spoken**: Very well. Before I take your name off our shared supplies and sleeping places, are you sure? Don't worry; you're always welcome to climb the ridge for a visit…

**Choices:**
- `confirm_leave` [if: `member` | effect: `leave`] -> `left`: Yes, I'm ready to move on.
- `back` -> `root`: Let's talk about something else.

### `left`

- **Spoken**: Very well, I've updated the records. Clear skies on your travels, friend. The time you spent keeping watch with us won't be forgotten.

**Choices:**
- `back` -> `root`: Let's talk about something else.
- `goodbye` -> `goodbye`: Clear skies. I'll let you get back to your lens.

### In-Structure Lore Fragments (`observatory.nbt`, 2 items)

#### 1. [Book] [5 pages] (`minecraft:lectern@[4, 3, 13]`)

**Page 1:**
> Nov 2nd, Year XXX
>
> The highland sky is perfectly clear tonight. A gentle southeasterly breeze brushes against my tufts, and the quiet sway of the meadow grass is nowhere near enough to disturb the heavy tripod of the telescope.

**Page 2:**
> In the early hours, I caught the reflected light of Spacecraft No. 4 as it passed three degrees south of Orion's Belt. 
>
> It is holding its course and right on schedule, though the light reaching my lens is already several years old.

**Page 3:**
> Two youngsters from the tents below have climbed up onto the domed roof to keep watch with me. 
>
> They ask if those stars might be campfires lit by other packs on the far bank of a silver river.
>
> I tell them that is not so far from the truth.

**Page 4:**
> Dec 1st, Year XXX
>
> This morning, word rippled through the telepathic network in the valley: a genuine baseline human has emerged, alive, from the ancient research complex.

**Page 5:**
> I had better brew a pot of tea and get some practice in with my consonants. 
>
> After so many thousands of years, it would be terribly impolite to greet a guest with a sudden, sharp hoot.

#### 2. [Note] (`changed:note@[31, 3, 13]`)

> Never forget...
>
> November 1st
>
> 2026...

## 4. Desert Refuge — Pathfinder (`desert_chief`)

Template: `desert_refuge` | Species: `Jerboa` | Trait: `CAUTIOUS` | Title: `Pathfinder`
Camp-Life Voices: chief `pathfinder`, residents `desert_resident` (see Part 3)

### `root`

- **Spoken** (`human`): Oh—come in, human! I heard your steps on the upper stairs a minute ago, though I have to admit, I wasn't expecting a human to walk in out of the sun. Welcome to the refuge. Be careful not to fall to the bottom floor, although water could soften your fall.
- **Thought** (`human`): Hard-soled boots on stone tile! It sounded like someone rolling barrels down the stairwell. And how do they walk upright without a tail for counterbalance? I'd pitch straight onto my nose!
- **Spoken** (`transformed`): Hello there. My ears picked up your steps by the glass before you rounded the corner. Come in out of the glare. The wind blows grit through the hatch up here, but it's much cooler down on the middle floor.
- **Thought** (`transformed`): I hope they shook the sand off their paws before walking past the air intake. I REFUSE to clean sand out of the entrance!

**Choices:**
- `about` -> `about`: Who are you? Are you the one in charge of this bunker?
- `home` -> `home`: How do you and the others live down here under the sand?
- `records` [requires: `about`, `home`] -> `records`: I saw the sealed lab rooms and the old clipboards downstairs. What happened in this facility?
- `enrol` [if: `stranger`] -> `enrol`: Do you have room in the refuge for another resident?
- `membership` [if: `member`] -> `membership`: Let's talk about my place here…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `about`

- **Spoken**: Eh, I suppose. Everyone here calls me the Pathfinder, mostly because the coat came with a compass pouch and I spent half my morning checking the surface hatch and sweeping sand off the top stairs. Also, just to clarify, I don't know who built this place; I just found it by accident and I've been helping other guys thrive in this desert.
- **Thought**: It is so hot during the day and so cold during the night! Can't this weather decide already?

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `home`

- **Spoken**: It's a bit difficult, given how extreme the weather is, but not impossible. As of right now, there's a couple fennec foxes, two snakes, a green lizard —who's not a big fan of the cold water at the bottom— and me of course. Travelers crossing the desert expect a buried bunker to be dark and grim, but the middle level is plenty comfortable. Moreover, we run an irrigated indoor garden growing all types of crops, including a full-sized orange tree under the grow-lamps. We also have a dining room and even a water well at the bottom, should you get a heatstroke.
- **Thought**: Don't lean over the hazard railings with a full bowl of soup, though! The last thing we want is for the water to get dirty!

**Choices:**
- `quarters` -> `quarters`: How do you organize the sleeping quarters and supplies downstairs?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `quarters`

- **Spoken**: The bottom floor has bunks in the east dormitory and a few beds in the west study. If you wonder where we keep our shared reserve, that's in the indoor garden on the middle floor. Any and all supplies in there are for all the household, while all other chests are personal, so please, hands off.
- **Thought**: Nothing makes the morning awkward faster than someone rummaging through a neighbor's bedside drawer for spare socks!

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `records`

- **Spoken**: I honestly don't know what happened here, but for safety we've kept that door shut. That said, just in case, we've been keeping an eye on all those files, should their owners come for them.
- **Thought**: Every time I walk across that glass floor on the middle level and look down into the old lab bay, the fur on my neck stands straight up!

**Choices:**
- `clipboards` -> `clipboards`: Did anyone here write the old notes?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `clipboards`

- **Spoken**: Oh, you mean the notes by the main room? No idea at all. All I see is some numbers, maybe they are some kind of code…? I don't know.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `enrol`

- **Spoken** (`transformed_join`): I don't mind you joining us, but let me be clear: I only speak for the six of us living under this roof, not for every creature out in the dunes. Still, if you're willing to lend a hand with the garden, respect everyone's chests, and watch your footing around the shaft, then you're free to stay. We'd be glad to have you as a neighbor.
- **Spoken** (`human_join`): Having a human around us? That would be interesting. We don't mind you joining our household, especially since you could stack crates and prune the upper branches of the orange tree. Of course, if you're curious what it's like to get around as a Latex Jerboa, whether as a temporary, reversible experience or as a permanent change, I can share the form with you…
- **Spoken** (`cannot_join`): Everyone downstairs is still a little unsettled right now, so I can't offer you a bunk yet. Give our neighbors some space for the time being. Once folks feel at ease around you again, we can talk about you moving in.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: I'd be glad to share the chores and live here.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. I'd be happy to help with the garden and the refuge.
- `form` [if: `human`] -> `explain_form`: A Latex Jerboa? What would that change mean for me?
- `back` -> `root`: Something else…

### `explain_form`

- **Spoken**: Well, you're not going to miss your memories at all, nor will that process harm me in any way. Now, a Jerboa form has a few pluses and downsides. First, you'll be lighter and more delicate than most forms, so you can't shrug off heavy blows the way they do. However, in exchange, you're much quicker on your feet, your ears catch every sound in the corridors, and holding the jump key lets your hind legs spring into a high jump of several blocks tall. You can make this form reversible or permanent, or if you want you can just join us as a human.

**Choices:**
- `reversible` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: I'm curious. Let's try the reversible transformation and join.
- `permanent_form` [if: `can_permanent`] -> `confirm_permanent`: I'm ready to make it permanent and join.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. I'd be happy to help with the garden and the refuge.
- `back` -> `root`: Something else…

### `confirm_permanent`

- **Spoken**: Let's be sure before we begin. Making this permanent means this Latex Jerboa body is yours for good. Even if you leave the refuge, you'll keep that form for ever, and ordinary reversal methods won't restore your human body. You can still choose the reversible experience instead, or move in as you are. Are you certain you want this change to be permanent?

**Choices:**
- `permanent_confirm` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I understand and choose the permanent change.
- `reconsider` -> `explain_form`: Let me think it over again.

### `welcome_human`

- **Spoken**: Then welcome home, neighbor! You can pick any unoccupied bed on the bottom floor, and if you're hungry, help yourself to the oranges and soup in the common room whenever you're hungry.
- **Thought**: Plus, without ears sticking up a foot above your head, you won't brush them against the ceiling ducts every time you pass a vent! I'm a little envious.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `welcome_latex`

- **Spoken**: Then welcome to the refuge, neighbor! The downstairs bunks are open, the garden is thriving on the middle floor, and there's always a spare pillow in the common room.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `welcome_copy`

- **Spoken**: There we are… shift your stance onto your hind paws and let your tail balance your weight. Can you hear the water lapping all the way at the bottom of the shaft? That's a Jerboa feat there. Oh, and be careful with the ceiling lights before you test out a full jump indoors!
- **Thought**: Don't jump inside… Don't jump inside… Don't jump inside… Don't jump inside…

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `welcome_permanent`

- **Spoken**: There we are… shift your stance onto your hind paws and let your tail balance your weight. Can you hear the water lapping all the way at the bottom of the shaft? That's a Jerboa feat there. Oh, and be careful with the ceiling lights before you test out a full jump indoors!
- **Thought**: Don't jump inside… Don't jump inside… Don't jump inside… Don't jump inside…

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `membership`

- **Spoken**: Right now, you're part of our household here. The shared reserve chest in the middle-floor garden and any unoccupied beds are open to you, just don't forget to respect all private storages. Also, if you want to move on, you're free to leave whenever you wish. We won't forget you and your company.

**Choices:**
- `leave` -> `confirm_leave`: I need to leave the refuge household and move on.
- `back` -> `root`: Something else…

### `confirm_leave`

- **Spoken**: All right. Before I take your name off our shared reserve and the downstairs bunks, are you certain? You're always welcome to drop in out of the sun whenever you pass this way, though if you were only borrowing a coat here for a while, leaving returns you to your old self.

**Choices:**
- `confirm_leave` [effect: `leave`] -> `left`: Yes, I'm ready to move on.
- `back` -> `root`: Something else…

### `left`

- **Spoken**: Very well. It is a bitter sweet moment for us, but I totally understand and respect your decision. Just don't forget about us, okay?

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### `goodbye`

- **Spoken**: Alright, safe travels! And be careful with the railings on your way out!

**Choices:**
- `close` [effect: `close`] -> `goodbye`: Safe travels.

### `return`

- **Spoken** (`human`): Oh—I recognize those steps anywhere. I wasn't expecting to see you again so soon, human. Welcome back to the refuge.
- **Thought** (`human`): Ha! I knew it was the human! I am so good at learning other's footsteps!
- **Spoken** (`transformed`): Hello there. I recognized your footing from several blocks away. What brings you back to our refuge in the middle of the dunes?
- **Thought** (`transformed`): I see a bit of sand by the entrance, I am NOT going to clean it!

**Choices:**
- `about` -> `about`: Who are you? Are you the one in charge of this bunker?
- `home` -> `home`: How do you and the others live down here under the sand?
- `records` [requires: `about`, `home`] -> `records`: I saw the sealed lab rooms and the old clipboards downstairs. What happened in this facility?
- `enrol` [if: `stranger`] -> `enrol`: Do you have room in the refuge for another resident?
- `membership` [if: `member`] -> `membership`: Let's talk about my place here…
- `goodbye` -> `goodbye`: I'll let you get back to your desk.

### Dedicated Resident Roles

#### `resident_dorm_0`

- **Spoken**: Beds are on the bottom layer of the refuge, and you can read any books you find, but the chests by the beds belong to the residents.

**Choices:**
- `back` -> `resident_dorm`: Something else…
- `close` [effect: `close`] -> `resident_dorm`: See you around.

#### `resident_dorm_1`

- **Spoken**: Those are personal chests. Please, do not open them unless someone has given you permission to do so. You'll get into trouble if you do so.

**Choices:**
- `back` -> `resident_dorm`: Something else…
- `close` [effect: `close`] -> `resident_dorm`: See you around.

#### `resident_dorm`

- **Spoken**: Shh! Keep your voice down a notch! This place generates a terrible echo, and with ears as big as ours, ugh... Loud noises give us headaches.
- **Thought**: The breeze from the wall fan is wonderful, but if that left shutter squeaks one more time tonight, I'm wedging a folded sock into the hinge!

**Choices:**
- `topic_0` -> `resident_dorm_0`: Excuse me, where are the beds here?
- `topic_1` -> `resident_dorm_1`: What about the room chest?
- `close` [effect: `close`] -> `resident_dorm`: See you around.

#### `resident_study_2`

- **Spoken**: Oh, you mean that chest is in the middle-floor garden? Yes, of course! We keep all crops, spare leather pieces, paper, and whatever the neighbors bring to share there. Also, just a reminder: the chests by the blue beds are private. Leave those alone.

**Choices:**
- `back` -> `resident_study`: Something else…
- `close` [effect: `close`] -> `resident_study`: See you around.

#### `resident_study_3`

- **Spoken**: I don't know who wrote it. It was already there before we put the rug down. Whoever wrote it seems to be really worried about it. Perhaps it is some kind of password...?

**Choices:**
- `back` -> `resident_study`: Something else…
- `close` [effect: `close`] -> `resident_study`: See you around.

#### `resident_study`

- **Spoken**: Hmmm… Oh! Don't mind me, I was just going to check on the computer. It produces a heat so comfortable, even better than that nasty noon sunlight.
- **Thought**: Warm computer fan, quiet study, soft blue rug. Beats baking on a flat rock out in the noon sun any day of the week!

**Choices:**
- `topic_2` -> `resident_study_2`: Sorry, is that double chest shared?
- `topic_3` [if: `clue:desert_568712`] -> `resident_study_3`: Who wrote that clipboard on the floor?
- `close` [effect: `close`] -> `resident_study`: See you around.

#### `resident_garden_4`

- **Spoken**: The water channels under the soil never dry up, and the grow-lamps keep a steady cycle going. Between the wheat, carrots, potatoes, beetroot, and the oranges overhead, nobody down here goes hungry.

**Choices:**
- `back` -> `resident_garden`: Something else…
- `close` [effect: `close`] -> `resident_garden`: See you around.

#### `resident_garden_5`

- **Spoken**: Half of those dropped off the branches on their own, and the rest I set aside for anyone keeping late hours. If you live here, take one on your way to the common room!

**Choices:**
- `back` -> `resident_garden`: Something else…
- `close` [effect: `close`] -> `resident_garden`: See you around.

#### `resident_garden`

- **Spoken**: It's a nice change of pace here, isn't it? Outside it's dry dunes for miles, and in here you smell orange blossoms and damp soil the moment you open the door.
- **Thought**: Best room in the bunker! Warm grow-lamps, damp air, and every few hours a ripe orange drops straight onto my desk.

**Choices:**
- `topic_4` -> `resident_garden_4`: How do the underground crops grow?
- `topic_5` -> `resident_garden_5`: What about the oranges on your desk?
- `close` [effect: `close`] -> `resident_garden`: See you around.

#### `resident_lab_6`

- **Spoken**: Yeah, exactly. The Pathfinder says something nasty happened there, and all that goo on the floor and walls. It is as if something blew up in there! I don't want to imagine what caused that…

**Choices:**
- `back` -> `resident_lab`: Something else…
- `close` [effect: `close`] -> `resident_lab`: See you around.

#### `resident_lab`

- **Spoken**: AHH!!! Oh, you startled me! Sorry… Just thinking about that room, it freaks me out!
- **Thought**: Why would anyone build a transparent floor right over the creepy stasis room?! Don't look down. Do not look down!

**Choices:**
- `topic_6` -> `resident_lab_6`: "That room"? You mean the lab?
- `close` [effect: `close`] -> `resident_lab`: See you around.

#### `resident_corridor_7`

- **Spoken**: Oh, I'm just passing by coincidence. Nobody barks orders around here. I just like the warmer air up near the roof glass, and standing here keeps visitors from wandering into the northern storage rooms by mistake.

**Choices:**
- `back` -> `resident_corridor`: Something else…
- `close` [effect: `close`] -> `resident_corridor`: See you around.

#### `resident_corridor`

- **Spoken**: Careful with the railings there! Last time someone fell, we had to do a lot of cleaning because of a soup spilling on the well below.
- **Thought**: Every time someone opens the top hatch, another bucketful of sand blows down the steps! I need to talk Pathfinder into hanging a heavy curtain up there.

**Choices:**
- `topic_7` -> `resident_corridor_7`: Why stand by the stairs?
- `close` [effect: `close`] -> `resident_corridor`: See you around.

### In-Structure Lore Fragments (`desert_refuge.nbt`, 4 items)

#### 1. [Compact Disc] (`entity:minecraft:item_frame`)

> Subject X-1221
>
> Gender: Male
> Age: 32
> Blood Type: O-
>
> We attempted to fuse the subject with a Custom Latex sample bred within the facility, using the eastern stasis chamber and an oxygenated-water suspension.
>
> The result was unsatisfactory. Although telemetry confirmed the subject's consciousness remained intact, the custom strain's survival instincts proved too aggressive to synchronize with his nervous system. Upon chamber release, the host lost total voluntary control of the body, thrashing against the containment bay and scattering resin across the eastern wall.
>
> Sedative neutralization was required to halt the reaction and secure the lab. The strain will need further stabilization before the next trial.

#### 2. [Clipboard] (`changed:clipboard@[11, 26, 17]`)

> To the Supplier:
>
> Make sure to update today's password to 144148.

#### 3. [Clipboard] (`changed:clipboard@[24, 7, 3]`)

> Test subject:
>
> X-1221
>
> Result:
> Failure
>
> More test subjects required.

#### 4. [Clipboard] (`changed:clipboard@[7, 8, 14]`)

> 568712...
>
> Why these numbers resound so hard on my head?

## 5. Lush Cabin — Caretaker (`cavern_chief`)

Template: `lush_cabin` | Species: `Spidtaur` | Trait: `CALM` | Title: `Caretaker`
Camp-Life Voices: chief `cavern`, residents `cavern_resident` (see Part 3)

### `root`

- **Spoken** (`human`): Of all places to see a human… It is impressive you've found this place. Welcome to our humble cabin! Feel free to warm up by the downstairs campfire or rest up here, just watch your footing around the mossy floorboards.
- **Thought** (`human`): (Four legs, four arms, and they still manage to get around on just two. Oh no! The attic hatch! Did I close it?)
- **Spoken** (`transformed`): Hey there, welcome in! Watch your step on the wet planks by the stairs. Always nice to see another traveler make it down out of the glare. Have a seat under the glowberries or grab a pillow downstairs anytime you need a breather.
- **Thought** (`transformed`): (Polite company, thank goodness. Please don't look straight up at the attic rafters right away... I swear I will clear those cobwebs tomorrow.)

**Choices:**
- `about` -> `about`: Who are you? And why did you move all the way down into a cave?
- `home` -> `home`: How do you all live down here? And why is the cabin so bright?
- `amethyst` -> `amethyst`: You keep a lot of amethyst around here. Are you fond of it in some way?
- `chores` -> `chores`: Need any help with repairs or chores around the cabin?
- `enrol` [if: `stranger`] -> `enrol`: Do you have room in the cabin for another neighbor?
- `membership` [if: `member`] -> `membership`: About my place in the household…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `return`

- **Spoken** (`human`): Back again? Come on out of the damp. Grab something warm from the kitchen smokers or kick back by the campfire downstairs whenever you like.
- **Thought** (`human`): (They remembered the slick stairs this time. Wonder if they brought dry planks or just came down for a breather.)
- **Spoken** (`transformed`): Good to see you back down here! Everything's quiet in the cavern today, so pull up a pillow and make yourself comfortable.
- **Thought** (`transformed`): (Wait, did I put my tools back on the shelf or leave them beside the jukebox again? Keep smiling, look calm.)

**Choices:**
- `about` -> `about`: Who are you? And why did you move all the way down into a cave?
- `home` -> `home`: How do you all live down here? And why is the cabin so bright?
- `amethyst` -> `amethyst`: You keep a lot of amethyst around here. Are you fond of it in some way?
- `chores` -> `chores`: Need any help with repairs or chores around the cabin?
- `enrol` [if: `stranger`] -> `enrol`: Do you have room in the cabin for another neighbor?
- `membership` [if: `member`] -> `membership`: About my place in the household…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `about`

- **Spoken**: Folks around here call me the Caretaker, mostly because half my mornings go to patching damp planks and reminding guests not to slip on wet moss. As for moving underground? Well, I cannot say I don't miss the sunlight. However, some of us, myself included, are very sensitive to strong light, which is why we rarely go up to the surface. Most likely, if we have to go up there, we would do it at night.
- **Thought**: (One bright sunbeam at noon and all my eyes start watering at once. Give me cool cave stone and soft glowberry vines any day of the week.)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `home`

- **Spoken**: Let me see, I think there's six of us in the cabin right now: two Stigers, a Translucent Lizard by the kitchen, a Traffic Cone Dragon parked near the entrance, a Kobold upstairs in the dorm, and me, just watching all over. Oh, and about this place's brightness… See those small bulb-like fruits on the vines around us? Those are glowberries. Hence their name, they give off a strong light, much like lanterns or torches, without hurting our eyes. Also, they taste very sweet!
- **Thought**: (Plus, half the reason the kitchen stays lit all evening is so nobody has to haul coal up from the lower caves just to read a recipe.)

**Choices:**
- `water` -> `water_spring`: Is that water over by the amethyst geode clean to drink?
- `quarters` -> `quarters`: How are the beds, storage, and attic stairs organized here?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `water_spring`

- **Spoken**: If you're talking about the water pouring near the amethyst geode downstairs, yes. It comes from an underground spring, so it is perfectly safe for drinking. Also, it is a way better choice than drinking the water from the lush caves… Moss spores and cave silt settle into those outside puddles pretty fast.
- **Thought**: (Our poor lizard neighbor sipped from an outside dripleaf puddle once before moving in here. Spent the whole evening sneezing out tiny moss shoots.)

**Choices:**
- `back` -> `home`: Back to how the cabin runs…
- `root` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `quarters`

- **Spoken**: Down by the campfire pillows on the ground floor, there's a double chest for our shared household reserve. Guests and neighbors can drop off extra food or take what they need from there. Up on this floor, the six beds in the west room are open to anyone staying over, and you're free to borrow books from the shelves.
  Just leave the chests right next to folks' beds alone, and… maybe don't climb the ladder into the attic just yet.
- **Thought**: (WHY DID I MENTION THE ATTIC?! NOW IT WILL GO UP AND CHECK THAT MESS!!)

**Choices:**
- `attic` -> `attic`: Why skip the attic? Wait… it's full of cobwebs up there, isn't it?
- `back` -> `home`: Back to how the cabin runs…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `amethyst`

- **Spoken**: Well, of course! For some of us, amethyst is a token of solid friendship. Some of us get so happy receiving one as a gift that we may even form a bond with that person!
- **Thought**: (Even a rough shard catches glowberry light softly without stinging your eyes… Plus, holding one when someone hands it to you means they actually thought of you.)

**Choices:**
- `bond` -> `bond`: Sorry, a "bond"? What does that mean?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `bond`

- **Spoken**: A bond, yes. It's like when you and your latex friend trust each other to a point where you'd both "take a bullet" for one another, so to speak. Heck, some even fuse their bodies, just temporarily, to travel together or shield a partner in danger. We call this temporary fusion a "suiting".
- **Thought**: (Wait, did explaining "suiting" to a guest just make it sound weirder? No, no, they looked curious, not scared. Is that guest… no, no, no.)

**Choices:**
- `back` -> `amethyst`: Back to the amethysts…
- `root` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `chores`

- **Spoken**: As a matter of fact, I've been trying to repair parts of the house. The humidity and moss down here really make a mess out of the floorboards and walls, so if you ever drop spare rations or wood in the community reserve when you visit, we'll put them right to use.
- **Thought**: (Dark oak holds up decent enough, spruce warps fast, and dripping moss spots keep soaking right through the stairs every week…)

**Choices:**
- `attic` -> `attic`: Your attic… is packed with cobwebs!
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `attic`

- **Spoken**: Ah… eh, hehe… That is my fault, I'm sorry! I really just haven't had the time to clean it out! Feel free to clear away the cobwebs and those white wool clumps if they bother you, and honestly you can keep any ores you mine up there. Feel free to pick anything you find up there; we have no use for them down here.
- **Thought**: (How embarrassing! Why did I tell him to do my chores? Well, at least he will take those ores as payment. It's a win-win!)

**Choices:**
- `back` -> `chores`: Back to the chores…
- `root` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to looking after the place.

### `enrol`

- **Spoken** (`transformed_join`): We've got open bunks in the third-floor dorm and plenty of glowberries to spare. As long as you respect everyone's bedside chests and help keep the place dry, you're welcome to move right in as a neighbor.
- **Spoken** (`human_join`): You don't have to change a single thing about yourself to live with us, mind you. Having someone around in sturdy boots who can haul supplies and won't get blinded by midday light is honestly a huge help. Of course, if you're curious what getting around in my form feels like, reversible or permanent, I don't mind sharing. Up to you.
- **Spoken** (`cannot_join`): Folks around the cabin are still pretty tense right now, so I have to hold off on offering you a bunk. Give our neighbors a little space for a while. Once everyone feels comfortable around you again, we can talk about you moving in.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: I'd be glad to help look after the cabin and move in.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll join as a human. Happy to help with repairs and chores.
- `form` [if: `human`] -> `explain_form`: What would changing into your form actually be like?
- `back` -> `root`: Something else…

### `explain_form`

- **Spoken**: First off, I will not be harmed at all if you accept this proposal. On the other hand, taking my form does change how you move. With four legs underneath, four arms up top, and a sturdy frame, you can climb straight up walls, charge up a springy leap across cavern gaps with plenty of landing cushion, spin cobwebs without getting stuck in them yourself, and a vision powerful enough to see even in the darkest of tunnels. The trade-offs? Bright daylight and harsh lamps still bother sensitive eyes, and a wide four-legged frame takes a little extra room on tight cabin stairs. Keep it reversible, and it's just like a borrowed coat you can take off later—or if you leave the cabin. Make it permanent, and this body stays yours for good. Either way, you're just as welcome by the campfire.

**Choices:**
- `reversible` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Let's try the reversible transformation and join.
- `permanent_form` [if: `can_permanent`] -> `confirm_permanent`: I'm ready to make it permanent and join.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll stay human and join. Happy to pitch in.
- `back` -> `root`: Something else…

### `confirm_permanent`

- **Spoken**: Let's be certain before we begin, just so there are no surprises later. Making this permanent means my form is yours to keep. Unlike borrowing a reversible form, leaving the cabin won't turn you back, and normal reversal methods won't restore a human body. You can still pick the reversible form instead, or stay human. Are you sure you want to lock it in permanently?

**Choices:**
- `permanent_confirm` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I understand and choose the permanent change.
- `reconsider` -> `explain_form`: Let me think it over again.

### `welcome_human`

- **Spoken**: Alright, say no more! Pick any free bed over in the west dorm, help yourself to the glowberries or whatever's simmering in the kitchen, and just yell if the stairs get too slick.
- **Thought**: (Awesome, two-legged balance without knocking over bookshelves AND they won't blink twice at bright surface noon sun! Just have to remind them to watch for low ceiling beams.)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll settle in downstairs.

### `welcome_latex`

- **Spoken**: Welcome to the cabin, neighbor! There are open bunks up on this floor, warm smokers downstairs in the kitchen, and always spare cushions near the campfire.

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll settle in downstairs.

### `welcome_copy`

- **Spoken**: There we go… Ease your weight onto all four lower legs first, and give those extra arms a stretch before picking anything fragile off a shelf. Hope the sudden rush of extra senses didn't rattle you. Welcome home, neighbor, and make sure to test out that jumping-spider leap outside on open ground. Just, don't do it near the jukebox…
- **Thought**: (Look at that wide-eyed pause the second they realize all four hands actually work at once. Happens every single time. Still, I really hope they remember which door leads out before trying a wall climb!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll settle in downstairs.

### `welcome_permanent`

- **Spoken**: There we go… Ease your weight onto all four lower legs first, and give those extra arms a stretch before picking anything fragile off a shelf. Hope the sudden rush of extra senses didn't rattle you. Welcome home, neighbor, and make sure to test out that jumping-spider leap outside on open ground. Just, don't do it near the jukebox…
- **Thought**: (Look at that wide-eyed pause the second they realize all four hands actually work at once. Happens every single time. Still, I really hope they remember which door leads out before trying a wall climb!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: I'll settle in downstairs.

### `membership`

- **Spoken**: You're one of the household here. The ground-floor reserve chests by the campfire pillows and any empty bunk in the dorm are open to you, while private bedside chests stay with their owners. If you ever need to move on, you can leave whenever you want. We'll remember the help you lent us, and if you only tried on our form for your stay here, heading out will let you go back to normal.

**Choices:**
- `leave` -> `confirm_leave`: I need to leave this household and move on.
- `back` -> `root`: Something else…

### `confirm_leave`

- **Spoken**: Uh… Are you absolutely sure? You're always welcome back down out of the sun anytime you pass by, though if you only borrowed our form for a spell, heading out lets it fade back to how you came.

**Choices:**
- `confirm_leave` [effect: `leave`] -> `left`: Yes, I'm ready to move on.
- `back` -> `root`: Wait, let's talk about something else.

### `left`

- **Spoken**: Done, you're all signed out. Watch your footing along the wet cave ledges on your way up, neighbor. We're glad you spent time down here with us.

**Choices:**
- `back` -> `root`: Before I go…
- `goodbye` -> `goodbye`: Safe travels and stay dry.

### `goodbye`

- **Spoken**: Watch those mossy steps on your way down, and grab a handful of glowberries off the doorway vines if you're heading back into darker tunnels.

**Choices:**
- `close` [effect: `close`] -> `goodbye`: See you around.

### Dedicated Resident Roles

#### `resident_spring`

- **Spoken**: Hey there, traveler. Mind the wet stones by the geode pool—The splashing near the campfire keeps the patio slick.
- **Thought**: (Nice, didn't knock the cauldron over or bump the cave bell. Maybe they actually notice where their feet go.)

**Choices:**
- `topic_0` -> `resident_spring_0`: Can you actually drink from that pool around the amethyst?
- `topic_1` -> `resident_spring_1`: Which chests here are shared, and why is there a bell?
- `close` [effect: `close`] -> `resident_spring`: See you around.

#### `resident_spring_0`

- **Spoken**: That water pouring near the amethyst geode comes straight from an underground spring. Cold, clear, way better than scooping stagnant moss water from the caves outside. Just wash your boots somewhere else!

**Choices:**
- `back` -> `resident_spring`: Something else…
- `close` [effect: `close`] -> `resident_spring_0`: See you around.

#### `resident_spring_1`

- **Spoken**: The double chest tucked right behind these campfire pillows is for everybody, snacks and repair supplies alike. And the bell? The Caretaker hung it there for cavern alerts, though mostly folks only ring it by accident when carrying too many boxes.

**Choices:**
- `back` -> `resident_spring`: Something else…
- `close` [effect: `close`] -> `resident_spring_1`: See you around.

#### `resident_kitchen`

- **Spoken**: Oh! Watch your elbow near the smoker exhaust, it gets hot fast. The caves stay cool most hours, so I hang around the stoves keeping broth and glowberry skewers warm. And what brings you here? Hungry perhaps?
- **Thought**: (Warm brick under my tail, sweet roast smell in the air, no drafts… Best spot in the whole cabin, hands down.)

**Choices:**
- `topic_0` -> `resident_kitchen_0`: You run all those smokers and furnaces just for six folks?
- `topic_1` -> `resident_kitchen_1`: I keep noticing these glowberry vines hanging near the kitchen.
- `close` [effect: `close`] -> `resident_kitchen`: See you around.

#### `resident_kitchen_0`

- **Spoken**: Hey, cold cave air drains heat fast, and Stigers eat twice as much after patrolling the tunnels. In other words, I need to keep watch in the kitchen so the others won't get hungry… And I don't get cold. Oh, and if you're hungry, there's a few rations in the barrel you can take, just don't empty the whole thing.

**Choices:**
- `back` -> `resident_kitchen`: Something else…
- `close` [effect: `close`] -> `resident_kitchen_0`: See you around.

#### `resident_kitchen_1`

- **Spoken**: The best feature of the cabin! Bright enough to read a recipe by, sweet enough to eat straight off the stem, and soft enough that the Caretaker doesn't squint whenever they come down for a snack. You can pick some if you want, but don't pick them all!

**Choices:**
- `back` -> `resident_kitchen`: Something else…
- `close` [effect: `close`] -> `resident_kitchen_1`: See you around.

#### `resident_lounge`

- **Spoken**: All day packing up the boxes… I'm really getting tired of this, I need a break…
- **Thought**: (Do not touch the bottom left box. Yes, the bent one. That has my best shiny bottle caps and spare dry kindling.)

**Choices:**
- `topic_0` -> `resident_lounge_0`: What's inside all these cardboard boxes and chest stacks?
- `topic_1` -> `resident_lounge_1`: Does the damp cave air bother the wood walls on this floor?
- `close` [effect: `close`] -> `resident_lounge`: See you around.

#### `resident_lounge_0`

- **Spoken**: Eh? These boxes only have a bit of spare items and scrap from old tunnels, while the good stuff is in the boxes upstairs. Unlike the ground-floor reserve chests by the campfire, these personal stacks stay organized the way we left them, mostly.

**Choices:**
- `back` -> `resident_lounge`: Something else…
- `close` [effect: `close`] -> `resident_lounge_0`: See you around.

#### `resident_lounge_1`

- **Spoken**: Tell me about it. Moss tries climbing the lower planks every time rain seeps down through the cavern roof. The Caretaker practically cheers whenever someone brings extra wood planks down here for patching!

**Choices:**
- `back` -> `resident_lounge`: Something else…
- `close` [effect: `close`] -> `resident_lounge_1`: See you around.

#### `resident_dorm`

- **Spoken**: Shh, easy on the floorboards if anyone's snoozing after night patrol! Between six beds, extra lounge pillows, and the Caretaker pacing around the east study, there's usually plenty of quiet space up here.
- **Thought**: (Fluffed every single pillow twice this morning. If somebody comes in with muddy cave feet and steps straight on the pink cushion, I'm going to get mad!)

**Choices:**
- `topic_0` -> `resident_dorm_0`: Which beds are open for guests, and whose armor stand is across the hall?
- `topic_1` -> `resident_dorm_1`: Does that record player in the east study ever stop?
- `close` [effect: `close`] -> `resident_dorm`: See you around.

#### `resident_dorm_0`

- **Spoken**: Any of these six beds are up for grabs once the Caretaker puts you on the household list. And the four-legged armor? That's where the Caretaker puts his armor after exploring the deeper caverns.

**Choices:**
- `back` -> `resident_dorm`: Something else…
- `close` [effect: `close`] -> `resident_dorm_0`: See you around.

#### `resident_dorm_1`

- **Spoken**: Almost never! That humming pipe record drowns out dripping water from the upper cave stones and keeps folks calm when the dark gets too quiet. Even the Caretaker taps a couple extra feet to the beat sometimes.

**Choices:**
- `back` -> `resident_dorm`: Something else…
- `close` [effect: `close`] -> `resident_dorm_1`: See you around.

#### `resident_attic`

- **Spoken**: This isn't my job… The Caretaker should be the one cleaning all this mess. He better give me a good reward for doing all this! Oh! Sorry, I didn't see you. Looking for something?
- **Thought**: (Wait, humans get stuck in cobwebs, don't they? Forgot about that again. Better tell them before they walk nose-first into the rafters.)

**Choices:**
- `topic_0` -> `resident_attic_0`: Why is the entire attic full of cobwebs?
- `topic_1` -> `resident_attic_1`: So many ores! Who owns those?
- `close` [effect: `close`] -> `resident_attic`: See you around.

#### `resident_attic_0`

- **Spoken**: Honestly? Between the Caretaker and me, neither of us gets tangled in webs, and they're so entangled they look like decent loft cushions, so we don't mind that much. Although, having non-spider visits look at them is a bit embarrassing, I must say. Why don't you ask the Caretaker for permission to clean this?.

**Choices:**
- `back` -> `resident_attic`: Something else…
- `close` [effect: `close`] -> `resident_attic_0`: See you around.

#### `resident_attic_1`

- **Spoken**: Ah yeah, those belong to the Caretaker. He found them while exploring, and… To be honest, he pretty much has no use for them. None of us mine or trade jewelry down here anyway—amethyst means friendship, while iron and diamonds just collect dust. Help yourself if the Caretaker gives the okay on cleaning up!

**Choices:**
- `back` -> `resident_attic`: Something else…
- `close` [effect: `close`] -> `resident_attic_1`: See you around.

### In-Structure Lore Fragments (`lush_cabin.nbt`, 1 items)

#### 1. [Note] (`changed:note@[14, 11, 21]`)

> NEVER eat this mushroom!

## 6. Point Prometheus — Supervisor (`aec_chief`)

Template: `point_prometheus` | Species: `Grizzly` | Trait: `CALM` | Title: `Supervisor`
Camp-Life Voices: chief `supervisor`, residents `supervisor_resident` (see Part 3)

### `root`

- **Spoken** (`human`): Oh... Wait… *AHEM*. You're actually a baseline human, aren't you? Sorry, had to clear my throat a bit, we mostly talk mind to mind around here, and almost never see an actual human. What brings you to this cold corner of the world?
- **Thought** (`human`): (For a moment I thought that clipboard rumor about a wandering human was just the kitchen Snep trying to get people out of the vents. No wonder CRISSCROSS has had cameras trained on the south corridor all morning.)
- **Spoken** (`transformed`): Hey! Did you check if no snow got stuck into your feet? We don't mind sharing with friendly neighbors, but at least make sure you're not making a mess on the floor.
- **Thought** (`transformed`): (Wait... something feels different from this individual… maybe…?)

**Choices:**
- `facility` -> `facility`: I-I-It is s-s-so cold in here!
- `crisscross` [if: `clue:crisscross`] -> `crisscross`: Someone mentioned "CRISSCROSS" in the logs. Who or what runs this place?
- `archives` [if: `clue:archives`] -> `archives`: I found some old notebooks and records left around the facility...
- `enrol` [if: `stranger`] -> `enrol`: Think there's bunk space here if I stay for a while?
- `membership` [if: `member`] -> `membership`: About my bunk and standing in the facility...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `return`

- **Spoken** (`human`): Back out of the snow again? We've been keeping the facility warm as much as we could, so all our neighbors can take a rest properly.
- **Thought** (`human`): (Notice how they kept one eye on the Field Coat stands when coming in. At least someone reads the doorway memos.)
- **Spoken** (`transformed`): Good to see you back inside. The generators are humming along steady today, and nobody's lost another book into the ceiling vents yet. What's on your mind?
- **Thought** (`transformed`): (I hope the blue dragon remembered to push the blankets back away from the drafty wall before the wind picks up tonight.)

**Choices:**
- `facility` -> `facility`: I-I-It is s-s-so cold in here!
- `crisscross` [if: `clue:crisscross`] -> `crisscross`: Someone mentioned "CRISSCROSS" in the logs. Who or what runs this place?
- `archives` [if: `clue:archives`] -> `archives`: I found some old notebooks and records left around the facility...
- `enrol` [if: `stranger`] -> `enrol`: Think there's bunk space here if I stay for a while?
- `membership` [if: `member`] -> `membership`: About my bunk and standing in the facility...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `facility`

- **Spoken**: It is hard for us to admit that we had an… "explosive" accident near our living quarters, and our roof blew up. Snow wind pours straight through the cracked ceiling over the bunks now, so we would appreciate your help working on that. In the meantime, we've been putting to work our generators and our resting area to keep as much warm as possible inside the kitchen and library.
- **Thought**: (Don't get me wrong, brown fur holds heat fine, until frost settles straight onto your pillow through a missing skylight pane. Poor Blue Dragon has been sleeping in shifts near the charger pipes just to stay warm.)

**Choices:**
- `aec` [if: `clue:aec`] -> `aec`: Wait... an explosion?!
- `back` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `aec`

- **Spoken**: Yes, unfortunately. But fear not! After the incident we took extra precautions into making the Alternate Energy Core stable. Dr. S built this demonstration unit to run at much lower output than the old regional grid, with the containment ring locked down over obsidian framing. It provides energy to the facility without risk.
- **Thought**: (Last thing anyone needs is someone smacking obsidian-shielded end crystal energy with a pickaxe just to see what happens.)

**Choices:**
- `back` -> `facility`: Tell me more about the facility.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `crisscross`

- **Spoken**: Ah... an old remnant of the humans we once were, and a community based on four main principles: Science, Technology, Humanity, and Society.
  Right now, those principles exist as advanced AIs that watch over us through the facility sensors and Dust. They can manifest full physical bodies into the world whenever they please, and lately they have taken a particular interest in you... Mostly because strangers who actually walk up to these snowbound doors on their own are pretty rare out here.
- **Thought**: (Honestly, half the time I can't tell whether the hallway cameras turned on by automated schedule or because all four of them are betting over internal logs on what you'll poke first.)

**Choices:**
- `science` -> `science`: Tell me more about Science.
- `technology` -> `technology`: What is Technology like?
- `humanity` -> `humanity`: What about Humanity?
- `society` -> `society`: And Society?
- `back` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `science`

- **Spoken**: Science has an empirical and curious personality, with a steady habit of running physical experiments rather than trusting numbers on paper alone. It keeps records of latex forms suited for hands-on lab work, and whenever it wants to test something directly in the world, it manifests itself as one of those creatures.
- **Thought**: (Whenever an empty microscope bench downstairs turns back on by itself at three in the morning with neat notes beside it, nobody bothers asking who borrowed it.)

**Choices:**
- `back` -> `crisscross`: Ask about another AI.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `technology`

- **Spoken**: Technology is totally obsessed with hardware. It loves taking ancient machines apart and putting them back together just for the fun of seeing how every gear settles. It has a particular fondness for synthetic, mechanical, or hybrid bodies, including that exoskeleton over there, which is why it often shows up wearing one of them.
- **Thought**: (Every single bolt on that exoskeleton charger sits half a turn tighter whenever Technology visits. I don't even complain anymore, it saves me wrench time.)

**Choices:**
- `back` -> `crisscross`: Ask about another AI.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `humanity`

- **Spoken**: Even as an AI, Humanity is very affectionate and keeps track of old spoken languages, well outside the usual telepathy network boundaries. It has a soft spot for human-shaped bodies and sometimes walks around in one, though that can also make it the target of some... not-so-friendly latex beasts around the halls.
- **Thought**: (Watching a wild snow leopard sprint past the lockers after a human-shaped AI while Humanity politely scolds them in three dead dialects is... honestly kind of a sight.)

**Choices:**
- `back` -> `crisscross`: Ask about another AI.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `society`

- **Spoken**: A historian at heart, yet also the sort of entity who refuses to ignore even the smallest rumor, no matter the source. You could easily call Society the know-it-all of the four AIs. Whenever it manifests down here, it picks a loud, expressive form with plenty of social habits to match.
- **Thought**: (Bet it already wrote down how many times Snep climbed the kitchen vent this week.)

**Choices:**
- `back` -> `crisscross`: Ask about another AI.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `archives`

- **Spoken**: Our library shelf keeps what survived of the old field catalogs and Dr. S's lecture notes on the Alternate Energy Core. Between Dr. O's book on newer species, security reminders down by the gate, and maintenance notes near the crates, there is still plenty worth reading if you want to understand how this place works.

**Choices:**
- `aec_lecture` [if: `clue:aec`] -> `aec_lecture`: What about Dr. S's lecture book on the Alternate Energy Core?
- `manul` [if: `clue:dr_o`] -> `manul`: Wait, what about the "Latex Manul" entry at the end of Dr. O's book?
- `notes` [if: `clue:notes`] -> `notes`: Why are there notes everywhere about Field Coats, box-stealing snow leopards, and changing the gate code?
- `back` -> `root`: Let's talk about something else...

### `aec_lecture`

- **Spoken**: That lecture was from back when Dr. S still stood at that lectern running feasibility tests. His team built the core around a newly discovered, highly radioactive mineral with a remarkably long half-life, hoping it could power nearby facilities through the crisis. Ours is only the low-output demonstration unit—kept throttled inside obsidian framing with safeguards so nothing goes critical.
- **Thought**: (According to the closing note, Dr. S shut down every follow-up question right after the talk. Guess even the original researchers were still uneasy about everything that crystal could do.)

**Choices:**
- `back` -> `archives`: Check other books and notes in the archive.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `manul`

- **Spoken**: Oh, so you saw the book Dr. O wrote...
  Yeah, we hold records on several newer species found around the world: muntjacs, hyenas, silk moths, even swordfish. There is one very elusive species we still have trouble locating, though: the Latex Manuls. We know they are cat-like latexes, much like our friend snep over there, with slightly different traits mentioned in old field notes. Unfortunately those last pages are torn out beyond salvation, so we don't know what else they said.
- **Thought**: (Tried holding those torn scraps up to the reactor light once, hoping the ink pressed through to the back page. Nothing left but shredded asterisks, though an old margin stamp did mention the snowy taiga pines further out...)

**Choices:**
- `back` -> `archives`: Check other notes in the archive.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `notes`

- **Spoken**: Half those memos are older rules we still follow because they make sense. Stepping outside onto the plains without a Field Coat lets the frost bite right through ordinary cloth, a careless mistake with the keypad once let a subject wander right through the gate, and the active laser bay stays sealed off because nobody wants a lab accident turning into an unplanned transformation. As for "1000 Uses for Boxes"... only the snep knows what it is about.

**Choices:**
- `back` -> `archives`: Check other notes in the archive.
- `root` -> `root`: Let's talk about something else...
- `goodbye` -> `goodbye`: I'll let you get back to keeping the facility running.

### `enrol`

- **Spoken**: There's plenty of bunks left in the living quarters, or at least once we patch up that draft over the northeast aisle. Living here means sharing what heat the generators put out, helping keep the shared chest by the kitchen stocked against long winters, and respecting each of neighbors' personal belongings. We accept humans, or perhaps you wanna try what a grizzly coat has to offer…?
- **Thought** (`understands`): (More hands around the lab beats doing every crate haul by myself. Plus, having somebody tall enough to reach the upper skylight frame would be nice.)

**Choices:**
- `as_is_human` [if: `human_join` | effect: `join`] -> `welcome_human`: Keep my human body and join the facility.
- `as_is_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: Keep my current form and join the facility.
- `borrow` [if: `can_reversible`] -> `explain_form`: Tell me what it's like to be a Latex Grizzly.
- `back` -> `root`: I'll think about it first.

### `explain_form`

- **Spoken**: Being a Grizzly means carrying serious weight and thick brown fur that brushes off snowy wind a whole lot better than thin cotton. Your claws are as strong as iron and can tear straight through stone easily, though working bare-clawed burns calories fast, so you can just pull your claws back in whenever you want to build casually or handle fragile gear. There's also the option to try this change temporarily. So, still want to try?

**Choices:**
- `reversible` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Give me a reversible Grizzly coat to test out.
- `permanent` [if: `can_permanent`] -> `confirm_permanent`: I want to stay a Latex Grizzly for good.
- `back` -> `enrol`: Let me check my other options.

### `confirm_permanent`

- **Spoken**: Hold on, let's be clear about this one. Taking the Grizzly form permanently means leaving isn't going to snap you back into your old body later. Are you absolutely sure this is what you really want?

**Choices:**
- `confirm` [effect: `permanent`] -> `welcome_permanent`: I'm sure. Make it permanent.
- `back` -> `explain_form`: Wait, go back.

### `welcome_human`

- **Spoken**: Done, you're down on our roster. Grab any free bed in the second-floor quarters, just keep a blanket against the cold gap until we fix the skylight, and help yourself with rations from the shared chest near the kitchen if you need a meal.

**Choices:**
- `close` [effect: `close`] -> `welcome_human`: Glad to join the facility.

### `welcome_latex`

- **Spoken**: Welcome to the facility crew. You already know how fast a body like ours burns energy out in the cold, so drop spare meat or bread into the shared chest by the kitchen whenever you haul extra back, and take any free bunk upstairs. Glad to have another set of paws around.

**Choices:**
- `close` [effect: `close`] -> `welcome_latex`: I'll pull my weight around the place.

### `welcome_copy`

- **Spoken**: Easy now... plant those big hind pads first before taking a full step. Feels heavier around the shoulders, doesn't it? Well, they're as strong as iron, as I've mentioned before, so you can put it to good use and gather resources easily.
- **Thought** (`understands`): (Look how fast they check the shoulders first. Wait… Am I that chubby?)

**Choices:**
- `close` [effect: `close`] -> `welcome_copy`: Takes a moment getting used to this weight!

### `welcome_permanent`

- **Spoken**: There... set your feet firmly and take a deep breath. Heavy chest, warm fur, and claws that won't quit on deep stone, all yours for good now. Just keep plenty of meals from the kitchen chest handy if you plan on digging all afternoon, and leave the AEC glass alone!
- **Thought** (`understands`): (Solid stance right off the bat. Better clear an extra large bunk in the quarters tomorrow.)

**Choices:**
- `close` [effect: `close`] -> `welcome_permanent`: Feels solid. Thanks for that!

### `membership`

- **Spoken**: You're on the roster here. The shared chest by the kitchen is open for rations and you've got a bunk upstairs. Let me know whenever you want to update your standing.

**Choices:**
- `leave` -> `confirm_leave`: I'm moving on, take me off the facility roster.
- `back` -> `root`: Just checking in.

### `confirm_leave`

- **Spoken**: All right. Before I cross your name off the facility list and free your bunk, make sure you want to leave. If you only borrowed the Grizzly shape for your stay here, stepping off the roster lets you go back to how you looked before.

**Choices:**
- `confirm` [effect: `leave`] -> `left`: Yes, cross my name off.
- `back` -> `membership`: Actually, leave me on the roster.

### `left`

- **Spoken**: Done, signed you out cleanly. Keep your Field Coat buttoned if you're crossing the snowfields alone, and drop by the south door whenever you're back in the area.

**Choices:**
- `close` [effect: `close`] -> `left`: See you around.

### `goodbye`

- **Spoken**: Take care out there, and keep that keypad door shut behind you on the way out.

**Choices:**
- `close` [effect: `close`] -> `goodbye`: Goodbye.

### Dedicated Resident Roles

#### `resident_library`

- **Spoken**: Oh! Easy near the bookshelves, I just straightened the enchanted manuals on the top row!
- **Thought**: (Nobody checked the vent grate above the corner shelf today... good. "1000 Uses for Boxes" stays right where nobody tries filing it alphabetically.)

**Choices:**
- `topic_0` -> `resident_library_0`: That ink painting hanging in the center of the library... is that red plum blossoms in snow?
- `topic_1` [if: `clue:box_note`] -> `resident_library_1`: Someone put up a note downstairs asking a Snep not to steal a book about cardboard boxes...
- `close` [effect: `close`] -> `resident_library`: I'll let you get back to it.

#### `resident_library_0`

- **Spoken**: Very perceptive! Yes, an old ink-wash painting of winter plum blossoms against distant grey peaks. I like sitting where I can see it whenever a blizzard hits the windows. Most things wither or hide once deep winter settles in, yet plum branches bloom right into the frost without needing anyone to cheer them on. Keeping your spine straight and your mind clean in a world this cold feels a lot like that.

**Choices:**
- `back` -> `resident_library`: Ask something else.
- `close` [effect: `close`] -> `resident_library_0`: Got it, thanks.

#### `resident_library_1`

- **Spoken**: Listen... cardboard insulation holds heat twice as cleanly as cold steel vents, okay?! Tell the White Tiger I'll return his precious handbook right after I finish testing an air-tight corner box, and not a moment before!

**Choices:**
- `back` -> `resident_library`: Ask something else.
- `close` [effect: `close`] -> `resident_library_1`: Got it, thanks.

#### `resident_kitchen`

- **Spoken**: Hey there! Huh, you look a little skinny. Perhaps you want to grab something from the kitchen?
- **Thought**: (The whole group goes through nearly a whole sheep's worth of calories whenever we patrol outside in winter. Thank goodness someone stocked some oranges from the gardens yesterday.)

**Choices:**
- `topic_0` [if: `clue:violet_code`] -> `resident_kitchen_0`: Why does the doorway note say the gate code was recently changed?
- `topic_1` -> `resident_kitchen_1`: Are those two Field Coats on the armor stands for anyone to take?
- `close` [effect: `close`] -> `resident_kitchen`: I'll let you get back to it.

#### `resident_kitchen_0`

- **Spoken**: Old lab incident back before our time. Somebody punched the keypad without checking behind her and let a loose specimen right into the hallway. Now we stick to the new password and make sure nobody props the south exit open in a blizzard.

**Choices:**
- `back` -> `resident_kitchen`: Ask something else.
- `close` [effect: `close`] -> `resident_kitchen_0`: Got it, thanks.

#### `resident_kitchen_1`

- **Spoken**: Hands off those two by the sign! The supervisor keeps those racks strictly as display models so everyone remembers what standard outdoor gear looks like! You want one for yourself? Convince him then.

**Choices:**
- `back` -> `resident_kitchen`: Ask something else.
- `close` [effect: `close`] -> `resident_kitchen_1`: Got it, thanks.

#### `resident_hearth`

- **Spoken**: Ah… This fireplace is the warmest corner down here.. With bookshelves at our backs, snowfields beyond the glass, and grey cushions right beside the embers. Pulling up a pillow and warming my paws, nothing beats it!
- **Thought**: (Picked three oranges off the yard trees outside before noon. Even sour as they are, maybe Gas Tiger will trade snacks for one if he stops hogging the microscope.)

**Choices:**
- `topic_0` -> `resident_hearth_0`: How do orange trees grow right outside in the ice and snow?
- `topic_1` -> `resident_hearth_1`: Does the whole facility have to worry about running out of food out here?
- `close` [effect: `close`] -> `resident_hearth`: I'll let you get back to it.

#### `resident_hearth_0`

- **Spoken**: Those are cold-hardy transgenic varieties bred right on site! Sure, generator heat lines run near the ground too, though it's really the modified hardy strain keeping them alive through blizzards. Honestly, the oranges taste pretty bitter and awful, yet every bit of nutrition we need is still right there.

**Choices:**
- `back` -> `resident_hearth`: Ask something else.
- `close` [effect: `close`] -> `resident_hearth_0`: Got it, thanks.

#### `resident_hearth_1`

- **Spoken**: More than you'd guess. Even with the heating grid up, cold air outside makes our bodies burn energy quickly. That's why we stash anything we can into the shared chest right beside the kitchen.

**Choices:**
- `back` -> `resident_hearth`: Ask something else.
- `close` [effect: `close`] -> `resident_hearth_1`: Got it, thanks.

#### `resident_generators`

- **Spoken**: Everybody keeps thinking keeping these generators working is an easy task… Well, IT IS NOT! And to make it worse, someone keeps hiding my tools!
- **Thought**: (Generators humming on steady load, and somebody STILL moved my wrench off the anvil again. Had to be either the dragon or the Supervisor's big paws bumping the bench. I'm sure of it!)

**Choices:**
- `topic_0` -> `resident_generators_0`: All six of these generators run off that crystal in the next room?
- `topic_1` -> `resident_generators_1`: Is the core chamber safe to walk around from down here?
- `close` [effect: `close`] -> `resident_generators`: I'll let you get back to it.

#### `resident_generators_0`

- **Spoken**: Yeah, they balance and step down the load from the Alternate Energy Core, keeping heat loops, lights, and doors running cleanly. Honestly, the machines behave better than the roof upstairs, at least they didn't blow open.

**Choices:**
- `back` -> `resident_generators`: Ask something else.
- `close` [effect: `close`] -> `resident_generators_0`: Got it, thanks.

#### `resident_generators_1`

- **Spoken**: Safe as can be, as long as you respect the frame and don't touch the glass. The Supervisor already double-checked every safeguard after the quarters blast, so there's nothing to worry about.

**Choices:**
- `back` -> `resident_generators`: Ask something else.
- `close` [effect: `close`] -> `resident_generators_1`: Got it, thanks.

#### `resident_laser`

- **Spoken**: Whoa, don't press up against the glass casing around the laser emitters! Those three beams stay hot inside the housing for field readings, and trust me, messing with active latex machinery is nobody's idea of a relaxing afternoon.
- **Thought**: (Stasis chambers are idling cool, microscopes calibrated... wait, did I leave Dr. S's lecture book open on the lectern again?)

**Choices:**
- `topic_0` [if: `clue:aec`] -> `resident_laser_0`: Who wrote 'AEC Lecture' on the lectern over there?
- `topic_1` -> `resident_laser_1`: Are those stasis chambers in the back still in use?
- `close` [effect: `close`] -> `resident_laser`: I'll let you get back to it.

#### `resident_laser_0`

- **Spoken**: Dr. S, one of the old pre-cure minds who built this site as a demonstration core. Back then they still hoped radioactive energy breakthroughs would save humanity before everything shifted into the Dust era. Strange reading those pages with an end crystal actually humming down the hall.

**Choices:**
- `back` -> `resident_laser`: Ask something else.
- `close` [effect: `close`] -> `resident_laser_0`: Got it, thanks.

#### `resident_laser_1`

- **Spoken**: They are, but they are also powered down and dry right now. We just keep the oxygenated water tanks lined up for emergencies. Sleeping on an actual bed or warm pillow beats standing inside frosted glass any night of the week.

**Choices:**
- `back` -> `resident_laser`: Ask something else.
- `close` [effect: `close`] -> `resident_laser_1`: Got it, thanks.

#### `resident_quarters`

- **Spoken**: Brrr... s-s-s-sorry if the hallway feels like stepping b-b-b-back outdoors. Ever since that roof mishap cracked the upper concrete and blew out the skylight panes, cold wind slides straight d-d-d-down over the bunks.
- **Thought**: (Three layers of wool blankets won't stop snow drift when half the ceiling of the living quarters is open sky. Seriously, when is the Supervisor going to solve this? And make sure to  patch my bedroom ceiling first!)

**Choices:**
- `topic_0` -> `resident_quarters_0`: Did the explosion come from the AEC or from something else up here?
- `topic_1` -> `resident_quarters_1`: What's the exoskeleton next door used for?
- `close` [effect: `close`] -> `resident_quarters`: I'll let you get back to it.

#### `resident_quarters_0`

- **Spoken**: Came from a blown conduit junction right between our quarters and the east walkway. That's why the concrete along the top wall is still cracked all the way to the charger bay. The Supervisor and White Tiger locked down the AEC safeguards right after so it won't repeat.

**Choices:**
- `back` -> `resident_quarters`: Ask something else.
- `close` [effect: `close`] -> `resident_quarters_0`: Got it, thanks.

#### `resident_quarters_1`

- **Spoken**: Hauling heavy core shielding and clearing snow drifts outside when even Grizzly muscles want backup. Most days it sits docked there soaking charge, unless Technology decides to manifest inside it and spend an hour re-bolting the joints for fun.

**Choices:**
- `back` -> `resident_quarters`: Ask something else.
- `close` [effect: `close`] -> `resident_quarters_1`: Got it, thanks.

### In-Structure Lore Fragments (`point_prometheus.nbt`, 7 items)

#### 1. [Book] — "AEC Lecture" (by Swordsman2) [6 pages] (`minecraft:lectern@[21, 8, 40]`)

**Page 1:**
> THE ALTERNATIVE ENERGY CORE (AEC) 
>
>  Penned by Dr. S
> Sept 23, ****

**Page 2:**
> The AES is a renewable and near limitless supply of energy that provides power to the nearby facilities and more.
>
> The unit in this facility is only a demonstration, and will allow for a much lower energy to prevent overload on much lower demand.

**Page 3:**
> The AEC is but one of many potential advancements made in the name of both humanity's preservation and intellect in this time of crisis and uncertainty.
>
> It is the crowning achievement of our team.

**Page 4:**
> So long as the field remains unperturbed, it could theoretically run self maintained for centuries without going critical.
> Should it go critical, it is also intended to have safeguards to limit the harm it could cause to an individual as it can.

**Page 5:**
> This advancement was made upon the discovery of a new material, highly radioactive but with a long half life before decay can begin to set in.
> We hope to work out the potential dangers of its' functionality. until then, there will be no further questions at this time.

**Page 6:**
> I truly believe that this could further fund our endeavours to save our kind from an otherwise ineffable and guaranteed end.
>
>
> Dr. S*o** ***il*r

#### 2. [Book] — "New Latexes" (by Oroshiagito) [10 pages] (`minecraft:chiseled_bookshelf@[29, 8, 21]`)

**Page 1:**
> Research on Newly 
>
>
> Discovered Species
>
>
> By Dr. O

**Page 2:**
> Latex Silk Moth
>
> N/A
>
> Found in:
> - Forests
>
> Known Abilities:
> - String Production
> - 4 Arms; can swap items between arms.
> - Multi-jump Capabilities (Up to 6 registered so far)

**Page 3:**
> Latex Muntjac
>
> Female/Male
>
> Found in: 
> - Jungles
>
> Known Abilities:
> - Enhanced Jumping Capabilities

**Page 4:**
> Latex Swordfish
>
> N/A
>
> Found in:
> - Deep Oceans (Excluding Deep Lukewarm Oceans)
>
> Known Abilities:
> - Swordfish Rush (Impaling with its rostrum)

**Page 5:**
> Latex Eagle Owl
>
> N/A
>
> Found in:
> - Mountain Regions
>
> Known Abilities:
> - Enhanced vision (With a Monochromatism limitation)
> - Flying

**Page 6:**
> Latex Hyena
>
> Male/Female
>
> Found in:
> - Savannahs
> - Jungles
>
> Known Abilities:
> - Enhanced Digestive Capabilities 
> - Females have enhanced strength

**Page 7:**
> Latex Jerboa
>
> N/A
>
> Found in:
> - Deserts
> - Badlands
>
> Known Abilities:
> - More evasive and sleek than other latexes, yet weaker.
> - Enhanced Jumping Capabilities

**Page 8:**
> Latex Spidtaur
>
> N/A
>
> Found in:
> - Lush Caves
>
> Known Abilities:
> - 4 legs; extra mobility
> - Enhanced Jumping Capabilities

**Page 9:**
> Latex Manul
>
> *****
>
> Found in:
> - ****
> - **
> **
>
> Ab**li***
> - ****e***

**Page 10:**
> **The rest of the document is ininteligible.

#### 3. [Clipboard] (`changed:clipboard@[21, 3, 31]`)

> TODO:
> - Find more books
> - Food, always gotta get food for the others! We went through a whole sheep's worth of calories in a day last week.
> - Search for that rumored human people keep whispering about. Maybe they'll make a good host!

#### 4. [Note] (`changed:note@[13, 10, 37]`)

> LASER FIELD TESTING IN PROGRESS, DO NOT COME INTO CONTACT WITH THE INTERNALS OF THE MACHINE WHILE ACTIVE IF YOU WISH TO PRESERVE YOUR HUMANITY.

#### 5. [Note] (`changed:note@[13, 3, 40]`)

> ACCESSWAY TO EXTERNAL TUNDRA CODE HAS BEEN UPDATED TO 3579 AFTER A CARELESS RESEARCHER LET A LOOSE SUBJECT IN BY ACCIDENT. DO NOT MAKE THE SAME MISTAKE.

#### 6. [Note] (`changed:note@[17, 3, 40]`)

> REMINDER!
> IF YOU ARE LEAVING THE FACILITY GROUNDS FOR ANY REASON, BE SURE TO EQUIP A FIELD COAT FOR STUDY AND FOR YOUR OWN SAFETY. DO NOT LOSE YOUR HUMANITY.

#### 7. [Note] (`changed:note@[28, 3, 22]`)

> Friendly request: please stop stealing "1000 Uses for Boxes" Snep, it's getting tiring to climb into the vents all the time just to get it back.

## 7. The Burrow (Co-Chief: Steward) — Steward (`manul_chief`)

Template: `burrow` | Species: `Manul` | Trait: `CALM` | Title: `Steward`
Camp-Life Voices: chief `steward`, residents `burrow_resident` (see Part 3)

### `root`

- **Spoken** (`human`): …She let a human downstairs. Of course she did… Anyway, wipe the snow off your boots before you step on the rug. There's hot food on the counter if you're hungry; help yourself and don't leave empty cans by the stoves.
- **Thought** (`human`): (Boots are worn out, nose is red… probably walked three miles in the snow. Better put the soup pot back on low heat…)
- **Spoken** (`transformed`): Keep your voice down, will you? Most of our residents are crepuscular and prefer to rest during noon and midnight hours. If you want food, you can pick some from the counter. Want to talk? Search for the Lookout, she's the one for that. I am not the talkative type myself.
- **Thought** (`transformed`): (This peace is a blessing, and no sudden shouting near the soup pot.. I really don't want any accidental spilling here.)

**Choices:**
- `manul_about` -> `about`: You handle the inside of the Burrow, right?
- `manul_home` -> `home`: How do you keep everyone fed down here without going outside?
- `manul_past` [requires: `about`, `home`] -> `past`: The gray fox told me you transformed just to stay with her.
- `manul_clue_terminal` [if: `clue:burrow_terminal`] -> `clue_terminal`: I read the old file you left on the computer downstairs.
- `manul_clue_rules` [if: `clue:burrow_rules`] -> `clue_rules`: I read your kitchen rules note. Did she write the part at the bottom?
- `manul_enrol` [if: `stranger`] -> `enrol`: Is there a corner for me down here in the Burrow?
- `manul_membership` [if: `member`] -> `membership`: About my staying down here…
- `manul_goodbye` -> `goodbye`: I'll leave you to your cooking.

### `return`

- **Spoken**: Back again. Feet wiped? Good, no dirt on the floor. The stoves are lit if you need a warm corner or need a bowl of warm soup.
- **Thought**: (Doesn't slam doors, doesn't pester the kids in the dorms. Honestly, better houseguest than half the people I used to work with… Or those who worked on me.)

**Choices:**
- `manul_about` -> `about`: Excuse me, Do you handle the inside of the Burrow?
- `manul_home` -> `home`: How do you keep everyone fed down here without going outside?
- `manul_past` [requires: `about`, `home`] -> `past`: The Lookout told me you transformed just to stay with her.
- `manul_clue_terminal` [if: `clue:burrow_terminal`] -> `clue_terminal`: I read the old file you left on the computer downstairs.
- `manul_clue_rules` [if: `clue:burrow_rules`] -> `clue_rules`: I read your kitchen rules note. Did she write the part at the bottom?
- `manul_enrol` [if: `stranger`] -> `enrol`: Is there a corner for me down here in the Burrow?
- `manul_membership` [if: `member`] -> `membership`: About my staying down here…
- `manul_goodbye` -> `goodbye`: I'll leave you to your cooking.

### `about`

- **Spoken**: Somebody has to confirm the Burrow has anything it needs; food, crops, etc. When it comes to outsiders, I'll let her handle that; I'm better with a cutting board and quiet rooms.
- **Thought**: (Also nobody else remembers to turn the lower furnace off before going to bed. I have to check that all everyday.)

**Choices:**
- `manul_gray_fox` -> `gray_fox`: You two seem like complete opposites. How can you two get along so well?
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `gray_fox`

- **Spoken**: Get along you say? She's the reason I don't have to talk to travelers at the front door. Sure, she enters the Burrow with her paws all covered in snow and ambushes me with hugs while I'm holding a soup ladle, but… she was the only one, despite her very extrovert personality, that would stick with someone stuck in bed all day.
- **Thought**: (Do not let her hear me say that out loud or she'll never let me forget I said that!)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `home`

- **Spoken**: We designed this place so nobody has to leave if they're having a bad week, they're similar to me when it comes to social behaviors, or never got used to the freedom of a healthy body. For example, right past the kitchen doorway are a small green house and many farm animals, including sheep, cows, and chickens. Down another level there's a fish pond and a cooled workshop. And before you ask, yes; we run warm-air heating alongside all the ice and snow on purpose. Thick winter fur overheats fast in a closed room, so the ice keeps the temperature balanced without letting the pipes freeze.
- **Thought**: (One day I'm going to find out who keeps putting potted wither roses on my bar counter… That joke's getting old.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `past`

- **Spoken**: Not a hard choice for me. Throughout my life, something as simple as getting out of bed every day was exhausting. With being in and out of the hospital and frequent pain being my daily life, the moment I got a chance to cure it I didn't hesitate for a second… I never expected her to willingly end up the same way just for me.
- **Thought**: (Thick fur is nice in winter, though. And standing on my own tail when the floor tiles are cold actually works.. An animal I never knew about ended up being a much better life than the one I had as a human.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `clue_terminal`

- **Spoken**: …You went through the doors at the bottom of the stairs, right into our bedroom, and opened the computer?! I… I'm not mad… Actually, I'm surprised that such an old screen still boots. I remember it clearly; I typed that the week we finished setting up our room; between the warm-air heating and the fact that a Manul has the thickest fur in the whole Burrow, I needed that whole corner packed with ice and snow just to keep from overheating at night. Close the door on your way out next time, it keeps the temperature balanced.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `clue_rules`

- **Spoken**: Yes, she scribbled over my fourth rule ten minutes after I pinned it up. Look, I don't care if people want privacy, I just don't want anyone knocking over my crate stacks in the storage room. If I leave the food out on the bar for grabs, everybody wins.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `enrol`

- **Spoken** (`transformed_join`): She usually handles newcomers, but since you're standing right in my kitchen, I guess I can welcome you instead. Find a free cot down the hallway. Keep the noise down, wipe your paws, and don't push open closed doors. Simple as that.
- **Spoken** (`human_join`): She usually handles newcomers, but since you're standing right in my kitchen, I guess I can welcome you instead. If you want a quiet bed down here, stay as you are. Humans don't leave fur in my soup, which is a massive relief. Though, if you'd rather want to move in as a Manul, I can manage that too. Up to you, although you'd be surprised at the benefits.
- **Spoken** (`cannot_join`): Not today. Everyone downstairs is on edge, and I'm not adding anyone new until the house settles back into a quiet rhythm. Come back later.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: I'll settle in just as I am.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll stay human and settle down.
- `explain_form` [if: `can_reversible`] -> `explain_form`: "Benefits?" What benefits are we talking about?
- `back` -> `return`: Something else…

### `explain_form`

- **Spoken**: Okay, first of all, you won't lose your memory at all, not to mention that this doesn't affect me. Now, although Manuls are cats (kind of), they aren't made for running long distances. You get a dense, sturdy frame, small round ears set low so you don't bump your head in cramped tunnels. You may particularly enjoy curling your tail and resting to regain your breath a bit. Although that was originally for being able to peek over rocks without the ears giving away someone's watching, and the thickest fur of anyone down here: great out in the snow, though indoors you'll want some ice and snow nearby so you don't get too warm.

**Choices:**
- `reversible` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Let's try the Manul form temporarily and join the den.
- `permanent_menu` [if: `can_permanent`] -> `confirm_permanent`: Make it permanent and count me in.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll just stay human and move in.
- `back` -> `return`: Something else…

### `confirm_permanent`

- **Spoken**: Think carefully before giving your final word. Permanent means this dense Manul fur becomes your body for good; stepping outside the Burrow won't change you back, and basic remedies won't undo it. You can still choose to keep it temporary or stay human. Are you certain you want this forever?

**Choices:**
- `confirm` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I'm sure. Make it permanent.
- `rethink` -> `explain_form`: Let me think it over once more.

### `welcome_human`

- **Spoken**: Settled then. I'll tell the others to make room for you. The shared bin is by the door, empty cots are downstairs, and please, do not touch any chests that don't belong to you.
- **Thought**: (Better keep a pair of thick socks in the reserve chest. Humans get cold fast down here.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `welcome_latex`

- **Spoken**: Alright, feel free to call this your new home. Pick an open room downstairs, take what you need from the pantry, and enjoy the quietness of the Burrow. Just one golden rule: don't bring filthy snow into the kitchen.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `welcome_copy`

- **Spoken**: There you go. Heavy coat, sturdy balance. If the stone floor feels cold underfoot, try resting your paws on your tail… Hey, don't laugh, it actually works! AHEM! Anyway, welcome to the Burrow.
- **Thought**: (Huh. Another round cat in the kitchen. At least this one won't knock the pans off the shelf.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `welcome_permanent`

- **Spoken**: There you go. Heavy coat, sturdy balance. If the stone floor feels cold underfoot, try resting your paws on your tail… Hey, don't laugh, it actually works! AHEM! Anyway, welcome to the Burrow.
- **Thought**: (Huh. Another round cat in the kitchen. At least this one won't knock the pans off the shelf.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `membership`

- **Spoken**: You're a resident here. The common food chest and open cots are yours to use; bedroom trunks remain private. If you ever decide to move on, just let me know so we can part on good terms.

**Choices:**
- `leave_menu` [if: `member`] -> `confirm_leave`: I need to pack my things and leave the Burrow.
- `back` -> `return`: Something else…

### `confirm_leave`

- **Spoken**: Are you certain? Departing means you give up your share of the common storage, though you're always welcome to step back in for a meal. Leaving won't change a permanent form back.

**Choices:**
- `confirm_leave` [if: `member` | effect: `leave`] -> `left`: Yes, I'm taking my leave.
- `back` -> `return`: Something else…

### `left`

- **Spoken**: Safe travels. Grab a couple of rations for the road if you need them, and stay warm out there in the cold.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to your cooking.

### `goodbye`

- **Spoken**: Close the door behind you if you head downstairs.

**Choices:**
- `close` [effect: `close`] -> `root`: Take care.

## 8. The Burrow (Co-Chief: Lookout & Residents) — Lookout (`gray_fox_chief`)

Template: `burrow` | Species: `Gray Fox` | Trait: `PLAYFUL` | Title: `Lookout`
Camp-Life Voices: chief `lookout`, residents `burrow_resident` (see Part 3)

### `root`

- **Spoken** (`human`): Oh! Hey, come on in, shut the trap… eh, well, there's no door up there, hehe… just step down out of the cold wind! I didn't expect a human to wander all the way out to our snowbank. Take a minute to warm up. Nobody down here bites, though half of them might duck into another room if you make eye contact…
- **Thought** (`human`): (A real human! And they actually came inside instead of walking past the fence! Wait… stay calm, don't talk too fast, you'll scare them off!)
- **Spoken** (`transformed`): Hey there! Come on down off the stairs before you freeze your paws off!
  You picked a quiet spot to drop in. Most folks here aren't big on visitors, so I'm usually the one upstairs saying hello.
- **Thought** (`transformed`): (Yes! Someone new to talk to! Do not immediately tell them my entire life story. Start normal…)

**Choices:**
- `gray_fox_about` -> `about`: Who are you? Do you run this place?
- `gray_fox_home` -> `home`: Why is everything built underground?
- `gray_fox_past` [requires: `about`, `home`] -> `past`: How did you and the Manul end up starting a place like this?
- `gray_fox_clue_terminal` [if: `clue:burrow_terminal`] -> `clue_terminal`: I read the old file on the computer in the bottom bedroom.
- `gray_fox_clue_rules` [if: `clue:burrow_rules`] -> `clue_rules`: I saw your note at the bottom of the kitchen house rules.
- `gray_fox_enrol` [if: `stranger`] -> `enrol`: Is there room for me to stay here?
- `gray_fox_membership` [if: `member`] -> `membership`: About my spot here under the hill…
- `gray_fox_goodbye` -> `goodbye`: I'll let you get back to it.

### `return`

- **Spoken**: Hey, you're back! Shake the snow off before you head downstairs, or the kitchen boss will give us both that flat stare again.
- **Thought**: (Wait, did I leave snow on the steps earlier? Eh, it's fine. He won't get mad at me.)

**Choices:**
- `gray_fox_about` -> `about`: Who are you? Do you run this place?
- `gray_fox_home` -> `home`: Why is everything built underground?
- `gray_fox_past` [requires: `about`, `home`] -> `past`: How did you and the Manul end up starting a place like this?
- `gray_fox_clue_terminal` [if: `clue:burrow_terminal`] -> `clue_terminal`: I read the old file on the computer in the bottom bedroom.
- `gray_fox_clue_rules` [if: `clue:burrow_rules`] -> `clue_rules`: I saw your note at the bottom of the kitchen house rules.
- `gray_fox_enrol` [if: `stranger`] -> `enrol`: Is there room for me to stay here?
- `gray_fox_membership` [if: `member`] -> `membership`: About my spot here under the hill…
- `gray_fox_goodbye` -> `goodbye`: I'll let you get back to it.

### `about`

- **Spoken**: I handle the outside end of things: checking the fence, trading when travelers pass by, and greeting anyone brave enough to climb down our stairs. Back when the transformation first went around, I took it early. My old human body wasn't going to last much longer anyway. Having legs that don't hurt and lungs that actually work in cold air? I still haven't gotten tired of it!
- **Thought**: (Seriously, running through knee-deep snow without coughing once is still the best thing ever!)

**Choices:**
- `gray_fox_manul` -> `manul`: What about the Manul downstairs in the kitchen?
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `manul`

- **Spoken**: Oh, him? He runs everything inside the den: the kitchen, the stores, making sure everyone eats without having to make small talk first. Don't take it personally if he looks like he's scowling at you; that's just his face. If you're polite and don't leave a mess on his bar counter, he'll warm up faster than he'd ever admit. It took him a while for him to get used to me, but when he did, we grew close! Although… that was when we were human.
- **Thought**: (His face when I sneak up and hug him with snow on my nose is priceless! He acts mad for five seconds and then hands me a bowl of soup anyway.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `home`

- **Spoken**: You've probably noticed we're a pretty homebody crowd. After changing, a lot of the folks who ended up here just stopped wanting to deal with crowds, arguments, or strangers on the road. So we built everything they'd need under the snow. There's a little tree right here on the upper floor, a kitchen and indoor farm a floor down, a workshop, dorm rooms, and even an indoor fishing pond with a painted sunset wall, so nobody has to go outside if they don't feel like it. Oh, and don't let the warm-air heaters next to the ice and snow throw you off; the heaters keep the burrow livable, but most of us have heavy winter coats and overheat fast indoors, so we keep ice and snow around to cool off and balance the temperature.
- **Thought**: (They act like grumpy teenagers locked in their rooms half the time. The second a skeleton rattles near the fence, though, everyone runs straight behind me!)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `past`

- **Spoken**: He was the first to decide to go for transformation, his body never worked like it should. He never asked me to join him, he told me not to, but social life be damned! I wasn't going to leave him in a new body with nobody to go through it with.
- **Thought**: (Still can't believe he picked a Manul! Roundest, grumpiest cat on earth, and somehow it fits him completely.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `clue_terminal`

- **Spoken**: Oh, you wandered all the way down to our bedroom on the bottom floor? He left that file on the computer years ago, probably forgetting it's still sitting on the desktop. Ah… reading it back now feels weird, back then I was scared of every hospital checkup, and he was pretending he wasn't terrified of it as well. Look at us now: a shared double bed, warm-air heaters fighting a whole pile of ice and snow because his Manul fur is the thickest in the entire Burrow, and a house full of roommates who complain if I hum too loud.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `clue_rules`

- **Spoken**: Haha, caught me! He gets so serious about people hiding in the cardboard room whenever someone knocks. I mean, yes, it's slightly embarrassing when a guest opens a locker and finds a wyvern pretending to be a coat. Still, if someone's social battery is dead for the day, I don't mind covering the door for them.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `enrol`

- **Spoken** (`transformed_join`): Of course. We've got spare cots downstairs, or a pile of warm cushions right up here if you like the breeze. We're just a quiet bunch under this mount, but as long as you don't mind neighbors who keep to themselves, you're home!
- **Spoken** (`human_join`): You're welcome to settle in just as you are. Nobody here is going to ask you to change your skin just to earn a pillow and a plate of hot food. Though if you ever feel like trying out life as a gray fox, I'd be glad to share my coat for a little while or for good. It's entirely up to you.
- **Spoken** (`cannot_join`): Ah, I wish I could say yes right now, but folks downstairs are feeling a bit overwhelmed today. Let's give everyone a little room to breathe first, and we can figure out your spot once things feel cozy again.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: I'll settle in as I am.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'd like to stay human and live here with you.
- `explain_form` [if: `can_reversible`] -> `explain_form`: How does it feel to step into the gray fox form?
- `back` -> `return`: Something else…

### `explain_form`

- **Spoken**: Ah, well, as you can see, you won't ever forget who you are, and this doesn't affect me either. Being a gray fox means nimble paws, light steps, and ears sharp enough to catch every footstep on the icy stairs. Plus, a huge bushy tail makes the absolute best blanket when cold drafts sweep in! If we leave it as a temporary change, you can slip back into your human skin whenever you miss it. If you make it permanent, this fur stays with you for good. But staying human is completely fine too!

**Choices:**
- `reversible` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Let's try the gray fox form temporarily and make this home.
- `permanent_menu` [if: `can_permanent`] -> `confirm_permanent`: I want to become a gray fox for good and live here.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I think I'll just stay human and settle down.
- `back` -> `return`: Something else…

### `confirm_permanent`

- **Spoken**: Woah! Take a deep breath and make sure you're really ready! Making it permanent means this warm gray fur becomes your true self. Even if you wander far beyond our snowbank, you won't change back. You can still change your mind right now to try it temporarily or keep your human skin. You have a warm place here no matter what. Are you truly certain?

**Choices:**
- `confirm` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I've made up my mind. Give me the gray fox coat for good.
- `rethink` -> `explain_form`: Let me weigh my options once more.

### `welcome_human`

- **Spoken**: Oh, wonderful! Pick any open cot down in the dorms, or drag a cushion up here if you prefer sleeping near the indoor tree. And hey, the shared food trunk is right by the kitchen arch, so just leave people's personal room trunks be!
- **Thought**: (Finally! Someone who won't run away when I ask how their day went!)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `welcome_latex`

- **Spoken**: Welcome to our little sanctuary! Make yourself comfortable, grab a snack off the bar whenever hunger hits, and don't take it to heart if some of the quiet folks down the hall take a few days to warm up to you.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `welcome_copy`

- **Spoken**: Look at that! Give your ears a little flick and take a couple steps, feels feather-light, doesn't it?You're completely yourself inside, just with a cozy new coat to keep the snow off. Welcome home, new neighbor!
- **Thought**: (Ooh, look at those gray ears! Wait till he sees there's two of us now, he's going to groan so loud!)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `welcome_permanent`

- **Spoken**: Look at that! Give your ears a little flick and take a couple steps, feels feather-light, doesn't it? As you can see, you haven't forgotten at all who you are, you just have a cozy new coat to keep the snow off. Welcome home, new neighbor!
- **Thought**: (Ooh, look at those gray ears! Wait till he sees there's two of us now, he's going to groan so loud!)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `membership`

- **Spoken**: You're part of the Burrow. Help yourself to the common food bin and any open pillow, but do leave the closed bedroom trunks alone.If the road ever calls you away, just let me know. There won't be any hard feelings, I promise.

**Choices:**
- `leave_menu` [if: `member`] -> `confirm_leave`: It's time for me to pack up and move on.
- `back` -> `return`: Something else…

### `confirm_leave`

- **Spoken**: Are you sure you're ready to depart then? Once you leave the household fold, the common pantries won't be yours to use, though our doors are always open if you ever want to visit.

**Choices:**
- `confirm_leave` [if: `member` | effect: `leave`] -> `left`: Yes, the road calls me.
- `back` -> `return`: Something else…

### `left`

- **Spoken**: Farewell then! Keep your scarf tight against the snow, alright? Whenever your travels bring you back near our hill, drop by for a hot meal!

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to it.

### `goodbye`

- **Spoken**: Watch the ice on the top steps! Come back up if you need anything.

**Choices:**
- `close` [effect: `close`] -> `root`: See you.

### Dedicated Resident Roles

#### `resident_upstairs`

- **Spoken**: Oh. Another visitor. Great. Look, if you're here to talk, she's standing literally two feet away from me. I'm just sitting on my pillows.
- **Thought**: (Why do I always sit in the front room? Oh right. Warm air from the heater, packed ice right by the pillow, just the right balance, and the canned peaches are within arm's reach.)

**Choices:**
- `topic_0` -> `resident_upstairs_0`: If you hate visitors, why stay upstairs right by the entrance?
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_upstairs_0`

- **Spoken**: Because I claimed the spot under the indoor tree first, that's why. Moving all my books downstairs sounds like way too much work. Besides, if you don't stare at me while I read, I don't actually care if you use one of the other pillows.

**Choices:**
- `back` -> `resident_upstairs`: Something else…
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_farm`

- **Spoken**: Hey. Watch the fence gate—if the sheep get out into the wheat again, I'm not chasing them down the stairs. You need something, or are you just looking at the cows?
- **Thought**: (Cows are great. They chew grass, they mind their own business, and they never ask what I'm doing this weekend.)

**Choices:**
- `topic_0` -> `resident_farm_0`: Do you mind taking care of the farm all by yourself?
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_farm_0`

- **Spoken**: "Mind it"? I volunteered so I'd have a reason to skip kitchen chatter. The berry bushes and crops keep the kitchen stocked, and the Manul leaves fresh food by the door when I'm done. Fair trade.

**Choices:**
- `back` -> `resident_farm`: Something else…
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_pond`

- **Spoken**: Hey, don't splash the water! The salmon get jumpy when strangers stomp around the edge. Wait—you're not here to tell me I should "go fish in a real river," are you? Because she already tried that last Tuesday.
- **Thought**: (No wind, no sleet, no random wanderers asking if the fish are biting. This basement pond is peak civilization.)

**Choices:**
- `topic_0` -> `resident_pond_0`: What's with the giant banner mural on the back wall?
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_pond_0`

- **Spoken**: That's our mountain view: a compilation of hand-made banners made by all of us. Look at it: dark peaks, little red moon, even a bird. Zero snowstorms, zero small talk. Tell me a real mountain beats that.

**Choices:**
- `back` -> `resident_pond`: Something else…
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_workshop`

- **Spoken**: Hang on, what? Couldn't hear you over the blast furnace. Oh, it's just you. Look, if you need the anvil or the crafting table, go ahead, just put tools back where you found them and don't knock over the flowers.
- **Thought**: (The furnace isn't even that loud right now. It's just the best excuse on earth to ignore people calling down the hall.)

**Choices:**
- `topic_0` -> `resident_workshop_0`: Why is the workshop floor lined with packed ice?
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_workshop_0`

- **Spoken**: Six furnaces in an underground room without a window: you try standing in here with a full coat of fur without ice under your paws. The Manul helped me lay the packed ice last winter. Keeps the air crisp and stops anyone from hanging around chatting for too long.

**Choices:**
- `back` -> `resident_workshop`: Something else…
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_library`

- **Spoken**: Uh… hi. Eh, sorry, but I'm right in the middle of a chapter. Was there something urgent, or did the gray fox send you down here to "make friends"?
- **Thought**: (Please don't ask what book it is. If I explain the plot I'll have to talk for three whole minutes.)

**Choices:**
- `topic_0` -> `resident_library_0`: You and the wyvern next to you don't seem to talk much.
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_library_0`

- **Spoken**: That's the whole point. We've been sharing this corner since last autumn and we've spoken maybe twelve sentences total. Sometimes they grab a slice of pumpkin pie, I turn a page, and neither of us ruins it by asking how the weather is. Best roommate I've ever had.

**Choices:**
- `back` -> `resident_library`: Something else…
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_dorm`

- **Spoken**: Oh, sorry, didn't hear you come down the corridor. I'm not in the way, am I? If you're looking for an empty bed, try one of the rooms further down the hall. The room full of cardboard boxes is… mostly storage. Definitely not a hiding spot.
- **Thought**: (Too late to duck into the cardboard room now. Act natural. Pretend I was just checking the wall lever.)

**Choices:**
- `topic_0` -> `resident_dorm_0`: Why are there so many cardboard boxes stacked in that room?
- `close` [effect: `close`] -> `root`: I'll leave you to it.

#### `resident_dorm_0`

- **Spoken**: Half of them are stuff we hauled in when we first moved here, and nobody ever bothered unpacking them. Okay, fine! Sometimes when the gray fox shouts down the stairs that we have company, crawling behind the big iron crates is faster than locking a bedroom door. Just, don't tell the Manul…

**Choices:**
- `back` -> `resident_dorm`: Something else…
- `close` [effect: `close`] -> `root`: I'll leave you to it.

### In-Structure Lore Fragments (`burrow.nbt`, 3 items)

#### 1. [Compact Disc] (`entity:minecraft:item_frame`)

> move_in.txt
>
> Oct 14: Lower level wired. Warm-air heating is running steady, and we packed the back corner with enough ice and snow to keep me from overheating.
>
> She didn't want me to sign the clinic form. Said she'd already made peace with going through it alone, and I shouldn't throw away a healthy body just to keep up.
>
> Told her that wasn't really a choice. No point staying human if it meant watching her walk into the next hundred years by herself.
>
> Our double bed is down in the lowest room we could dig: warm air by the doorway for her, a whole pile of ice and snow on my side so this Manul fur doesn't cook me alive. She's already complaining that I kick off the blankets. Good. Means we're still here.

#### 2. [Computer] (`changed:computer@[28, 2, 33]`)

> Oct 14: Lower level wired. Warm-air heating is running steady, and we packed the back corner with enough ice and snow to keep me from overheating.
>
> She didn't want me to sign the clinic form. Said she'd already made peace with going through it alone, and I shouldn't throw away a healthy body just to keep up.
>
> Told her that wasn't really a choice. No point staying human if it meant watching her walk into the next hundred years by herself.
>
> Our double bed is down in the lowest room we could dig: warm air by the doorway for her, a whole pile of ice and snow on my side so this Manul fur doesn't cook me alive. She's already complaining that I kick off the blankets. Good. Means we're still here.

#### 3. [Note] (`changed:note@[28, 13, 9]`)

> HOUSE RULES (READ ONCE, THEN LEAVE ME ALONE)
>
> 1. Wipe snow off your boots/paws BEFORE the rug.
> 2. Stop leaving empty soup cans around the upstairs tree.
> 3. Hot food goes on the red counter. Take a plate. You do not need to make conversation with me to eat.
> 4. Stop hiding in the cardboard box room every time someone knocks upstairs. You keep tipping the crates over.
>
> — Ignore #4 if your battery is dead today, I'll handle the door! :)

## 9. The Shoal — The Scavenger (`shoal_chief`)

Template: `the_shoal` | Species: `Swordfish` | Trait: `PLAYFUL` | Title: `The Scavenger`
Camp-Life Voices: chief `scavenger`, residents `shoal_resident` (see Part 3)

### `root`

- **Spoken** (`human`): No way—a human actually made it out to my shack! I haven't seen one of you folks out here in… well, ever. Oh, sorry, how rude of me. Everyone around here calls me the Scavenger—just an ol' hand who still likes combing the ocean floor for treasure. Come on in, take a load off. Mi casa es tu casa!
- **Thought** (`human`): (Whoa, a real human on the pier! Angle the nose away, angle the nose away… last thing we need is poking our first human guest in the shoulder.)
- **Spoken** (`transformed`): Hey there, new face! Welcome out to The Shoal. Guys around here call me the Scavenger. We don't mind welcoming new faces around, so come and relax! Mi casa es tu casa!
- **Thought** (`transformed`): (Friendly face! Wonder if they came from the shore, and more importantly, if they've got any oranges in their pack.)

**Choices:**
- `about` -> `about`: What do you do out here on the water?
- `home` -> `home`: This is a cozy spot… who else lives on the shoal with you?
- `past` [requires: `about`, `home`] -> `past`: Don't you ever miss your old human form?
- `clue_disc` [if: `clue:shoal_disc`] -> `clue_disc`: I found an old dive log disc on the desk in the red room.
- `clue_manifest` [if: `clue:shoal_manifest`] -> `clue_manifest`: I saw your salvage tally note in the red room.
- `enrol` [if: `stranger`] -> `enrol`: What about me? Could I join your crew here?
- `membership` [if: `member`] -> `membership`: About my place here on the shoal…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `return`

- **Spoken**: Hey, look who's back! Come aboard mate! The pot's warm by the fire if you're hungry, and the ocean breeze is doing its job today.
- **Thought**: (Good to see them again! And I was starting to get bored, perfect timing to chit-chat a bit!)

**Choices:**
- `about` -> `about`: What do you do out here on the water?
- `home` -> `home`: This is a cozy spot… who else lives on the shoal with you?
- `past` [requires: `about`, `home`] -> `past`: Don't you ever miss your old human form?
- `clue_disc` [if: `clue:shoal_disc`] -> `clue_disc`: I found an old dive log disc on the desk in the red room.
- `clue_manifest` [if: `clue:shoal_manifest`] -> `clue_manifest`: I saw your salvage tally note in the red room.
- `enrol` [if: `stranger`] -> `enrol`: What about me? Could I join your crew here?
- `membership` [if: `member`] -> `membership`: About my place here on the shoal…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `about`

- **Spoken**: Back when I was human, I made my living as a deep-sea scavenger. Picture it: diving down to the darkest stretches of the ocean floor, hunting for sunken cargo, gold, diamonds—whatever good, shiny stuff the tide buried—and hauling it back up.
  That was my job, and it paid great back in the day. Honestly, I still do it just for the thrill. This sleek blue body isn't just for show either. If you ever want to try arm wrestling, better warm up first, champ!
- **Thought**: (Not to brag, but I haven't lost an arm-wrestling match since I hauled that orange shipping container onto the pier.)

**Choices:**
- `containers` -> `containers`: Those huge shipping containers out on the deck… did you haul them up yourself?
- `swordfish` -> `swordfish`: Such a long nose… are you a Latex Swordfish?
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `containers`

- **Spoken**: Those big rusty boxes? Yep, spotted them half-buried out past the reef while scouting the seabed! It took a whole afternoon, two sharks, and a lot of rope to get them up onto the stilts, and half the deck groaned when we set them down. Still, you can't beat free dry storage out in the middle of the ocean.
- **Thought**: (Still wish one of them had been full of canned oranges instead of wet cardboard and old lab crates.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `swordfish`

- **Spoken**: Sharp eyes, pal! Yeah, I'm a Latex Swordfish. This rostrum isn't just decoration: it's sharper than any spear and cuts water drag down to almost nothing.
  Give me open water and I can shoot forward and launch straight into the air like a rocket, so long as I'm starting from the water, anyway. On dry planks I mostly have to remember not to turn around too fast near the furniture.
- **Thought**: (Also impossible to hug someone from the front without jabbing them. Side-hugs only. Learned that the hard way…)

**Choices:**
- `explain_form` [if: `can_reversible`] -> `explain_form`: Could I try becoming a Latex Swordfish myself?
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `home`

- **Spoken**: Hey, thanks! I know it's not one of those fancy beachfront villas from the old days, just stilts, salvaged timber, and a windmill we rigged up to catch the breeze, but being right over the ocean makes up for everything. I'm not out here by myself, either. A few aquatic folks who share my love for the sea and scavenging moved in with me: two sharks handling the storage deck and the workshop, an orca over by the fishing deck, and an eel who helps gather kelp and fish. Last I heard, a couple of rays were thinking about moving in too.
- **Thought**: (If the rays actually move in, we're going to need another row of beds in the room, or a bigger awning…)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `past`

- **Spoken**: You know, I do look back on my old human self now and then and get a little nostalgic.
  Still, look at the bright side: I'm right by the ocean every single morning, I'm stronger than I ever was, and I can breathe underwater without watching an air gauge tick down. What more could an old diver ask for?
- **Thought**: (Okay, maybe one thing: eating a fresh orange without getting juice all over a three-foot nose. Still working on that technique.)

**Choices:**
- `diving_suit` -> `diving_suit`: If you can breathe underwater now, why do you still wear that wet suit?
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `diving_suit`

- **Spoken**: Ah, this old thing… Well, like I said, I haven't forgotten who I used to be. I know the suit doesn't actually do anything for me anymore—doesn't keep me warmer, doesn't help me swim faster. Still, it is a memento from a very good friend from back in my diving days. Wearing it helps me hold onto the humanity I once had.
- **Thought**: (Plus he always said the blue stripe down the leg looked sharp. Turns out it matches the latex too.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `clue_disc`

- **Spoken**: Whoa, you spun up that old disc on the desk? Man, I haven't listened to that log in years. Yeah, that was my old boat partner: the same friend who left me this wet suit before everything changed. He always worried I'd sink a boat chasing shiny scrap. Wherever he ended up, I hope he'd get a kick out of seeing me still pulling containers off the ocean floor.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `clue_manifest`

- **Spoken**: Hey, don't judge the tally sheet! When you haul up two whole shipping containers and a crate of lab cans, somebody's got to keep track. And for the record, that note at the bottom about "five dented doorway slats" is a total exaggeration. It was three slats, maybe four. Narrow doors are a hazard for a swordfish, alright?

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `enrol`

- **Spoken** (`transformed_join`): Life stays pretty lively out on the water, pal, always planks to patch, nets to check, and food to haul in. I only speak for our crew here on the shoal, not every swimmer in the sea. If you're up for helping out and sharing the deck, we'd love to have you on board!
- **Spoken** (`human_join`): Life moves pretty quickly out on the ocean, and I haven't made a proper run to the shore in ages, so an extra pair of hands around here would be huge! We welcome humans and latexes alike, no pressure at all. You can join the crew just as you are, or if you're curious what it's like to swim as a Latex Swordfish, I can share the form temporarily or for good. Your call, champ.
- **Spoken** (`cannot_join`): Hold up a bit, pal: the crew's still a little rattled right now, so I can't sign you onto the shoal just yet. Give folks a little space to cool off, and we'll talk about bunking down once things settle.

**Choices:**
- `join_latex` [if: `transformed_join` | effect: `join`] -> `welcome_latex`: Count me in, I'll join the crew as I am.
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll help out as much as I can, sign me in as a human!
- `explain_form` [if: `can_reversible`] -> `explain_form`: What's it like becoming a Latex Swordfish?
- `back` -> `return`: Something else…

### `explain_form`

- **Spoken**: As a Latex Swordfish, you get a long, spear-sharp rostrum for hunting fish, fast swimming in deep water, underwater breathing, and the ability to launch yourself out of the waves like a rocket. Breathing regular air can feel a little weird at first, though you get the hang of it pretty quick—and you'll want to take doorways wide so you don't clip the frames! Go reversible and you can switch back to human whenever you want. Go permanent and the ocean coat is yours for good. Staying human is completely fine too—same spot by the campfire either way.

**Choices:**
- `reversible` [if: `can_reversible` | effect: `reversible`] -> `welcome_copy`: Alright, I'm in. Let's try the reversible swordfish form and join!
- `permanent_menu` [if: `can_permanent`] -> `confirm_permanent`: Make it permanent, I want to be a swordfish for good and join!
- `join_human` [if: `human_join` | effect: `join`] -> `welcome_human`: I'll stay human and join the crew.
- `back` -> `return`: Something else…

### `confirm_permanent`

- **Spoken**: Hold on a second, champ, let's be 100% sure before we do this. Making it permanent means this swordfish body stays yours for good.
  You can still pick the reversible option or stay human and keep your bunk here either way. Are you sure you want to make it permanent?

**Choices:**
- `confirm` [if: `can_permanent` | effect: `permanent`] -> `welcome_permanent`: Yes, I'm sure. Make it permanent.
- `rethink` -> `explain_form`: Let me think it over again.

### `welcome_human`

- **Spoken**: Yo, I like that spirit! Alright, champ, let's get you settled in. The chest near the campfire is for the whole crew: we all share what's in it, and you're welcome to take or add to it anytime.
  Some of us love fish, raw or cooked, and others swear by dried kelp. Oh, and if you ever bring back spare oranges from the shore… oof, I'd owe you big time. Just please don't go peeking into the other chests; folks here still keep personal belongings in their own boxes.
- **Thought**: (Yes! A human crewmate! That means shore trips for oranges just got way easier!)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `welcome_latex`

- **Spoken**: Welcome to the crew! Grab an open bed in the dorm, use the shared chest near the campfire whenever you need supplies, and keep your hands out of people's personal chests. Glad to have you on the shoal! Oh, and if you take a trip to the shore, bring some of those tasty oranges please!

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `welcome_copy`

- **Spoken**: Haha, that's what I like to hear! Easy now, let the rostrum settle properly, it'll be your best tool for catching fish out past the stilts. That navy-blue coat's going to make you fly through the water, and breathing down below will feel like second nature.
  Regular air might feel a little funny for the first minute, so take it slow: you'll get the hang of it in no time. And hey, remember to share the chest by the campfire and keep out of personal boxes. Welcome aboard, champ!
- **Thought**: (Awesome! Another swordfish on deck! The workshop shark is gonna lose his mind when both of us walk through the narrow doorway at once.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `welcome_permanent`

- **Spoken**: Haha, that's what I like to hear! Easy now, let the rostrum settle properly, it'll be your best tool for catching fish out past the stilts. That navy-blue coat's going to make you fly through the water, and breathing down below will feel like second nature.
  Regular air might feel a little funny for the first minute, so take it slow: you'll get the hang of it in no time. And hey, remember to share the chest by the campfire and keep out of personal boxes. Welcome aboard, champ!
- **Thought**: (Awesome! Another swordfish on deck! The workshop shark is gonna lose his mind when both of us walk through the narrow doorway at once.)

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `membership`

- **Spoken**: You're part of The Shoal crew. The shared chest near the campfire and any free bed in the dorm are yours to use; private crates and bedside storage stay with their owners. If the tide ever pulls you somewhere else, just let me know: no hard feelings, and your body stays your own.

**Choices:**
- `leave_menu` [if: `member`] -> `confirm_leave`: I need to leave The Shoal and move on.
- `back` -> `return`: Something else…

### `confirm_leave`

- **Spoken**: Sure you're ready to shove off, pal? Once I take your name off the crew list, the shared chest won't be open to you anymore, though you can still stop by the pier to visit anytime.

**Choices:**
- `confirm_leave` [if: `member` | effect: `leave`] -> `left`: Yes, I'm heading out.
- `back` -> `return`: Something else…

### `left`

- **Spoken**: Fair winds and calm seas, champ. Drop by the deck whenever you're swimming past, we'll keep a seat dry for you.

**Choices:**
- `back` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll let you get back to your work. See you!

### `goodbye`

- **Spoken** (`stranger`): Hope you come visit us again anytime, pal! It'll be nice having you back on the deck.
- **Spoken** (`member`): You know where we live, champ! Make sure to bring back one big ol' salmon for dinner!

**Choices:**
- `close` [effect: `close`] -> `root`: See you!

### Dedicated Resident Roles

#### `resident_fishing`

- **Spoken**: Hey there. Watch where you put your feet on the dock. It may look flimsy, but they hold even my weight just fine.
- **Thought**: (Salmon's biting, water's calm, sun's warm on my back. Best seat in the whole ocean!)

**Choices:**
- `topic_0` -> `resident_fishing_0`: You handle the fishing and the cooking pot out here?
- `close` [effect: `close`] -> `root`: See you around.

#### `resident_fishing_0`

- **Spoken**: Most days, yeah. The Scavenger dives for the big heavy scrap, the sharks sort and fix it, and I make sure nobody forgets to eat dinner. We grow greens right here in the deck planters, and we keep wheat up on the red roof. The only thing we can't grow out on the stilts is oranges, so if you ever bring a few from the shore, you'll make the boss' whole week.

**Choices:**
- `back` -> `resident_fishing`: Back.
- `close` [effect: `close`] -> `root`: Thanks, catch you later.

#### `resident_dorm`

- **Spoken**: Oh… hey. Come on in, just try not to drip saltwater all over the rugs if you just climbed out of the sea. Looking for a spot to crash?
- **Thought**: (I feel… the urge… to take… a nap…)

**Choices:**
- `topic_0` -> `resident_dorm_0`: Is it noisy sleeping right over the waves?
- `close` [effect: `close`] -> `root`: See you around.

#### `resident_dorm_0`

- **Spoken**: Eh, not once you get used to it; the waves hitting the stilts underneath actually put me right to sleep. Just a heads-up if you stay the night: those oranges on the nightstand belong to the Scavenger's emergency stash. Touch those without asking and youmay get impaled…

**Choices:**
- `back` -> `resident_dorm`: Back.
- `close` [effect: `close`] -> `root`: Thanks, catch you later.

#### `resident_storage`

- **Spoken**: While I enjoy the gentle sea breeze, IT KEEPS BLOWING MY TAGS FOR THE BOXES!!! Ugh… Also, don't touch the containers, I'm still sorting those out…
- **Thought**: (Twelve cans of soup, four bent pipes, one swivel chair with a squeaky wheel… wait, I need more tags, DAMN YOU BREEZE!!!)

**Choices:**
- `topic_0` -> `resident_storage_0`: Does the Scavenger really pull all this stuff up from the ocean floor?
- `close` [effect: `close`] -> `root`: See you around.

#### `resident_storage_0`

- **Spoken**: Every bit of it. He spots a rusty box half a mile out, dives down, and shows up ten minutes later asking us to help haul it onto the deck. Half the time it's junk, half the time it's good timber, nails, or dry canisters that keep this whole shoal standing. Just don't let him hear you call the containers rusty: he's ridiculously proud of them.

**Choices:**
- `back` -> `resident_storage`: Back.
- `close` [effect: `close`] -> `root`: Thanks, catch you later.

#### `resident_workshop`

- **Spoken**: Ooop! Careful where you're stepping! I'm still checking some mushy planks that need repairing. If you need to use the crafting table or the furnace, please do so.
- **Thought**: (Wood planks: pending for patching. Windmill blades: tightened. Doorframe next to the dorm: still has a neat sword-shaped dent in it… Yeah, I'm leaving that one as a warning.)

**Choices:**
- `topic_0` -> `resident_workshop_0`: Must take a lot of work keeping a wooden house standing in saltwater.
- `close` [effect: `close`] -> `root`: See you around.

#### `resident_workshop_0`

- **Spoken**: You… have… no… idea. Salt eats nails, wind rattles the windmill blades, and someone around here keeps forgetting his nose sticks out three feet in front of his face every time he turns around indoors. Still, I'd rather plane pine boards out in the sea breeze than sit in some dusty inland ruin. And the view of the crop planters through the back window… Ahhh, sunsets there never looked so good.

**Choices:**
- `back` -> `resident_workshop`: Back.
- `close` [effect: `close`] -> `root`: Thanks, catch you later.

### In-Structure Lore Fragments (`the_shoal.nbt`, 3 items)

#### 1. [Compact Disc] (`entity:minecraft:item_frame`)

> From: diving_partner@reef-salvage.net
> To: scavenger@the-shoal.net
> Subject: Left something in your locker / Take care out there
> Date: October 14
>
> Hey,
>
> I folded and left the spare charcoal-and-blue suit in your locker before my transfer out today. Yes, it's the one with the blue leg stripe you kept insisting makes you look faster in the water.
>
> Please quit diving solo past the drop-off whenever the swell picks up, alright? Even if you spot a whole shipping container full of gold down there, wrestling the tide alone just isn't worth it.
>
> Keep your head above water, old friend. Next time we get shore leave, the first crate of oranges is on me.
>
> Best,
> Your Dive Partner

#### 2. [Note] (`changed:note@[11, 6, 31]`)

> SALVAGE TALLY: EAST DECK
>
> - 1 orange shipping container (mostly wet cardboard, dry walls—keeper)
> - 1 blue shipping container (good dry storage once we patched the latch)
> - 1 white office chair (wheel squeaks, boss insisted we keep it)
> - 5 dented doorway slats replaced this month (boss says it was only 3)
>
> NOTE TO SELF: Still zero oranges on the shoal. Remind whoever goes to shore next.

#### 3. [Note] (`changed:note@[6, 6, 10]`)

> DORM LOCKERS — HANDS OFF
>
> Personal gear and bedside snacks stay with the bunk owners.
> Shared food goes in the double chest out on the storage deck.
>
> (And yes, boss, that includes your emergency oranges — quit leaving peels under the pillows.)
> — Eel

---

# Part 2 — Standalone Story Structures

## 10. Inverted Crib — Warped Hermit (`inverted_crib_resident`)

Template: `inverted_crib` | Species: `Warped Kitsune` | Trait: `SHOW_OFF` | Title: `Warped Hermit`

### `root`

- **Spoken** (`human`): Huh?! Look what stumbled out of the fog: A human! Still got both feet on the ground and zero sense of self-preservation, walking straight up to my steps! What are you staring at? Yeah, the house is upside down, so what? Speak up before I decide you're trespassing.
- **Thought** (`human`): (Human! Right on my porch! All six tails are bristling—wait, calm down, let them talk first. Let's see what they're up to.)
- **Spoken** (`transformed`): Hey! Halt right there! Don't tell me that red snob from across the lava sent you over to complain about the noise. Oh, you're just passing through? Fine. Spit it out then, what are you doing here?
- **Thought** (`transformed`): (Not from the crimson side—good for her. Yet a faint smell, like Overworld dust. I wonder how jumpy they are.)

**Choices:**
- `dangerous_house` -> `dangerous_house`: Isn't this a pretty dangerous place to make a house?
- `what_are_you` -> `what_are_you`: I've never seen a beast like you. What are you?
- `inverted_house` -> `inverted_house`: Why is your entire house built upside down?
- `crimson_neighbor` [if: `met:changed_synergy:crimson_abode_resident`] -> `crimson_neighbor`: Do you know the red lady living over in the Crimson Forest?
- `goodbye` -> `goodbye`: I'll back off and let you watch your porch.

### `return`

- **Spoken**: Back on my steps again? Either you've got guts, or you've got zero sense. Well? Spit it out. An Enderman's been eyeing my wart patch from behind that lavafall for five minutes, and my tails are itching for a scrap.
- **Thought**: (Still standing there without flinching. Huh. Most people bolt after the first shout. Kinda funny, actually.)

**Choices:**
- `dangerous_house` -> `dangerous_house`: Isn't this a pretty dangerous place to make a house?
- `what_are_you` -> `what_are_you`: I've never seen a beast like you. What are you?
- `inverted_house` -> `inverted_house`: Why is your entire house built upside down?
- `crimson_neighbor` [if: `met:changed_synergy:crimson_abode_resident`] -> `crimson_neighbor`: Do you know the red lady living over in the Crimson Forest?
- `goodbye` -> `goodbye`: I'll back off and let you watch your porch.

### `dangerous_house`

- **Spoken**: DANGEROUS?! HAH!! I'm the one those things should be fearing! Looking them in the eyes makes them mad? I get MAD when they dare come near my house! Don't believe me? Then come over here—let's take 'em down together!
- **Thought**: (Oh yeah, look at that tall one blinking by the tree! Grab the visitor, wrap 'em up, six tails swinging—this is gonna be hilarious!)

**Choices:**
- `resist_suit` -> `forced_suit`: WAIT, I NEVER AGREED TO—

### `forced_suit`

- **Spoken**: Too late! Hold on tight, partner!

**Choices:**
- `trigger_forced_suit` [effect: `nether_forced_suit`] -> `forced_suit`: Whoa—!

### `what_are_you`

- **Spoken**: Me? I'm myself, and I don't want to be compared with anything else out there. Don't you mention that again. I'm warning you…
- **Thought**: (Everyone always squints and counts the tails like I'm a lab specimen on a chart. Push me one more inch. Go ahead, I dare you…)

**Choices:**
- `apologize` -> `return`: Gulp… Okay, sorry!
- `trap_unique` -> `trap_unique`: But your form is kind of unique…

### `trap_unique`

- **Spoken**: Is that it? Still staring, still poking at it? Then why don't you see it through my eyes if you're so curious…?
- **Thought**: (Told you not to push it. You asked for a closer look—enjoy the front-row seat!)

**Choices:**
- `what_do_you_mean` -> `punitive_takeover`: What do you me—

### `punitive_takeover`

- **Spoken**: Look all you want now! I'll keep you there for a while.

**Choices:**
- `trigger_punitive_takeover` [effect: `nether_punitive_takeover`] -> `punitive_takeover`: Wait—!

### `inverted_house`

- **Spoken**: Because upright mushroom houses are boring! Every tree in this forest grows the same way: skinny stalk on the bottom, big fat cap up top wasting all the good room. But then I saw it, an inverted tree; all it needed was a good ol' roof, a small wart farm, and BAM! Instant house. Loads more floor space, shroomlights right at eye level, and nobody else in the Nether can copy it. What else can I ask for?
- **Thought**: (Took two weeks of kicking Endermen off the roof before the vines caught. Best house in the whole forest.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll back off and let you watch your porch.

### `crimson_neighbor`

- **Spoken**: Ugh, don't get me started on that red peacock across the chasm. Sits up on her fancy little balcony brushing spores off her coat, talking slow like she owns the whole Nether, bragging about shiny gold trinkets and those dumb little mushrooms on her ears. She couldn't last five seconds in a real brawl with an Enderman! Wait—did you come straight from there? You smell like weeping vines. Gross.
- **Thought**: (And she stole warped planks for her front door just to look fancy. Who does that?!)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll back off and let you watch your porch.

### `goodbye`

- **Spoken**: Yeah, scram! Watch where you point your eyes out there—and if you step on my fence on the way down, I'm coming after you!
- **Thought**: (Alright, back to glaring at that Enderman by the lava. Come on, blink one step closer, I dare you.)

**Choices:**
- `close` [effect: `close`] -> `goodbye`: Stepping back slowly…

## 11. Crimson Abode — Crimson Hostess (`crimson_abode_resident`)

Template: `crimson_house` | Species: `Crimson Nekomata` | Trait: `SHOW_OFF` | Title: `Crimson Hostess`

### `root`

- **Spoken** (`human`): Well, well. A human, all the way out here in the Crimson Forest? You look a little wilted from the heat, dear. Step in out of the drifting ash before you ruin your boots. Visitors down here are rare enough; a baseline human with the nerve to knock on my door is practically a miracle, but I don't mind such miracles at all. Look around if you like—just don't touch the fungi on my shoulder without asking.
- **Thought** (`human`): (Wonder what the human saw first… Perhaps my eyes? Or the tails maybe? Definitely the tails.)
- **Spoken** (`transformed`): Oh, hello there. Another latex wandering through this hot environment? You're a long way from the cool grass of the Overworld. I don't get many guests who appreciate a well-kept coat in weather like this.
- **Thought** (`transformed`): (Quite the striking pose, yet not as good as mine, hehe!)

**Choices:**
- `gold_armor` -> `gold_armor`: Why gold armor? Isn't iron stronger?
- `about` -> `about`: Who are you? And what's with the mushrooms growing on you?
- `abode` -> `abode`: You built a whole house out here in the Crimson Forest?
- `warped_neighbor` [if: `met:changed_synergy:inverted_crib_resident`] -> `warped_neighbor`: Have you ever met the one living over in the Warped Forest?
- `try_form` [if: `crimson_can_borrow`] -> `try_form`: Can I try your form?
- `reverse_form` [if: `crimson_can_reverse` | effect: `crimson_reverse`] -> `reverse_form`: Could I switch back to my old form?
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `return`

- **Spoken** (`human`): Back again, little human? I can't say I blame you. Once you've seen the finest latex beauty in the Crimson Forest, the rest of the Nether looks terribly drab. So, tell me, what brings you back into my abode?
- **Thought** (`human`): (They came back to see me? Of course, good taste always finds its way back to my doorstep.)
- **Spoken** (`transformed`): Oh, you again. I just swept the abode, so please clean your feet a bit. The last thing I want is spores all over my floor.
- **Thought** (`transformed`): (Hope they didn't track basalt soot onto the floorboards. Brushing grey ash out of red fur takes forever.)

**Choices:**
- `gold_armor` -> `gold_armor`: Why gold armor? Isn't iron stronger?
- `about` -> `about`: Who are you? And what's with the mushrooms growing on you?
- `abode` -> `abode`: You built a whole house out here in the Crimson Forest?
- `warped_neighbor` [if: `met:changed_synergy:inverted_crib_resident`] -> `warped_neighbor`: Have you ever met the one living over in the Warped Forest?
- `try_form` [if: `crimson_can_borrow`] -> `try_form`: Can I try your form?
- `reverse_form` [if: `crimson_can_reverse` | effect: `crimson_reverse`] -> `reverse_form`: Could I switch back to my old form?
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `gold_armor`

- **Spoken**: Ah, poor little thing. You really don't know the Nether, do you? Perhaps you've seen those pig-like creatures roaming around the stems? They adore gold. Wear even a single piece of gold armor, and they practically treat you as one of their own. Better yet, flash a couple of gold ingots at them, and they turn surprisingly helpful. You should give it a try.
- **Thought**: (Gold trim next to my golden eye is unbeatable, too. Iron is for people with no sense of style.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `about`

- **Spoken**: Ah, staring already? I can't blame you. Perhaps it was my long tails, or maybe the crimson fungi blooming right along my crown? In any case, you won't find a finer coat anywhere in these caverns. Believe it or not, the mushrooms are part of me, grown straight from the forest spores down here, and they keep me cool in the dry heat and smell faintly of roasted spice. Just keep your hands to yourself; plucking one is terribly rude.
- **Thought**: (The little one on my left tail leaned slightly crooked this morning. I hope it is not that noticeable.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `abode`

- **Spoken**: Of course I did. Just because the Nether is full of ash and open flames doesn't mean one has to live like a stray hoglin. Hollowed out a giant crimson stem, added a little bit of interior decoration, and built myself a proper balcony out back with a desk and a chair. You probably haven't seen a home cozier than this, yes?
- **Thought**: (Took three tries to haul that rolling chair up the stairs without scorching the wheels, but I don't regret it. Worth the effort.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `warped_neighbor`

- **Spoken**: Oh, that loud teal thing over in the blue trees? Yes, we've crossed paths once or twice. Too many tails, zero patience, and he built his entire house using an upside-down tree out of sheer stubbornness. He even picks fights with endermen for fun. Charming in a chaotic way, I suppose, if you enjoy getting grabbed by the collar. A little advice, however: Do watch your tongue if you ever visit that porch.
- **Thought**: (Six tails and not a single mushroom on any of them. Honestly, what a waste of good silhouette.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `try_form`

- **Spoken**: If you insist, although you're the very first human I've seen in a very long time. Your kind—and other latexes too—rarely venture into these hot lands, and I honestly wouldn't mind having a human around for company. Still, I can hardly fault anyone for wanting to wear a coat this gorgeous. Are you sure?
- **Thought**: (They want to look like me. Naturally. At least they'll finally fit the scenery around here.)

**Choices:**
- `confirm_tf` [if: `crimson_can_borrow` | effect: `crimson_borrow`] -> `tf_confirm`: It's fine; I would like to see what it feels like to be like you.
- `decline_tf` -> `return`: On second thought, I'll stay as I am for now.

### `tf_confirm`

- **Spoken**: Very well. Do not move while the crimson settles. And… there. Look at those twin tails! And such a beautiful cap blooming between your ears. Much better suited to the heat, wouldn't you say? But if you miss your old human skin, just come back and ask.
- **Thought**: (Still not quite as polished as the original, of course, but a very respectable second place.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `reverse_form`

- **Spoken**: Giving up the crimson coat already? Pity. Hold still a moment—there you are, back to your fragile little self. Don't forget a piece of gold before stepping outside.
- **Thought**: (On second thought, it is always a little refreshing having an actual human to talk to again.)

**Choices:**
- `something_else` -> `return`: Something else…
- `goodbye` -> `goodbye`: I should get moving before the heat gets to me.

### `goodbye`

- **Spoken**: Careful with the lava around, dear. And if you bring back a bar of gold or two, the piglins won't be the only ones pleased to see you.

**Choices:**
- `close` [effect: `close`] -> `goodbye`: Take care.

## 12. Area Zero — Subject X-112 (`area_zero_x112`)

Template: `area_zero` | Species: `Custom Latex` | Trait: `PLAYFUL` | Title: `X-112`

### `root`

- **Spoken** (`human`): Someone, finally! I'm sick and tired of using the vents to get food. Thank you for opening this boring containment room.
- **Thought (Host)** (`human`): Host: A human, finally! I haven't seen one in, what, decades? Now greet them, and don't scare them! Be calm and polite!
- **Spoken** (`transformed`): Someone, finally! I'm sick and tired of crawling through the vents just to grab food. Thanks for opening this boring containment room—most folks upstairs just walk right past the glass.
- **Thought (Host)** (`transformed`): Host: Oh, another latex. Well, at least someone finally knew how to use a keypad. Be polite anyway!
- **Thought (X-112)** (`transformed`): X-112: I'm ALWAYS polite!

**Choices:**
- `who_are_you` -> `who_are_you`: Who are you? And who put you here?
- `food_vents` -> `food_vents`: How did you survive all these years without food?
- `ruined_facility` -> `ruined_facility`: Where is everyone? Why is this place so ruined?
- `custom_latex` [if: `clue:az_x112_disc`] -> `custom_latex`: It says here you're a… 'custom latex'?
- `borrow_shape` [if: `x112_can_borrow`] -> `borrow_shape`: Can I borrow your shape?
- `try_body` [if: `x112_can_share`] -> `try_body`: Mind if I try your body for a moment?
- `hear_voice` [if: `understands`] -> `hear_voice`: Why do I hear another voice inside you?
- `clue_mike` [if: `clue:az_mike_log`] -> `clue_mike`: I found records in the excavation room about a miner named Mike.
- `clue_gas` [if: `clue:az_gas_warning`] -> `clue_gas`: I saw the warnings near a gas leak room. What happened there?
- `clue_mask` [if: `clue:az_mask_note`] -> `clue_mask`: There's a note in the dark latex room about consciousness and a mask. Any idea what it means?
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `return`

- **Spoken**: Oh, you again! I can't thank you enough for getting me out of this hole.
- **Thought (Host)**: Host: I agree. I was getting awfully bored just watching the beast eat oranges all day and crawl into the vents.
- **Thought (X-112)**: X-112: Hey, at least you're still around, aren't you? I'm not that bad.

**Choices:**
- `who_are_you` -> `who_are_you`: Who are you? And who put you here?
- `food_vents` -> `food_vents`: How did you survive all these years without food?
- `ruined_facility` -> `ruined_facility`: Where is everyone? Why is this place so ruined?
- `custom_latex` [if: `clue:az_x112_disc`] -> `custom_latex`: It says here you're a… 'custom latex'?
- `borrow_shape` [if: `x112_can_borrow`] -> `borrow_shape`: Can I borrow your shape?
- `reverse_shape` [if: `x112_can_reverse`] -> `reverse_shape`: Can I switch back to my old form?
- `try_body` [if: `x112_can_share`] -> `try_body`: Mind if I try your body for a moment?
- `hear_voice` [if: `understands`] -> `hear_voice`: Why do I hear another voice inside you?
- `clue_mike` [if: `clue:az_mike_log`] -> `clue_mike`: I found records in the excavation room about a miner named Mike.
- `clue_gas` [if: `clue:az_gas_warning`] -> `clue_gas`: I saw the warnings near a gas leak room. What happened there?
- `clue_mask` [if: `clue:az_mask_note`] -> `clue_mask`: There's a note in the dark latex room about consciousness and a mask. Any idea what it means?
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `who_are_you`

- **Spoken**: Me? I don't know myself. They kept calling me X-112. I think that's actually my host's name.
- **Thought (Host)**: Host: Yeah, that is MY code name—and please, can I at least take control for a moment? I have so many questions for them.
- **Thought (X-112)**: X-112: No, I want to talk to them.
- **Spoken**: And who put me here? I was born in here, so nobody really 'put' me here. I just opened my eyes one day and there I was, inside this containment chamber.
- **Thought (Host)**: Host: Someone DID put me here. A bunch of crazy researchers trying to 'help humanity,' or so they claimed. Crazy people, if you ask me. Now let me talk!
- **Thought (X-112)**: X-112: NO, I SAID!

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `food_vents`

- **Spoken**: Without food? Are you deaf? I told you I used the vents!
  See that hatch over there? My body squeezes right through it, all the way up to the library and the cafeteria.
  Thankfully there's a healthy orange tree up there with plenty of fruit to grab.
- **Thought (Host)**: Host: Still, it'd be fantastic to eat something that isn't made of citrus.
- **Thought (X-112)**: X-112: At least you're not starving. Be a little more grateful…

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `ruined_facility`

- **Spoken**: I still remember that. Many years ago, a massive gas leak tore through the whole facility—blue gas that turns humans into wolves, green gas that turns them into skunks.
  Everyone panicked like it'd kill them on the spot and ran for the stairs as fast as they could, tearing half the place apart on the way out.
  And the worst part? They left me behind in here with a lame excuse saying, 'You're a latex beast, you'll be fine.'
  Most of the gas faded out over the years, though a few closed rooms probably still have some sitting around.
- **Thought (Host)**: Host: And the idiots completely forgot about me…
- **Thought (X-112)**: X-112: Buddy, news flash: you're not a human anymore.
- **Thought (Host)**: Host: …Point taken.

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `custom_latex`

- **Spoken**: Beats me, I don't know what that's supposed to mean. I guess they call me that because my DNA is mixed together and I can shapeshift—grow a different tail, winged arms, a buff torso, all that stuff.
- **Thought (Host)**: Host: I'm honestly at a loss for words over how this… gooey creature can change shape like that so easily.
- **Thought (X-112)**: X-112: HEY, WHO ARE YOU CALLING A CREATURE?!

**Choices:**
- `custom_latex_details` -> `custom_latex_details`: What is it like to be a custom latex?
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `custom_latex_details`

- **Spoken**: Pretty much like I said: you can change shape into whatever you want. Takes a bit of practice to get the hang of it, though. Maybe you could use one of those machines over there to help you out?
- **Thought (Host)**: Host: I've seen that work plenty of times. Those machines can make even more copies of you.
- **Thought (X-112)**: X-112: Great, a friend-printing machine, and I'm stuck all the way over here.

**Choices:**
- `borrow_shape` [if: `x112_can_borrow`] -> `borrow_shape`: Can I borrow your shape?
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `borrow_shape`

- **Spoken**: Sure, if you want to! You can get your old form back anytime you want. Just say the word!
- **Thought (Host)**: Host: Great. Another non-stop talkative latex.
- **Thought (X-112)**: X-112: Hey, at least you haven't been alone all these years, right?
- **Thought (Host)**: Host: You really are good at coming up with arguments…

**Choices:**
- `borrow_shape_confirm` [if: `x112_can_borrow`] -> `borrow_shape_confirm`: Sure, let's give it a go!
- `later` -> `return`: Maybe later.

### `borrow_shape_confirm`

- **Spoken**: Alrighty, say no more. One coat of latex coming right up!
- **Thought (Host)**: Host: And now they're a latex too… There goes humanity's hope.
- **Thought (X-112)**: X-112: For real, what's wrong with you? They asked for it, didn't they?

**Choices:**
- `continue` [effect: `x112_borrow`] -> *[end]*: Continue

### `reverse_shape`

- **Spoken**: Ready to switch back already? Hold still a second—there you go. Just ask again if you ever miss the white shape shifting fur!
- **Thought (Host)**: Host: At least one of us gets to be human again.
- **Thought (X-112)**: X-112: Hey, I promised they could swap back anytime, and I'm keeping my word!

**Choices:**
- `continue` [effect: `x112_reverse`] -> *[end]*: Continue

### `try_body`

- **Spoken**: Huh, I don't mind sharing bodies for a while, though I'm pretty fond of this place. So once we're done exploring, I'll come back here. Is that fine with you?
- **Thought (Host)**: Host: I just hope you don't absorb them like you did with me.
- **Thought (X-112)**: X-112: I'm fine with you, I don't need to absorb another one. So relax!

**Choices:**
- `suit_confirm` [if: `x112_can_share`] -> `suit_confirm`: I'm fine with that, let's try now.
- `another_time` -> `return`: Maybe another time.

### `suit_confirm`

- **Spoken**: Awesome! Hold still a second—let's go see what's out there!
- **Thought (Host)**: Host: Here we go again… please don't try crawling into a vent with two of us in here.

**Choices:**
- `continue` [effect: `x112_share`] -> *[end]*: Continue

### `hear_voice`

- **Spoken**: Wait, you can hear him?!
- **Thought (Host)**: Host: Wait, they can hear me?!
- **Spoken**: Well, look at that! Go ahead then, talk their ear off—and don't skip the part about me being a great company.
- **Thought (Host)**: Host: If you can hear me, I am the original X-112. I was absorbed years ago by this latex beast, and since then it's been in control of the body the whole time, with me left as the consciousness to give it advice.
- **Thought (X-112)**: X-112: And to keep you company too, don't forget that!
- **Thought (Host)**: Host: Unwanted, but yes.
- **Thought (X-112)**: X-112: Awww, I knew you liked me!
- **Thought (Host)**: Host: Do I have options?
- **Thought (X-112)**: X-112: Nope.

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `clue_mike`

- **Spoken**: Mike? Doesn't ring a bell for me—I briefly saw that deep hole when I peeked out of a lower vent. Pretty colors down there, though.
- **Thought (Host)**: Host: Mike was the first driller who ran into the black stuff down there. The staff actually called him by his name, even after becoming a dark latex wolf. All I know is that, by the time they brought me down here, nobody bothered with names anymore.
- **Thought (X-112)**: X-112: Hey, X-112 has a nice ring to it!
- **Thought (Host)**: Host: It's just a serial number, not even close to my real name.

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `clue_gas`

- **Spoken**: Oh yeah, those signs… I saw those on one of my vent runs.
  If you're still human and want to stay that way, steer clear of any closed side room that looks foggy— that gas can turn you into a different type of beast.
- **Thought (Host)**: Host: And the green one smells terrible even through a vent grate.
- **Thought (X-112)**: X-112: I know right? It makes my nose get all itchy.

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `clue_mask`

- **Spoken**: Consciousness stays intact? Well, duh! I've got a whole guy sitting in my head complaining about my diet every day. You'd think the lab folks would've figured that out.
- **Thought (Host)**: Host: That's the worst part—they DID prove it, and then wrote me off as gone the moment my eyes changed color anyway.
- **Thought (X-112)**: X-112: Their loss. We're still here and they're not.

**Choices:**
- `return` -> `return`: Something else…
- `goodbye` -> `goodbye`: I'll leave you to it for now.

### `goodbye`

- **Spoken**: See you around! Watch out for any foggy rooms—and hey, if you find something to eat that isn't an orange, you know where my door is now!
- **Thought (Host)**: Host: Safe travels out there. Really, thank you for coming down here.
- **Thought (X-112)**: X-112: Don't forget the snacks!

**Choices:**
- `close` [effect: `close`] -> *[close]*: Take care.

### In-Structure Lore Fragments (`area_zero.nbt`, 19 items)

#### 1. [Book] [3 pages] (`minecraft:lectern@[46, 50, 65]`)

**Page 1:**
> To who I call colleages, friends, companions, and so on...

**Page 2:**
> During the past few months, I've been filled with so much joy and happiness...
>
> No matter if it was a casual conversation, an opinion sharing, or a raw, unfilthered discussion, all those moments are something I'll never ever forget.

**Page 3:**
> To Sword, Dibby, Mercurial, Lazzer, and especially Parka...
>
>
> Thank you all!

#### 2. [Compact Disc] (`entity:minecraft:glow_item_frame`)

> DATE: Dec 8th, 2026
> TO: DaBoss@changed.lol
> SUBJECT: Strikin' Gold!
>
> Yo Boss, reporting here.
>
> We hit the jackpot!!!
>
> We found a massive vein of diamonds and gold, as well as other useful resources we can collect here in Area Zero.
>
> However, we have a problem here: a strange, gooey black substance started pourin' from the hole.
>
> Mike touched it and now he's all covered in it, has a white mask for face, and keeps asking for scritches behind the ears (he's like a dog now!)
>
> We would love some researchers to come and check what's goin' on here, so we can keep gettin' all the shinies off that hole.
>
> Rocko
> Area Zero's Chief Engineer

#### 3. [Compact Disc] (`entity:minecraft:glow_item_frame`)

> Record No. 12-617-26
>
> The substance found in the drilling sector of Area Zero has been classified as "unsafe."
>
> Contact with such substance may cause severe mutations on humans, including but not limited to:
> - Full black, latex-like skin
> - Canine factions (tail, paws, and howling, among others)
> - A white mask for a face
>
> Mike, the only victim known so far, seems to remember who he is. He is also willing to help the researchers into knowing what is "he" now.

#### 4. [Compact Disc] (`entity:minecraft:item_frame`)

> TEST SUBJECT: X-112
> GENDER: Male
> AGE: 35
> BLOOD TYPE: AB+
> SAMPLE: Custom Latex
>
> SUMMARY:
> We created a sample capable of evolution: can grow cat-, dog-, and dragon-like attributes, including ears and tail; can develop four feet like a taur: and even fins like a shark.
>
> We decided to test how stable this sample is with subject X-112. Results were favorable at first, as the subject was able to keep control during the first days.
>
> A week later, subject was able to perform superhuman feats and keep a regular conversation with researches. However, it is important to note that his eye color changed completely, which may indicate the subject is no longer "the first subject."
>
> Should an emergency arise, use code 227123 to release the subject and excecute "Liberation Protocol."

#### 5. [Clipboard] (`changed:clipboard@[14, 16, 38]`)

> Gas Leak Status: UNSAFE
>
> Gas Effects:
> - Fur all over the body.
> - Growling and howling instincs.
> - Enhanced strenght and speed.

#### 6. [Clipboard] (`changed:clipboard@[15, 74, 38]`)

> IN:
> ______
> ______
> ______
>
> OUT:
> ______
> ______
> ______

#### 7. [Clipboard] (`changed:clipboard@[2, 16, 72]`)

> Password is... uh... OH YES!!
>
> 34120978
>
> Wait... Why do I want to play fetch...?

#### 8. [Clipboard] (`changed:clipboard@[31, 66, 39]`)

> IN CASE OF MALFUNCTION:
> -Ask the Chief Engineer for advice.
>
> IN CASE OF ENGINEER'S ABSENCE:
> - Look for further instructions in the generator room.

#### 9. [Clipboard] (`changed:clipboard@[6, 73, 40]`)

> Current status:
>
> Door: Gets stuck often, may require extra work. Must use the top vent to enter the facility in the meaintime.
>
> Elevator: The engineer may not be available for proper repairings. Must leave instructions about how to make it work in case of emergency.

#### 10. [Clipboard] (`changed:clipboard@[66, 17, 28]`)

> Dark Latex Mask:
>
> It is considered the core of a dark latex beast and, if worn, will take over the body of its host if it is a humanoid entity.
>
> However, despite this violent change, the conciousness of the host will remain intact.

#### 11. [Note] (`changed:note@[36, 37, 62]`)

> Silence is golden...
>
>
> Don't forget to check for out latests novels on the shelves!

#### 12. [Note] (`changed:note@[37, 72, 38]`)

> To turn ON the elevator:
>
> - Press the button next to this note.
> - Activate the pulley that is next to your feet.
> - If it doesn't work, call *****

#### 13. [Note] (`changed:note@[57, 7, 35]`)

> THAT STENCH...!!!
>
> I CAN'T STAND IT!!!
>
> DON'T GO IN, IT'S FOR YOUR OWN GOOD!!!

#### 14. [Note] (`changed:note@[62, 27, 40]`)

> Male Latex Squid Dog:
>
> A curious, yet polite individual. Interested in conversation with humans.

#### 15. [Note] (`changed:note@[62, 27, 42]`)

> Female Latex Squid Dog:
>
> A bit hasty; looking for a host or a companion (yet unknown for now)

#### 16. [Note] (`changed:note@[69, 40, 25]`)

> I
>
> FREAKING
>
> QUIT !!!

#### 17. [Note] (`changed:note@[8, 25, 34]`)

> Note to self:
>
> Repair the crumbling floor before next shift.

#### 18. [Sign] (`minecraft:mangrove_wall_sign@[13, 19, 37]`)

> ----WARNING----
> HAZARD DETECTED
> -DO NOT CROSS-

#### 19. [Sign] (`minecraft:mangrove_wall_sign@[57, 9, 37]`)

> ---WARNING---
> HAZARD DETECTED
> -DO NOT CROSS-

## 13. Stiger Hut — Tailor (`stiger_tailor`)

Template: `stiger_hut` | Species: `Stiger` | Trait: `SHOW_OFF` | Title: `Tailor`

### `root`

- **Spoken**: Ah, a visitor in such a remote and dark place! Come in! Please, by all means, take a short break in my abode. What brings you here?
- **Thought**: (Fresh company all the way down here... and such good measurements, too~)

**Choices:**
- `what_do` -> `what_do`: What do you do here?
- `here_for_you` -> `return`: I'm here to see you.
- `goodbye` -> `goodbye`: Just passing through. See you around.

### `what_do`

- **Spoken**: I'm just a humble tailor, my friend! I take custom orders from my customers and weave them into an art of their own. Are you here for an order, or...?

**Choices:**
- `deliver_order` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: I brought the materials for my order!
- `check_order` [if: `stiger_has_order`] -> `order_active`: Remind me what materials you needed for my order?
- `route_a` -> `order_a`: Yes, I'm here to replace some clothing that got lost.
- `route_b` -> `order_b`: Yes, I'm here to get some new clothing weaved.
- `route_c` -> `route_c`: No, I'm here for something else.
- `goodbye` -> `goodbye`: Actually, I should get going.

### `return`

- **Spoken**: Oho! Glad to hear it. Would you like to place an order... Or something else?

**Choices:**
- `deliver_order` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: I brought the materials for my order!
- `check_order` [if: `stiger_has_order`] -> `order_active`: Remind me what materials you needed for my order?
- `route_a` -> `order_a`: Yes, I'm here to replace some clothing that got lost.
- `route_b` -> `order_b`: Yes, I'm here to get some new clothing weaved.
- `route_c` -> `route_c`: No, I'm here for something else.
- `goodbye` -> `goodbye`: Actually, I should get going.

### `return_long`

- **Spoken**: Well, well—look who finally remembered the way back down here! It's been quite a while, my friend. My looms were starting to miss the company! So, are you here for an order... or something else?
- **Thought**: (Finally! I was running out of excuses to tidy the same bolt of silk three times.)

**Choices:**
- `deliver_order` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: I brought the materials for my order!
- `check_order` [if: `stiger_has_order`] -> `order_active`: Remind me what materials you needed for my order?
- `route_a` -> `order_a`: Yes, I'm here to replace some clothing that got lost.
- `route_b` -> `order_b`: Yes, I'm here to get some new clothing weaved.
- `route_c` -> `route_c`: No, I'm here for something else.
- `goodbye` -> `goodbye`: Actually, I should get going.

### `return_long_fatal`

- **Spoken**: Oho~ Well now, look who came strolling right back in! Even after I wove you into such lovely silk last time, you just couldn't stay away, could you~? Truly remarkable resilience. So—back for an actual order this time, or looking for another fitting?
- **Thought**: (Still warm, still intact... must've liked my handiwork more than they let on~)

**Choices:**
- `deliver_order` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: I brought the materials for my order!
- `check_order` [if: `stiger_has_order`] -> `order_active`: Remind me what materials you needed for my order?
- `route_a` -> `order_a`: Yes, I'm here to replace some clothing that got lost.
- `route_b` -> `order_b`: Yes, I'm here to get some new clothing weaved.
- `route_c` -> `route_c`: No, I'm here for something else.
- `goodbye` -> `goodbye`: Actually, I should get going.

### `return_pitfall_reward`

- **Spoken**: Oho~ Look who came strolling right back in! Just as promised—your %s, woven from thread made from you, is all finished. Here, I slipped it right into your pack~ Now then, back for another order, or something else?
- **Thought**: (Still fits like a dream... and you really did come back for it~)

**Choices:**
- `deliver_order` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: I brought the materials for my order!
- `check_order` [if: `stiger_has_order`] -> `order_active`: Remind me what materials you needed for my order?
- `route_a` -> `order_a`: Yes, I'm here to replace some clothing that got lost.
- `route_b` -> `order_b`: Yes, I'm here to get some new clothing weaved.
- `route_c` -> `route_c`: No, I'm here for something else.
- `goodbye` -> `goodbye`: Actually, I should get going.

### `order_a`

- **Spoken** (`stiger_has_earned_outfits`): Oh dear, got a bit careless in the caves and got your clothes singed, did we~? Well, regardless of how it happened, I can probably replace it for you. For a cost, of course.
- **Spoken** (`stiger_no_earned_outfits`): Hm~ It doesn't look like you've earned any special outfits I can pattern a replacement from yet. Once you've earned one out there—or if you'd rather have me weave everyday clothes—just come back and ask~

**Choices:**
- `order_forest_canopy_outfit` [if: `stiger_earned:forest_canopy_outfit` | effect: `stiger_select_order`] -> `order_quote`: Forest Canopy Outfit
- `order_desert_nomad_outfit` [if: `stiger_earned:desert_nomad_outfit` | effect: `stiger_select_order`] -> `order_quote`: Wayfarer Outfit
- `order_hyena_trailcloth_outfit` [if: `stiger_earned:hyena_trailcloth_outfit` | effect: `stiger_select_order`] -> `order_quote`: Hyena Trailcloth
- `order_cave_miner_outfit` [if: `stiger_earned:cave_miner_outfit` | effect: `stiger_select_order`] -> `order_quote`: Cave Miner Outfit
- `order_field_coat` [if: `stiger_earned:field_coat` | effect: `stiger_select_order`] -> `order_quote`: Field Coat
- `order_burrow_shawl` [if: `stiger_earned:burrow_shawl` | effect: `stiger_select_order`] -> `order_quote`: Burrow Shawl
- `order_eagle_owl_aviator_outfit` [if: `stiger_earned:eagle_owl_aviator_outfit` | effect: `stiger_select_order`] -> `order_quote`: Aviator Outfit
- `back` -> `return`: On second thought...

### `order_b`

- **Spoken**: Hee hee, wanted a new fashionable piece of clothing for yourself? Alright then, that I can do! Just know, my clothing doesn't come for free~

**Choices:**
- `order_lab_coat` [effect: `stiger_select_order`] -> `order_quote`: Lab Coat
- `order_black_tshirt` [effect: `stiger_select_order`] -> `order_quote`: Black T-Shirt
- `order_white_tshirt` [effect: `stiger_select_order`] -> `order_quote`: White T-Shirt
- `order_black_pants` [effect: `stiger_select_order`] -> `order_quote`: Black Pants
- `order_navy_pants` [effect: `stiger_select_order`] -> `order_quote`: Navy Pants
- `order_tsc_vest` [effect: `stiger_select_order`] -> `order_quote`: TSC Vest
- `order_red_neck_tie` [effect: `stiger_select_order`] -> `order_quote`: Red Neck Tie
- `back` -> `return`: On second thought...

### `order_quote`

- **Spoken**: Material isn't exactly easy to come by, you know! Gathering it, trading for it, creating it—all of that costs time, effort, and more! This request will cost you quite a pretty penny... Unless you're willing to supplement it yourself~

**Choices:**
- `ask_materials` -> `order_materials`: What materials would you need?
- `supplement_hc` [if: `hardcore`] -> `pitfall_hc_1`: I can supplement the materials for you.
- `supplement_high` [if: `high_familiarity_not_hardcore`] -> `pitfall_warn_high`: I can supplement the materials for you.
- `supplement_low` [if: `low_familiarity_not_hardcore`] -> `pitfall_trigger`: I can supplement the materials for you.
- `reconsider` -> `return`: Actually, I'd like to reconsider...

### `order_materials`

- **Spoken**: Oho, you're a generous one. Very well, I'll need %s and %s. Do you think you're able to procure those?

**Choices:**
- `accept_order` [effect: `stiger_accept_order`] -> `order_accepted`: I can do that.
- `decline_order` -> `return`: Unfortunately, I can't.
- `ask_discount` -> `order_discount`: Are you sure we can't negotiate a discount...?

### `order_accepted`

- **Spoken**: Splendid! I'll keep the loom warmed up for you. Bring those materials back whenever you're ready!

**Choices:**
- `deliver_now` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: Actually, I already have them right here!
- `close` [effect: `close`] -> `order_accepted`: I'll be back with them.

### `order_active`

- **Spoken**: Still working on your %s, right? Bring me %s and %s whenever you've gathered them!

**Choices:**
- `deliver_now` [if: `stiger_can_deliver` | effect: `stiger_deliver_order`] -> `order_deliver`: Here they are!
- `back` -> `return`: Got it, something else...

### `order_deliver`

- **Spoken**: Marvelous quality! Give me just a heartbeat to stitch the final seam... There! Wear it proudly, my friend—you won't find finer threadwork anywhere underground~

**Choices:**
- `back` -> `return`: Thanks! Let's talk about something else.
- `close` [effect: `close`] -> `order_deliver`: Thanks, see you around!

### `order_discount`

- **Spoken**: Are you kiddin'?! A discount on my fashion? This stuff is the best of the best and you want it cheaper?! Get over here, you're getting a firsthand lesson on why this stuff costs this much!

**Choices:**
- `uh_oh` [effect: `stiger_friendly_takeover`] -> `order_discount`: W-wait a second—!

### `pitfall_warn_high`

- **Spoken**: Are you absolutely sure you know what I'm asking for there? I'm only going to warn you about this once.

**Choices:**
- `yes` -> `pitfall_trigger_high`: Yes.
- `no` -> `order_quote`: No, never mind.

### `pitfall_trigger_high`

- **Spoken**: Hee hee! Very well then, don't you worry—by the time you come back next time, that %s woven from thread made from you will be all finished and waiting right here for you~

**Choices:**
- `wait` [effect: `stiger_fatal_absorb_pitfall_reward`] -> `pitfall_trigger_high`: Wait, but I—!

### `pitfall_trigger`

- **Spoken**: Hee hee! Very well then, don't you worry—I'm sure the person who receives the clothing I make with you will be very happy with them~

**Choices:**
- `wait` [effect: `stiger_fatal_absorb`] -> `pitfall_trigger`: Wait, but I—!

### `pitfall_hc_1`

- **Spoken**: Huh...? Hold on now, I think you REALLY don't understand what I was asking from you, and no, I'm not talking about raw materials here. Are you really okay with this?

**Choices:**
- `believe_yes` -> `pitfall_hc_final`: I believe I do, yes.
- `reconsider` -> `order_quote`: I might not, it's probably best to reconsider.

### `pitfall_hc_final`

- **Spoken**: Okay, I was just playing along a little bit there, but I need to stop for a moment. Something about you feels off—unusual even. Normally someone would be halfway to becoming silky thread after falling for that, but I get the distinct feeling that you're not going to come back from that unlike the others.

**Choices:**
- `thanks_warn` -> `order_quote`: Oh, alright then, thank you for the warning.
- `assure_fine` -> `pitfall_hc_trigger`: I assure you, I'm fine with that.

### `pitfall_hc_trigger`

- **Spoken**: ...Okay then, thank you for offering, ya goofball. If it makes you feel any better, I'm keeping the stuff I make out of your string~

**Choices:**
- `accept_fate` [effect: `stiger_fatal_absorb`] -> `pitfall_hc_trigger`: ...

### `route_c`

- **Spoken**: Oh? Something else entirely? Go right ahead—I'm all ears, and I've got plenty of hands to spare~

**Choices:**
- `lore_origin` -> `lore_origin`: Who were you originally?
- `hug` -> `hug_prompt`: Could I get a hug?
- `try_on_low` [if: `low_familiarity_human`] -> `try_on_low`: Can I please try you on?
- `try_on_high` [if: `high_familiarity_human`] -> `try_on_high`: Can I please try you on?
- `donate` -> `donate_confirm`: I would like to donate myself to your next project.
- `willing_tf` [if: `high_familiarity_human`] -> `willing_tf`: Please, transfur me into your form.
- `back` -> `return`: Actually...

### `lore_origin`

- **Spoken**: Who was I?—Ohhhh! You mean like the humans! Nope! I'm wholly my own being. I was born after you all became like us. Some of us are naturally formed from what remains of a person's previous cycle. Pretty neat, right?

**Choices:**
- `back` -> `route_c`: That really is neat. Something else...

### `hug_prompt`

- **Spoken**: Sure, I can give ya a hug, of course! Just don't stay too long, else the hug might get deeper~

**Choices:**
- `accept_hug` [effect: `stiger_hug`] -> `hug_prompt`: Come here!
- `cancel` -> `route_c`: Maybe later.

### `try_on_low`

- **Spoken**: I see, you feel like trying on some real fashion! Alright, come on in! I'll be dictating where we go, though.

**Choices:**
- `go` [effect: `stiger_friendly_takeover`] -> `try_on_low`: Alright!
- `back` -> `route_c`: On second thought...

### `try_on_high`

- **Spoken**: I see, you feel like trying on some real fashion for once, %s! I'll let you control us if you want.

**Choices:**
- `player_control` [effect: `stiger_player_control_absorb`] -> `try_on_high`: Thanks!
- `stiger_control` [effect: `stiger_friendly_takeover`] -> `try_on_high`: Nah, it'd be nice to let you have control for once.
- `back` -> `route_c`: On second thought...

### `donate_confirm`

- **Spoken**: Ohoohoo! You're just offering that? Are you absolutely sure~?

**Choices:**
- `yes_hc` [if: `hardcore`] -> `donate_hc_warn`: Yes.
- `yes_high` [if: `high_familiarity_not_hardcore`] -> `donate_accept_high`: Yes.
- `yes_low` [if: `low_familiarity_not_hardcore`] -> `donate_accept_low`: Yes.
- `no` -> `donate_decline`: No.

### `donate_hc_warn`

- **Spoken**: As fun as weaving you into something better sounds, I've noticed something off about you. Are you sure you're fine with this? The last person I met that felt that way... ...well, he stayed, to put it simply, and I never saw them again.

**Choices:**
- `hc_yes` -> `donate_accept_high`: I'm sure it's fine—even if I don't come back, I'll always be right by your side.
- `hc_no` -> `route_c`: I'm sorry to hear that, I'll reconsider that donation after all...

### `donate_accept_high`

- **Spoken**: Thank you SO much, %s! I'll make sure to weave you into the best, most complicated blanket I can make, so that you're always close to me!

**Choices:**
- `commit` [effect: `stiger_fatal_absorb`] -> `donate_accept_high`: I'm ready.

### `donate_accept_low`

- **Spoken**: Okay then, come on over here! You'll make for a very nice sweater~

**Choices:**
- `commit` [effect: `stiger_fatal_absorb`] -> `donate_accept_low`: Here goes...

### `donate_decline`

- **Spoken**: Suit yourself—just remember that option is always on the table if you really want it~

**Choices:**
- `back` -> `route_c`: Good to know. Something else...

### `willing_tf`

- **Spoken**: Wanting six limbs and silk of your own, huh? Hold still then—I'll make sure the fit is impeccable~

**Choices:**
- `confirm` [effect: `stiger_willing_tf`] -> `willing_tf`: Go ahead!
- `cancel` -> `route_c`: Maybe another time.

### `goodbye`

- **Spoken**: Watch your footing in those dark tunnels, my friend! Drop by anytime you need fresh thread~

**Choices:**
- `close` [effect: `close`] -> `goodbye`: See you!

## 14. Green Laboratory — Researcher (`lab_researcher`)

Template: `green_lab` | Species: `Gas Wolf` | Trait: `CURIOUS` | Title: `Researcher`

### `root`

- **Spoken** (`human`): Oh! A visitor— arf! —Ahem. Excuse the bark, the lupine muzzle still catches me off guard when I speak too fast!
  Wait a second. No fur, no latex drip, standard plantigrade posture... You're an actual baseline human! Come in, come in—watch your step on the white puddles, though, they're terribly sticky!
- **Thought** (`human`): (A PERSON! A REAL HUMAN! TAIL STOP HITTING THE DESK! DO NOT SNIFF THEIR SHOES! WE HAVE A DOCTORATE!)
- **Spoken** (`transformed`): Hello there! Come on up, just mind the cardboard boxes by the stairs, I'm still in the middle of sorting the upper shelves. And please ignore my tail knocking against the desk; it does that whenever someone drops by to chat.
- **Thought** (`transformed`): (COMPANY! PLAY?! No, wait, we're in a lab coat, talk about science! Did I leave an orange on the counter?!)

**Choices:**
- `lab_researcher_about` [if: `clue:green_doctors_note`] -> `about`: You tested the Gas Latex sample on yourself, didn't you? How is the new body?
- `lab_researcher_farewell` [if: `clue:green_farewell`] -> `farewell`: I found your 'Farewell Note' in that cardboard box. Didn't you leave for the wilds?
- `lab_researcher_experiment` [if: `clue:green_reports` | requires: `about`, `farewell`] -> `experiment`: I looked around the lower laboratory. What's the story behind all those reports downstairs?
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `about`

- **Spoken**: You read my book on the shelf! Yes, everyone used to panic that transforming would wipe out our consciousness and leave a mindless beast behind. So I catalyzed a docile Gas Latex strain, ran it through a modified diffuser, and proved once and for all that your mind stays completely sharp!
  And honestly? No aching joints, no fatigue, sleek fur… wolf paws get a solid ten out of ten!
  Though... ...writing with paws is harder than it looks. I snapped three pencil tips in half just trying to grade the floor on that clipboard.
- **Thought**: (Wait until they see how high I can jump over the couch! No, don't jump right now, look intellectual!)

**Choices:**
- `tail` [if: `clue:green_doctors_note`] -> `tail`: Your note mentioned your ears and tail giving you trouble too?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `tail`

- **Spoken**: It is a serious breach of scientific composure! If the air vent clicks, my ears swivel toward it before I even notice. And if someone compliments my necktie or frankly, every time I think about lunch, my tail starts wagging all by itself!
  Do you know how hard it is to deliver an objective peer review when your own hindquarters are betraying how happy you are?
- **Thought**: (Oh no, I said the word 'lunch' out loud and now the tail is going at Mach 3 again!)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `farewell`

- **Spoken**: Ah… you looked in the cardboard box! That note sounds terribly dramatic now, doesn't it?
  Back when the facility emptied out, I really thought I was leaving for good.
  At first, hearing my transformed colleagues bark and chirp made me fear their minds were gone—until I looked closer and realized we could actually interact with them. So I packed up, left that note behind for any stragglers, and went outside to find my old friends under the trees!

**Choices:**
- `returned` -> `returned`: Then why did you come back to the laboratory?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `returned`

- **Spoken**: Well, once I caught up with everyone in the jungle and saw they were doing wonderfully, I realized we'd left years of botanical notes and research scattered all over the floors! Plus, I missed my bookshelf and my bed.
  So I trotted back to sort the records into boxes—and I kept my old Farewell Note in that little box as a souvenir. Oh, and if you haven't checked the lower vault yet, the dome-count hint at the bottom of that note still works!
- **Thought**: (Also the jungle had giant mosquitoes and my bed has three pillows. Easy decision.)

**Choices:**
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `experiment`

- **Spoken**: Oh, the lower wings are a regular time capsule! Several different researchers worked down there before the building emptied out. You probably saw Dr. O's watering reminders by the planters and Report N°23-B tracking the accelerated plant growth.
  According to the Botanical Sync Log disc in the chest, ambient Dust has completely stabilized the greenhouse flora—so those orange trees will keep bearing fruit for centuries even if the sprinklers rust through!
  Just remember: my experiment upstairs worked so cleanly because I catalyzed a docile Gas strain first. Don't go diving into random puddles downstairs assuming every strain is equally polite!
- **Thought**: (Wait... are the oranges ripe downstairs right now? I could eat four oranges. Easy.)

**Choices:**
- `muntjacs` [if: `clue:green_muntjac`] -> `muntjacs`: What about the 'Latex Muntjac' book on the downstairs lectern?
- `crystal` [if: `clue:green_crystal`] -> `crystal`: Who wrote the 'Crystal Status' clipboard and that 'Oh… ShINy GeM…' note?
- `initials` [if: `clue:green_botany`] -> `initials`: Are you the 'Dr. O' who signed the orange-watering note?
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `muntjacs`

- **Spoken**: Report No. 205678! One of our field survey teams logged that one. Apparently those shy little jungle Muntjacs only live in deep tropical undergrowth, and the males have prominent downward-curving fangs alongside their antlers—mostly for spirited sparring and stripping tough bark for snacks.
  The report claims they emit 'sharp, dog-like barks' when startled before bounding into the vines.
  Which I find highly unscientific! A cervine bark sounds nothing like a proper lupine bark. Not that any of them have agreed to visit the lab so we could compare!
- **Thought**: (Okay, stripping tree bark with fangs actually sounds super satisfying. I wonder if I could gnaw a branch without anyone seeing…)

**Choices:**
- `reports` -> `experiment`: Ask about another report.
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `crystal`

- **Spoken**: Ha! That 'Oh... ShINy GeM...' note is definitely not mine! And neither is the clipboard next to it that spelled 'Integrty' without an 'i'—or 'Increase in grown' on the botany board! Even with wolf paws, I proofread my clipboards!
  One of the more excitable jungle residents must have wandered through the lower display room and gotten hypnotized by the containment crystal.
  Though I have to admit... when the skylight hits that crystal just right, it is remarkably shiny.
- **Thought**: (...Okay fine, I stared at the shiny gem for twenty minutes yesterday. IT SPARKLES, OKAY?!)

**Choices:**
- `reports` -> `experiment`: Ask about another report.
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `initials`

- **Spoken**: Who knows? Half the staff on the botany rotation had names starting with 'O' or 'A,' and everyone scribbled initials in a hurry before lunch. Nowadays, the only title I answer to around here is 'Chief Keeper of the Bookshelves and Tester of the Oranges.'

**Choices:**
- `reports` -> `experiment`: Ask about another report.
- `back` -> `root`: Something else…
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### `goodbye`

- **Spoken**: Drop by anytime! Grab an orange from downstairs on your way out, and don't step on the white puddles if you value your shoes— woof! —Ahem. Safe travels out there, my friend!
- **Thought**: (COME BACK SOON! WE CAN CHASE MUNTJACS!)

**Choices:**
- `close` [effect: `close`] -> `root`: Safe travels.

### `return`

- **Spoken** (`human`): Oh! A visitor— arf! —Ahem. Excuse the bark, the lupine muzzle still catches me off guard when I speak too fast!
  Wait a second. No fur, no latex drip, standard plantigrade posture... You're an actual baseline human! Come in, come in—watch your step on the white puddles, though, they're terribly sticky!
- **Thought** (`human`): (A PERSON! A REAL HUMAN! TAIL STOP HITTING THE DESK! DO NOT SNIFF THEIR SHOES! WE HAVE A DOCTORATE!)
- **Spoken** (`transformed`): Hello there! Come on up, just mind the cardboard boxes by the stairs, I'm still in the middle of sorting the upper shelves. And please ignore my tail knocking against the desk; it does that whenever someone drops by to chat.
- **Thought** (`transformed`): (COMPANY! PLAY?! No, wait, we're in a lab coat, talk about science! Did I leave an orange on the counter?!)

**Choices:**
- `lab_researcher_about` [if: `clue:green_doctors_note`] -> `about`: You tested the Gas Latex sample on yourself, didn't you? How is the new body?
- `lab_researcher_farewell` [if: `clue:green_farewell`] -> `farewell`: I found your 'Farewell Note' in that cardboard box. Didn't you leave for the wilds?
- `lab_researcher_experiment` [if: `clue:green_reports` | requires: `about`, `farewell`] -> `experiment`: I looked around the lower laboratory. What's the story behind all those reports downstairs?
- `goodbye` -> `goodbye`: Enjoy sorting your bookshelves, Doctor. See you around.

### In-Structure Lore Fragments (`green_lab.nbt`, 9 items)

#### 1. [Book] — "A Doctor's Note" (by Oroshiagito) [7 pages] (`minecraft:chiseled_bookshelf@[24, 14, 31]`)

**Page 1:**
> Everyone feared that "transfurring" would erase who we are, leaving only a hollow beast behind. 
>
> Today, I proved that theory wrong: you keep your full consciousness and memories in the new body.

**Page 2:**
> To test it safely, I collected a sample from a docile Gas Latex strain. 
>
> They have always been gentle around baseline staff, provided no one startles them.

**Page 3:**
> I catalyzed and stabilized the sample in the lab. Even knowing the theoretical safety margins, I took every precaution before proceeding.

**Page 4:**
> Using a pressurized canister and a modified diffuser, I applied the stabilized aerosol directly to myself.
>
> The transition was a complete success!

**Page 5:**
> A sleek new lupine body—no aching joints, no fatigue, and my mind is as sharp as ever. I love it!
>
> Reversing the process? Why would I rush to do that?

**Page 6:**
> Wait—my ears won't stop twitching at the air vent, and shaping words with an unfamiliar lupine muzzle takes real practice; half my sentences still slip into barks.
>
> Also, why does my tail start wagging every time I think about lunch?!

**Page 7:**
> Hold on, I think I can hear the others projecting thoughts from down the hall. I'm going to go say hello!
>
> *The rest of the page is smudged with excited pawprints...

#### 2. [Book] — "Farewell Note" (by Oroshiagito) [4 pages] (`changed:cardboard_box_small@[38, 13, 28]`)

**Page 1:**
> To whoever may find these notes:
>
> There is no reason to man this post anymore. All my colleagues have either been transformed by the cure or wandered out into the wilds...

**Page 2:**
> At first, their clumsy, unpracticed vocalizations made me fear their minds were gone. Look closer, though, and the truth is undeniable: their minds are still whole.
>
> If you find this note, please remember: "We can actually interact with them."

**Page 3:**
> I'm heading outside to join my old friends under the trees. I've left something behind that may help you bridge the gap between us. Godspeed, my friend.

**Page 4:**
> You can find this in the vault in the lower floor. For the code, just count the number of domes in this facility, and multiply by four. Repeat this number three times and you get the password.

#### 3. [Book] — "Muntjac" (by Oroshiagito) [5 pages] (`minecraft:lectern@[27, 2, 8]`)

**Page 1:**
> Report No. 205678
>
>
> Latex Muntjac
> Field Observation Log

**Page 2:**
> Our latest survey of the surface populations was more fruitful than anticipated.
>
> Deep within the overgrown tropics, we encountered a shy, diminutive cervine variant that we have designated the "Latex Muntjac."

**Page 3:**
> Unlike the larger Latex Deer commonly seen in temperate forests, Muntjacs dwell exclusively in dense Jungles, where both male and female variants use the thick undergrowth for cover.

**Page 4:**
> Notably, males possess prominent downward-curving fangs alongside short antlers. While intimidating at a glance, they mostly use them for spirited sparring matches and stripping tough bark for snacks.

**Page 5:**
> When startled, they emit sharp, dog-like barks before bounding into the vines. None have agreed to visit the lab yet, so further study remains pending.

#### 4. [Compact Disc] (`minecraft:chest@[15, 3, 23]`)

> # Botanical Sync Log // Sector G
>
> Preliminary tests show that ambient **Dust** has already stabilized the greenhouse flora. Even if the automated sprinklers fail in a few centuries, the orange trees should keep bearing fruit for any wanderers who pass through.

#### 5. [Clipboard] (`changed:clipboard@[24, 14, 30]`)

> Writing with paws is harder than it looks.
>
> WHITE FLOOR: 0/10 (Too sticky)
> WOLF PAWS: 10/10
>
> :D

#### 6. [Clipboard] (`changed:clipboard@[39, 2, 15]`)

> Crystal Status:
>
> Containment: OK
> Integrty: OK
> Security: ONLINE

#### 7. [Clipboard] (`changed:clipboard@[53, 3, 23]`)

> Report N°23-B
>
> Increase in grown confirmed. Mutations considered. Further study required.

#### 8. [Note] (`changed:note@[33, 4, 16]`)

> Oh... ShINy GeM...

#### 9. [Note] (`changed:note@[49, 3, 31]`)

> Give water twice a day. Collect oranges for study to confirm how latex affect plants.
>
> - Dr. O

---

# Part 3 — Shared Natural Camp Daily-Life Dialogue

## 15. Camp Menu Choices, Status & Shared Notices

### Player Camp Menu Choices (`camp.changed_synergy.choice.*`)

- `ask_chief`: I'll go ask the Chief what you mean.
- `back`: Let's talk about something else.
- `body`: Could we talk about trying your form?
- `confirm_reverse_rite`: I'm ready. Please reverse the transformation.
- `confirm_transfer`: Yes, I want to make this my home.
- `decline`: I can't help with this right now.
- `donate`: I brought something to share.
- `give`: Donate %s %s.
- `keep_home`: I'll keep my current home.
- `later`: See you later.
- `life`: How are things around camp?
- `meal`: Shall we eat together?
- `membership`: Let's talk about my place here.
- `outfit`: Could I claim a camp outfit?
- `personal_requests`: Do you need anything for yourself?
- `personal_submit`: I brought everything you asked for—here you go.
- `public_requests`: What do the shared stores need?
- `request`: %s %s
- `requests`: Does anyone need a hand?
- `reverse_rite`: Could we talk about returning to my human form?
- `status`: How is everyone getting on?
- `submit`: I have the full amount right here.
- `watch_done`: Everyone is safe now. I helped deal with the trouble.

### Camp Status & Supply Templates (`camp.changed_synergy.status.*`, `home.*`, `supply.*`)

- `status.beds.0`: Right now there are %s open sleeping places out of %s in total. Feel free to use one that suits your body, just be careful not to wake anyone who's already resting.
- `status.guest.0`: You're always welcome to drop by and lend a hand. If you'd like to settle down here, have a word with the Chief.
- `status.member.0`: You always have a place with us here. The public supplies are for everyone in the household to share, while personal belongings stay with their owners.
- `status.outfit_changed.0`: I can't hand the outfit over just yet—make sure you have a free slot in your pack first, then talk to me again.
- `home.archivist`: the Observatory Household
- `home.burrow`: the Burrow Household
- `home.cavern`: the Lush Cabin Household
- `home.matriarch`: the Hideout Household
- `home.pathfinder`: the Desert Refuge Household
- `home.previous`: your previous household
- `home.shoal`: the Shoal Household
- `home.supervisor`: the Point Prometheus Household
- `home.weaver`: the Treehouse Household
- `supply.food`: food (any kind)
- `supply.leather`: leather
- `supply.light`: torches
- `supply.paper`: paper
- `supply.watch`: helping protect the neighbors
- `supply.wool`: wool
- `local_trust`: Local Trust
- `sleep_permission`: Please speak with the Chief before using this camp's sleeping places.

## 16. Chief Daily-Life Voices

### Matriarch (Hyena's Hideout) (`matriarch`)

- `greeting`: Back by the fire again, eh? Good to see you. What's on your mind?
- `food_low`: Food's running a little low. We can manage on our own, mind you, but if you have spare rations from the road, feel free to bring some back.
- `food_enough`: There's food in the chests and nobody's going hungry. In my book, that makes it a good day.
- `food_plenty`: We've got plenty of food for everyone to enjoy. Stick around the fire later—if you want a good cushion, you'd better claim it early.
- `safe`: Everything's quiet around the fences right now. Good time to rest your legs.
- `danger`: There's trouble right by the camp! Let's look after our neighbors first, then we can sit down and rest.
- `remember`: I remember everything you've done to help us out. Coming home empty-handed now and then doesn't change that one bit.
- `requests`: There are a few things we could use a hand with. Pick one if you feel like it—nobody here is keeping track of how busy you are.
- `no_requests`: Nothing urgent needs doing right now. Come warm yourself by the fire.
- `handled`: That one's already taken care of. Someone around here has quick feet!
- `watch`: If any hostiles come chasing our neighbors, help drive them off. Leave our own livestock alone, though—got it? Come tell me once things settle down.
- `request`: When you have the time, bring us %s %s for the hideout to share. No rush—just come back once you've gathered the full amount.
- `choose_item`: Hold whatever you want to share in your hand and come talk to me. I'm not going to rummage through your pack myself.
- `donate`: Oh, %s! We can definitely use that. How much of it are you adding to the shared stores?
- `transfer`: You're already settled in at %s. Want to make the hideout your home instead? You'll still be able to visit your old neighbors. Just let me know when you've made up your mind.
- `thanks`: That's a real help—thanks! Go grab yourself a cushion by the fire before someone else beats you to it.
- `declined`: No problem at all. Whether you want to rest or head out on the trail, take care of your own business first. We'll manage.
- `changed`: Something doesn't quite match up. Have you checked what supplies are you offering or if the chests have room for them? Perhaps another neighbor handled that already?
- `meal`: All right, let's see who else is hungry. Pull up a cushion by the fire!
- `watch_thanks`: Thanks for standing with our neighbors out there. Head back to the fire whenever you're ready.
- `watch_wait`: If there's real trouble out there, let's finish dealing with it first. And if everything is quiet, leave it that way—nobody's asking you to go pick a fight.
- `outfit`: You've been looking out for everyone here, and I'd love to see you wearing our gear. Here—this Trailcloth Outfit is yours.
- `reverse_rite`: Told you it was reversible! If you're ready to run on two legs again, hold still and I'll pull the coat back off.

### Weaver (Forest Treehouse) (`weaver`)

- `greeting`: It is always good having another familiar face up among the branches.
- `food_low`: We could use a little extra help to gather resources. If you have any spare food, you can place it on the community chest.
- `food_enough`: There's enough in the food chests to go around. The neighbors have been keeping a steady eye on our stores.
- `food_plenty`: The food chests are well stocked right now. If you're free later, would be nice to share a meal by the fire with all the residents.
- `safe`: Everything is quiet along the walkways right now—a good time to rest your feet, mend your gear, or check in on the neighbors.
- `danger`: Some of our neighbors are dealing with trouble nearby right now! Let's make sure everyone is safe before we gather around the fire.
- `remember`: I remember the help you've given us before. You don't need to prove you belong here every time you come home.
- `requests`: A few neighbors mentioned things that could use a hand. Pick whichever one you feel like doing—the rest can wait.
- `no_requests`: Nothing urgent needs doing right now. You don't have to find yourself a chore just to stay and rest here.
- `handled`: Someone else already took care of that one. Feel free to check if anyone needs help with something else.
- `watch`: If trouble comes near the tree, please help our neighbors deal with it. There's no need to go looking for a fight—just let me know once things have calmed down.
- `request`: We could use %s %s for the household. Bring the full amount whenever it's convenient, and we'll put them into our shared supplies.
- `choose_item`: Hold whatever you'd like to donate in your hand, then talk to me again.
- `donate`: You brought %s? We can put that to good use. How much would you like to leave for the neighbors?
- `transfer`: You've already made your home at %s. Would you like to live here instead? Your friends there will still remember you, and nothing will change until you say the word.
- `thanks`: Thank you. I'll make sure these go into our shared storage. Sit down and rest your feet whenever you like.
- `declined`: That's quite all right. Take care of yourself first—we can always ask someone else.
- `changed`: I think this is not required right now. Perhaps you can check if someone in the treehouse needs that, or if not, you can always leave it on the public chests.
- `meal`: I'll go call the neighbors. Find yourself a spot by the campfire, and whoever is free will come join us.
- `watch_thanks`: Thank you for looking out for them. Come rest for a while—we can take it from here.
- `watch_wait`: Let's make sure the neighbors are safe first. And if nothing has happened today, there's no need to go looking for trouble.
- `outfit`: You've done a great deal for this household. This Canopy Outfit is for you—just a small gift of gratitude that symbolizes how much help you have provided to us.
- `reverse_rite`: Sure thing, there is no problem with removing the latex off your body. Come over and let me do it for you.

### Archivist (Observatory) (`archivist`)

- `greeting`: Ah, there you are. Pull up a chair by the kettle if you've got a moment.
- `food_low`: Our food stores could use replenishing. Nobody expects you to head out into the snow on our account, but any spare rations would be very welcome.
- `food_enough`: The camp has enough food to get by, so we can turn our attention back to the night sky for now.
- `food_plenty`: Our supplies are generously stocked. Before you head out along the ridge again, do stay and share a meal with us.
- `safe`: Nobody is in any trouble at the moment—though you should still watch your step on those frosted stairs.
- `danger`: One of our neighbors is dealing with danger right now. The dome can wait—let's help them first.
- `remember`: Everyone here has seen the help you've given us. You're always welcome to come back empty-handed just to watch the night sky together.
- `requests`: There are a few small errands where a hand would be appreciated. Why not see if any of them fit into your plans?
- `no_requests`: There is nothing urgent at the moment. Simply sitting quietly together for a while is more than enough.
- `handled`: Someone else has already taken care of that matter. I ought to update my notes.
- `watch`: If anything threatens the camp, please help protect the residents. There is no need to seek out danger on our behalf—just let me know what happened once everyone is safe.
- `request`: We need %s %s for the camp. Bring them by whenever you have the full amount ready, and they will go into the shared supplies.
- `choose_item`: Hold the supplies you wish to donate in your hand so I can see them. I don't want to guess what you're carrying in your pack.
- `donate`: You have %s to share with us? Thank you. How much would you like to add to the public reserve?
- `transfer`: Your current home is at %s. Would you like to move to the observatory instead? Your past friendships will all remain intact, or you can keep things as they are if you prefer.
- `thanks`: Thank you. That is one less thing for our neighbors to worry about. Once you've caught your breath, come inside out of the wind.
- `declined`: That is quite all right. It can wait, or we can ask another neighbor. Watch your step on the way out.
- `changed`: Perhaps there is some misunderstanding, as the request cannot be completed right now. Maybe a neighbor completed it before you…?
- `meal`: I'll go see who is free to join us. Find yourself a comfortable spot by the fire in the meantime.
- `watch_thanks`: Thank you. Knowing we look out for one another makes the nights on the mountain feel much safer.
- `watch_wait`: I don't have a confirmed report to record just yet. Simply lend a hand if our neighbors run into danger—an uneventful night is a good thing in itself.
- `outfit`: You're a familiar face around here now. This Aviator Outfit is for you—I hope it serves you well on your travels.
- `reverse_rite`: As promised, this flight was merely a temporary perspective. Stay still while I carefully draw the feathered form away.

### Pathfinder (Desert Refuge) (`pathfinder`)

- `greeting`: Good to see you. Feel free to ask how the refuge is stocked or what chores still need doing.
- `food_low`: The reserve chest in the middle-floor garden is running low on food. The garden keeps us going, of course, but any rations you can spare would help us out.
- `food_enough`: Between the garden plots and the reserve chest, we have plenty of food to go around right now.
- `food_plenty`: Our food stores are well stocked with fresh oranges, vegetables, and canned soup. If you're free later, come grab a cushion in the common room and eat with us.
- `safe`: All three floors are quiet right now, and my ears haven't picked up a single suspicious sound near the top hatch.
- `danger`: My ears caught a commotion downstairs. One of our neighbors is dealing with trouble right now! Let's help them!
- `remember`: I haven't forgotten the help you've given us down here. You don't need to bring supplies every time you visit to be welcome.
- `requests`: A few neighbors mentioned errands that need a hand. Take a look and pick whichever one fits your plans. The rest can wait.
- `no_requests`: Everything down here is running smoothly at the moment. Go put your feet up on the common room cushions for a while.
- `handled`: Someone else already took care of that one. Ears and feet move fast around here! Feel free to check if anything else is open.
- `watch`: If anything hostile slips near the entrance or bothers the neighbors, please help drive it off. Don't go looking for fights out in the dunes, though. Let me know once everyone is safe.
- `request`: We could use %s %s for the household. Bring the full amount whenever it's convenient, and we'll store them in the reserve chest.
- `choose_item`: If you have something to share, just hold it in your hand and show it to me.
- `donate`: You brought %s to share? We can use that downstairs. How much do you want to leave in the reserve?
- `transfer`: You're settled in at %s. Want to make the Desert Refuge your home instead? Your friends there will still remember you, and nothing changes until you say the word.
- `thanks`: Thank you. I'll make sure these get put away in the middle-floor garden reserve chest. Head down to the common room and rest your legs whenever you like.
- `declined`: That's all right. Take care of your own trip first. We can ask another neighbor.
- `changed`: I think we can't complete this. Check that you're holding the right item and that the reserve chest still has room. Maybe someone else may have completed the task as well.
- `meal`: I'll go let the neighbors know! Head down to the middle common room and grab a pillow on the orange rug. Whoever's free will come join us.
- `watch_thanks`: Thanks for backing up our neighbors. My ears can stop twitching now! Head down to the common room and catch your breath.
- `watch_wait`: Let's make sure the refuge is out of danger first. If the dunes have been quiet today, leave them that way. Nobody wants you picking a fight on our account.
- `outfit`: You're part of the household down here now, so I would like to share this Wayfarer Outfit. I'm proud to call you a real friend in these arid and desolated areas.
- `reverse_rite`: A promise is a promise. Being a jerboa is fun, but I understand you miss your human hands. Hold still for a moment.

### Caretaker (Lush Cabin) (`cavern`)

- `greeting`: Good to see you. Let me know if you want to check how the cabin's holding up or lend a hand downstairs.
- `food_low`: The ground-floor reserve chest by the campfire is running low on food. Glowberries keep us going, sure, though any rations you can spare would help a lot.
- `food_enough`: Between the vine harvest, kitchen barrels, and reserve chest, everyone has enough to eat right now.
- `food_plenty`: The kitchen barrels and reserve chest are packed with glowberries, smoked meat, and warm soup. Come pull up a pillow by the campfire later if you want to eat with us.
- `safe`: All four levels are quiet right now, and the outside cavern tunnels haven't stirred at all.
- `danger`: Hold on, there's a scuffle near the lower cavern entry. One of our neighbors is dealing with trouble right now. Let's make sure everyone is safe before relaxing.
- `remember`: I haven't forgotten how much you helped fix this cabin up. You don't have to haul supplies every visit just to be welcome.
- `requests`: A few folks around the cabin mentioned things they could use a hand with. Pick whatever suits your trip, and the rest can wait.
- `no_requests`: Everything in the cabin is running smoothly right now. Go grab a cushion downstairs by the spring and rest for a bit.
- `handled`: Someone already beat you to that errand! Four-handed neighbors move quick around here, eh? Why don't you check if there's other chores to do?
- `watch`: If anything hostile slips out of the dark caves toward our porch, please help chase it off. No need to go hunting down deep shafts for trouble, though. Tell me once everyone's safe.
- `request`: We could use %s %s for the cabin. Drop them off whenever you swing by, and we'll tuck them into the ground-floor reserve chest.
- `choose_item`: Hold whatever supplies you'd like to share in your hand and talk to me again. Keep what you need for exploring darker caves first.
- `donate`: You brought %s to share? We can put that to good use down here. How much would you like to leave in the reserve chest?
- `transfer`: You're already settled in at %s. Want to move into the Lush Cabin instead? Your old friends will still remember you, and nothing will change until you say the word.
- `thanks`: Many thanks! I'll stow these in the ground-floor reserve chest right away. Grab a pillow by the campfire and rest whenever you'd like.
- `declined`: No worries at all. Look after your own supplies first, we'll make do down here.
- `changed`: Hold on, are you holding the right items and there's also room in the reserve chests?
- `meal`: I'll go let everyone know! Head downstairs by the campfire pillows and wait a second, whoever's free will join you for a bite.
- `watch_thanks`: Thanks for keeping those tunnel stray mobs off the porch. Everybody downstairs can breathe easy now. Grab a cushion by the spring and catch your breath.
- `watch_wait`: Let's make sure the cabin stays safe first. If the outside tunnels are quiet right now, no need to go picking fights on our account.
- `outfit`: You truly have made this old mossy cabin very lively. I would like to give you this Cave Miner Outfit as thanks for all your help. If you right-click it while worn, you can produce a powerful light for dark shafts.
- `reverse_rite`: Hold still for just a second. Climbing walls with four arms is handy down here, sure, though two steady human hands have their own perks up in the daylight. All yours again.

### Supervisor (Point Prometheus) (`supervisor`)

- `greeting`: Step in out of the wind. Facility stocks and the chore board are right where I can check them anytime you're curious.
- `food_low`: The shared chest by the kitchen is running low on food. Out in this snow, everybody burns through calories faster than usual, so spare rations would go a long way.
- `food_enough`: Between the kitchen smokers and that shared chest nearby, everyone has enough to keep moving right now.
- `food_plenty`: The shared chest by the kitchen is stocked up nicely right now. Grab a seat by the library hearth downstairs if you want to warm up with a meal.
- `safe`: Perimeter sensors are quiet, the generators are steady, and nobody has poked the core glass today.
- `danger`: Hold up, there's trouble near the courtyard or one of the wings. Someone here is fending off a threat right now. Let's make sure the hall is clear first.
- `remember`: Folks here still remember how much weight you pulled around the facility. You don't have to lug supplies down the hallway just to earn a seat by the hearth.
- `requests`: A few chores around the facility could use an extra pair of hands. Pick whichever fits your schedule, nothing here has to wait on you alone.
- `no_requests`: Everything in the facility is buttoned down cleanly for the moment. Go warm your hands by the library fireplace downstairs and rest a while.
- `handled`: Looks like someone already beat you to that checklist item. Folks move pretty fast when the hall warms up. Check if anything else is still open.
- `watch`: If anything hostile slips inside past the keypad fence or circles our snow walls, help run it off. No need to hunt half the snowy plains for a fight, though. Just let me know when the perimeter clears.
- `request`: The facility could use %s %s for upkeep. Bring them by whenever you swing in, and I'll sort them into the kitchen chest.
- `choose_item`: Hold whatever supplies you're sharing in your hand and talk to me again. Keep enough back to keep yourself fed out on the tundra first.
- `donate`: Brought %s to add to our kitchen stock? We'll put it straight to use keeping folks warm and fed. How much do you want to drop off?
- `transfer`: Your home marker is currently set to %s. Want to transfer your registration over to this facility instead? Nothing moves until you confirm.
- `thanks`: Much appreciated. I'll stow this in the shared chest by the kitchen right away. Go grab a warm seat by the library hearth whenever you'd like.
- `declined`: Fair enough. Hang onto what you need for the road, we'll stretch what's in the kitchen chest.
- `changed`: Hmmm… Are you sure we asked you this? Check carefully if that is what we've asked for and if there's room for it in the community chest.
- `meal`: Sounds good, I'll round up whoever isn't stuck on the generator's watch. Head down to the library hearth pillows and give everyone a minute to wander over.
- `watch_thanks`: Thanks for sweeping the snowline around the gate. Everybody downstairs can put the wrenches down and breathe easy now.
- `watch_wait`: Let's make sure the hallways and gate stay clear first. No sense going off duty if something is still scraping near the fence.
- `outfit`: You've really earned your spot around here, friend. I have one spare Field Coat would like to give you as a gift; consider it a small token of gratitude to help you traverse the tundra.
- `reverse_rite`: Hold steady for a second. Heavy claws are handy when rock gets in the way, though two nimble hands have their uses around delicate switches too. Back to your own shape now.

### Steward (The Burrow) (`steward`)

- `greeting`: Wipe the snow off your boots first. Kitchen ledger and pantry tally are right beside the stove if you want to check them.
- `food_low`: The shared supply chest by the kitchen doorway is getting thin. Thick fur burns plenty of heat in this frost, so extra cooked plates or rations would help everyone out.
- `food_enough`: Between the soup pot, smokers, and that double chest by the kitchen door, nobody here is going hungry right now.
- `food_plenty`: The kitchen supply chest is stacked neat and full, and there's food cooling on the red counter. Grab an empty stool near the stoves whenever you want a hot bowl.
- `safe`: Pipes aren't freezing, stoves are steady, and nobody heard anything rattling past the upper fence.
- `danger`: Hold on—something stirred right outside the entrance or near the farm gate. Let's make sure the snow ridge and lower stairs are clear before anyone sits down, nothing will harm the burrow.
- `remember`: People downstairs don't talk much, though they notice who keeps the pantry filled. You never have to bring rations just to earn a seat near my counter.
- `requests`: A couple folks left quiet notes by the kitchen counter about what they're short on. Pick whatever fits your errands; nothing here needs rushing.
- `no_requests`: Pantry shelves are tidy and everyone's fed for the moment. Take a quiet corner down by the basement pond or warm up beside the kitchen.
- `handled`: Somebody already dropped those off by the counter. Look at the rest of the board if you still want something to do.
- `watch`: Something hostile has been wandering near our snow fence and stairwell. Chase it off once the slope is clear—no need to drag a fight down into the kitchen.
- `request`: We're short %s %s for the burrow stores. Leave them by the kitchen chest or pass them right to me when you're free.
- `choose_item`: Put whatever supplies you're sparing in your hand so I can weigh them out. Keep enough back to stay fed out on the snow.
- `donate`: Brought %s for the shared kitchen chest? Plenty of cold mouths below stairs will put it to good use. How much are you leaving?
- `transfer`: Right now you're settled in with %s. Want to move your berth downstairs into the Burrow? Nobody here will pry, and your old friends won't mind.
- `thanks`: Much obliged. I'll stow these inside the kitchen chest before anyone raids my food counter. Grab a hot bowl whenever you want.
- `declined`: Suit yourself. Keep what you need for the trail; our ice lockers can stretch another couple days.
- `changed`: Hold on—items didn't check out right. Make sure you're holding what you meant to hand over and the kitchen chest still has space.
- `meal`: Soup pot's simmering. Pull up a cushion near the stoves; whoever's awake will amble over directly.
- `watch_thanks`: Slope's quiet again. Thanks for keeping trouble clear of the stairs. Take a warm plate from the counter—you earned it.
- `watch_wait`: Let's make sure the ridge stays quiet first. Once nothing is scratching at the upper fence, we can all sit back down cleanly.
- `outfit`: Well, you've more than carried your weight around here. Put this Burrow Shawl over your shoulders—blocks the wind outside without trapping oven heat indoors.
- `reverse_rite`: Stand still a second. Thick fur keeps winter out nicely, sure, though staying light on bare hands when working near hot iron stoves has its own perks. There—back to your own skin.

### Lookout (The Burrow) (`lookout`)

- `greeting`: Hey, shake the snow off your coat and step on down! Anything you want checked on the pantry tally or chore board, just holler!
- `food_low`: The shared chest down by the kitchen door is looking pretty light right now. Even quiet burrowers burn through food fast in deep winter—any extra rations would keep everyone smiling!
- `food_enough`: Between our berries downstairs, kitchen smokers, and that shared chest, everybody's doing fine for food today!
- `food_plenty`: Oh, our kitchen chest is packed tight right now—warm soup, fresh bread, berries, the works! Come snag a cushion near the warm stoves later if you want to eat with us!
- `safe`: Just checked the birch ridge and climbed both beams—not a single skeleton rattle outside!
- `danger`: Whoa, hold it—something hostile wandered right up to our snow ridge or garden gate! Help me shoo it off before anyone down in the dorms gets spooked!
- `remember`: Even the quiet folks who hide behind crate stacks downstairs remember how much you pitched in for us! You never have to haul snow-soaked packs here just to stay welcome!
- `requests`: A few neighbors slipped little wish notes onto the board before ducking back into their rooms! Grab whichever one fits your route, no pressure at all!
- `no_requests`: Everyone downstairs is snug in their corners with zero urgent errands today! Go kick up your paws by the birch tree cushion or soak by the basement pond!
- `handled`: Oh! Looks like somebody speedy already took care of that one! Peek at the other notes if you still feel like lending a paw!
- `watch`: There's been a troublemaker prowling past our snow fence outside the stairs! Run it off the ridge when you can, just don't lure a brawl down onto our kitchen rug!
- `request`: Could really use %s %s tucked into our burrow supplies! Drop them in the chest near the kitchen arch or hand them straight over whenever you're back!
- `choose_item`: Hold whatever supplies you're sharing right in your hand so I can see! Don't freeze out on the ridge giving away your own trail snacks first!
- `donate`: Oooh, you hauled %s all the way through the drifts for us? Manul's soup pot is gonna stretch twice as far tonight! How much are you leaving?
- `transfer`: You're still registered back at %s for now! Want to pack a pillow and move into our snow burrow instead? Old pals won't lose touch at all!
- `thanks`: Awesome—thank you so much! I'll race this straight down to the kitchen chest before any snow melts on it. Go claim a warm spot by the stove!
- `declined`: Totally fine! Keep your own pack full for the snow trails—we've got plenty of food left downstairs!
- `changed`: Wait a sec—something didn't quite line up! Check that you're still holding the exact item and our kitchen chest isn't bursting at the seams!
- `meal`: Dinner bell time!! I'll scurry down the stairs and knock on every quiet door! Head down to the stoveside cushions and wait for the rest—everybody loves hot pie!
- `watch_thanks`: Woohoo, ridge clear! Even the shy ones behind the storage crates are peeking back out now. Grab a warm cup down by the counter!
- `watch_wait`: Eyes up on the snow fence just a bit longer! Better to keep the steps peaceful before kicking back downstairs!
- `outfit`: Hey, you've officially stuck with us through enough snowstorms to earn your colors! Take this Burrow Shawl! I stitched the trim warm enough for climbing in sleet, and loose enough not to bake indoors!
- `reverse_rite`: Hold still for two heartbeats—done! Having padded paws and climbing claws on icy beams sure is fun, though human hands have their own quiet magic back home too. Welcome back to yourself!

### The Scavenger (The Shoal) (`scavenger`)

- `greeting`: Deck planks are holding steady today! Need a hand with crew supplies, or just checking how the shoal is running?
- `food_low`: The shared chest out by the storage deck is getting pretty thin. Swimming and hauling scrap burns plenty of energy, so extra fish, kelp, or trail food would help the crew.
- `food_enough`: Between the campfire pot, the planters, and the shared chest on deck, nobody's going hungry right now.
- `food_plenty`: Shared chest is packed solid, and there's fresh fish bubbling by the campfire! Pull up a log seat whenever you want to grab a hot bite.
- `safe`: Water around the stilts is clear, and nothing hostile's hanging around the piers.
- `danger`: Heads up—something hostile drifted too close to the stilts or outer piers. Let's clear the water around the deck before anyone tries to settle in.
- `remember`: The crew doesn't forget who swims supplies out over open water for us. You always have a dry seat under the awning—empty-handed or not.
- `requests`: Crew left a quick tally of what the shoal needs right now. Pick whatever suits your next trip, pal.
- `no_requests`: Crates are tidy and the campfire pot's covered for now. Kick back by the awning or take a dip off the fishing pier!
- `handled`: Looks like someone already hauled those onto the deck! Check the other notes if you still want an errand.
- `watch`: Something hostile keeps circling the shoal stilts and piers. Chase it clear of the deck and let me know once the water's calm.
- `request`: Could use %s %s for the shoal stores. Drop them with me or into the shared chest whenever you sail back.
- `choose_item`: Hold whatever supplies you're sharing in your hand so I can look them over. Keep enough rations dry for your own swim back!
- `donate`: You hauled %s all the way out to The Shoal? Crew's gonna put that straight to work. How much are you leaving?
- `transfer`: Right now your berth is registered with %s. Want to haul your gear out here and join The Shoal crew instead? Old friends won't mind a bit.
- `thanks`: Beauty—thanks, champ! I'll stow these in the shared chest before the gulls spot them. Help yourself by the fire anytime.
- `declined`: All good, pal. Keep what you need for the open water—we've got nets drying if supplies run low.
- `changed`: Whoa, wait—that didn't tally up cleanly. Make sure you're holding the right item and the shared chest still has room.
- `meal`: Pot's hot and dinner's on! Grab a log stool near the awning; everybody off duty will swim on up directly.
- `watch_thanks`: Deck perimeter's all clear again! Thanks for keeping trouble off our stilts. Grab a warm bowl from the pot—you earned it.
- `watch_wait`: Keep an eye over the railing a second longer. Once nothing's bumping our stilts anymore, we can kick back properly.
- `outfit`: You've hauled your share and more for this crew, pal. Take this diving suit—same blue trim my old partner gave me. Cuts through the tide like a charm.
- `reverse_rite`: Hold steady a breath. Swimming like a swordfish sure beats soggy boots, though keeping a human face handy for shore runs makes sense too. There—back to your own skin.

## 17. Resident Daily-Life Voices

### Shared Camp Residents (Hyena's Hideout / Forest Treehouse / Observatory) (`resident`)

- `greeting`: Oh, hello there. It's nice to see you around.
- `food_low`: The food chests are getting a little low. Everyone's been looking around the area for whatever rations we can find.
- `food_enough`: There's plenty to eat in the shared storage. If you live here with us, feel free to take what you need.
- `food_plenty`: We have more than enough food stocked up. It would be nice to gather everyone by the fire for a meal.
- `safe`: Everything is peaceful around here right now. I hope it stays this way.
- `danger`: Someone nearby is running into trouble. Let's help them out before we rest.
- `remember`: I remember the help you gave us before. It's really good to see you again.
- `requests`: I'm trying to set aside a little food for myself. If you have any to spare, could you bring me some?
- `no_requests`: I don't need anything for myself right now. But, I don't mind having you around to chat for a while if you'd like.
- `handled`: Someone already brought those over for me, but thank you for keeping it in mind.
- `watch`: If anything attacks our neighbors, could you help fend it off? Let us know once everyone is safe.
- `request`: Could you bring me %s portions of food, any kind will do? Just hand them directly to me once you've gathered the full amount.
- `choose_item`: So, you want to give me something? Sure, just hold whatever item you want to give me in your hands.
- `donate`: You brought %s? How much of it would you like to leave for everyone to share?
- `transfer`: Your current home is at %s. If you're thinking of moving in with us, have a word with the Chief.
- `thanks`: Thank you! That really helps me out. Sit down and rest with us for a while if you have the time.
- `declined`: That's all right—we'll figure something else out.
- `changed`: We can't finish that right now. Let's check that the items match, who they're meant for, and whether there's enough room to hold them.
- `meal`: I'll go let the others know. Come take a seat by the fire.
- `gesture`: The resident gives a soft call and tries to gesture, but you can't understand what they're saying yet.
- `seekchief`: (You can ask the Chief what the neighbors need, or talk directly once you have a translator, telepathy, or a latex form.)
- `playful_greeting`: Hey, you're here! I wanted to have a chat with you, if you're not in a hurry of course.
- `playful_request`: Could you bring me %s portions of food, any kind will do? Make sure you hand them straight to me—I don't want to go digging through the public chests for my own snacks!
- `playful_thanks`: You brought them! Thanks a bunch—I'll save you a good spot by the fire.
- `cautious_greeting`: Hello. Are you busy right now? There's a small favor I wanted to ask whenever you have the time.
- `cautious_request`: Could you bring me %s portions of food, any kind will do? Just hand them directly to me whenever it's convenient, and please be careful out there.
- `cautious_thanks`: Thank you. More than anything, I'm glad you made it back safely.
- `polite_greeting`: Hello, neighbor. If you don't mind, there's a few things I wanted to talk about with you.
- `polite_request`: Would you mind bringing me %s portions of food, any kind will do? Just hand them to me directly once you have them all—there's no rush at all.
- `polite_thanks`: Thank you for making the trip. Please stay and sit with us for a while if you'd like to rest.
- `watch_thanks`: Thank you for helping us deal with that trouble. It's a relief you were here.
- `watch_wait`: Let's make sure everyone is safe first. There's no need to go looking for a fight on our account.
- `away`: Camp supplies can wait until we're back home. Right now, I'm just glad to be traveling with you.
- `reverse_rite`: The Chief can help undo a borrowed coat. Let's make sure you return safely.

### Desert Refuge Residents (`desert_resident`)

- `greeting`: Oh, hello there. I've been wondering where were you all this time.
- `food_low`: We've been checking the garden beds and looking around for extra rations, but we could get a little help in replenishing our current stock.
- `food_enough`: We have plenty to eat between the garden and the reserve chest. If you live here with us, take whatever you need.
- `food_plenty`: We have plenty of food put away, with fresh oranges, vegetables, and soup. It would be nice to gather everyone in the common room for a meal.
- `safe`: All three floors are nice and quiet right now. Hope it stays that way.
- `danger`: Someone nearby ran into trouble. Let's help them out before heading back to the rooms.
- `remember`: I remember you helping us out before. Good to see you back down here.
- `requests`: I'm trying to set aside a little food for myself. If you have any to spare, could you bring me some?
- `no_requests`: I don't need anything for myself right now. But if you want to talk, I don't mind talking a bit.
- `handled`: Someone already brought those for me, but thank you for keeping it in mind.
- `watch`: If anything comes after our neighbors, could you help chase it off? Let us know once everyone's safe.
- `request`: Could you bring me %s portions of %s? Hand them straight to me once you've gathered the full amount.
- `choose_item`: So, what do you want to share? Just hold it in your hands.
- `donate`: You brought %s? How much of it would you like to leave in the reserve for everyone to share?
- `transfer`: Your current home is at %s. If you're thinking of moving in with us, have a word with Pathfinder up in the east office.
- `thanks`: Thank you! That helps me out a lot. Grab a cushion in the common room and rest your legs for a bit. You've earned it!
- `declined`: That's all right. We'll figure something else out.
- `changed`: Sorry, I think we can conclude this now. I think we really don't need that at this moment.
- `meal`: I'll go let the others know. Come grab a cushion in the middle common room.
- `gesture`: *The resident gives a soft call and tries to gesture, but you can't understand what they're saying yet.
- `seekchief`: (The Pathfinder may tell you what the neighbors need. To understand residents directly, you may need a little bit of help…)
- `playful_greeting`: Hey, you're here! It is always fun watching folks bounce down these long stairwell drops, isn't it?
- `playful_request`: Could you bring me %s portions of %s? Hand them straight to me so I don't have to go digging through the reserve chest for my own snacks!
- `playful_thanks`: You brought them! Thank you. I'll save you the best pillow on the common room rug.
- `cautious_greeting`: Hello. Are you busy right now? There's a small favor I wanted to ask whenever you have a spare moment.
- `cautious_request`: Could you bring me %s portions of %s? Hand them straight to me whenever you can, and watch yourself out on the dunes.
- `cautious_thanks`: Thank you. More than anything, I'm glad you made it back inside safe.
- `polite_greeting`: Hello, neighbor. It would be nice to hang out together for a while, if you don't mind.
- `polite_request`: Would you mind bringing me %s portions of %s? Hand them to me once you have them all. There's no rush.
- `polite_thanks`: Thank you for making the trip. Please stay and sit in the common room for a while if you'd like to rest.
- `watch_thanks`: Thank you for helping us deal with that trouble. It's a relief you were around.
- `watch_wait`: Let's make sure everyone is safe first. There's no need to go looking for a fight on our account.
- `away`: Refuge supplies can wait until we're back under the dunes. Right now, I'm glad to be traveling with you.
- `reverse_rite`: I don't mind helping you at all. Just… Stay… Still…

### Lush Cabin Residents (`cavern_resident`)

- `greeting`: Oh, hey there. Got a minute? There's something down here in the cabin I could use a hand with.
- `food_low`: The campfire reserve chest downstairs is running a little thin. Glowberries keep us going, though extra rations would really help out.
- `food_enough`: Between the vine fruit and the kitchen barrels, everyone has plenty to eat. Since you're part of the cabin, you can grab whatever you need.
- `food_plenty`: Our kitchen barrels are stocked with glowberries, smoked meat, and broth. Come down to the campfire pillows if you feel like eating together.
- `safe`: The cave looks peaceful right now. Nothing sneaking around the cave porch either.
- `danger`: Somebody near the lower porch ran into trouble! Let's make sure the cabin is clear before we relax.
- `remember`: I remember you pitching in around the cabin before. Good seeing you down here again.
- `requests`: I'm trying to gather a few supplies for my corner of the cabin. Could you bring some if you happen to have extras?
- `no_requests`: I don't need anything else for myself right now. Go put your feet up by the geode spring if you want a breather.
- `handled`: Another neighbor already brought those over, thanks anyway!
- `watch`: If anything hostile wanders near the lower porch, could you help chase it out? Let us know once everyone's safe.
- `request`: Could you bring me %s portions of %s? Pass them right to me once you have the whole batch.
- `choose_item`: So, what do you want to give me? Just hold it in your hands so I can see it. Take your time, no rush.
- `donate`: You brought %s? How much would you like to put into our reserve chest?
- `transfer`: Your home is set to %s right now. Thinking about moving into the cabin? Have a chat with the Caretaker up in the third-floor study.
- `thanks`: Thank you! That helps a ton. Grab a pillow down by the campfire and rest your legs when you want.
- `declined`: No problem at all. We'll figure something else out down here.
- `changed`: Hold on, we may need to check if that's actually the item I've requested.
- `meal`: I'll go wave the others down. Grab a gray pillow by the campfire downstairs.
- `gesture`: The resident chirps softly and gestures toward the upper stairs, though you can't make out their words yet.
- `seekchief`: (The Caretaker up in the third-floor east study can tell you what everyone needs. To talk with residents directly, you'll need a translator, telepathy, or a latex form.)
- `playful_greeting`: Hey, you made it down! Watch your step coming off those wooden ladders, and stick around for a minute if you're free!
- `playful_request`: Could you bring me %s %s? Hand them straight to me so nobody by the campfire snacks them first!
- `playful_thanks`: Awesome! You're the best! I'll save you the cleanest pillow out of reach of the mossy drips.
- `cautious_greeting`: Oh, hello there. Busy right now? Wanted to ask a small favor whenever you're free.
- `cautious_request`: Could you bring me %s %s? Pass them to me when you can, and stay out of dark side shafts.
- `cautious_thanks`: Thank you. Honestly, I'm mostly glad you got back under the cabin lights safely.
- `polite_greeting`: Hello, neighbor. Have a moment to spare? There's something I need to talk about.
- `polite_request`: Would you mind bringing %s %s when you pass through? Hand them right over whenever you have all of them. No rush at all.
- `polite_thanks`: Thank you for bringing those. Sit by the spring water or kitchen warmth anytime you need a rest.
- `watch_thanks`: Thank you for helping chase those mobs off. Everyone downstairs feels a lot easier now.
- `watch_wait`: Let's make sure everyone's safe first. No reason to go picking fights down deeper caves on our account.
- `away`: Our chores can wait until we get back to the cabin. Right now I'm just glad to be tagging along with you.
- `reverse_rite`: Caretaker upstairs can help you slip back into human hands whenever you want. Just hold still.

### Point Prometheus Residents (`supervisor_resident`)

- `greeting`: Hey, got a second? There's a small job around my post here if you feel like helping out.
- `food_low`: The shared chest near the kitchen is getting pretty thin on rations. Any cooked meals or extra meat you drop off will keep everyone going.
- `food_enough`: Kitchen stove and the shared chest next to it are holding steady for now. Grab a portion if your stomach starts growling.
- `food_plenty`: The kitchen chest is packed tight with hot dishes and rations right now. Come sit by the library hearth if you want to eat together.
- `safe`: Every corridor is quiet for now. Nothing scratching around outside the keypad fence either.
- `danger`: Someone spotted trouble near the courtyard or lower halls. Let's get the place cleared out before taking it easy.
- `remember`: I still remember you hauling supplies in out of the snow for us. Always glad to see you around the lab.
- `requests`: I could use a couple of things around this corner of the facility. Mind grabbing them if you pass by the storage shelves?
- `no_requests`: Got everything I need on my station for now. Go warm up by the library fireplace downstairs if you've got free time.
- `handled`: Looks like someone else already dropped those off, thanks anyway!
- `watch`: If anything hostile breaks through the snow gate outside, help push it back out before it hits the equipment. Just let me know once the hallways are clear.
- `request`: Could use %s %s when you pass through the kitchen later. Still got plenty of space over here if you want to rest.
- `choose_item`: Hold whatever you're sharing in your hand so I can take a look. Keep enough food for yourself first before crossing the snow outside.
- `donate`: Brought %s to add? How much would you like to leave in the shared kitchen chest?
- `transfer`: Your home marker is set to %s right now. Want to move in here? Talk to the Supervisor up on the second-floor reactor walkway.
- `thanks`: Thanks! Leaving these right where I can reach them saves me three trips downstairs in this cold. Grab a pillow by the library hearth downstairs whenever you need to thaw out.
- `declined`: No trouble at all. The heater vents keep things tolerable over on this side anyway. Look after your own supplies out on the plains first.
- `changed`: Hold on, we cannot conclude that. Are you still holding what I've asked for?
- `meal`: Sure thing, I'll head down once everybody else walks over. Pick a gray pillow by the downstairs campfire first.
- `gesture`: *The resident lets out a low puff in the chilly hall and points up the stairs toward the reactor walkway, though you can't make out their words yet.
- `seekchief`: (The Supervisor up on the second-floor reactor overlook knows everything the facility needs. To talk with residents directly, you'll need some help.)
- `playful_greeting`: Hey, you made it out of the snow! Finally warmed up a bit since stepping inside, huh? Always happy to chat for a minute.
- `playful_request`: Think you could drop off %s %s for me? Pass them straight to me before someone snacks them by the campfire!
- `playful_thanks`: Nice, you actually remembered! Wait till I tell Blue Dragon someone finally brought supplies without poking the AEC glass.
- `cautious_greeting`: Oh, hello there. Watch your step on the icy grating, and let me know if you're free for a quick errand.
- `cautious_request`: Could you spare %s %s? Bring them over when you can, and steer clear of the live laser beams upstairs.
- `cautious_thanks`: Thank you. Honestly, I'm mostly relieved you made it back past the keypad door before the frost kicked up.
- `polite_greeting`: Hello, neighbor. Mind if I trouble you for one small favor around this floor?
- `polite_request`: Would you mind bringing %s %s when you have a moment? No rush at all, whenever you're passing back by.
- `polite_thanks`: Thank you very much for bringing these. Feel free to thaw your hands by the library fireplace downstairs anytime.
- `watch_thanks`: Thanks for driving those threats away from the outer fence. Whole floor feels a whole lot calmer now.
- `watch_wait`: Let's make sure the gate and hallways are safe first. No sense chasing trouble deeper onto the snowy plains.
- `away`: Generator checks and broken skylights can wait until we get back to the lab. Let's focus on watching our footing out here first.
- `reverse_rite`: The Supervisor upstairs can shift you back to your original shape whenever you want. Just hold still for a second.

**Additional variants / contextual lines:**
- `ask.0`: If anything around the facility sounds useful, Supervisor keeps track of our spare rations and maintenance requests upstairs.
- `ask.1`:  Otherwise grab a pillow downstairs by the library hearth and stay warm.
- `need.0`: Could use %s %s when you pass through the kitchen later.
- `need.1`:  Still got plenty of empty room left over here if you want to rest.
- `quiet.0`: Heaters are humming smoothly, and nobody dropped anything heavy upstairs, so I call it a quiet shift.
- `quiet.1`:  Always nice having an extra friendly face step inside out of the cold.

### The Burrow Residents (`burrow_resident`)

- `away`: Supply tallies and kitchen stores can wait until we're back inside the burrow. Right now I'm just glad to have steady company out in the drifts.
- `cautious_greeting`: Oh—excuse me, you startled my ears. Is the wind kicking up hard outside, or did something bring you down to our hall?
- `cautious_request`: If it isn't any trouble out in the frost… could you spare %s %s? Please take your time and watch the ridge cliffs.
- `cautious_thanks`: Thank you kindly. Knowing the snow ridge is quiet and you're back safe takes a load off my mind.
- `changed`: Wait—we can't wrap that up quite yet. Check you're holding the right item and the kitchen chest still has free space.
- `choose_item`: Hold whatever supplies you're sharing in your hand so I can look. Make sure you keep enough warm food for your own trek across the taiga.
- `danger`: Wait—somebody heard something hostile up by the steps or pasture gate. Let's clear the entrance before anyone ducks back to read.
- `declined`: That's completely fine. Half of us prefer keeping things simple anyway.
- `donate`: You brought %s down from the surface? That'll go straight into the kitchen supply chest. How much are you adding?
- `food_enough`: The stoves are lit and the kitchen supply chest has enough for everyone right now. Help yourself to a plate if you live down here.
- `food_low`: The chest right inside the kitchen doorway is getting a bit light. Extra stew, baked potatoes, or sweet berries would keep everyone warm without heading out into the snow.
- `food_plenty`: The kitchen chest is full of food and smoked cuts, and the pond room smells nice and cool. It'd be nice to pull everyone out to the hearth cushions for a meal.
- `gesture`: The neighbor softly clears their throat in the cool hall and motions toward the kitchen stoves and upper stairs, though you can't make out their words yet.
- `greeting`: Oh—hello there. Need to check on burrow stores, or were you looking for a quiet errand by the kitchen?
- `handled`: Oh—someone already slipped those onto my shelf! Thanks for thinking of me anyway.
- `meal`: I'll tap quietly on the doors down the hall. Wait by the kitchen stoves—anyone not asleep behind the ice walls will wander over.
- `no_requests`: I've got everything I need tucked beside my cushion for now. Stay by the pond or library corner if you want a breather from the blizzard.
- `playful_greeting`: Hey—sneaking past the crate stacks without waking anybody? Come catch your breath by the warm vent, we're not allergic to good company!
- `playful_request`: Psst—could you smuggle %s %s down to me? Hand them straight here so Manul doesn't accuse me of raiding the pie counter early!
- `playful_thanks`: Ha! You're a lifesaver! I'll save you the cushiest pillow by the ice-cooled workshop vent later!
- `polite_greeting`: Good day, neighbor. Mind the meltwater near the lower steps. Let me know quietly if there is anything you'd like checked downstairs.
- `polite_request`: Whenever your travels allow, could I ask for %s %s? Please hand them directly when convenient; there is no hurry here.
- `polite_thanks`: My sincere thanks for carrying those down out of the cold. Do warm your hands by the kitchen stoves before heading back out.
- `remember`: I still remember you carrying food down through the snowdrift for us. Always glad to share a quiet corner of the burrow with you.
- `request`: Could you spare %s %s for my corner shelf? Hand them right to me whenever you're downstairs—no rush at all.
- `requests`: I was hoping to tuck away a little spare food for my room without emptying the main chest. Could you bring a bit next time you pass through?
- `reverse_rite`: Only the chiefs keep track of borrowed winter coats—ask either the Manul by the stoves or the Gray Fox upstairs.
- `safe`: All the lower rooms are still, and nothing's clattering outside the birch fence. Good weather for staying indoors.
- `seekchief`: (The Manul steward tends the iron stoves downstairs while the Gray Fox lookout watches the stairs above—either chief can speak for the burrow.)
- `thanks`: Thank you. I'll keep out of everyone's hair in my corner—pull up a cushion near the stove if you're cold.
- `transfer`: Your hearth is still registered with %s right now. If you're thinking of trading blizzards for quiet underground rooms, talk to one of the two chiefs.
- `watch`: Something hostile keeps pacing near the snow ridge outside our stairwell. Nobody down here enjoys noisy fights—could you chase it off outside?
- `watch_thanks`: So that rattling outside stopped? Phew—everyone downstairs can breathe easy now.
- `watch_wait`: Let's make sure nothing is creeping near the stairs first. Nobody here wants cold-weather surprises.

### The Shoal Residents (`shoal_resident`)

- `greeting`: Oh—hey there. Checking on the shoal stores, or looking for something to help with around the deck?
- `food_low`: The shared chest out on the storage deck is looking a bit light. Extra fish, dried kelp, or oranges from shore would stretch our meals cleanly.
- `food_enough`: The campfire pot's simmering and the shared chest has enough food for now. Help yourself if you're crew here.
- `food_plenty`: Our storage chest is stocked full of fish and dry greens right now! Would be great to call everyone over to the campfire stools.
- `safe`: Waves under the stilts are calm and nothing hostile's prowling near the piers. Good day for basking on dry planks.
- `danger`: Careful—something hostile has been splashing near the outer piers. Could you clear the deck edge before anyone goes below?
- `remember`: Still remember you hauling supplies out over the water for our crew. Glad to share the deck breeze with you anytime.
- `requests`: I wouldn't mind tucking a little extra snack away for my station. Mind tossing a bit my way next time you're by the deck?
- `no_requests`: I've got everything I need right beside my post for now. Rest by the awning or watch the sea from the dorm windows whenever you like.
- `handled`: Oh—somebody already handed those over! Thanks for checking in anyway.
- `watch`: Something hostile keeps circling the stilts beneath the house. Mind chasing it out past the piers so it leaves the deck quiet?
- `request`: Could you spare %s %s for my corner? Hand them straight to me whenever you swim past—no hurry.
- `choose_item`: Hold whatever supplies you're sharing in your hand so I can see. Keep enough food for your own trip back to shore.
- `donate`: Brought %s out from the coast? That'll go straight into the shared storage chest. How much are you adding?
- `transfer`: Your bunk is still listed back with %s right now. If you want to join our crew over the waves, talk to the Scavenger by the campfire.
- `thanks`: Thanks a bunch! Catch your breath under the white awning whenever the sun's high.
- `declined`: Fair enough. Hang onto your supplies out here on the water.
- `changed`: Wait—that didn't quite line up. Make sure you're holding the right item and our shared chest isn't full.
- `meal`: I'll call out to the folks around the deck and dorm. Wait by the campfire stools—anyone not sleeping will wander over.
- `gesture`: The aquatic resident softly clicks and motions toward the Scavenger by the campfire under the white awning—their speech is still hard to follow.
- `seekchief`: (The Scavenger by the campfire handles everything for the Shoal crew. You may need to speak to him to understand what they are saying…)
- `playful_greeting`: Hey! Don't track salt water past the doorframes—the workshop shark is counting scuffs!
- `playful_request`: Psst—could you smuggle %s %s over here? Just don't tell the Scavenger if it looks anything like dried snacks!
- `playful_thanks`: Ha! Legend! Next time the boss hauls up another chair with squeaky wheels, you get first dibs!
- `cautious_greeting`: Oh—hello! Didn't hear footsteps over the tide. Is the open sea quiet today, or did something follow you out here?
- `cautious_request`: If it isn't out of your way… could you spare %s %s? Please watch the swells on your way back.
- `cautious_thanks`: Thank you kindly. Knowing the water around the stilts is clear makes it much easier to sleep.
- `polite_greeting`: Good day! Mind the wet boards near the stair edges. Let me know if there's anything on deck I can help check for you.
- `polite_request`: Whenever your travels pass near the Shoal, might I ask for %s %s? Please hand them over whenever convenient; there is no rush at all.
- `polite_thanks`: My sincere thanks for carrying those out over the water. Do warm up beside the campfire before heading back out to sea.
- `watch_thanks`: So the trouble outside the piers is gone? Whew—the whole shoal can breathe easy again.
- `watch_wait`: Let's make sure nothing's circling beneath the stilts first. Nobody wants a brawl rocking the planks.
- `away`: Deck logs and supply crates can wait until we're back out at The Shoal. Right now I'm just glad to have a swimming partner along.
- `reverse_rite`: Only the Scavenger keeps track of borrowed forms—talk to him over by the campfire under the white awning.

---

# Part 4 — Additional Camps & Exploration Structures (Lore Fragments Only)

## 18. Beehive (Forest Natural Camp) (`beehive.nbt`)

### In-Structure Lore Fragments (`beehive.nbt`, 13 items)

#### 1. [Note] (`changed:note@[10, 13, 21]`)

> If you wanna 
>
> BEE like me, 
>
> then BEE my 
>
> guest :D

#### 2. [Note] (`changed:note@[10, 3, 16]`)

> Why is Sugar Maple BEEing so rude?
>
> I've BEEn trying to be friendly with him...

#### 3. [Note] (`changed:note@[10, 9, 7]`)

> I don't quite get you humans, these beds are the height of luxury! just sleep in these and let us throw that old one out already!

#### 4. [Note] (`changed:note@[11, 3, 9]`)

> FIX. THE. WINDOWS.
> It has been SIX MONTHS!
> The cardboard is going to MILDEW!
> This means YOU Sugar Maple!

#### 5. [Note] (`changed:note@[12, 8, 19]`)

> HIVE TO DOS:
> - Fix storage shed windows (SUGAR MAPLE THIS MEANS YOU)
> - Ask about disk repairs.
> - Restock on dyes.
> Signed, Nerium

#### 6. [Note] (`changed:note@[13, 15, 12]`)

> LOOKOUT POST ABOVE, BEE SURE TO STAY IN THE FENCED CANOPY IF YOU DON'T HAVE WINGS! WOULDN'T WANT YOU TO GO *SPLAT!*

#### 7. [Note] (`changed:note@[13, 8, 6]`)

> You know, you COULD *bee* just as mobile as us, it's just a pinprick and a bit of honey away...

#### 8. [Note] (`changed:note@[15, 8, 8]`)

> §mA notice for the Sleeper, please don't eat any honey that hasn't been given to you, if not rendered inert it could take your humanity.
>
> §r§f Oh come on already, don't boss them around! Please, disregard that dolt and bee our guest, sleeper!

#### 9. [Note] (`changed:note@[16, 8, 13]`)

> To Orchid:
> Your disk would still be(e) intact if you didn't leave it balancing on the railing. I refuse to be(e)lieve you're serious about this.
> - Nerium

#### 10. [Note] (`changed:note@[16, 9, 13]`)

> To Nerium:
>
> You better BEE sorry for breaking my favorite disk!

#### 11. [Note] (`changed:note@[17, 10, 7]`)

> Beeaker.
>
> Signed, Nerium

#### 12. [Note] (`changed:note@[20, 14, 13]`)

> Property of Nerium
> Project ideas:
> - Rose sculpture? Out of red dye. Need to postpone.
> - Honeycomb window patterns? Windows too small.
> - Wild bee apiary? Not sustainable. Locals keep goo-ifying the bees.

#### 13. [Note] (`changed:note@[9, 13, 20]`)

> Please Be(e)ware of loose syringes.
> SOMEONE dropped a box of them and we still have not found them all.
>
> Signed, Nerium

## 19. Birch Forest Watchtower (`forest_watchtower_birch.nbt`)

### In-Structure Lore Fragments (`forest_watchtower_birch.nbt`, 1 items)

#### 1. [Book] — "Sky & Earth Raise It No Monument" (by ParkaBird) [41 pages] (`minecraft:chiseled_bookshelf@[6, 16, 3]`)

**Page 1:**
> Two kilometers south of the mound, Old Zhou opened his door, stepped into the yard, and stretched. He took a scoop of grain and threw it onto the dirt.
>
> Six or seven chickens ran out from under the eaves and pecked at his feet.

**Page 2:**
> When the grain was gone, he did not go straight back inside. He stood in the middle of the yard and looked northeast.

**Page 3:**
> From his gate, the mound was only a low, flat line against the pale sky. A few wild jujube trees and thorn bushes grew on top. A narrow stream curved around its base and ran south.

**Page 4:**
> You could walk from the stream to the top in one breath and hardly feel the slope under your shoes.

**Page 5:**
> Old Zhou did not know if the mound had a name. He only looked at it for a moment every morning after feeding the chickens. Then he turned and went back indoors.

**Page 6:**
> Up on the mound, two crows were standing on a chest-high blue-grey stone. Beside it stood a second stone, slightly shorter, with its western face ground flat and completely bare.
>
> "That's Old Zhou," the old crow said.

**Page 7:**
> "The one with the persimmons?" the young crow asked. A small white patch marked his left wing.
>
> "Mm. He was drying seven yesterday. Gave me one."
>
> "Just one?"
>
> "He only had seven."

**Page 8:**
> The young crow watched the farmhouse door close. "He looked this way."

**Page 9:**
> "He looks this way every morning," the old crow said. "One look at the mountain, and his mind sits easy."
>
> "There's no mountain here."

**Page 10:**
> The old crow looked down at the stone beneath his claws. He pecked it once.
>
> "Hard," he said.
>
> "Of course it's hard."
>
> "Read what's on it."

**Page 11:**
> The young crow leaned his head close to the blue-grey face. The stone was covered in old characters. Some strokes were worn wide and shallow by the rain; others were narrow and deep, cut straight down the middle of the old ones.

**Page 12:**
> "'Jungu,'" the young crow read slowly, "'was once a famous mountain of old Ni. Its summit bore a crag of limestone, with walls sheer for forty zhang. From foot to peak, the whole mountain stood two hundred and sixty-two zhang.'"

**Page 13:**
> The old crow flapped his wings, rose into the air, circled once above the jujube bushes, and landed again.
>
> "I just flew over the top," he said. "It isn't high. The stone is wrong."

**Page 14:**
> "There's more further down," the young crow said.
>
> He hopped to a lower ledge of the stone and kept reading.

**Page 15:**
> The inscription said the rock at the top was limestone from an ancient sea, still holding the shells of tiny sea creatures.

**Page 16:**
> Because the flat cap of rock sat straight on the summit, like a gentleman wearing a square cap and facing south over the plain, people had named it Jungu, the Gentleman's Crag.

**Page 17:**
> Later, the landmasses parted by the sea pressed together into one. The earth buckled and pushed the mountain up. Wind and rain wore at the rock, but the ground rose faster than the weather could strip it away.

**Page 18:**
> Year after year, the limestone cap climbed past the clouds.
>
> "'At its greatest height,'" the young crow read, "'from foot to peak, it measured two thousand six hundred and twenty zhang.'"

**Page 19:**
> The old crow said nothing. He pushed off the stone and flew straight up as hard as he could, until his wings ached, then dropped back down.
>
> "How high did I just fly?" he asked.
>
> "Less than one zhang."

**Page 20:**
> Neither bird spoke. Below the mound, the stream ran over the gravel with a faint, steady sound, like someone talking too low to be heard.

**Page 21:**
> The old crow looked at the dirt under the thorn scrub and tried to stretch it in his mind into a cliff two thousand six hundred zhang high. He could not do it.
>
> The young crow read the rest.

**Page 22:**
> After a long age, the single landmass split and drew apart. The upward push stopped. Nothing held the mountain up anymore. Wind, rain, and frost went on working at the stone.

**Page 23:**
> First the limestone cap broke and fell block by block. The sheer walls slumped into slopes.

**Page 24:**
> Two thousand six hundred and twenty zhang wore down to two hundred, then a hundred, then ten, until the mountain sat all the way back down into the earth.

**Page 25:**
> Only two pieces of the summit limestone remained, resting on a mound you could climb in one breath.

**Page 26:**
> "Look at the bottom lines," the young crow said, tapping the stone with his beak. "These cuts aren't from the same time. New ones sit inside the old ones, and there are even older marks underneath."

**Page 27:**
> The old crow bent his head to look. The grooves lay one inside another, like the rings of a tree. Every great while, as the mountain shrank and the writing faded, someone had walked up the slope and carved the strokes deep again.

**Page 28:**
> "Who did it?" the old crow asked.
>
> "The stone doesn't say."
>
> "Why keep recutting it if the mountain is gone?"
>
> The young crow did not know.

**Page 29:**
> "My guess," the old crow said after a while, "is that they couldn't bear to let everyone forget how high it used to be."

**Page 30:**
> The sun came up over the horizon. Its light hit the eastern jujube tree first, turning a few small fruits bright red.
>
> The old crow flew over, plucked one, and carried it back in his beak.

**Page 31:**
> "Is it sweet?" the young crow asked.
>
> "Sour," the old crow said. "Terribly sour."
>
> "Then why bring it back?"
>
> "It's red."

**Page 32:**
> He pushed the jujube into a small hollow at the foot of the stone. Inside the hollow already lay a glass marble, half a copper coin, and a grey feather.

**Page 33:**
> "It's full," the young crow said.
>
> "I'll clear it out next time."
>
> "You say that every time."

**Page 34:**
> The old crow looked over at the shorter western stone. Its flat face was completely smooth.

**Page 35:**
> Long ago, when the mountain still reached the clouds, a man had climbed to the top, sat for half a day, ground that face flat, and carved a few words of his own before going back down.

**Page 36:**
> No one ever came back to recut his lines. The wind wore the strokes away, and then wore away the fact that anything had ever been written there at all.

**Page 37:**
> "Did that one ever have writing?" the old crow asked.
>
> "Can't tell," the young crow said. "It's smooth now."

**Page 38:**
> Farther down in the valley, another figure had climbed onto a roof and was laying tiles. Chickens scratched in Old Zhou's yard.
>
> Not many people lived in this stretch of country, and each had their own small things to mind.

**Page 39:**
> "It's good," the young crow said.
>
> "What's good?"
>
> "Just this. It's good."
>
> "Mm," the old crow said. "Go?"
>
> "Go."

**Page 40:**
> One behind the other, they lifted off the stone, glided low over the briars, and dropped into the half-dry grass below. Two short calls sounded and then stopped, one old, one younger.

**Page 41:**
> On top of the mound, the two stones stood empty in the sun, one covered in words and one blank.
>
> The red jujube sat in the hollow at their feet, and the stream kept running south.

## 20. Red Lab Tower (`red_lab_tower.nbt`)

### In-Structure Lore Fragments (`red_lab_tower.nbt`, 5 items)

#### 1. [Clipboard] (`changed:clipboard@[24, 34, 30]`)

> CRISSCROSS // MAINTENANCE MEMO
>
> Technology: The backup generator on this floor is running on sheer stubbornness.
> Humanity: Be nice to it! It's trying its best!

#### 2. [Clipboard] (`changed:clipboard@[26, 2, 22]`)

> Entry:

#### 3. [Note] (`changed:note@[15, 41, 10]`)

> Today's password is the number of floors of this tower, four times.

#### 4. [Note] (`changed:note@[28, 18, 7]`)

> Whoever keeps hiding snacks in the air ducts: the wolf pups found your stash three days ago.

#### 5. [Note] (`changed:note@[9, 2, 13]`)

> Top room password is 3579... Go inside at your own risk...

## 21. Water Tower (`water_tower_changed.nbt`)

### In-Structure Lore Fragments (`water_tower_changed.nbt`, 15 items)

#### 1. [Book] — ""Boss" Latex" (by Oroshiagito) [6 pages] (`minecraft:chiseled_bookshelf@[38, 16, 16]`)

**Page 1:**
> Latex beings are known for peculiar physical capabilities that far surpass baseline humans.

**Page 2:**
> Some have keen senses or tremendous leaping power, while others can glide, breathe underwater, or maintain a centaur-like physique.

**Page 3:**
> However, certain aquatic individuals possess such overwhelming presence and coordination that our staff nicknamed them "Bosses" among their kin.

**Page 4:**
> The Latex Tiger Shark is a prime example.
>
> Alongside immense strength and swimming speed, it can project a rallying call to summon smaller Latex Sharks to help corner a human guest...

**Page 5:**
> Further study is needed on how this coordination works.
>
> Maintaining that much active mass clearly burns tremendous energy. Is that why they are so eager to host with a stable human frame?

**Page 6:**
> We haven't convinced a Tiger Shark to sit still for an interview yet, but the question remains...
>
> Could an alliance with these aquatic leaders help us navigate the deep seas?

#### 2. [Book] — "Homogeneity" (by Oroshiagito) [5 pages] (`minecraft:chiseled_bookshelf@[28, 16, 11]`)

**Page 1:**
> Homogeneity Research:
>
> Many White Latex entities possess a unique physical trait that we simply call "Homogeneity."

**Page 2:**
> There are two peculiar aspects of this ability to keep in mind.
>
> First, they can sense surface vibrations from anyone walking across White Latex blocks or large puddles.

**Page 3:**
> Second, they can seamlessly melt and "swim" through White Latex pools. Half of our maintenance crew got playfully ambushed and pulled into their collective nap-pile during routine pipe checks.

**Page 4:**
> It took a lot of work to 'pull' our transformed colleagues back out.

**Page 5:**
> Their smooth, eyeless faces make long-range sight poor away from their own resin network. Once outside their territory, however, they can grow eyes to see their surroundings.

#### 3. [Compact Disc] (`entity:minecraft:item_frame`)

> # Report No. 2386-S
> **Subject:** Aquatic Lineage Behavior (*Latex Shark*)
>
> Latex Sharks may look relaxed while floating in the tanks, but deep-water swimming burns massive amounts of energy. Because a baseline human body offers rare **metabolic stability**, an unannounced human swimmer triggers their immediate instinct to pounce and transfur on contact.
>
> Unless you are ready to spend the afternoon with fins and gills, it is strongly advised to keep a safe distance—ideally with a thick glass wall in between.

#### 4. [Compact Disc] (`entity:minecraft:item_frame`)

> # TOP SECRET // Marine Adaptation Log
>
> Upon recent discovery, we found that colloidal lineages are far more adaptable to extreme environments than previously thought. While the **Dark Latex** remain strictly terrestrial and aerial, several other surface variants have developed siren-like tails and fins, trading the forests for the open seas.
>
> Just how many new shapes will this young world invent as it grows?

#### 5. [Compact Disc] (`entity:minecraft:item_frame`)

> # Research No. 4587-F
> **Subject:** Dual-Morphology "Fusions"
>
> Colloidal beings do not merely adopt single animal silhouettes. Recent observations confirm that when two distinct strains—or two close companions—merge their matrices, they can stabilize into a combined hybrid form exhibiting traits of two species at once.
>
> We have decided to call these rare individuals **"Fusions."** One such resident is currently resting in the adjacent containment bay...

#### 6. [Compact Disc] (`entity:minecraft:item_frame`)

> ### Log Fragment // Sector Security
>
> We knew the cure would change everything, and yet nobody expected the facility to empty out so quickly once everyone realized they didn't need desks anymore...
>
> For anyone else still checking the vaults, the first part of the code is **1029**...
>
> Perhaps you can find the rest of the code somewhere else in the sector.

#### 7. [Compact Disc] (`entity:minecraft:item_frame`)

> # Project No. 125690
>
> ### Stasis Conversion Summary
> Inducing colloidal transformation via stasis chambers is entirely viable. However, early observers mistook the aftermath for amnesia or a "loss of consciousness" because newly converted subjects struggle to articulate clear speech through their unfamiliar vocal structures, often slipping into animal vocalizations out of frustration.
>
> Further testing confirmed their memories and personalities remain **100% intact**—they simply need time to adapt to their new muzzles and vocal cords.

#### 8. [Compact Disc (Loot Chest)] — "Swordfish Research" (`loot_table:changed_synergy:chests/swordfish_research`)

> # TOP SECRET // Swordfish Research
>
> ### Morphological Overview
> Recent deep-basin surveys have documented a specialized pelagic variant we have designated the **"Latex Swordfish."**
>
> * **Hydrodynamic Rostrum:** By hardening the colloidal matrix along its extended upper bill, the Latex Swordfish slashes water drag to near zero, propelling itself through flooded corridors at breathtaking speeds.
> * **Facility Hazard Note:** While graceful in open water, they have a terrible habit of forgetting how long their noses are on dry land. Maintenance has already replaced four dented elevator doors and six punctured drywall panels this month alone.

#### 9. [Clipboard] (`changed:clipboard@[39, 6, 51]`)

> We found this strange specimen in an underwater temple... Being near it makes our minds hum with distant thoughts, and everyone in the lab has been Raid-the-Pantry hungry all week...

#### 10. [Clipboard] (`changed:clipboard@[4, 28, 16]`)

> Today's Entry:
>
> ___________
> ___________
> ___________
> ___________

#### 11. [Note] (`changed:note@[2, 28, 18]`)

> Today's password?
>
> It's 9999!!!
>
> I'm a genius!!!

#### 12. [Note] (`changed:note@[42, 6, 46]`)

> I'll leave this here just in case someone is luckier than me...
>
> Second part of the code is 3590.

#### 13. [Note] (`changed:note@[62, 17, 31]`)

> To open this door, use today's password... And no, it's not 9999...
>
> Joke's getting old...

#### 14. [Note] (`changed:note@[66, 16, 51]`)

> Today's pass?
>
> 9999? Nah, it's 125690.
>
> Someone made a punny joke upstairs...

#### 15. [Named Paper] — ""Pass is 23546798"" (`minecraft:chest@[50, 5, 11]`)

> "Pass is 23546798"

## 22. White Lab Tower (`white_lab_tower.nbt`)

### In-Structure Lore Fragments (`white_lab_tower.nbt`, 7 items)

#### 1. [Clipboard] (`changed:clipboard@[15, 2, 11]`)

> Entry:

#### 2. [Clipboard] (`changed:clipboard@[30, 25, 15]`)

> Study No. 342G
>
> The latex are evolving. We saw them mimicking plants, but they are now mimicking... YouTubers...?

#### 3. [Clipboard] (`changed:clipboard@[8, 13, 8]`)

> Housekeeping Note:
>
> If a White Latex puddle is blocking the hallway, just ask politely. Stepping on them starts a three-hour gossip.

#### 4. [Note] (`changed:note@[13, 2, 23]`)

> Watch your step... Not everything is what it seems...

#### 5. [Note] (`changed:note@[17, 22, 9]`)

> They say there is a hidden room in this floor... Password is 9812

#### 6. [Note] (`changed:note@[18, 23, 16]`)

> I saw her!!! She used 1989 in the hidden keypad... What keypad? Duh! Just check the stairs...

#### 7. [Note] (`changed:note@[5, 23, 18]`)

> Today's pass is 3579.
>
> DO NOT LEAVE THE DOOR OPEN.

---

# Part 5 — Story Clues & Residual Keys

## 23. Story Clues, Shared Prompts & Unreferenced Variants

### Story Clues (`data/changed_synergy/story_clues/*.json`)

- `az_gas_warning` — keywords: `Gas Leak Status: UNSAFE`, `HAZARD DETECTED -DO NOT CROSS-`
- `az_mask_note` — keywords: `Dark Latex Mask:`
- `az_mike_log` — keywords: `Record No. 12-617-26`, `SUBJECT: Strikin' Gold!`
- `az_x112_disc` — keywords: `TEST SUBJECT: X-112`

### Shared NPC UI Prompts, Quest Defaults & Unreferenced `npc.changed_synergy.*` Keys

- `npc.changed_synergy.area_zero_x112.failed`: X-112: Hang on. Let's try that again in a moment.
- `npc.changed_synergy.area_zero_x112.locked`: The containment room is locked. Try the keypad outside.
- `npc.changed_synergy.area_zero_x112.release`: X-112: That was fun! I'm heading back to my den. You know the way now!
- `npc.changed_synergy.busy`: They're talking with someone. Give them a moment.
- `npc.changed_synergy.canopy_chief.name`: Weaver
- `npc.changed_synergy.changed`: Things have changed. Please check your choice again.
- `npc.changed_synergy.choice.leave`: Leave
- `npc.changed_synergy.choose_hint`: ↑↓ Choose   Enter Select   Esc Leave
- `npc.changed_synergy.continue_hint`: Click / Enter: continue   Esc: leave
- `npc.changed_synergy.dialogue`: Conversation
- `npc.changed_synergy.hyena_chief.name`: Matriarch
- `npc.changed_synergy.inverted_crib_resident.action_unavailable`: Warped Hermit lunges, then scoffs—looks like he can't grab you right now.
- `npc.changed_synergy.inverted_crib_resident.forced_suit.0.0`: Too late! Hold on tight, partner!
- `npc.changed_synergy.inverted_crib_resident.punitive_takeover.0.0`: Look all you want now! I'll keep you there for a while.
- `npc.changed_synergy.inverted_crib_resident.release`: Warped Hermit: Hah! Not bad out there, partner—alright, hopping off!
- `npc.changed_synergy.lab_researcher.name`: Researcher
- `npc.changed_synergy.manul_chief.name`: Manul Chief
- `npc.changed_synergy.observatory_chief.name`: Archivist
- `npc.changed_synergy.quest.choice.complete`: [Complete] %s
- `npc.changed_synergy.quest.choice.offer`: [Quest] %s
- `npc.changed_synergy.quest.choice.progress`: [In Progress] %s
- `npc.changed_synergy.quest.default.accept`: Accept task
- `npc.changed_synergy.quest.default.accepted`: Thank you. Let me know once it's done.
- `npc.changed_synergy.quest.default.back`: Back
- `npc.changed_synergy.quest.default.complete`: Complete task
- `npc.changed_synergy.quest.default.completed`: Thank you for helping out. Here is your reward.
- `npc.changed_synergy.quest.default.in_progress`: You're still working on that task. Come back when you're ready.
- `npc.changed_synergy.quest.default.offer`: I could use your help with something.
- `npc.changed_synergy.shoal_chief.name`: The Scavenger
- `npc.changed_synergy.standing`: Local trust %s
- `npc.changed_synergy.stiger_tailor.name`: Tailor
- `npc.changed_synergy.stiger_tailor.route_c.choice.donate_hc`: I would like to donate myself to your next project.
- `npc.changed_synergy.stiger_tailor.route_c.choice.donate_normal`: I would like to donate myself to your next project.

