from pathlib import Path
p=Path('Valthyron952/game/com/rs/game/player/client/Native950MeleeCombat.java')
s=p.read_text()
def once(old,new):
    global s
    assert s.count(old)==1,(s.count(old),old[:100])
    s=s.replace(old,new)
once('Native950CombatProjectiles.Flight flight=ability==null&&fighter.fight==null?Native950CombatProjectiles.prepare(player,npc,gear):null;',
     'Native950CombatProjectiles.Flight flight=ability==null||Native950AbilityExpansion.basic(ability.ability)?Native950CombatProjectiles.prepare(player,npc,gear):null;')
needle='if(ability==null&&!Native950CombatGameplaySettings.automaticBasic(player))return;\n                boolean paid='
once(needle,'if(ability==null&&!Native950CombatGameplaySettings.automaticBasic(player))return;\n                Native950CombatProjectiles.Flight flight=ability==null||Native950AbilityExpansion.basic(ability.ability)?Native950CombatProjectiles.prepare(player,npc,gear):null;\n                boolean paid=')
old='if(abilityUsed)Native950AbilityPresentation.cast(player,ability.ability,npc,sequence,ability.visualStruct);'
assert s.count(old)==2
s=s.replace(old,'if(abilityUsed&&flight==null)Native950AbilityPresentation.cast(player,ability.ability,npc,sequence,ability.visualStruct);')
once('damage,critical,flight,basicSnapshot));','damage,critical,flight,ability,basicSnapshot));')
once('int actual=abilityUsed&&Native950AbilityExpansion.suppressPrimaryHit(ability.ability)?0:abilityDamage(player,npc,damage,look,gear.style(),abilityUsed&&dot(ability.ability),prayerHit);swings++;',
     'int actual=abilityUsed&&Native950AbilityExpansion.suppressPrimaryHit(ability.ability)?0: fighter.fight!=null\n                ?Native950BossCombat.primaryDamage(this,fighter,player,damage,look,gear.style(),abilityUsed?ability.ability:null,prayerHit)\n                :abilityDamage(player,npc,damage,look,gear.style(),abilityUsed&&dot(ability.ability),prayerHit);swings++;')
once('i.flight.land(npc);applyPlayerStrike(i.fighter,i.player,i.gear,i.damage,i.critical,null,i.basicSnapshot);',
     'if(i.fighter.fight!=null&&!Native950BossCombat.admits(i.fighter.fight,i.player))continue;\n            i.flight.land(npc);applyPlayerStrike(i.fighter,i.player,i.gear,i.damage,i.critical,i.ability,i.basicSnapshot);')
once('final Native950OffensiveAbilities.Strike basicSnapshot;\n        PlayerImpact(',
     'final Native950OffensiveAbilities.Strike ability,basicSnapshot;\n        PlayerImpact(')
once('Native950CombatProjectiles.Flight flight,Native950OffensiveAbilities.Strike snapshot){this.due=due;',
     'Native950CombatProjectiles.Flight flight,Native950OffensiveAbilities.Strike ability,Native950OffensiveAbilities.Strike snapshot){this.ability=ability;this.due=due;')
start=s.index('                int first=npc.getNextHits().size();',s.index('void bossPlayerSwing('))
end=s.index('                boolean thrown=',start)
block=s[start:end]
assert 'Native950BossCombat.primaryDamage(' in block and 'explode(' in block
s=s[:start]+'                if(flight!=null){flight.launch(player,npc);playerImpacts.add(new PlayerImpact(tick+flight.ticks,fighter,player,gear,damage,critical,flight,ability,basicSnapshot));}\n                else applyPlayerStrike(fighter,player,gear,damage,critical,ability,basicSnapshot);\n'+s[end:]
p.write_text(s,encoding='utf-8',newline='')
print('Unified basic impact dispatch; explicit basic and boss flights now capture their accepted ability.')
