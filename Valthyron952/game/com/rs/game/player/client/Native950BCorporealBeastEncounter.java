package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Wiki attacks and spear mitigation; numerical gaps are explicitly recorded in the resource ledger. */
final class Native950BCorporealBeastEncounter implements Native950BossEncounter {
    private static final String KEY=Native950BCorporealBeast.KEY;
    private static final Native950BossAttacks ATTACKS=Native950BossAttacks.load(KEY);
    private static final Map<Integer,String> WEAPONS=weapons();
    private NPC core;
    private boolean coreQueued;
    public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,8133));f.setRespawn(Native950BossFight.Respawn.ENGINE);Native950BossHud.track(f.battle(),f.npc(),4914);f.battle().setLootPolicy(Native950BCorporealBeastLoot.POLICY);} // BOSSAUTH araxxor: wiki drop model (sigils, gem table)
    public void incoming(Native950BossFight f,Native950BossFight.Incoming hit){
        if(!fullDamageWeapon(hit.weaponId()))hit.setLifePoints(hit.lifePoints()*0.5);
        if(hit.lifePoints()>ATTACKS.constant("coreHitTrigger")&&!coreLive()&&!coreQueued){coreQueued=true;f.battle().after(1,"Corporeal Beast core from heavy hit",b->{coreQueued=false;if(!f.npc().isDead())spawnCore(f);});}
    }
    public boolean tick(Native950BossFight f){
        Player target=f.target();if(target==null||f.npc().isDead()||f.now()<f.nextAttackTick()||!f.lineOfSight(target,16))return false;
        f.setNextAttack(4);
        // BOSSAUTH araxxor: Devour is an action of its own (950 boss guide, Beasts 28645 p4831 -> struct 30621 "Devour": sequence 10053 with the
        // effect sequence 10054 / model 41118 = spot 1737); the familiar's remaining life points heal the Beast (Strategies)
        for(Player p:f.eligible()){NPC familiar=Native950Familiars.activeNpc(p);if(familiar!=null&&f.battle().arena().contains(familiar)){int food=Native950Familiars.devour(p);if(food>0){f.animate(10053);f.graphic(1737);f.heal(food);p.sendMessage("The Corporeal Beast devours your familiar and heals itself.");return false;}}}
        if(!coreLive()&&f.random().chance(coreChance(f)))spawnCore(f);
        int attack=f.inMelee(target)?f.random().weighted(Arrays.asList(0,1,2,3),new double[]{2,1,1,1}):f.random().between(1,3);
        // BOSSAUTH araxxor: boss guide struct 30618 "Melee attack" = 10058 (the profile's 10057 is the other swing; legacy picks either), structs
        // 30619/30620 "Magic (single target)"/"Magic (area target)" = 10410 for every magic attack (10058 is a melee swing with its own sound)
        f.face(target);f.animate(attack==0?(f.random().chance(.5)?10057:10058):10410);
        if(attack==0){f.hitLater(target,ATTACKS.attack("Melee"),1);return false;}
        if(attack==3){orb(f,new WorldTile(target));return false;}
        int flight=Math.max(2,f.projectile(target,attack==1?1825:1823,Native950BossPresentation.Geometry.DEFAULT));
        if(attack==1){f.hitLater(target,ATTACKS.attack("High damage"),flight);return false;}
        // Wiki names the drained resources but does not publish the distribution/amounts (APX-corp-stat-drain).
        int skill=f.random().pick(Arrays.asList(Skills.MAGIC,Skills.SUMMONING,Skills.PRAYER));
        Native950BossAttack drain=Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Stat draining")
            .range(0,5000).prayer(0.25).lifePoints((landing,random)->random.between(0,depleted(landing.target(),skill)?5000:2000))
            .onLand(landing->{Player p=landing.target();int amount=f.random().between(1,5);if(skill==Skills.PRAYER)f.drainPrayer(p,amount*10);else if(skill==Skills.SUMMONING)f.drainSummoning(p,amount);else f.drainSkill(p,skill,amount);}).build();
        f.hitLater(target,drain,flight);return false;
    }
    /** BOSSAUTH araxxor: the per-attack core chance - more players in the room and a lower Beast raise it (Dark energy core; boss guide struct
     *  30623 "As the Corporeal Beast's life points drop, there is a greater chance"); the shape is APPROXIMATED (attacks.tsv APX-corp-core*). */
    static double coreChance(Native950BossFight f){return coreChance(f.eligible().size(),1D-f.lifePoints()/(double)Math.max(1,f.maxLifePoints()));}
    static double coreChance(int players,double missing){
        return Math.min(1D,(Math.max(0,players)+1)/(double)ATTACKS.constant("coreChanceDivisor")*(1D+Math.max(0D,Math.min(1D,missing))*ATTACKS.constant("coreLowLifePercent")/100D));}
    private static boolean depleted(Player p,int skill){return skill==Skills.PRAYER?p.getPrayer().getPrayerpoints()<=0:p.getSkills().getLevel(skill)<=1;}
    private void orb(Native950BossFight f,WorldTile aimed){
        int flight=Math.max(2,Native950BossPresentation.projectile(new WorldTile(f.npc()),aimed,1824,Native950BossPresentation.Geometry.DEFAULT));
        f.battle().after(flight,"Corporeal Beast orb",b->{
            if(f.npc().isDead())return;boolean hit=false;for(Player p:f.eligible())if(near(p,aimed,1)){Native950BossFight.Result result=f.hit(p,ATTACKS.attack("Orb"));if(result.applied()&&!result.missed())hit=true;}
            // BOSSAUTH araxxor: exactly "five smaller orbs which rebound" (Strategies), each landing with spot 1806 (legacy; model 41112) on its tile
            if(hit)return;int spread=ATTACKS.constant("subOrbSpread"),made=0;for(int tries=0;made<ATTACKS.constant("subOrbs")&&tries<60;tries++){WorldTile rebound=new WorldTile(aimed.getX()+f.random().between(-spread,spread),aimed.getY()+f.random().between(-spread,spread),aimed.getPlane());if(!b.arena().contains(rebound)||!Native950BossAreas.floorFree(rebound,1))continue;made++;int ticks=Math.max(1,Native950BossPresentation.projectile(aimed,rebound,1824,Native950BossPresentation.Geometry.DEFAULT));f.areaHit(rebound,1,ATTACKS.attack("Rebounding orb"),ticks);b.after(ticks,"Corporeal Beast sub-orb lands",bb->{if(!f.npc().isDead())f.tileGraphic(rebound,1806);});}
        });
    }
    static boolean near(WorldTile a,WorldTile b,int radius){return a.getPlane()==b.getPlane()&&Math.max(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()))<=radius;}
    private boolean coreLive(){return core!=null&&!core.isDead()&&!core.hasFinished()&&Native950BossBattle.of(core)!=null;}
    private void spawnCore(Native950BossFight f){
        if(coreLive()||f.npc().isDead())return;WorldTile at=new WorldTile(f.npc().getX()+2,f.npc().getY()+2,f.npc().getPlane());WorldTile source=f.battle().instance()==null?at:Native950BossAreas.sourceOf(f.battle().instance(),at);
        if(source==null)return;core=f.battle().spawn(8127,source,new Core(f)); // BOSSAUTH araxxor: 1806 is the sub-orb landing spot, not a core summon effect
    }
    public void died(Native950BossFight f,Player credit){removeCore(f);Native950BossHud.untrack(f.battle(),f.npc());}
    public void reset(Native950BossFight f){removeCore(f);}
    public void respawned(Native950BossFight f){core=null;coreQueued=false;Native950BossHud.track(f.battle(),f.npc(),4914);}
    private void removeCore(Native950BossFight f){if(core!=null&&Native950BossBattle.of(core)==f.battle())f.battle().remove(core);core=null;coreQueued=false;}
    static boolean fullDamageWeapon(int id){return WEAPONS.containsKey(id);}
    static void verifyWeapons(){if(!"Ashes".equals(ItemDefinitions.getItemDefinitions(592).getName()))throw new IllegalStateException("Changed dark core ashes identity");for(Map.Entry<Integer,String> row:WEAPONS.entrySet()){ItemDefinitions item=ItemDefinitions.getItemDefinitions(row.getKey());if(item==null||item.isNoted()||!row.getValue().equals(item.getName()))throw new IllegalStateException("Changed Corporeal Beast spear/hasta identity "+row.getKey());}}
    private static Map<Integer,String> weapons(){Map<Integer,String> ids=new LinkedHashMap<Integer,String>();for(Map<String,String> row:Native950BossDataTable.load(KEY,"weapons.tsv")){int id=Native950BossDataTable.integer(row,"id");if(ids.put(id,Native950BossDataTable.required(row,"name"))!=null)throw new IllegalStateException("Duplicate Corporeal Beast spear id");}return Collections.unmodifiableMap(ids);}
    private static final class Core implements Native950BossEncounter {
        private final Native950BossFight beast;private long nextLeap;
        Core(Native950BossFight beast){this.beast=beast;}
        public void attached(Native950BossFight f){f.setDefences(Native950BossProfiles.defences(KEY,8127));f.setRespawn(Native950BossFight.Respawn.NEVER);nextLeap=f.now();}
        public boolean move(Native950BossFight f){return true;}
        public void died(Native950BossFight f,Player credited){if(credited!=null&&!f.battle().practice())Native950BossLoot.dropExtra(f.battle(),credited,new WorldTile(f.npc()),592,1);}
        public boolean tick(Native950BossFight f){
            if(beast.npc().isDead()){f.retire();return false;}if(f.npc().isDead()||f.npc().getPoison().isPoisoned())return false;
            boolean draining=false;for(Player p:f.eligible())if(near(p,f.npc(),1)){Native950BossFight.Result hit=f.hit(p,ATTACKS.attack("Core siphon"));if(hit.applied()&&!hit.missed())beast.heal(hit.lifePoints());draining=true;}
            if(!draining&&f.now()>=nextLeap){Player p=f.randomOf(f.eligible());if(p!=null){int flight=Math.max(1,f.projectile(p,1828,Native950BossPresentation.Geometry.DEFAULT));WorldTile at=new WorldTile(p);nextLeap=f.now()+5;f.battle().after(flight,"Dark energy core leap",b->{if(!f.npc().isDead()&&!beast.npc().isDead()&&!f.npc().getPoison().isPoisoned()&&b.arena().contains(at)&&Native950BossAreas.floorFree(at,1))f.teleport(at);});}}
            return false;
        }
    }
}
