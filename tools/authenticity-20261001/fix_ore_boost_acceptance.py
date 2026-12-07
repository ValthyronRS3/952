from pathlib import Path
import shutil
p=Path('Valthyron952/game/com/rs/game/player/client/Native950EconomyRegressionAcceptance.java');b=Path('backups/authenticity-20261001')/p
if not b.exists():b.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(p,b)
s=p.read_text().replace("the ore box's +20 milestone reads the base Mining level, not a boosted one", "the ore box's +20 milestone accepts temporary Mining boosts").replace('R10 the ore box milestone reads the base Mining level','R10 the ore box milestone follows temporary Mining boosts').replace('oreBoxBaseLevel','oreBoxBoostedLevel')
a=s.index('        check(Native950OreBox.stored(p, 436) == 100',s.index('static void oreBoxBoostedLevel'));b=s.index('        p.getOreBoxContents().clear();',a)
s=s[:a]+'''        // Wiki Template:Ore box mechanics revision36763077 explicitly permits temporary boosts.
        check(Native950OreBox.stored(p, 436) == 105 && f.amount(436) == 0,
                "boosted Mining 7 permits the +20 capacity");
        p.getSkills().setLevelWithoutRefresh(Skills.MINING, 6);
        f.give(436, 5);f.run(2);
        f.button(1473, 5, 1, f.slot(44779), 44779);f.run(1);
        check(Native950OreBox.stored(p, 436) == 105 && f.amount(436) == 5,
                "expiring boost preserves excess ore but does not permit another deposit");
        p.getSkills().setXpWithoutRefresh(Skills.MINING, Skills.getXPForLevel(Skills.MINING, 7));
        p.getSkills().setLevelWithoutRefresh(Skills.MINING, 7);f.run(2);
        f.button(1473, 5, 1, f.slot(44779), 44779);f.run(1);
        check(Native950OreBox.stored(p, 436) == 110 && f.amount(436) == 0,
                "permanent level 7 permits more ore without losing the boosted deposit");
'''+s[b:];p.write_text(s)
