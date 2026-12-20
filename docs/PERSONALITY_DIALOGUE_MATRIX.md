# Personality Dialogue Matrix

English reference of all personality-differentiated latex dialogue lines in Changed: Synergy, grouped by category (`NpcDialogue.PersonalityContext`).
General requirements: `changedSynergyPersonalitySystem` and `changedSynergyNpcDialogue` enabled; speaker is not a juvenile (except forced `safety_*`), not in `SILENT_HUNTERS`, and not a Story NPC; listener understands latex speech.
Traits: `curious`, `cautious`, `protective`, `show_off`, `calm`, `competitive`, `playful` (excludes `polite`), `sensitive`, `polite` (excludes `playful`).
Key pattern: `dialogue.changed_synergy.personality.<trait>.<category>.<0|1>`. See [MECHANICS_DIALOGUE_AND_UI_CATALOG.md](MECHANICS_DIALOGUE_AND_UI_CATALOG.md) for non-personality mechanics dialogue and UI text.

## 1. hunt — Pursuing, Alerting, and Reacquiring

Trigger: Hostile or chasing latex spots a transfurred rival (`SPOTTED`), receives an ally/hive alert (`ALERT`), or reacquires a target (`REACQUIRED`). Skips untransfurred humans (`HumanIntent` lines run instead). Override chance: 68% (`personalityDialogueChance`).

`curious` (0): I want to see where you are running away to\
`curious` (1): Keep running. I want to see how you try to escape me.\
`cautious` (0): Hands up. Keep your hands where I can see them.\
`cautious` (1): I won't run straight in. Don't try anything clever.\
`protective` (0): Stop there. Don't get the others into trouble.\
`protective` (1): You'll have to try harder to get past me.\
`show_off` (0): Watch me closely. I know many ways of catching you.\
`show_off` (1): Come on, run faster. Don't let me catch up to you as soon as I start running.\
`calm` (0): Take your time. I don't need to hurry.\
`calm` (1): You don't have to panic. I'll keep up.\
`competitive` (0): Come on, let's see who loses this hunt.\
`competitive` (1): Go all out. I hate to win easily.\
`playful` (0): Run. I was looking for something to chase.\
`playful` (1): Run all around the place. Don't make the chase stale.\
`sensitive` (0): Don't turn out of nowhere. I can hear your every step.\
`sensitive` (1): Slow down. You're making a lot of noise.\
`polite` (0): I asked for you to stop. I will have to chase you now.\
`polite` (1): Stop there and we can still talk it out.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 2. search — Losing Sight and Giving Up

Trigger: Pursuing latex loses line of sight past the grace timer (`LOST`) or ends its search (`GIVE_UP`). Override chance: 68%.

`curious` (0): You were around here. Let me think... where are you hiding?\
`curious` (1): Nothing over there. Let me try another direction.\
`cautious` (0): Lost the trail. I'll check close by...\
`cautious` (1): Something is wrong. Are you waiting for me?\
`protective` (0): I won't risk the safety of the pack just to chase you.\
`protective` (1): You better keep away from them.\
`show_off` (0): Enjoy your head start. I'll be able to find you in no time.\
`show_off` (1): A half-decent hiding place won't stop me from finding you.\
`calm` (0): They hid? They will move if I don't.\
`calm` (1): I'll slow down and listen for them. Going too fast will only scare them.\
`competitive` (0): You didn't win just because I lost track of you.\
`competitive` (1): One step ahead of me? I will change that.\
`playful` (0): Nice hiding place. You almost got me.\
`playful` (1): Make yourself known. This chase is way too quiet.\
`sensitive` (0): This silence is odd. You must still be nearby.\
`sensitive` (1): I heard movement over there.\
`polite` (0): Don't make me search everywhere. Please come out.\
`polite` (1): I still need an answer from you. Stop hiding.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 3. social — First Encounters and Casual Sightings

Trigger: Latex meets a player within 14 blocks (`MEET_ALLY`, `MEET_SPECIES`, `MEET_CATEGORY`, `MEET_FRIENDLY`, `FORMER_BOND_WELCOME`, `FORMER_RESPECT_WELCOME`, `FRIEND_RESPECT_WELCOME`, `MEET_OUTSIDER`) when `remembersFondly == false`. Skips peaceful white/dark rivalry (`competition.*`) and Native Origin lines (`native.*`). Override chance: 68%.

`curious` (0): I haven't met anyone like you ever. Let me get a better look at you...\
`curious` (1): Wait. You're quite interesting.\
`cautious` (0): Stay right there. Let me get a clear look before you approach.\
`cautious` (1): Don't run at me like that. Let me get used to you.\
`protective` (0): Move gently. Don't startle the others around us.\
`protective` (1): Behave yourself and I won't bring trouble.\
`show_off` (0): Good timing. I'm about to show off my tricks, that means I could use an audience.\
`show_off` (1): Take another look. I'm looking stylish today.\
`calm` (0): If you come in peace, you can stay here.\
`calm` (1): You don't have to be nervous. We will leave you in peace.\
`competitive` (0): You look strong. We should test our strength sometime.\
`competitive` (1): You move fast. I wonder just how fast...\
`playful` (0): You look interesting. That's good.\
`playful` (1): Since you're here, come run around with me.\
`sensitive` (0): Wait a second. I'm not used to your movements.\
`sensitive` (1): You're much louder than you think you are.\
`polite` (0): I'll stay here. You can choose to come closer if you want.\
`polite` (1): Let's greet each other so neither of us gets startled.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 4. familiar — Familiar Greetings and Close Chat

Trigger: Player chooses Talk on the social wheel (`SOCIAL_TALK`, `SOCIAL_TALK_CLOSE`), or meets a latex that remembers the player fondly (`remembersFondly == true`). Override chance: 68%.

`curious` (0): You're back. I never asked you all my questions.\
`curious` (1): I remember you. What have you seen out there?\
`cautious` (0): It's you. I know who's coming this time.\
`cautious` (1): I remember your face. You can come closer, slowly.\
`protective` (0): It's you. Stay close, the others know you by now.\
`protective` (1): Good, you're back. You're safe with us.\
`show_off` (0): You returned to see me? You got taste.\
`show_off` (1): What a perfect timing. Want to see the new thing I learned?\
`calm` (0): I remember you. Stay for a while if you like.\
`calm` (1): There you are. You seem more at ease than last time I saw you.\
`competitive` (0): Another challenge? I still recall the last one.\
`competitive` (1): Great timing. I wanted to challenge you again.\
`playful` (0): You came by. I could use the company.\
`playful` (1): We meet again. Don't leave so quickly again.\
`sensitive` (0): I know those footsteps. Glad to see you again.\
`sensitive` (1): I know you. You don't startle me anymore.\
`polite` (0): I remember you. It's safe to come closer.\
`polite` (1): We meet again. No need for another test, I know you by now.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 5. play — Playful Interaction

Trigger: Player chooses Play on the social wheel (`SOCIAL_PLAY`) for a non-chase, non-hug play response. Override chance: 68%.

`curious` (0): Let's try something different. You go first and I'll copy you.\
`curious` (1): I saw something moving over there. Want to see what it was?\
`cautious` (0): We can play, don't jump at me out of nowhere.\
`cautious` (1): Let's stay close together. I don't want to lose track of you.\
`protective` (0): Don't go too far. I'll keep an eye out while we play.\
`protective` (1): Sure, just stay where I can reach you.\
`show_off` (0): Watch closely. I'll only do this once.\
`show_off` (1): I could use an audience. You picked a good time.\
`calm` (0): You can go as fast as you like. A slower game works too.\
`calm` (1): We could stay here a while and watch what's going on.\
`competitive` (0): If you challenge me, be serious. I won't go easy on you.\
`competitive` (1): Choose where we race to. Don't make excuses when you lose.\
`playful` (0): You finally want to play? Come catch me.\
`playful` (1): I have a game in mind we could play. Don't ask. Just follow what I'm doing.\
`sensitive` (0): Easy. I don't like sudden movements.\
`sensitive` (1): Sure. Just tell me which way we're running.\
`polite` (0): Sure. What would you like to play?\
`polite` (1): We can play for a while. Just tell me when you're getting tired.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 6. pat_received — Being Patted and Relationship Progress

Trigger: Player pats the latex (`PAT_*`, `SOCIAL_PAT`), responds politely (`POLITE_RESPONSE`), or advances a relationship tier (`RELATIONSHIP_PROGRESS`). Skips Native Origin pat lines (`native.pat.*`). Override chance: 68%.

`curious` (0): Oh? I'm not sure how to feel about that.\
`curious` (1): So that's your way of greeting someone?\
`cautious` (0): Gentle. I'm not quite comfortable with this yet.\
`cautious` (1): You may continue, just don't press without a warning.\
`protective` (0): Alright, I'm here. Tell me if anything brings trouble.\
`protective` (1): Don't worry about the area. I'm keeping watch.\
`show_off` (0): Watch it, you'll spoil the pose I worked on passionately.\
`show_off` (1): Finally, you noticed me.\
`calm` (0): Hm, that feels nice.\
`calm` (1): You don't have to stop. It doesn't bother me.\
`competitive` (0): Not a bad pat. Let me show you my technique.\
`competitive` (1): That one earns you a point.\
`playful` (0): That was a good one. Won't say no to another.\
`playful` (1): You found a good spot. well done.\
`sensitive` (0): Gentle. Even a light touch may make me jump.\
`sensitive` (1): Go slowly and don't pull your hand away too fast.\
`polite` (0): Thanks. That was nice.\
`polite` (1): That's nice. We can chill out.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 7. pat_given — Latex Patting the Player Back

Trigger: Friendly, familiar, bonded, or polite latex reaches out to pat the player (`PAT_PLAYER_*`). Override chance: 68%.

`curious` (0): Don't jump. I just want to see your reaction.\
`curious` (1): Well, that wasn't the reaction I expected.\
`cautious` (0): Don't jump. I'll only touch you softly.\
`cautious` (1): Step away if you dislike it. I won't keep reaching out to you.\
`protective` (0): Hold still. Let me see if you're hurt.\
`protective` (1): There, you're fine. Stay with me.\
`show_off` (0): See? I can do this as well.\
`show_off` (1): Let me try. My technique is better than you think.\
`calm` (0): Stay calm. I'm only saying hi.\
`calm` (1): Don't tense up. I won't press much.\
`competitive` (0): Your turn. See if you can beat my pats.\
`competitive` (1): Don't dodge. I'm showing you how it's done.\
`playful` (0): Don't tense up. It's just a little pat.\
`playful` (1): Caught you off-guard, didn't I?\
`sensitive` (0): You seemed tense. Does that help?\
`sensitive` (1): I'll only touch you once. I hope you don't get startled.\
`polite` (0): Stay a second. I'll only touch you gently.\
`polite` (1): I will be soft. You don't need to dodge.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 8. hurt — Hit by Player (Confused or Warning)

Trigger: Friendly or neutral latex is hit by the player before turning fully hostile (`HIT_CONFUSED`, `HIT_WARNING`). Override chance: 68%.

`curious` (0): What did you hit me for?\
`curious` (1): Was that on accident, or did you do it purposefully?\
`cautious` (0): Back off. I have to be aware of you now.\
`cautious` (1): Do that again and I won't let it slide.\
`protective` (0): Don't make me fight in front of my companions.\
`protective` (1): Fight me if you must. Just keep the others out of it.\
`show_off` (0): That's all you got? I expected more.\
`show_off` (1): You don't have to hit me like that to get my attention.\
`calm` (0): Please stop. This doesn't have to end in a fight.\
`calm` (1): I'll put this behind us if you stop now.\
`competitive` (0): If you want to fight, do it honestly.\
`competitive` (1): Do that again and I'll retaliate. Don't complain afterward.\
`playful` (0): Hey, that's no fun.\
`playful` (1): Easy. I never said I wanted a fight.\
`sensitive` (0): That hurt me more than you think.\
`sensitive` (1): Don't hit me without a warning. I remember things like that.\
`polite` (0): I just wanted to say hello. Why did you hit me?\
`polite` (1): Stop. If that was by mistake, I can forgive you.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 9. truce_betrayal — Truce Betrayal

Trigger: Player attacks the latex during an active pat truce or friendly grace period (`BETRAYED`). Override chance: 68%.

`curious` (0): The touch was only meant to make me relax? I understand.\
`curious` (1): I figured you stopped. I got that wrong.\
`cautious` (0): I shouldn't have relaxed so soon. Keep away.\
`cautious` (1): I knew something was off. You won't be getting a second chance.\
`protective` (0): You used a cheap shot to get a free hit. Stay away from my companions.\
`protective` (1): Fight me if you must. Don't use that trick to fool the others.\
`show_off` (0): That trick won't work on me again.\
`show_off` (1): Fine, you got your hit. I won't make it that easy next time you try.\
`calm` (0): I offered to stop this. You were the one who continued.\
`calm` (1): I was going to let this slide. That has changed.\
`competitive` (0): If you want to brawl, start it properly. Why are you pretending to stop?\
`competitive` (1): You got a cheap shot on me. I'll show you what I've got, then.\
`playful` (0): I thought you were trying to mend wounds. That's not fun.\
`playful` (1): You covered up a hit with a pat? Now you made me angry.\
`sensitive` (0): You made me relax, then hit me. Don't touch me again.\
`sensitive` (1): I recall. You went for a pat, then punched me.\
`polite` (0): You accepted my friendliness, then used that to hit me. I'll remember that.\
`polite` (1): If you seek a fight, make it clear. Don't hide it behind kindness.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 10. pat_refused — Refusing Another Pat

Trigger: Previously betrayed or angered latex rejects a repeat pat attempt (`PAT_TRUCE_REFUSED`). Override chance: 68%.

`curious` (0): Again? No thank you. I already tried trusting you before.\
`curious` (1): I won't fall for that twice. Move your hand off me.\
`cautious` (0): Keep your hands off me. I don't repeat my mistakes.\
`cautious` (1): Stop there. I trusted you before. That was enough for you to use against me.\
`protective` (0): Stay away from the pack. Reaching out now only puts our guard up.\
`protective` (1): I won't risk the safety of my companions again.\
`show_off` (0): This trick again? Against me? Please.\
`show_off` (1): You caught me off guard last time. I'm ready for you now.\
`calm` (0): I won't just forget what happened all because of one touch. Step back.\
`calm` (1): Don't try to pat me. I no longer trust your intent with it.\
`competitive` (0): Stop doing that, we are facing off.\
`competitive` (1): Don't try to pause the battle. Put your hand away.\
`playful` (0): No. I won't play that game with you again.\
`playful` (1): Don't act all nice now. I remember that followed last time you did that.\
`sensitive` (0): Don't reach out to me. I flinch when you touch me now.\
`sensitive` (1): Move your hand off me. I remember how you betrayed my trust.\
`polite` (0): No. I know you will pretend to show kindness again.\
`polite` (1): Please step back. I made myself clear last time.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 11. release — Unsuiting and Release

Trigger: Bonded companion releases or restores the player from a suit/hold (`BOND_REVERSE_HOLD`, `BOND_REVERSE_COMPLETE`). (`NEGOTIATION_*` cues bypass personality override.) Override chance: 68%.

`curious` (0): Hold still. I want to see the latex leaving you.\
`curious` (1): I'm not familiar with doing this. Come closer and keep still.\
`cautious` (0): Don't move suddenly. Let me hold you firmly, then I'll draw the latex back.\
`cautious` (1): Stand still. I don't want to hurt you.\
`protective` (0): Come here. I'll hold you steady so you don't stumble when you change back.\
`protective` (1): Come closer. I'll get a firm grasp on you before I draw the latex back.\
`show_off` (0): Watch me. I promise to have you come back exactly as you were before.\
`show_off` (1): Piece of cake. Come here and I'll have you changed back in no time.\
`calm` (0): Don't rush it. Come closer and breathe steadily.\
`calm` (1): Stay calm. I'll draw the latex back carefully.\
`competitive` (0): I concede this time. Come here. I'll draw back every bit of my latex.\
`competitive` (1): Fine, you convinced me this time. Hold steady.\
`playful` (0): Deal. One last hug, then I'll let you go.\
`playful` (1): Don't run away. Come here. This won't take long.\
`sensitive` (0): I'm sorry, you didn't want this. Come closer. I'll be gentle.\
`sensitive` (1): It's fine. I get it. Once you're ready, I'll let you go.\
`polite` (0): We have settled on that. Please come closer and I'll release you.\
`polite` (1): Alright. I respect your decision. Please hold still for a moment.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 12. safety_hold_ready — Emergency Suit Hold — Safe to Ask for Release

Trigger: After an emergency protective suit, the danger has passed and the owner has recovered, but a high-worry bonded companion still wants confirmation (`BOND_SAFETY_HOLD_READY`, `requiredReleaseRequests > 1`). Active for `cautious`, `protective`, and `sensitive`. Override chance: 100% (`triggerPersonality`).

`cautious` (0): You have recovered, but I don't want to risk letting you go yet.\
`cautious` (1): It looks quiet outside. I need to know that you won't run into danger again.\
`protective` (0): You only just recovered. I won't put you back in harm's way just yet.\
`protective` (1): You are safe in here. I'll decide when it's safe enough to let you out.\
`sensitive` (0): You calmed down, but I'm still shaky. Please stay with me a little longer.\
`sensitive` (1): I thought I was going to lose you. I can't just let you go so soon like nothing happened!\
`<new_trait>` (0):\
`<new_trait>` (1):

## 13. safety_release_refuse_first — Emergency Suit Hold — First Release Refusal

Trigger: Owner requests release for the first time after emergency recovery, and a protective/worried bonded companion hesitates (`BOND_SAFETY_RELEASE_REFUSE_FIRST`, requires `BondProtectiveReleaseRequests`). Active for `cautious`, `protective`, and `sensitive`. Override chance: 100%.

`cautious` (0): Wait. Please think about what happened before you ask me again.\
`cautious` (1): I won't let you out yet. I need to hear that you are sure about it.\
`protective` (0): No. One request doesn't make me forget how I almost lost you.\
`protective` (1): Stay with me a little longer. Please understand.\
`sensitive` (0): Please don't ask me to let you out already. I can't yet.\
`sensitive` (1): Not yet... I need you to be safe inside a bit longer.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 14. safety_release_refuse_repeat — Emergency Suit Hold — Second Release Refusal

Trigger: Owner requests release a second time during a 3-request high-worry emergency hold (`BOND_SAFETY_RELEASE_REFUSE_REPEAT`). Active for `cautious`, `protective`, and `sensitive`. Override chance: 100%.

`cautious` (0): I get it. Give me a moment to be certain.\
`cautious` (1): You keep asking... Fine, but I am still checking for your safety.\
`protective` (0): You are persistent. Promise me to stop treating your life so carelessly.\
`protective` (1): Ask once more, and mean it. I won't keep you inside forever.\
`sensitive` (0): I know you want out. I just need you to reassure me once more.\
`sensitive` (1): Still asking... I'm trying. Please give me one last moment.\
`<new_trait>` (0):\
`<new_trait>` (1):

## 15. safety_release_accept — Emergency Suit Hold — Accepting Release

Trigger: Owner completes the required release requests and the bonded companion finally lets go (`BOND_SAFETY_RELEASE_ACCEPT`). Active for `cautious`, `protective`, and `sensitive`. Override chance: 100%.

`cautious` (0): Alright. I trust that you will be more careful this time.\
`cautious` (1): I will let you out. Just please don't make me rescue you again so soon.\
`protective` (0): Okay. I will let you out. Stay close with me.\
`protective` (1): Alright... I believe you. Don't make me pull you back in again.\
`sensitive` (0): Okay. I will let you out. Just please be careful for us both.\
`sensitive` (1): Alright... Just stay where I can see you, please. I don't want to have to do this again.\
`<new_trait>` (0):\
`<new_trait>` (1):
