# Quest presentation on the 950 client - what a quest may call, and what it must narrate

quests100 protocol pass, 23 Sep 2026. Class: `game/com/rs/game/player/client/Native950QuestPresentation.java`.
Proof: `Native950QuestPresentationAcceptance` (PASS, 38,158 checks). Evidence: `reports/quests100-protocol.md`.

Everything below marked **USE** was derived from the 950 client binary (parser field walk equal to the
client's own descriptor size), cross-checked against the 919 client's handler of the same shape and the
legacy 910 encoder, and is pinned in `resources/native950/quest-presentation-950.properties` where a cache
id is involved. The pins are grouped by consumer: the item box re-hashes only interface 1189 and script 3449
(`verifyItemBoxBindings`), the jingle/music calls only the 127 jingle archives and enums 1345/1351
(`verifyAudioBindings`), so a changed jingle archive can never take the item box down. Nothing in this list has been seen rendered by a live client yet; that is the one open
step for all of it (see "Live check" at the end).

## USE

| What the quest wants | Call | Rules |
|---|---|---|
| "You find a key." with the key's picture (chatbox item box) | in a transcript script: `Native950QuestScript.item(itemId, "You find a key.")`; in your own `Dialogue`: `Native950QuestPresentation.itemDialogue(player, itemId, text)` and answer `run(1189, 20)` | Interface 1189. One Continue, component **1189:20** (not 15, not 8). The fixture's `cont()` answers it. The legacy `sendItemDialogue`/`sendEntityDialogue(IS_ITEM)` route is still refused on a native player - do not use it. |
| Arrow over an NPC | `hintArrow(player, npc)` | The NPC must be in that player's NPC list (placed and in view). One quest slot (0); a new arrow replaces the old one. |
| Arrow over another player | `hintArrow(player, target)` | The target must be in the viewer's PLAYER_INFO list (near enough to be drawn); the arrow carries its world index, which is the index PLAYER_INFO adds it at (proved routed with two native players). |
| Arrow over a tile | `hintArrow(player, tile)` or `hintArrow(player, tile, HINT_NORTH/SOUTH/EAST/WEST/CENTRE)` | Absolute tile; plane matters. |
| Remove the arrow | `clearHintArrow(player)` | Arrows are client state: they do not survive a relog. Re-send from your login/region hook if the stage still needs one. |
| Cutscene camera: move the eye | `cameraMoveTo(player, tile, height, speed, acceleration)` | `tile` must be inside the player's loaded scene (returns false and sends nothing otherwise). `height` is above the ground at that tile, in the legacy fine units (the 910 content's 3000..9000 values carry over unchanged). `speed` 0..255; `acceleration` 0..255, **>= 100 (`CAMERA_JUMP`) jumps** (inference, see report). |
| Cutscene camera: aim | `cameraLookAt(player, tile, height, speed, acceleration)` | Same rules. |
| Give the camera back | `cameraReset(player)` | **Always** reset at the end of a scene and on every way out of it (walk-away, logout, death, dialogue cancel). |
| Spot animation on a tile | `tileGraphic(tile, graphicId)` (every native viewer) or `tileGraphic(player, tile, graphicId)`; `-1` clears | `graphicId` must be in the verified 910/950 identity table (`Native950PlayerEffects.isVerifiedGraphic`, ~6,960 ids); anything else throws - also when no player is in range (the broadcast form returns how many were sent). |
| Animate a loc (lever, chest, machine) | `locAnim(object, sequenceId)` or `locAnim(player, object, sequenceId)` | The sequence must be a 950 sequence **you have evidence for** (best: the loc's own `ObjectDefinitions.objectAnimation`, or a wiki/cache-named sequence). Only its existence in index 20 is checked, before any viewer is looked for (a wrong id throws even with nobody in range). |
| Sound effect / voice line | `sound(player, soundId)` / `voice(player, soundId)` | The id's meaning must come from evidence: the RS3 wiki names 3,347 ids on their `File:` pages (Bucket `sound_id`, e.g. `File:RARGH!.ogg` = 2986). Only "is an index-14 archive" is checked. |
| Quest jingle | `jingle(player, archiveId)`; `jingles()` lists all 127 | Only the 127 pinned quest jingles of the wiki "Jingles" page (`resources/native950/quest-jingles-950.tsv`), incl. **Quest Complete 1 = 8695, 2 = 13892, 3 = 21096**. Plays on the same verified route as the level-up and R6 completion jingles. |
| Unlock a music track | `unlockMusic(player, "Track name")` | Cache name (enum 1345). Goes through `Native950MusicPlayer.unlock` (message + save). `trackId(name)` for the id. |

### A narrated cutscene that works today

Do **not** `player.lock()` during a dialogue (a locked player's conversation is cancelled every tick,
ROUTERS §17). A scene is: `cameraMoveTo` + `cameraLookAt`, then a transcript script whose pages carry the
story (NPC ForceTalk and animations through the entity masks, `tileGraphic`, `locAnim`, `sound`), then
`cameraReset` in the script's last `perform(...)` **and** in its cancel path. Hint arrows point at the next
target once the scene is over.

## NARRATE INSTEAD (NOT VERIFIED - do not use)

| Feature | What is known | Instead |
|---|---|---|
| Camera shake / stop shake | Opcode 27 (size 6) calls the camera controller's shake slot; byte positions derived, but which argument is type / amplitude / frequency is not | A box line: "The ground shakes violently!" |
| Smooth camera reset, "camera 2" switch | Opcodes 106 and 6 identified (919 CAM_SMOOTHRESET / CAM2_ENABLE) but not shipped | `cameraReset` |
| Fade to black / fade in | Interfaces 120 / 170 exist (scripts 732 / 733 animate their model), but the 950 root slot a fade mounts in is not derived | A box line: "Everything goes black..." |
| NPC ForceMovement (NPC jumps, is knocked back) | The mask writer is derived (`Native950NpcMasks.Update.forceMovement`) but no engine adapter drives it | Move the NPC with a normal walk/teleport, or narrate |
| Minimap flag / minimap blackout | Opcodes 110 / 221 are leads only; the 910 `sendMinimapFlag`/`sendMiniMapStatus`/`sendBlackOut` stay NO-OP | Omit |
| Item / NPC / model on any other interface | The IF_SETOBJECT / IF_SETMODEL / IF_SETNPCHEAD / IF_SETANIM server packets are not derived; the item box works through client script 3449, which targets 1189:7 only | Use the item box; NPC heads only in 1184 (existing chathead path) |
| Stop a voice line, area (positional) sounds | Opcode 76 (stop) and 164 (area sound, zone family) are leads | `voice` lines are short; omit area sounds |
| Projectiles | Already `Native950Projectiles`, six verified rows only | Do not add ids |
| 910 senders | `World.sendGraphics(tile)`, `sendObjectAnimation`, `sendProjectile*` (STRICT: throw), `sendCamera*`, `sendHintIcon`, `sendSound`, `sendVorbis*`, `sendMusicEffect`, `sendCutscene` (NO-OP) | Call `Native950QuestPresentation` |

## Tests

Use `Native950QuestTestFixture`: `cont()` answers 1189:20; `f.frames` holds `HINT_ARROW`, `CAM_*`,
`MAP_ANIM`, `LOC_ANIM`, `VORBIS_SOUND`, `VORBIS_SPEECH_SOUND` frames (decoders to copy:
`Native950QuestPresentationAcceptance.parseHint/parseMoveTo/parseLookAt/parseMapAnim/parseLocAnim/parseSound`);
`f.audio()` shows jingles.

## Live check (the one remaining step)

In a live session: an item box shows the item model and Continue answers it; an arrow appears over an NPC
and a tile and clears; `cameraMoveTo/LookAt` move the camera and `cameraReset` returns it; a tile graphic
and a loc animation play; a sound and a jingle are heard. If the item appears at the wrong size, pass an
explicit zoom (`itemDialogue(player, id, zoom, text)`); the default zoom is the one inference in the item box.
