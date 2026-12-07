package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
/** Hourly public D&D. Fifteen-minute warning then forty-five-minute encounter. */
final class Native950BDemonFlashMob implements Native950BossModule {
 static final String KEY="demon-flash-mob";
 static final int[][] LOCATIONS={{2541,3355},{2260,3135},{2583,2973},{3065,3469},{3202,2845},{3438,3097},{3622,3431},{3325,3287},{2992,3592},{3293,3642},{3347,3660},{3260,3704},{2982,3725},{3222,3730}};
 static final String[] PLACES={"north of West Ardougne","north of the Poison Waste","in the northeastern Feldip Hills","southwest of Edgeville","north of Menaphos","west of the Ruins of Uzer","southwest of Port Phasmatys","south of the Garden of Kharid","southwest of the Dark Warriors' Fortress","northeast of the Wilderness Chaos altar","west of Daemonheim","north of the Boneyard","at the Forgotten Cemetery","in the eastern Wilderness ruins"};
 static final String[] PREFIX={"Castellan","Deacon","Executioner","General"},SUFFIX={"Blazing","Corrupting","Frostborn","Glorious","Infernal","Obscured","Pestilent","Rending","Shattering","Terrifying"};
 static final String[][] NAMES={{"Av'aar","Bra'k","C'tcho","Dr'end","Eflu'vya","Fah'lth","Gro'dd","H'stur","Ik'uur","Jah'shu","Kla'tu","Lim'uul","Mord'uun","Na'ash","Org'one","Per'yl","Qr'rel","Ra'hasp","Sud'er","T'lon","Urga'l","V'lac","We'al","X'ppe","Ykr'ee","Z'shuu"},{"Acidius","Brutio","Cluacael","Detiel","Effluxam","Fractiel","Grindus","Haereticus","Impeso","Janio","Klepto","Lucius","Morbiel","Nullius","Oblator","Pupio","Quietus","Rectus","Salumnos","Thantio","Ulcus","Visony","Wendio","Xarkael","Yahiel","Zonos"}};
 private static Native950BDemonFlashMob active;
 private long announceAt=-1,spawnAt=-1,endAt=-1;private int location,prefix,suffix,alignment;private String name;
 Native950BDemonFlashMobEncounter event;
 Native950BDemonFlashMob(){active=this;}
 public String key(){return KEY;}
 Native950WorldEventStatus.Status status(){
  if(!Native950BDemonFlashMobAppearance.available())return new Native950WorldEventStatus.Status("Demon Flash Mobs","Unavailable","The encounter presentation is unavailable.");
  long now=Native950BossClock.now();
  if(event!=null&&!event.dead)return new Native950WorldEventStatus.Status("Demon Flash Mobs","Ends in "+Native950WorldEventStatus.ticks(endAt-now),event.name+" "+PLACES[event.location]);
  if(spawnAt>=0)return new Native950WorldEventStatus.Status("Demon Flash Mobs","Spawns in "+Native950WorldEventStatus.ticks(spawnAt-now),"Demonic energy "+PLACES[location]);
  return Native950WorldEventStatus.upcoming("Demon Flash Mobs",announceAt<0?-1:announceAt+1500-now,"A warning is announced 15 minutes before the demons appear.");
 }
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BDemonFlashMobLoot.verify();Native950BossRareDrops.verify();}
 public void worldTick(){if(!Native950BDemonFlashMobAppearance.available())return;long now=Native950BossClock.now();if(announceAt<0)announceAt=now;if(endAt>=0&&now>=endAt){if(event!=null)event.close();event=null;endAt=-1;}if(now>=announceAt){Native950BossRandom r=Native950BossRandom.live();location=r.between(0,13);prefix=r.between(0,3);suffix=r.between(0,9);alignment=r.between(0,1);name=PREFIX[prefix]+" "+NAMES[alignment][r.between(0,25)]+" the "+SUFFIX[suffix];spawnAt=now+1500;announceAt=now+6000;news("demonic energy is building up");}if(spawnAt>=0&&now>=spawnAt){event=start(location,prefix,suffix,name,Native950BossRandom.live());spawnAt=-1;endAt=now+4500;news("demons have appeared");}}
 private void news(String text){for(Player p:World.getPlayers())if(p!=null&&p.isNative950()&&!p.hasFinished()&&Native950Notifications.demonRaids(p)&&p.getSkills().getCombatLevelWithSummoning()>=120)p.sendMessage("<col=ffff00>News: "+(alignment==0?"Zamorakian":"Zarosian")+" "+text+" "+PLACES[location]+"!");}
 Native950BDemonFlashMobEncounter start(int loc,int pre,int suf,String display,Native950BossRandom random){if(loc<0||loc>=14||pre<0||pre>=4||suf<0||suf>=10)throw new IllegalArgumentException("Bad demon permutation");if(!Native950BDemonFlashMobAppearance.available())throw new IllegalStateException("Demon appearance unavailable");if(event!=null)event.close();WorldTile centre=new WorldTile(LOCATIONS[loc][0],LOCATIONS[loc][1],0);Native950BossAreas.Area arena=Native950BossAreas.rect(centre.getX()-25,centre.getY()-25,centre.getX()+25,centre.getY()+25,0);Native950BossBattle b=Native950BossBattle.open(this,bossKey(),null,arena,random);event=new Native950BDemonFlashMobEncounter(b,loc,pre,suf,display,centre);b.setState(event);b.setLootPolicy(Native950BDemonFlashMobLoot.POLICY);for(int id=16726;id<=16730;id++)b.setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);event.spawn();return event;}
 public String attackRefusal(Player p,NPC n){return n.getId()==16727||n.getId()==16729||n.getId()==16731?"The demon is protected by its minions.":null;}
 public void playerTick(Player p){if(event!=null)event.validate(p);}
 public void onPlayerDeath(Player p){if(event!=null)event.lose(p);}
 public void onLogout(Player p){if(event!=null)event.lose(p);}
 public void worldCleared(){event=null;announceAt=spawnAt=endAt=-1;}
 /** Called at actual adrenaline gain boundaries, never at spending/restoring checkpoints. */
 static int adrenalineGain(Player p,int amount){Native950BDemonFlashMob m=active;return amount>0&&m!=null&&m.event!=null&&m.event.terrifying(p)?amount/2:amount;}
 public String describe(Player p){return !Native950BDemonFlashMobAppearance.available()?"Demon model presentation unavailable":event!=null&&!event.dead?"Demon Flash Mob: "+event.name:"The next demonic incursion is building.";}
}
