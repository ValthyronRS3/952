from pathlib import Path
import shutil,difflib
root=Path(__file__).resolve().parents[2]
stage=root/'tools/skills-authenticity/dg-runecrafting-stage'
backup=root/'backups/skills-authenticity-20260929/root'
files=[]
for src in stage.glob('*.java'):
 dst=root/'Valthyron952/game/com/rs/game/player/client'/src.name;files.append((src,dst))
for src in (stage/'resources/native950').glob('*'):
 dst=root/'Valthyron952/resources/native950'/src.name;files.append((src,dst))
for src,dst in files:
 if dst.exists():
  old=backup/dst.relative_to(root);old.parent.mkdir(parents=True,exist_ok=True)
  if not old.exists():shutil.copy2(dst,old)
  if src.name in ('Native950Dungeoneering.java','Native950Runecrafting.java','Native950DaemonheimResources.java','Native950DgPass2Acceptance.java'):
   a=dst.read_text(encoding='cp1252').splitlines();b=src.read_text(encoding='cp1252').splitlines()
   changes=list(difflib.unified_diff(a,b));assert len(changes)<45,(src.name,'Shared source changed; rebase required')
 shutil.copy2(src,dst);print(dst.relative_to(root))
report=root/'protocol-analysis/skills-authenticity-20260929.md'
with report.open('a',encoding='utf8') as out:out.write('''

## Resumed root pass31: native Daemonheim Runecrafting altar

Implemented the actual high-complexity mapped altar's Imbue / Imbue runes / Imbue staff operations and ingredient-on-altar path. Original Make-X1370/1371 now uses cache root6848, names6849, and all three authored categories:6850 Runes (13),5189 Necrotic Runes (4),6851 Magic Weapons (6). No replacement option dialogue. Existing catalogue category ordinals remain unchanged; only their proven root/name metadata is connected. Sixty raw pins protect the altar, recipes, alternative-material structs, animation/graphic assets and enums.

Rune actions use up to5 essence and cap Make-X at50 actions; incomplete final batches consume/award only the actual essence. Fresh individual item pages (Air37045542, Law37045634, other thirteen recipes archived with revision metadata) all specify5 essence, agreeing with the cache's native quantity display, despite the overview37061402/altar37045644 older ten-rune wording. Current per-essence XP and boostable level/multiplier tables are applied, including law2x at110, death2x at131, and necrotic rows. Weapons use exact unbound backpack inputs, accepted higher-tier alternatives from structs19438/19439/14980, equal Magic/Runecrafting39.5 or106XP, and correct catalytic staff17013 (legacy table incorrectly chose16967). Actual law/catalytic-wand receipts earn tasks583/589 and publish their native fields; generated-floor earned task coverage is now15 of47.

Receipts retain floor, altar instance/id/type/rotation/tile, session, controller, position, ordinary ingredient identities and typed states. Menu swaps, movement, level loss, controller/action replacement, callback re-entry and changed/future task payloads cannot inherit a pending receipt. Callback-installed actions survive refusal. All introduced materials/products are dungeon-only; a new test caught the four modern necrotic runes absent from the old purge roster, which is fixed before publication. Low-complexity room templates have no functioning altar.

Validation: final isolated native acceptance393 checks, using actual generated floor, encrypted object/item-on-object/category/product/quantity/Make inputs, all23 outputs, partial batches, fifty-action cap, alternative weapon material, boost boundary, exact XP, saved task fields/character codec, full inventory, ten callback mutations and actual modern-item retirement. Existing earnedTasks145, RunecraftingAtomic and ProductionUi passed on the final overlay; full DgPass2 passed611 on the preceding code (before the additional purge/task-state guards). Initial failures retained: test read a queued product packet before a world tick; low-complexity fixture incorrectly expected a functioning altar; real modern-rune containment omission fixed. Logs: root31-dg-runecrafting-private*.

Remaining limits: rune/weapon cadence is retained legacy policy where Wiki leaves ticks blank (2/7); Bone/Flesh/Miasma use published1tick. Overview/UI conflicts are not claimed resolved globally. Artisan ring role, arcane apoterrasaur and Hero's Welcome multiplier bonuses still need their earned native unlock integration. Impure-essence ritual acquisition and newer necrotic binding/spell breadth remain separate missing paths; this pass does not hand out essence or invent rituals. Sequence13659/13662 and graphic2571 are pinned legacy mappings; no new guessed sound IDs. Live rendered pixels and audible effects remain unverified.
''')
