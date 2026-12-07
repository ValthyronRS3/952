from pathlib import Path
root=Path(__file__).resolve().parents[2]
main=root/'Valthyron952/game/com/rs/game/player/client'
stage=root/'tools/skills-authenticity/dg-ring-combat-stage'
patches={
'Native950AbilityLoadout.java':[
 ('        if(l==null||target==null)return l;', '        if(l==null||target==null)return l;\n        {double ring=Native950DgRingCombat.chance(player,gear,l.chance);if(ring!=l.chance)l=new Native950AbilityLoadout(l.style,l.base,ring,l.prayer,l.critLevel,l.animationKey,l.twoHanded,l.dualWield);}') ,
 ('baseDamage(r.rangedLevel,tier,offTier,','baseDamage(Native950DgRingCombat.rangedDamageLevel(player,r.rangedLevel),tier,offTier,')],
'Native950CombatPrayer.java':[
 ('Math.max(1,level-npc.getPrayerDebuff(DEFENCE_LEVEL))','Math.max(1,level-npc.getPrayerDebuff(DEFENCE_LEVEL)-Native950DgRingCombat.drained(npc))'),
 ('return Native950Fortitude.reduce(player,after);','return Native950DgRingCombat.reduce(player,Native950Fortitude.reduce(player,after));')],
'Native950BossDamage.java':[
 ('damage=Native950Fortitude.reduce(p,damage);','damage=Native950DgRingCombat.reduce(p,Native950Fortitude.reduce(p,damage));')],
'Native950Conjures.java':[
 ('(DURATION_TICKS+Native950NecromancyAbilityExpansion.pactTicks(p))*durationMultiplier(p)','Native950DgRingCombat.conjureDuration(p,DURATION_TICKS+Native950NecromancyAbilityExpansion.pactTicks(p))*durationMultiplier(p)')],
'Native950MeleeCombat.java':[
 ('    private boolean ordinaryAdmission(Fighter f,Player p)', '    boolean ordinaryAdmission(Fighter f,Player p)'),
 ('        try{kingBlackDragon.land(this,tick,rolls);','        for(Player p:effectPlayers)Native950DgRingCombat.tick(p,this);\n        try{kingBlackDragon.land(this,tick,rolls);'),
 ('Native950WeaponPoison.onHit(player,npc,actual,this); // SKILLS11 herblore: Poisonous', 'if(!abilityUsed||!dot(ability.ability))Native950DgRingCombat.onHit(player,npc,actual,gear.style(),this);\n                Native950WeaponPoison.onHit(player,npc,actual,this); // SKILLS11 herblore: Poisonous'),
 ('        if(!dot)Native950WeaponPoison.onHit(player,npc,actual,this);','        if(!dot)Native950DgRingCombat.onHit(player,npc,actual,style,this);\n        if(!dot)Native950WeaponPoison.onHit(player,npc,actual,this);')],
'Native950BossCombat.java':[
 ('    static int primaryDamage(', '    static int ringDot(Native950MeleeCombat c,Player p,NPC n,int damage){return damageEncounter(c,p,n,damage,Hit.HitLook.MAGIC_DAMAGE,false,Native950CombatStyles.MAGIC,Native950BossFight.Kind.DOT,"Blazer");}\n    static int primaryDamage('),
 ('        if(!dot)Native950WeaponPoison.onHit(p,f.npc,actual,c);','        if(!dot)Native950DgRingCombat.onHit(p,f.npc,actual,style,c);\n        if(!dot)Native950WeaponPoison.onHit(p,f.npc,actual,c);'),
 ('Native950OffensiveAbilities.clearDotsOn(p,npc);Native950MeleeAbilityExpansion.clearDotsOn(p,npc);','Native950DgRingCombat.clearOn(p,npc);Native950OffensiveAbilities.clearDotsOn(p,npc);Native950MeleeAbilityExpansion.clearDotsOn(p,npc);'),
 ('Native950OffensiveAbilities.clearBleedsOn(p,npc);','Native950DgRingCombat.clearOn(p,npc);Native950OffensiveAbilities.clearBleedsOn(p,npc);')],
'Native950RangedMagicAbilityExpansion.java':[
 ('return ownBurning(p,target)||Native950OffensiveAbilities.burning(p,target);','return ownBurning(p,target)||Native950OffensiveAbilities.burning(p,target)||Native950DgRingCombat.burning(p,target);')],
'Native950DgPass2Acceptance.java':[
 ('            if (only.equals("crafting"))','            if (only.equals("ringcombat")) Native950DgRingCombatAcceptance.run(w,a,b);\n            if (only.equals("crafting"))')]
}
for name,changes in patches.items():
    text=(main/name).read_text(encoding='cp1252')
    for old,new in changes:
        assert old in text,(name,old)
        text=text.replace(old,new)
    (stage/name).write_text(text,encoding='cp1252')
print('Staged',len(patches),'narrow combat seams; main untouched')
