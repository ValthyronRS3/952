from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950AbilityBarAcceptance.java');s=p.read_text();marker='            int[][] variants={{1,1,40935}'
addition='''            for(int skill:new int[]{Skills.MAGIC,Skills.HITPOINTS}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}
            p.setHitpoints(p.getMaxHitpoints());Ability offering=Native950AbilityBook.byRow(6,265);
            Native950Abilities.setAdrenaline(p,450);Native950Abilities.startGlobal(p);
            f.click(1461,1,265,-1,1);
            check(Native950OffensiveAbilities.remaining(p,offering)==150,"docked last-row click activates Sanguine offering during GCD while unarmed");
            check(Arrays.equals(f.script(6570,53444),new int[]{53444,0,150,1,1}),"row265 sends its authored cooldown structure and duration");
            check(Native950Abilities.adrenaline(p)==450,"row265 preserves adrenaline");
            f.ticks(3);check(!Native950Abilities.globalBlocked(p),"off-GCD row does not extend global cooldown");
            Native950OffensiveAbilities.resetCooldown(p,6,265);p.setHitpoints(p.getMaxHitpoints());route(f,offering,1461,1,0);
            f.click(1430,Native950ActionBar.FIRST_USE,-1,-1,1);
            check(Native950OffensiveAbilities.remaining(p,offering)==150,"dragged row265 activates from native actionbar click");
'''
s=s.replace(marker,addition+marker)
p.write_text(s)
