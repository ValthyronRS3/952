# Round 6 live test checklist (22 September 2026)

Each numbered step says what you should see if the fix works (**Fixed**) and what you would see if it
does not (**Broken**). Sections are independent: if one step fails, note it and move on. When
something looks wrong, keep going; the server log (`logs/server.out.log`) is the evidence I read
afterwards, so there is no need to describe every detail.

Before starting: log in with your usual character. Type `;;nxt retaliate off` before the combat
section and `;;nxt retaliate on` at the end.

## A. Life points and combat (Lumbridge)

1. **Regeneration.** Stand still out of combat for about 75 seconds.
   Fixed: the life-point orb rises about 1% of your maximum per minute (starting ten or so seconds
   after a fight). Broken: it never moves.
2. **Constitution floor.** Type `;;nxt level 3 1`. Fixed: "Constitution cannot be set below level
   10." Broken: "Constitution is now level 1". (Then `;;nxt level 3 10` if you want the normal 1,000 LP.)
3. **Combat mode.** Right-click the action-bar cog and choose "Combat Mode: Full manual".
4. **Your swings.** Wield a Bronze 2h and attack a Man north of the castle; watch about 10 of your
   hitsplats. Fixed: one about every 1.8 s, each 10 or 20 (rarely 30), several hits to kill.
   Broken: 160-190 about every 3.6 s, or a one-hit kill.
5. **Adrenaline.** In that fight the adrenaline bar rises 9% per swing. Broken: no change, or two
   steps per swing.
6. **The Man's hits on you.** With no armour, count 20 of his hitsplats on you. Fixed: only 0 or 10,
   never 100. Broken: some read 100. (Showing 0 or 10 rather than 1-8 is an engine limitation: damage
   is still counted in steps of 10 life points; the average is right.)
7. **Armour matters.** Put on a bronze helm, platebody and platelegs and count 20 more. Fixed:
   noticeably fewer 10s than in step 6. Broken: the same share.
8. **Unarmed.** Unequip the 2h and punch a Man about 20 times. Fixed: a few splats show 10. Broken:
   every splat is 0. Then press Adaptive Strike: Fixed: "Adaptive Strike needs a melee weapon: you
   are unarmed." Broken: "Attack a nearby creature before using Adaptive Strike."
9. **Ability queueing.** With a weapon and 25%+ adrenaline, press Adaptive Strike then Assault within
   a second. Fixed: Assault starts on the next beat with no ordinary swing in between.
10. **Classic mode.** Choose "Combat Mode: Classic" and let a few swings land. Fixed: splats still
    come about every 1.8 s and the adrenaline bar does not grow. Settings > Gameplay "Classic Combat
    Mode" / "Full Manual" answer "Combat mode: ..." instead of "not available". Switch back to Full manual.
11. **Creatures you can now fight.** `;;tele 3246 3244` and attack a level-2 Goblin: you trade hits
    and no goblin hitsplat is above 40. Attack the Giant spider at 3244,3240: it fights back with
    ranged-type hits. `;;tele 3203 3485` and attack a female Guard: she fights. Broken (any of them):
    "Combat is not available for that creature yet."

## B. Death (now following the RS3 wiki rules)

Tip: `;;npc 16207` spawns a strong creature next to you if you want deaths to be quick.

12. **A death that risks nothing.** Bank everything except a bronze pickaxe and a tinderbox, attack
    a Man, click the ground beside you and let him kill you (at low life points this is quick).
    Fixed: "Oh dear, you are dead!", you stand up at 3221,3219 with full life points, both items kept,
    no Death's office. Broken: "You have been defeated...", 3217,3258, and the office opens.
12a. **A death that risks something, and the reclaim fee.** Carry `;;item 2577`, `;;item 2581`,
    `;;item 1187`, `;;item 4585` and `;;item 995 1000`, then die. Fixed: the office opens; right-click
    Death: Talk to / Get task / Rewards / **Reclaim items**; the Dragon plateskirt is held at **156
    coins** (0.1% of its Grand Exchange guide price) and paying returns it. Broken: Death shows only
    "Talk to", or the fee is a flat 100/200 from the item's cache value.
12b. **Items the wiki never lets you keep.** Carry `;;item 5509` (small pouch), `;;item 4037`
    (Saradomin flag) and a few rune stacks, then die. Fixed: "Never kept on death, now gone: Small
    pouch." and "Dropped where you fell: Saradomin flag." (the flag lies where you died). Broken: the
    pouch is still in your backpack, or the flag is kept/held by Death.
12c. **Dying again before reclaiming.** Die twice with items at risk and don't reclaim between.
    Fixed: "Your N earlier stack(s) moved to overflow storage at 10 times the fee." Broken: a refusal,
    or the old items vanish without a message.
12d. **Wilderness death.** `;;tele 3100 3560` (north of the wall) and die there. Fixed: "You recover
    in Edgeville." at 3104,3490. Broken: you respawn in Lumbridge. (With `;;skull` first, unprotected
    items drop on the ground where you fell and there is no office.)

## C. Drops (Lumbridge)

13. **Cows.** Kill a few Lumbridge cows. Fixed: Bones, Cowhide and Raw beef each time; a staff of air
    only very rarely. Broken: a staff of air in most kills.
14. **Goblins and Men.** Fixed: bones plus at most ONE other stack (coins, runes, a cabbage...), with an
    occasional rare extra. Broken: bones plus three items (iron dagger, bronze med helm...) nearly every kill.
15. **Ground time.** Leave a cowhide on the ground: Fixed: still there at 2 min 30 s, gone at about
    3 min. Broken: gone at about 2 min.

## D. Conversations

16. Duke Horacio (castle first floor): Fixed: "Have you any quests for me?" / "Where can I find
    money?". Broken: "What happened to the castle?".
17. Hans (courtyard), "Talk about something else.": Fixed: a four-option menu follows.
18. The Man at 3219,3247, Talk-to three times: Fixed: Lumbridge lines ("Welcome to Lumbridge."...).
    Broken: "Quickly - Tell me, is it still there?".
19. Lumbridge General Store shopkeeper, Talk-to, "Yes please. What are you selling?": the store opens.
20. Karim in Al Kharid with 1 coin, "Yes please.": "You buy a kebab." and 1 coin is gone.
21. **Grand Exchange clerk disconnect.** Stand 5+ tiles from a GE clerk and use History, then
    Exchange. Fixed: you walk up, get a message / the item-sets page, and stay logged in. Broken: you
    are disconnected.

## E. Shops and items

22. Examine a Tinderbox: Fixed: only "Useful for lighting a fire." Broken: a "GE: n gp" prefix.
23. Lumbridge General Store, Trade: Fixed: a "Free!" section with Tinderbox, Hammer, Bronze dagger and
    Bronze off hand dagger. Take 1 on the dagger: it arrives and no coins are taken.
24. Bob's Brilliant Axes: the Steel pickaxe costs 3,340 and can be wielded (not 1 coin with only
    "Convert").

## F. Getting around

25. `;;tele 3165 3307`, Mill Lane Mill ladder, "Climb top": you reach the top floor beside the hopper.
26. `;;tele 3199 3285`, the stile: "Climb over" crosses it.
27. `;;tele 2412 4433`, the fairy ring, code D-I-S: Wizards' Tower ring.
28. `;;tele 3185 3508`, spirit tree, Teleport, Tree Gnome Stronghold: you arrive there.
29. `;;tele 2886 3470`, pick an adjacent flax: 1 flax and Farming XP.
30. `;;tele 3090 3520`, cross the Wilderness wall: a warning, then Enter Wilderness / Don't Enter.

## G. Quests

31. Finish Cook's Assistant (or any quest) on a character that has not: quest points update at once,
    the fanfare plays and "Congratulations! You have completed: ..." appears.
32. Veronica at the Draynor Manor gate offers Ernest the Chicken (Accept Quest / Not Right Now).
33. Gertrude (west of Varrock) offers Gertrude's Cat after her introduction.

## H. Skilling extras

34. `;;nxt level 14 99`, `;;item 9792`, wear the Mining cape: its right-click menu has Boost, which
    sets Mining to 100/99.
35. Pickpocket a Lumbridge Man at low Thieving until stunned: the stun splat is 40, not 130.

## I. Interface

36. Login: no "Dropped sendConfig(10348" lines in the log (nothing to see in game).
37. Right-click the world-map button: World Select answers "World 1 is the only local world";
    Skybox and Filter Settings opens a window whose choices change the world and survive a relog.
38. Community > Social: Join Chat / Join Clan Channel reply "... not available on this server."
39. Wearing armour, the Makeover Mage and the Falador hairdresser still open their screens.
40. `;;item 2677`, right-click the clue, Destroy: a Yes/No box appears; Yes destroys it.
