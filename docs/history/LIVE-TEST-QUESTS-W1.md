# Live test: quests, wave 1 (12 quests), 23 September 2026

Twelve RS3 quests now play from start to finish, following the RS3 wiki's quick guides and transcripts.
Each section below walks you through one quest and lists what to look at in the real client. Sections are independent:
if something breaks, note it, use the dev commands to skip past it, and carry on.

| # | Quest | Key | Type | QP | Starts with |
|---|---|---|---|---|---|
| 1 | Priest in Peril | 84 | F2P | 1 | King Roald, Varrock Palace |
| 2 | Demon Slayer | 2 | F2P | 3 | Gideon Bede, church in north-east Varrock |
| 3 | Shield of Arrav | 15 | F2P | 1 | Reldo, Varrock Palace library |
| 4 | Imp Catcher | 7 | F2P | 1 | Wizard Mizgog, Wizards' Tower first floor |
| 5 | Pirate's Treasure | 9 | F2P | 2 | Redbeard Frank, Port Sarim |
| 6 | The Knight's Sword | 8 | F2P | 1 | Squire Asrol, White Knights' Castle, Falador |
| 7 | Death Plateau | 29 | F2P | 1 | Commander Denulth, Burthorpe |
| 8 | Wolf Whistle | 131 | F2P | 1 | Pikkupstix, Taverley |
| 9 | Let Them Eat Pie | 188 | F2P | 1 | Nails Newton, Taverley |
| 10 | Dragon Slayer | 4 | F2P | 2 | Guildmaster, Champions' Guild (needs 33 QP) |
| 11 | Plague City | 83 | Members | 1 | Edmond, East Ardougne |
| 12 | Jungle Potion | 66 | Members | 1 | Trufitus, Tai Bwo Wannai (Karamja) |

**Order.** None of the 12 needs another of the 12. They are grouped by area, F2P first. Dragon Slayer needs 33 quest
points, so it comes last among the F2P quests.

## Before you start

**Saves: read this first.** When you finish your first one of these quests, the server saves your character in a
wider format. Older builds cannot read it: an old server answers "Unsupported skill progress format." and will not
log that character in. It does not delete the file. A backup of the saves from before this build is in
`<project>\backups\quests100-w1-predeploy-20260923-224953` (players, the previous engine jar, lobby classes and settings). If you need to go back to an older build, restore
from that folder. Do not copy newer saves over it.

**Dev commands** (typed in chat, local connection only, upper or lower case both work):

| Command | What it does |
|---|---|
| `;;nxt quest` | Lists every registered quest with its key. If any quest failed to load, it is listed after "FAILED:". **Run this first**: all 12 keys above should appear, with nothing failed. |
| `;;nxt quest <key>` | Shows the quest's status: stage, flags, status (0 not started, 1 in progress, 2 complete), and whether a reward is owed. Same as `;;nxt quest <key> status`. |
| `;;nxt quest <key> tp` | Teleports you to where the quest starts (or the nearest free tile). |
| `;;nxt quest <key> reset` | Sets the quest back to not started. Items you already got stay in your backpack and bank. |
| `;;nxt quest <key> set <stage> <flags>` | Puts the quest straight at a stage. Each section's "Jump points" line gives safe values. This command does no checking. If status then says "(MALFORMED)", the quest will refuse to continue: use `reset`. |
| `;;nxt quest <key> complete` | Marks the quest finished and runs the reward scroll. Use it to skip a quest, or to raise quest points for Dragon Slayer. |
| `;;nxt level <skill id> <level>` | Sets a skill's level and XP. This change is saved. IDs: Attack 0, Defence 1, Strength 2, Constitution 3, Ranged 4, Prayer 5, Magic 6, Cooking 7, Mining 14, Herblore 15, Agility 16, Thieving 17, Summoning 23. |
| `;;item <id> [amount]` | Puts an item in your backpack, for example `;;item 995 20000` for 20,000 coins. Each section lists the item ids it needs. |
| `;;tele <x> <y> [plane]` | Teleports you to a map tile. |

You can also type a quest's name instead of its key (for example `;;nxt quest imp catcher tp`), but the name must
match only one quest. "slayer" matches two quests and is refused, so the keys are safer.

**Things that are true for every quest:**

- Accepting a quest gives an "Accept Quest / Not Right Now" menu, not the retail Quest Overview window. This is expected.
- An NPC who also has ordinary chat first shows a small menu with the quest topic and "Talk about something else.".
  RS3 goes straight into its own menu. This is expected.
- "You find X" and "X hands you Y" lines appear in a chat box with a picture of the item. Please check that they look
  right.
- **Please check every plain message box** (text with no chathead) for a stray `<p=1>` at the start of the text. The
  tests could not tell whether the client hides it.
- **Quest journal.** Open it after each step. The quest's text should describe your current step. Finished quests show
  as complete, and the quest point total at the top should go up the moment the reward scroll appears.
- **Finishing a quest.** You get the reward scroll with the reward lines and a "Congratulations" line; Novice quests
  also play the jingle. If your backpack is too full, the quest still completes: the scroll says the reward is waiting,
  and the quest NPC hands it over when you talk to them again. Reward lamps are used with Rub, then you pick the skill.
- **Per-player sights.** Many quest NPCs and objects are drawn only for players at the right stage. If you can use a
  second account that has not started the quest, stand it next to you: it should not see your private NPCs, such as
  bosses, imps, or Drezel.
- The server log `logs/server.out.log` records every NPC click, object click and dialogue choice.

---

## 1. Priest in Peril (key 84)

**Needs:** no skills. Bring a bucket (`;;item 1925`), and 50 rune essence (`;;item 1436 50`) or 25 pure essence
(`;;item 7936 25`); the essence must not be noted. You fight Cerberus (level 33) and a Monk of Zamorak (level 23,
magic, 4,250 life points).
**Start:** King Roald, Varrock Palace. `;;nxt quest 84 tp`

1. King Roald > "Greet the king." > Accept.
2. Go to the Paterdomus temple, east of Varrock across the River Salve. Large door > Enter > "Knock at the door." >
   "Roald sent me to check on Drezel." > "Yes." (to the favour).
3. Go into the mausoleum north of the temple (Enter) and kill Cerberus. Climb the ladder back up.
4. King Roald > "Talk about Priest in Peril." ("YOU DID WHAT???").
5. The temple door now lets you in. Kill a Monk of Zamorak: he drops a golden key.
6. Go back into the mausoleum, through the gate to the monuments. Study them, and use the golden key on the monument
   that shows the iron key.
7. Use the bucket on the well in the monument area: you get a bucket of murky water.
8. Climb the temple stairs to the top floor. On the cell door, use Interact (or use the iron key on it): it unlocks and
   Drezel thanks you.
9. Talk to Drezel with the murky water: he blesses it. Use the blessed water on the coffin.
10. Go to the far east end of the mausoleum (`;;tele 3440 9895`) and talk to Drezel: he asks for essence.
11. Give him the essence. Several trips are fine; he says how many he still needs. The last hand-in completes the
    quest: Prayer XP lamp (1,406 XP), Wolfbane, 1 QP.

**Watch for**
- Before step 2 the dog in the mausoleum is a harmless guardian. At step 2 it becomes an attackable Cerberus, for you
  only. After the quest, Lycurgus stands there instead.
- The temple door: locked before the quest, only a knock conversation until the king sends you back, then it lets you
  through both ways.
- Monk drops: always bones; sometimes a Zamorak robe piece; the golden key only at step 5, and only while you have none
  in your backpack.
- Monuments: Study shows the item and its inscription in a chat item box. Take-from costs about 10% of your life
  points.
- **Temple stairs**: every staircase up and down between the three floors must work.
- Drezel appears in the mausoleum after the coffin is sealed, and leaves his cell after the assessment talk.
- Final hand-in with a full backpack: it is refused with a red line and nothing is taken.

**Known limitations**
- The 5 kudos from Historian Minas are shown on the scroll but not given: there is no kudos system yet.
- The upper temple staircases are handled by the quest itself, with fixed landing tiles.
- Study shows a chat item box, not the retail statue display.
- The joke names at the door ("Dibzil", "Delzig"...) appear in the text; the speaker is labelled "Monk of Zamorak".
- You cannot Talk-to Drezel through the bars; use the cell door's Interact.
- King Roald's "Talk about something else." replays the first lines of the quest pitch.
- Drezel's post-quest option about Nature Spirit is omitted. Monks never drop the crumpled lore note. There is no knock
  animation.

**Jump points** (stages): 1 started, 2 kill the dog, 3 dog killed, 4 temple open (monks drop the key), 5 cell open,
6 coffin sealed, 10 to 59 essence being handed in, 60 done. For example `;;nxt quest 84 set 4 0` or
`;;nxt quest 84 set 10 0`.

---

## 2. Demon Slayer (key 2)

**Needs:** no skills or items. Bring a melee weapon, and keep 5 free backpack spaces for the end. Skeletons shoot for
0-4 life points and cultists cast for up to 8; Delrith is level 15. Dying inside the two crypts is safe (you keep
your items).
**Start:** Gideon Bede, the church in north-east Varrock. `;;nxt quest 2 tp`

1. Gideon > Accept. His topic menu loops back until you choose Goodbye.
2. Church trapdoor > Climb down, into your own copy of the Silverlight Crypt.
3. Talk to any spirit in the south room > "I come seeking Silverlight." The spirits go to their chambers.
4. **Mind** (spirit's chamber): "Yes, I seek the Silverlight" > "A sword that slays demons" > "A powerful demon
   threatens Varrock" > "Delrith" > "Gideon Bede". Any wrong answer ends the talk; talk again to retry.
5. **Faith** (the chasm): answer Yes, then walk 3 north, 2 east, 3 north, 2 west, 1 south, 2 west, 4 north. The spirit
   calls each direction. A wrong tile drops you back to the start.
6. **Body**: answer Yes, then kill 10 skeletons. They rise from the bone piles in waves of 2, then 3, then 5.
7. Talk to a spirit by the altar in the central room: the barrier breaks. Take Silverlight from the altar.
8. Climb the ladder up. Read the scroll where Gideon was standing.
9. Temple of Zamorak trapdoor, south-east Varrock (`;;tele 3254 3386`) > Climb down. Kill 3 cultists in each of the
   3 rooms; each barrier drops when its room is clear.
10. Walk into the arena: Denath's summoning plays, then Delrith rises. Wield Silverlight and fight.
11. When Delrith charges ("He's charging another attack!" / "PREPARE TO BE INCINERATED!"), run to Gideon and stand
    next to him inside his dome.
12. Delrith dies and you are put back in the church. Talk to Gideon (5 free spaces) to complete: 3 Combat XP lamps,
    Avernic wand, Avernic book, 3 QP.

**Watch for**
- The church trapdoor refuses before the quest ("I shouldn't go about breaking into church basements uninvited.").
- The spirits vanish after their last line and appear at the altar after each trial.
- Faith: "An aura of calm..." turns your run off. A fall says "Aaaaaaaaaaah!" and then "The unnatural calm fades. You
  can run again."
- Skeletons stay on their bone piles (they never walk). Hiding behind a pillar blocks their shots.
- The altar changes from sealed, to holding Silverlight, to empty.
- Gideon disappears from the church once you hold Silverlight (the scroll appears in his place), and comes back after
  Delrith.
- In the temple crypt Gideon moves from room to room with a line each time.
- Delrith: your own Attack is refused without Silverlight ("I'd better wield Silverlight first."), but he still attacks
  you. In the dome a blast takes 20% of your life points; outside it you drop to 1.
- The "Escape through" barrier takes you out of the arena. Walking back in restores your life points.
- Lamp Rub offers 7 combat skills. If you lose Silverlight, Gideon replaces it; after the quest he also replaces the
  wand and the book.

**Known limitations**
- There is no camera, fade, Tome-burning or falling animation: these moments are text boxes.
- The safe path in the Faith trial is not drawn on the ground. The directions come as chat lines.
- The spirits move after their last line, not before it.
- Gideon does not fight the cultists: you kill all nine.
- The wiki's "Saradomin items and d'hide cannot hit Delrith" rule is missing. A melee familiar's hits still reach him.
- Skeletons and cultists attack one at a time, not together.
- The replaced wand, book and Darklight have no spoken lines, only an item box.
- Historian Minas' kudos and the fight music are not implemented.

**Jump points:** 1 started, 2 trials, 3 trials passed, 4 barrier broken, 6 Silverlight taken, 7 scroll read (temple
crypt), 8 Delrith slain, 9 done. For example `;;nxt quest 2 set 7 0`. Gideon hands a lost Silverlight back at the
temple trapdoor.

---

## 3. Shield of Arrav (key 15)

**Needs:** 20 coins (`;;item 995 20`). You kill Jonny the beard (level 1).
**Start:** Reldo, Varrock Palace library. `;;nxt quest 15 tp`

1. Reldo > "I'm in search of a quest." > Accept.
2. Search the centre bookcase: you get the book. Read it.
3. Reldo > "Do you know where I can find the Phoenix Gang?"
4. Baraek (Varrock square) > "Can you tell me where I can find the Phoenix Gang?" > "Alright. Have 10 gold coins." >
   "Thanks!"
5. Climb down the Phoenix Gang hideout ladder in south-east Varrock. Straven > "I know who you are!" > "I'd like to
   offer you my services."
6. Kill Jonny the beard at the Blue Moon Inn and take the intel report he drops. Give it to Straven.
7. The Phoenix door now opens for you. Search the chest in the south-west corner: half of the shield.
8. Climb the weapon-stash ladder and take the two Phoenix crossbows upstairs.
9. Charlie the Tramp > "Do you know where I can find the Black Arm Gang hideout?" > "That sounds fair. (Pay 10 gold.)"
10. Katrine > the joining conversation > "No problem. I'll get you two phoenix crossbows." Then talk again and give her
    the crossbows.
11. Go through the Black Arm door and up the staircase. The cupboard has the other half.
12. Use one half on the other: restored shield. King Roald > "Talk about the Shield of Arrav." Quest complete:
    1,200 coins, 1 QP.

**Watch for**
- The gang doors: "This door is securely locked." for strangers and the rival gang. For members: "The door
  automatically opens for you." (Phoenix) or "You hear heavy bolts..." (Black Arm).
- Jonny's report lies on the floor for you only. He drops no second report while you have one.
- The stash ladder refuses non-members (the Weaponsmaster's warning).
- The book and the report are read as message-box pages.
- After the quest: Straven's "Join Gang" and Katrine's offer switch you between the gangs, and the doors follow.

**Known limitations**
- Reldo, Baraek and King Roald open the "quest topic / Talk about something else." menu first.
- Baraek's fur sale is his ordinary chat.
- The "Join Gang" pop-up is a message box plus a Yes/No menu.
- Opening the chest or cupboard searches it directly (no opened model).
- You can ask Charlie about the Black Arm hideout as soon as you join the Phoenix Gang.
- Historian Minas' kudos and lamp are not implemented.

**Jump points:** 1 started, 2 book read, 3 sent to Baraek, 4 Baraek paid, 5 Straven's task, 6 Phoenix member, 7 done.
For example `;;nxt quest 15 set 6 0` to do the Black Arm half.

---

## 4. Imp Catcher (key 7)

**Needs:** no skills. Bring a bowl (`;;item 1923`). You fight a level 5 imp; a bronze sword is plenty.
**Start:** Wizard Mizgog, first floor of the Wizards' Tower. Use the glowing beam in the middle of the tower
(Ascend / Descend / Top floor / Bottom floor). `;;nxt quest 7 tp`

1. Mizgog > "Can I help you?" > Accept. He gives you a note: Read it for the four ruins.
2. Make a bowl of hot water. Fill the bowl at a sink or fountain, then use the bowl of water on a range or on a fire
   you lit. The Lumbridge Castle range still needs Cook's Assistant.
3. **Water ruins**, south-west of Lumbridge (`;;tele 3184 3166`): talk to the phlegmatic imp > "Have you tried a bowl
   of hot water?" Talk again with the bowl, answer "Yes." or "No.", then Take the bead from the pile.
4. **Fire ruins**, north-east of Al Kharid (`;;tele 3309 3257`): talk to the choleric imp. He attacks you: kill him.
   His apology opens by itself. The bead pile is about 8 tiles south-east.
5. **Earth ruins**, north-east of Varrock (`;;tele 3303 3478`): melancholic imp > "Why would he be disappointed?" >
   "Some days you'll have setbacks. Tomorrow is a new day." > "Take your time. No one is rushing you to feel better."
   Take the bead.
6. **Air ruins**, south-west of Varrock (`;;tele 3127 3410`): talk to the sanguine imp, who challenges you to a race.
   **Turn Run on**, then run to each checkpoint in turn: 16 of them, 4 laps. Win, talk to the tired imp by the finish,
   and take the bead.
7. Mizgog > "I've got all four beads." Quest complete: amulet of accuracy, 875 Magic XP lamp, 1 QP. Afterwards "Do you
   have any more amulets of accuracy?" opens his shop.

**Watch for**
- Each imp changes to its calm form, and its bead pile appears, when the conversation closes.
- The angry imp you fight is yours only.
- **The race** happens in your own copy of the ruins. Watch for the countdown ("On your marks...", "Get set...",
  "GO!"), a Checkpoint object with a **hint arrow** on the next checkpoint, "Checkpoint n/16" lines, the imp running
  with an overhead count, and "You won the race!" or "You lost the race!". Please also try losing once by walking.
- Mizgog's desk shows the beads on their holder after the quest.
- Wizard Grayzag has lines before, during and after the quest ("Is that your demon?").

**Known limitations**
- The race is approximated: 4 fixed checkpoints around the altar, and the imp keeps a fixed pace, so running wins and
  walking loses. There are no screen fades, and the pop-ups are chat lines.
- "Yes." at the sick imp shows "A vomiting sound plays." instead of a sound.
- The imp changes form when the conversation ends, not at the vomit line.
- Mizgog's hand-over scene is item boxes plus a text box.
- The note is message boxes, not a scroll.
- Bowls: every bowl in your backpack is filled or heated in turn (there is no Make-X window).
- The beam's "Stand-in" option does nothing yet.
- Ironman accounts cannot use Mizgog's shop.

**Jump points:** 1 started (all four imps fresh), 2 done. `;;nxt quest 7 set 1 0` restarts the imps.

---

## 5. Pirate's Treasure (key 9)

**Needs:** no skills. Bring at least 60 coins (`;;item 995 100`): 30 for the boat and about 30 for the rum; Luthas pays
you 30 for the trip back. A spade (tool belt), and a white apron (free at Gerrant's, or `;;item 1005`). You face a
level 4 gardener, or can walk away from him.
**Start:** Redbeard Frank, Port Sarim, south of The Rusty Anchor. `;;nxt quest 9 tp`

1. Frank > "I'm in search of treasure." > Accept.
2. Captain Tobias on the Port Sarim docks > Travel (Karamja) > pay 30 coins.
3. Zembo, behind the bar at Musa Point > Talk to > "Yes, please." > buy one Karamjan rum.
4. Luthas at the banana plantation: first the customs officer line, then "Could you offer me employment on your
   plantation?"
5. Use the rum on Luthas' crate ("You stash the rum in the crate."). Pick 10 bananas from the trees and Fill the
   crate.
6. Luthas: tell him the crate is full. He pays 30 coins into your money pouch.
7. Take the customs ship back to Port Sarim (30 coins).
8. Take the white apron from the wall of Gerrant's shop and Wear it. Open Wydin's back-room door > "Well, can I get a
   job here?" Go through.
9. Search the crate in the back room: the rum comes back. You may also take a banana.
10. Frank with the rum: he gives you the chest key.
11. Go upstairs in Varrock's Blue Moon Inn and open the chest with the key: the pirate message. Read it.
12. Falador Park, the X (`;;tele 2999 3383`): Dig with the message (or a spade). The gardener attacks. Kill him, or
    walk well away until he gives up.
13. Dig again: the casket, and the quest is complete (2 QP). Open the casket: 450 coins (into the pouch), a gold ring
    and an emerald.

**Watch for**
- Zembo's shop screen opens from his Talk-to (step 3 only).
- Each banana tree changes as you pick (5 bananas, then fewer, then empty) and regrows one banana every 30 seconds.
- The money-pouch counter goes up by 30 at step 6.
- **The rum.** Walking, ladders and the volcano's rocks or rope on Karamja keep it. Teleporting off Karamja with it
  breaks it ("Your Karamjan rum gets broken and spilled."). Taking it into TzHaar during the quest destroys it.
- Wydin's door lets you through only with the apron worn ("Can you put your white apron on...").
- The gardener shouts "First moles, now this! Take this, vandal!". Only you see him. While he lives: "I can't dig up
  anything with him attacking me!"
- Before you have the pirate message, digging only gives "It seems a shame to dig up these nice flowers for no
  reason."

**Known limitations**
- Zembo's shop opens only while the quest wants rum. Otherwise he just talks.
- A teleport that starts and ends on Karamja, or a teleport from the mainland, does not break the rum. The wiki says any
  teleport should.
- Other ships count as teleports; there is no customs search, dice game and so on. The customs officer's quest lines
  are not played: the ferry confiscates rum its own way.
- The pirate message is a message box, not a scroll. Frank's Task System option is missing.
- With a full backpack at the end, the casket is owed: dig at the X again to collect it.
- The 30-second banana regrowth is a guess. The dig works on the X and the 8 tiles around it.

**Jump points:** 1 rum wanted, 2 Frank gave the key, 3 message read, 4 done. For example `;;nxt quest 9 set 3 0`, then
dig at the X with a spade to test the gardener and casket.

---

## 6. The Knight's Sword (key 8)

**Needs:** Mining 10 (`;;nxt level 14 10`). A redberry pie (`;;item 2325`), 2 iron bars (`;;item 2351 2`) and a
pickaxe (tool belt).
**Start:** Squire Asrol, White Knights' Castle courtyard, Falador. `;;nxt quest 8 tp`

1. Squire > "Chat." > "And how is life as a squire?" > "I can make a new sword if you like..." > "So would these
   dwarves make another one?" > Accept.
2. Reldo, Varrock Palace library > "What do you know about the Imcando dwarves?"
3. Thurgo, south of Port Sarim (`;;tele 3001 3144`) > "Something else." > "Would you like some redberry pie?" He eats
   it.
4. Thurgo again > "Something else.": he asks for a picture.
5. Squire > "Chat.": the portrait is in Sir Vyvin's cupboard.
6. In the castle, take the ladder east (through the ground-floor doors), then the staircase west, to the top floor. Sir
   Vyvin's room is to the south. Open the cupboard. **Search it while Sir Vyvin is looking at the west wall**: he
   watches the room for about 6 seconds, then looks away for about 3.
7. Thurgo with the portrait > "Something else.": he wants 1 blurite ore and 2 iron bars.
8. Trapdoor on the hill east of Thurgo's hut > Climb-down, into the Asgarnian Ice Dungeon. **Turn Run on**, then Mine
   the blurite rock at the east end.
9. Thurgo with the ore and 2 bars: the blurite sword.
10. Squire > "Chat.": hand over the sword. Quest complete: Smithing XP lamp (12,725 XP), 1 QP.

**Watch for**
- Getting caught at the cupboard: Sir Vyvin's line, then "Maybe you need to get Sir Vyvin further away from his
  cupboard...". Please check whether you can **see him turn** toward the west wall.
- The cupboard stays open for everyone until someone uses Shut.
- The staircase lands you on the top floor in the room north of Sir Vyvin's, not inside his room.
- Thurgo stands still while you talk to him and wanders again afterwards.
- Iron bars can also be taken from the metal bank at the anvil in Thurgo's hut (Smith). Use Withdraw-X on the iron bar
  icon: withdraw-all gives noted bars, which Thurgo does not count.

**Known limitations**
- Sir Vyvin does a fixed watch-and-look-away cycle instead of walking around. A friend can distract him only by
  talking to him while standing beside him.
- The ice warriors and ice giants are missing from the dungeon.
- "Ability to smith blurite items" does nothing yet: there are no blurite recipes.
- **A single click across the ice dungeon while walking can arrive and do nothing.** Run, or click again.
- The anvil's own right-click Deposit-all / Withdraw-all do nothing; use Smith.
- Thurgo's skillcape topic always gives the below-99 text.

**Jump points:** 1 started, 2 Reldo, 3 pie eaten, 4 picture asked, 5 portrait named (the cupboard only gives it now),
6 Thurgo wants ore and bars, 7 done. For example `;;nxt quest 8 set 5 0` (cupboard) or `;;nxt quest 8 set 6 0`
(dungeon and sword).

---

## 7. Death Plateau (key 29)

**Needs:** no skills. A pickaxe (tool belt) and 1 free space. You fight The Map, a troll with 2,050 life points; you
can eat the rabbit sandwiches Sabbot gives you.
**Start:** Commander Denulth, Burthorpe training camp. `;;nxt quest 29 tp`

1. Denulth > "Do you have any quests for me?" > Accept.
2. Go into Sabbot's cave, north-west of Burthorpe (`;;tele 2857 3578`). Sabbot > "I've been sent to look for a route to
   Death Plateau. Can you help?"
3. Freda, in her house to the west (`;;tele 2820 3556`): she gives you her climbing boots to get spiked.
4. Dunstan, east of Burthorpe castle (`;;tele 2926 3551`) > "Can you put some fresh spikes on these climbing boots for
   me?": spiked boots.
5. Freda with the spiked boots: she gives you the survey. Read it.
6. Go back into Sabbot's cave and Mine the rock wall west of Sabbot: it collapses into a cavern.
7. Enter the cavern. The first time, Sabbot gives you 4 rabbit sandwiches. In the tunnel: jump down the cliff, squeeze
   through the gap, jump the crevice, swing on the rope, cross the stepping stones, squeeze through the second gap, and
   climb the cliff.
8. Exit through the cliffside hole. A short scene over the plateau plays; The Map walks up > "Prepare to die, troll!"
   Kill him.
9. You are returned to the ledge. Home Teleport to Burthorpe and talk to Denulth. Quest complete: 3 reward lamps
   (100 XP each), 1 QP.
10. Afterwards: Denulth's repeatable supply runs (combat level 10 and up), and Freda sells climbing boots for 12 coins.

**Watch for**
- The rock wall's forms: rock wall, then mineable, then a collapsing gap, then the cavern.
- **The camera** moves over the plateau at the cliffside hole. This has never been seen in a live client, so please
  report what you see. The "Tremble" music unlocks there.
- The Map shouts "I eat you up!" and attacks you, also after you leave and come back.
- The tunnel pays 48 Agility XP in total, once.
- Rabbit sandwiches heal when eaten.
- After the quest: the Ambush Commander and two archers stand at the ambush point, and Sabbot moves into the tunnel.
- Climbing boots can be worn only after the quest.

**Known limitations**
- The tunnel obstacles move you across with no animation, and you never fail or take damage.
- Reading the survey shows only your own line (the survey window is not decoded).
- The Map stands still instead of walking up, and fights with one style (no uppercut, slam or charge).
- Denulth's ambush scene is narrated in text boxes, and his closing lines come before the reward scroll.
- The warning pop-ups are chat messages.
- Freda's full boot shop is "not available yet"; only the 12-coin boots work.
- A death inside The Map's area by some non-combat routes skips Death's office.

**Jump points:** 5 started, 10 Sabbot helped, 15 have boots, 30 boots spiked, 35 have survey, 40 survey read, 45 wall
mined, 50 met The Map, 55 The Map angry, 60 The Map killed, 65 done. For example `;;nxt quest 29 set 45 0` (tunnel and
The Map).

---

## 8. Wolf Whistle (key 131)

**Needs:** nothing. Dismiss any familiar or pet before the last step. Your Summoning points will drop to 0.
**Start:** Pikkupstix, his house in Taverley. `;;nxt quest 131 tp`

1. Pikkupstix > "Do you have a quest for me?" > Accept.
2. The well south of the Taverley lodestone (`;;tele 2879 3430`) > Enter. Scalectrix stops you > "Look, I'll just go
   and take a look myself...": a narrated troll scene.
3. Pikkupstix > "Bowloftrix has been kidnapped by trolls!" > "I think I had better go." You can also "Ask for the rare
   summoning items." now.
4. Go upstairs in his house and search the cluttered drawers in the north-west: embroidered pouch.
5. Taverley pet shop owner > "Ask about the white hare meat."
6. White Wolf Mountain: Search Stikklebrix's body (`;;tele 2857 3479`) for the wolf bone amulet.
7. Pikkupstix > "I need to ask you something about the quest...": he casts the enchantment.
8. Obelisk in his house > Infuse-pouch: giant wolpertinger pouch.
9. Pikkupstix > "I made the giant wolpertinger pouch!"
10. Scalectrix at the well, with nothing following you: the summoning scene, then the rescue. Quest complete: 276
    Summoning XP lamp, 1 QP.
11. Talk to Pikkupstix again: 275 gold charms.

**Watch for**
- Stikklebrix's body appears only while the quest is in progress.
- On arriving upstairs you say "Okay, that pouch has to be here somewhere..." overhead (not seen live yet).
- The infusion plays the normal obelisk animation. The obelisk behaves normally at every other time.
- During the scenes you are held in place on every page, even if you read slowly.
- Scalectrix refuses while a familiar is out.
- Bowloftrix is in Pikkupstix's house after the quest. The well then leads down to a troll cave with 7 mountain
  trolls.
- The stairs' "Climb" asks "Climb up" / "Climb down".

**Known limitations**
- Both cutscenes (the trolls round the cauldron; the wolpertinger scaring them off) are narrated in message boxes at
  the well. There is no camera or fade.
- Pikkupstix's greeting line is skipped before the quest menus.
- The gold charms are handed over in a later talk, as the transcript has it.
- The pet shop owner has no ordinary chat.
- A pouch left in the bank at the approval step gives no progress.
- Lost quest items come back from where you first got them.
- The pet refusal cannot be tested live (pets cannot be summoned here).

**Jump points:** 5 started, 10 met Scalectrix, 15 gathering items, 20 items enchanted, 25 pouch made, 30 pouch
approved, 32 trolls routed, 35 done. For example `;;nxt quest 131 set 15 0`.

---

## 9. Let Them Eat Pie (key 188)

**Needs:** no skills. Everything is free during the quest: fishing bait, wheat, a raw crayfish (`;;item 13435`) and a
raw potato. Keep 6 free spaces for the end so you get everything at once.
**Start:** Nails Newton, outside the Pick and Lute, Taverley. `;;nxt quest 188 tp`

1. Nails > Accept.
2. Fishing bait: search the bait barrel, or pick it up from the ground. Pick wheat in the field south of the mill.
3. Watermill: go upstairs, put the wheat and the bait in the hopper, and Operate the controls. Downstairs, Take-flour
   from the bin: maggoty flour.
4. Nails: maggoty pie shell.
5. Walk into the flax field, the wheat field or the animal pen with a raw crayfish: "Some time passes...", and you
   have a manky crayfish. Show it to Nails.
6. Raw potato: Head Farmer Jones (`;;tele 2889 3468`) > Trade > Take the free one. Inspect a kebbit hole with the
   potato: stinking potato.
7. Put the shell, crayfish and potato together (uncooked terrible pie) and cook it on the Pick and Lute oven, or on any
   range.
8. Nails > "Hey Nails, check this pie out!"
9. Pickpocket Foppish Pierre for the expensive spices, and use the spices on the pie.
10. Go up the Pick and Lute stairs. Rolo > name the pie > the scene. You are moved downstairs for the countdown.
11. Nails, then go upstairs and open the chest: the seal. Nails > forged letter > give it to Pierre.
12. Nails: quest complete. 100 Cooking XP, 150 Thieving XP, pouch of expensive spices, 5 meat pies, 1 QP.

**Watch for**
- The flour bin shows flour after you operate the controls.
- Upstairs: Rolo and the arrogant Kepple. After the scene there is an empty chair and a scared Kepple. A player who
  has not reached that point still sees Rolo.
- Mid-scene you are moved downstairs and the conversation carries on there.
- Upstairs after the scene: "Urgh...that smell!" overhead.
- The chest: Open, then Search / Close.
- **The spices pouch**: every bite of food heals 50 more life points while the pouch is carried or worn, but not while
  it is banked.
- Below Cooking 10, Nails offers an extra cooking question.

**Known limitations**
- There is no camera, fade or vomiting sound; the story is the transcript's lines.
- If the downstairs half of the scene is interrupted, talk to Rolo upstairs again.
- Nails' "potatoes growing in the patch" lines cannot appear, because the Taverley potato patch is not in Farming yet.
- The bait barrel gives 1 bait.
- Pierre gives the spices on your first successful pickpocket.
- Some refusals say "Nothing interesting happens.".

**Jump points:** 5 started, 6 pie shell, 9 manky crayfish shown, 10 potato or raw pie shown, 11 cooked pie shown,
13 spices stolen, 15 pie on Rolo's table, 20 Rolo eating, 25 steal the seal, 30 letter, 35 Pierre read it, 40 done. For
example `;;nxt quest 188 set 25 0` (chest, letter, finish). Nails replaces most lost quest items.

---

## 10. Dragon Slayer (key 4)

**Needs:**
- **33 quest points**: check the journal. If you are short, finish the quests above or stage others with
  `;;nxt quest <key> complete`.
- 12,000 coins (`;;item 995 12000`).
- For the ship: 3 planks (`;;item 960 3`), 90 steel nails (`;;item 1539 90`) and a hammer (tool belt).
- For the magic door: an unfired bowl (`;;item 1791`), a wizard's mind bomb (`;;item 1907`), a lobster pot
  (`;;item 301`) and silk (`;;item 950`).
- 3 free spaces at the end.
- A good melee set-up and food. Maze creatures go up to a lesser demon (level 56). Elvarg has 21,000 life points and
  breathes fire.

**Start:** the Guildmaster, Champions' Guild south of Varrock. `;;nxt quest 4 tp`

1. Guildmaster > "Can I have a quest?" > Accept.
2. Oziach in Edgeville: ask about the rune platebody > "The Guildmaster of the Champions' Guild told me." > "I thought
   you were going to give me a quest." > "A dragon, that sounds like fun."
3. Guildmaster > "I talked to Oziach...". Ask every topic (route, the three map pieces, ship, dragon's breath). You get
   the maze key.
4. Melzar's Maze, north of Rimmington (`;;tele 2938 3246`): Tower entrance > the maze door, using the key.
5. Inside, only one door per floor leads on. Kill zombie rats for the red key, then go through the north-west red
   door and up the ladder. The ghost drops the orange key: take the second door from the north on the east wall, and
   go up. The skeleton drops the yellow key: take the south-western door, and climb down until you reach the zombies.
   Then kill a zombie (blue key), Melzar (magenta key) and the lesser demon (green key). Search the chest for Melzar's
   map piece.
6. The Oracle on Ice Mountain > "I seek a piece of the map to the island of Crandor."
7. The magic door in the Dwarven Mine: use the mind bomb, silk, lobster pot and unfired bowl on it. Inside, open and
   search the chest for Thalzar's piece.
8. Wormbrain, in the Port Sarim jail > "I believe you've got a piece of map that I need." > pay 10,000.
9. Use the pieces on each other: the Crandor map.
10. Duke Horacio, Lumbridge Castle > "I seek a shield that will protect me from dragonbreath.": anti-dragon shield.
11. Klarense, Port Sarim docks > "I'd like to buy her." (2,000 coins). Repair the damaged deck on the Lady Lumbridge.
12. Ned in Draynor > "You're a sailor? Could you take me to the island of Crandor?" Give him the map.
13. Board the ship and talk to Ned > "Yes, let's go!" The voyage is told in text boxes and ends in a shipwreck on
    Crandor.
14. Go up the path and climb down the hole. Climb over the wall of spikes, wear the anti-dragon shield, and kill
    Elvarg: you get her head.
15. Oziach with the head (3 free spaces): quest complete. Strength and Defence XP lamps (18,650 each), a rune
    platebody, 2 QP. Oziach then offers his armour shop.

**Watch for**
- Coloured doors: "The key disintegrates as it unlocks the door." Each key comes from one particular creature.
- Wrong doors, and the broken ladders ("The ladder is broken. You can't climb it."), send you back. Please check the
  maze **cannot** be skipped.
- The deck changes from damaged to repaired, for you.
- Ned appears on the ship once he has the map, and the cabin boy is gone after the voyage.
- At the lair entrance: "Elvarg moves forward.". Elvarg is yours only.
- Dragonfire: "You manage to resist some of the dragonfire." with the shield. Without it: "You are horribly burned by
  the dragonfire!", which also drains your stats.
- The secret wall south of the lair: "You found a secret door." It becomes a shortcut to Karamja.
- Elvarg's head is gone from your backpack and bank after completion. The lamps need level 40 in the skill.

**Known limitations**
- The voyage, the lair reveal and cutting off the head are text, not cutscenes.
- **Wormbrain cannot be killed live; pay him.**
- Some maze ladders and one corridor door are made broken or locked, so that the reworked maze behaves the way the
  wiki describes. Some ladder landings are inferred.
- "Study" on the map pieces, Melzar's notes, ghost speech and the achievements are not implemented. The square-shield
  skeletons are missing.
- Dragonfire comes about every 5 seconds (more often if you stand out of melee range), with no breath graphic. Elvarg
  fights in melee.
- After the quest, the ship can be repaired and sailed again until you find the secret passage.

**Jump points:** 1 started, 2 Oziach's task, 3 briefed, 4 ship bought, 5 deck repaired, 6 Ned asked for the map, 7 Ned
waiting on the ship, 8 on Crandor, 9 Elvarg slain, 10 done. To test the voyage and Elvarg: `;;nxt quest 4 set 7 16`
(16 lets the Duke hand you a shield), then board the Lady Lumbridge at Port Sarim (`;;tele 3050 3208`) and talk to Ned.

---

## 11. Plague City (key 83, members)

**Needs:** Cooking 4 to mix the cure (`;;nxt level 7 4`). Bring dwellberries (`;;item 2126`), a rope (`;;item 954`),
4 buckets of water (`;;item 1929 4`), chocolate dust (`;;item 1975`), a bucket of milk (`;;item 1927`) and snape grass
(`;;item 231`). A spade is on your tool belt.
**Start:** Edmond, in the garden north of East Ardougne castle. `;;nxt quest 83 tp`

1. Edmond > "What's happened to her?" > Accept.
2. Alrena (in the house): give her the dwellberries. She makes a gas mask.
3. Take the picture from the table in the house. Talk to Edmond, then wear the gas mask.
4. Use 4 buckets of water on the mud patch, then Dig it: you drop into the sewer.
5. Try to open the grill on the pipe. Use the rope on the grill, then talk to Edmond: "1... 2... 3... Pull!" and the
   grill comes off.
6. Climb the pipe (mask on) into West Ardougne.
7. Use the picture on Jethick: he gives you a book. Take it to the Rehnisons' door; Ted lets you in. Talk to Ted and
   Martha, then go upstairs to Milli.
8. Try the plague house door (black cross): the mourners refuse.
9. Civic Office clerk > "Who is through that door?" > "This is urgent though!"
10. Upstairs, Bravek > "This is really important though!" > "Do you know what's in the cure?": a scruffy note.
11. Chocolate dust on milk, then snape grass: hangover cure. Alrena gives you a pestle and mortar if you need one. Give
    the cure to Bravek > "They won't listen to me!": the warrant.
12. Plague house door with the warrant: you sneak in. Search the barrel for a small key, go down the spooky stairs,
    unlock the cell and talk to Elena.
13. Leave, open the manhole in the square (`;;tele 2529 3304`), climb down, and talk to Edmond in the sewer. Quest
    complete: 2,425 Mining XP, a magic scroll, 1 QP.

**Watch for**
- The mud patch turns into a dug hole. Edmond leaves the garden and stands in the sewer; a player who has not started
  still sees him in the garden.
- "The Cellar Dwellers" music unlocks in the sewer.
- Ropes appear on the grill, then the grill vanishes. Overhead chat: your "1...", "2...", "3...", "Pull!", then Edmond's
  "Whew!".
- Bravek's "Grruurgh!" and the mourners' argument appear as overhead chat.
- Elena disappears from the cell and appears at home.
- Without the mask: "I can't let you enter the city without your gasmask on."
- Reading the scroll teaches Ardougne Teleport. A second scroll explodes into ashes.

**Known limitations**
- **Ardougne Teleport and teletabs are not locked or unlocked by this quest yet**: anyone can cast them.
- The fades around the grill and the pipe are omitted.
- The only ways into West Ardougne are the pipe and the manhole. After the quest the pipe still needs the mask until
  Biohazard.
- The head mourner, the talkable mourners and other West Ardougne people are not implemented.
- Coming down the Civic Office stairs puts you in the side room; step out east or south.
- Some small lines are local wording.

**Jump points:** 1 started, 2 mask made, 3 dig plan, 4-6 buckets poured, 7 soil soft, 8 in the sewer, 9 rope tied,
10 grill off, 11 in West Ardougne, 12 book, 13 inside the Rehnisons', 14 parents told, 15 Milli told, 16 plague door
tried, 17 clerk done, 18 note, 19 cured, 20 warrant, 21 inside the plague house, 22 cell unlocked, 23 Elena freed,
29 done. For example `;;nxt quest 83 set 11 0`; bring the picture, or `;;item 1510`.

---

## 12. Jungle Potion (key 66, members)

**Needs:** Herblore 3 (`;;nxt level 15 3`). The optional Pothole Dungeon has level 57 jogres.
**Start:** Trufitus, in his hut north-east of Tai Bwo Wannai, Karamja. `;;nxt quest 66 tp`

1. Trufitus > "It's a nice village, but where is everyone?" > "Me? How can I help?" > Accept.
2. Snake weed: search a marshy jungle vine south-west of the village. Clean the herb, then Trufitus > "Of course!"
3. Ardrigal: search the palm trees north-east of the village. Clean it and give it to him.
4. Sito foil: search the scorched earth to the south. Clean it and give it to him.
5. Volencia moss: search the rocks in the mine to the south-east. Clean it and give it to him.
6. Rogue's purse: search the rocks by the shore (`;;tele 2824 3120`) > "Yes, I'll enter the cave." In the Pothole
   Dungeon, search a fungus-covered cavern wall. Clean the herb, then climb out by the hand holds.
7. Trufitus with the rogue's purse: quest complete. 775 Herblore XP lamp, 1 QP.

**Watch for**
- Searching before Trufitus asks: "You find nothing of significance." or "Unfortunately, you find nothing of
  interest."
- Cleaning a herb before he asks for it is refused.
- A searched cavern wall turns into a fungus pattern and grows back after about a minute.
- **After the quest** Imiago and ten villagers appear in Tai Bwo Wannai (Gabooty's shops among them). Before it the
  village is nearly empty.
- After the quest, a clean quest herb used on Trufitus is swapped for a few coins.

**Known limitations**
- Paying the calquat gardener is not tied to this quest: anyone can pay.
- The hardwood grove is open to everyone (the wiki agrees).
- Any clean rogue's purse is accepted once you have searched a cavern wall; the game cannot tell where a herb came
  from.
- Only the cavern walls run out; there are no search or climb animations.
- The warning pop-ups are chat messages, and the start refusal uses the server's generic wording.
- Rionasta's parcel service does not exist. Trufitus' later lines assume Tai Bwo Wannai Trio has not been started.

**Jump points:** 1 snake weed, 3 ardrigal, 5 sito foil, 7 volencia moss, 9 rogue's purse, 11 all herbs given (lamp
waiting for a free space), 12 done. For example `;;nxt quest 66 set 9 0`.

---

## Known issues found before this test (not quest-specific; fixes planned before the next wave)

- **An NPC can wander out of its own conversation.** Wandering NPCs (e.g. Thurgo, shopkeepers) keep taking wander steps while
  you talk to them; if one steps out of reach mid-conversation, the conversation closes. Just talk to them again. The Knight's
  Sword holds Thurgo still during its own hand-overs; other NPCs may still do this.
- **A very long walk to an object may silently do nothing.** If you click an object far away (more than about 60 seconds of
  walking), the click is dropped when you arrive. Click it again once you are close.
- **Item boxes and every quest's start menu are server-driven** (no retail quest-overview window).

## What to send back

For any problem, write one line with:

1. **the quest** (name or key),
2. **the step** (the step number from this list, or the stage from `;;nxt quest <key>`),
3. **what you clicked or chose** (NPC, object or item, and the option or menu line),
4. **what happened** (the exact text if there was any, or "nothing happened"), and what you expected instead.

Screenshots help most for visual things: the camera in Death Plateau, the race's hint arrows and checkpoints, overhead
chat, NPCs that should or should not be there, and any `<p=1>` showing in a message box. You do not need to describe
everything in detail: `logs/server.out.log` records every NPC and object click and every dialogue choice, so the
approximate time of the problem is enough to find it. If `;;nxt quest` showed any quest as FAILED, send that line too.
