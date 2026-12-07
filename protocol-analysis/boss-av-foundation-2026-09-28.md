# BOSS AV shared foundation (owner: av-telos, branch q/av-telos)

Consumers (av-araxxor, av-vorago, av-gwd2): when an area below shows `READY <area> <commit>`, run
`git -C <your wt> merge --no-edit <commit>` and use the API documented here. Do not copy the code.

## Status
READY AUDIO 65f4946
READY HUD 65f4946
READY BAR 65f4946
Merge 65f4946 (it contains a0d883f and aec371a). Changes since aec371a that matter to you:
- FIX `Native950BossPresentation.var(p, id, value, varbit)` now writes the pinned 950 id directly (VARBIT_LARGE / VARP_LARGE).
  Before, it went through `p.getPackets().sendVarBit/sendVar`, whose UI binding table DROPPED every varbit/varp it does not
  declare ("[Valthyron952] Dropped sendVarBit(32640, 0): writer rejected ... not bound in the 947 table" in the log) - so any
  boss HUD varbit sent that way never reached the client. Use `var` for your boss's own HUD varbits/varps (VARBIT/VARP rows).
- 65f4946 also carries the Telos files (Native950BTelos*, resources/.../telos/*); they touch nothing of yours.
History: a0d883f foundation; aec371a = Native950BossHud.java back to master's LF endings (a0d883f had rewritten it CRLF);
65f4946 = var fix + Telos. Tested on q/av-telos: Native950AvFoundationAcceptance 45 checks PASS; BossSeam/BossData/BossRoster/
BossRewards/BossWorld PASS; Telos/RakshaVisuals/KezalamVisuals PASS (at a0d883f); Native950BTelosVisualsAcceptance 113 PASS.
JUNIT a0d883f: OK (3132 tests) - same count as the master baseline, no failures (out/gate-av-telos-f1/junit.log).
JUNIT faebb8f (q/av-telos HEAD): OK (3137 = 3132 + 5 Telos visuals tests); acceptance gate 10/10 PASS (out/gate-av-telos-final).

## Findings that affect every boss (read even before READY)
1. The framework path is NOT why "nothing shows": a real headless Telos fight (encrypted input, real ticks) put every queued
   sequence / spotanim / tile graphic / projectile on the decoded wire with ZERO presentation refusals
   (temp/big8p2/out/av-telos-scratch/diag1.log). Check your boss for these instead:
   - SAME-TICK OVERWRITES: an NPC has ONE animation slot per tick. A special that calls `f.animate(special)` and then an auto
     helper that calls `f.animate(auto)` in the same tick sends only the auto's sequence (Telos Hold Still / So Much Power /
     tendril release were all lost this way). Pass a "no animation" flag to the hidden auto instead.
   - Same for `f.graphic(npc, x)` vs later graphics on the same entity/slot, and a transform + animation in one tick.
   - Wrong / missing roles (ids never wired, death anim only from profiles.tsv, P-transition anims never played).
   - An NPC animation queued on the tick its viewer TELEPORTS (e.g. a new phase form spawned on the player's landing tick) did
     not reach that viewer (Telos P5 emerge 28941); queue it a tick later (`battle.after(1, ...)`).
   - Tests: a special called from the test OUTSIDE a tick shifts every `later(n)` by one tick relative to its animation; drive
     specials through the boss's own tick (e.g. set its rotation and `f.setNextAttack(0)`) when asserting impact ticks.
   - The Write tool on this machine writes CRLF: after writing a whole file that master keeps LF, convert it back (q_check_eol).
2. Legacy (pre-animaya) sequences keep their frames in cache index 48 (not index 0). A sequence's frame groups
   (`anIntArray2139 >>> 16`) and per-frame sounds (`handledSounds[f][0] >>> 8`) are the best block/timing evidence; the 950
   `compatibleWithRender` check is family-only. Probe: temp/big8p2/out/av-telos-scratch/SeqInfo.java
   (`q_probe <you> <abs path>/SeqInfo.java SeqInfo seq=<lo>:<hi> spot=<lo>:<hi>`).
3. Sounds attached to sequence frames play client-side with the animation - correct animations already bring most boss
   audio (Telos's voice lines are sequence-frame sounds). The wiki Bucket `sound_id` (3,347 rows, saved to
   temp/big8p2/wiki/sound_id-bucket.json) has NO Telos/Araxxor/Vorago/GWD2 boss lines.
4. The cache has retail "boss bar" structs (param 8849 = name). Yours (from temp/big8p2/out/av-telos-scratch/structs-hud.log):
   Araxxor 32142 / Araxxi 32143 (8865=1181; 17553 prints "Enrage: n%" from varp 10950; 18324 shows a counter: 32142
   "Burn: " (colour 0xFFB400) / else "Acidity level: " when varp 10948 > 0), Gregorovic 33225 (8865=1181),
   Twin Furies 45403 (200k) / 45406 (300k, 8868=1), Helwyr 45404 / 45407, Vindicta 45405 / 45408 (GWD2 45xxx rows have no
   8865 -> the generic 1181; default 17553 case = varp 10950: 1 Normal, 2 Hard, 3 Challenge, -1 Story),
   Telos 21174 (P1-4, marks 75/50/25) / 31380 (P5), both 8865=1770 (Telos HUD overlay). VORAGO HAS NO boss bar struct in the
   950 cache -> no retail boss bar for Vorago (the client's own target panel 1490 still shows its health).
5. Boss buff/debuff icons exist as structs with 2794 (text) + 8109 (side) + 8114/8115 (sort); a stack number is the
   struct's own case in script 11077 (switch table: `python temp/big8p2/out/av-telos-scratch/cs2switch.py 11077`), e.g.
   Telos Armour Break 33651 -> varbit 32623, viruses 33655-33657 -> varbit 32637. Scan: StructScan.java 2794 8109.

## API (all world thread; every call is scoped to ONE battle and the boss's own presentation.tsv rows)
New presentation.tsv kinds (pinned like the others; evidence a/b/c as before):
- `SOUND <id>`  = index-14 audio archive (pin `14.<id>.0`)
- `HUD <struct>` = boss bar struct (pin = struct; verify also requires param 8849)
- `IFACE <iface>` = a HUD overlay interface (pin = component 0)
- `BAR <type>` = headbar config 2/72 type
- `BUFF <struct>` = buff-bar struct (verify makes it a driven entry via `Native950BuffBar.driveBoss`: side from 8109,
  countdown only if 8112 = 1)
Print shas: `q_probe <you> <project>/temp/big8p2/out/av-telos-scratch/PinPrint.java com.rs.game.player.client.PinPrint SOUND:<id> HUD:<struct> IFACE:<iface> BAR:<type> BUFF:<lo>-<hi> SEQ:.. SPOT:.. VARBIT:..`

AUDIO (`Native950BossPresentation`):
- `sound(Player p, int id)` / `voice(Player p, int id)` -> boolean (written?) - VORBIS_SOUND 54 / VORBIS_SPEECH_SOUND 44,
  loops 1, delay 0, volume 255, rate 256; p must be roster/participant of the battle; id must be a SOUND row.
- `sound(Native950BossBattle b, int id)` / `voice(b, id)` -> number of members written.
- Refusals are counted on the battle ("presentation:unlisted:SOUND:<id>").

HUD (`Native950BossHud`; the retail bar = interface 1181 in 1477:572, enum 7716 key 1051):
- `track(battle, npc, hudStruct)` (or `track(battle, npc)` = first HUD row): every member standing in the arena gets
  varp 10946 = struct, varbits 53294/53292 = max/current LP of npc (read each combat pass, diffs only), then IF_OPENSUB.
  If the struct's 8865 is another interface (Telos 1770) and it is an IFACE row, it opens too in HUD Overlays 1477:640.
- `phase(battle, index0)` -> varp 10949 ("Phase: index+1"); `phaseText(battle, "Phase 3")` = phase 2.
- `mode(battle, v)` / `enrage(battle, pct)` -> varp 10950 (meaning per struct: see finding 4).
- `counters(battle, a, b)` -> varps 10947 / 10948 (Araxxor's counter element).
- `bar(battle, 2|3, current, max)` -> varbits 53295/53296 (second bar) or 53297/53298 (third).
- `untrack(battle, npc)` / `close(battle)`; closing the battle, leaving the arena or the roster closes it
  (IF_CLOSESUB 1477:572 + varp 10946 = -1). Switching struct (Telos P5) = call track again with the new NPC/struct.
- `Native950BossPresentation.overlay(p, iface, true|false)` opens/closes an IFACE row in 1477:640 for one member.

BAR (`Native950BossPresentation.bar(entity, type, fill0to255)`): an allow-listed headbar type on the entity's next hitbar
list (NPC_INFO/PLAYER_INFO hit block). No boss in this pass has cache evidence for a custom headbar yet.

BUFF (`Native950BossPresentation.buff(p, struct, ticks)` / `clearBuff(p, struct)`): a BUFF row on the member's buff or
debuff bar (script 10624); cleared automatically when the player leaves the battle. Effects created with
`f.effect(p, key, stacks, ticks, new Native950BossStatus.Spec().icon(struct))` now show AND clear their icon (the old code
re-showed an ended icon). Stack numbers: write the struct's 11077 var with `Native950BossPresentation.var(p, id, v, true)`
(a VARBIT row).

Tests: `Native950AvFoundationAcceptance` (fixture key `test-boss-av`), 45 checks.
