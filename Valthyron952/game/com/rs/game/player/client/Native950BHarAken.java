package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.item.Item;import com.rs.game.player.*;
import java.util.*;

/** Fight Kiln: 37 authored waves, shrinking arena, crystals and persistent reward choice. */
final class Native950BHarAken implements Native950BossModule {
 static final String KEY="har-aken";static final WorldTile OUTSIDE=new WorldTile(4744,5172,0);static final int[] CAPES={23659,31610,31611,55194};
 static final Native950BossWaves.Table TABLE=Native950BossWaves.Table.load(KEY);
 static final Map<Player,Crystal> CRYSTALS=new WeakHashMap<Player,Crystal>();
 static final class Crystal{int id;long expires;Crystal(int id,long until){this.id=id;expires=until;}}
 private static final Native950BossWaves.Controller CONTROLLER=new Native950BossWaves.Controller(){
  public Native950BossEncounter encounter(Native950BossWaves.Run run,int id){return id==15208?new Native950BTztokJadEncounter(run,id):new Native950BHarAkenEncounter(run,id);}
  public void prepare(Native950BossWaves.Run run,int wave){int map=map(wave);int source=run.session().instance().template().copies().get(0).sourceChunkX;if(source!=504+8*map)Native950Instances.rebuild(run.session().instance(),template(map),null);run.player().sendMessage(wave==37?"Har-Aken rises from the depths.":"The TokHaar prepare the next wave.");}
  public WorldTile spawnTile(Native950BossWaves.Run run,Native950BossWaves.Spawn spawn){WorldTile p=TABLE.spawnPoints()[spawn.point];return spawn.npcId==15211?p:Native950BTztokJadEncounter.free(run,p.getX(),p.getY(),p.getPlane(),Native950BossProfiles.row(KEY,spawn.npcId).size);}
  public boolean required(Native950BossWaves.Run run,NPC npc){return run.wave()!=37||npc.getId()==15211;}
  public int betweenWaves(Native950BossWaves.Run run){return Native950BossState.getInt(run.player(),KEY,4,0)==1?1:10;}
  public boolean blocksTyped(Native950BossWaves.Run run){Crystal c=CRYSTALS.get(run.player());return c!=null&&c.id==23653&&c.expires>Native950BossClock.now();}
  public void incoming(Native950BossWaves.Run run,Native950BossFight f,Native950BossFight.Incoming hit){recordStyle(run,f,hit);}
  public void closed(Native950BossWaves.Run run,boolean preserve){cleanup(run.player(),preserve);}
  public void resume(Player p,int wave){Native950BossModule m=Native950BossRegistry.module(KEY);if(m instanceof Native950BHarAken)((Native950BHarAken)m).enter(p,wave);}
 };
 final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).localSolo().template(template(0)).arrival(new WorldTile(4063,5088,1)).exit(OUTSIDE).grave(OUTSIDE).onBuilt(s->{}).onEntered(p->begin(p,Math.max(1,Native950BossWaves.resumeWave(p,KEY)))).entryRefusal(p->{if(Native950BossState.getInt(p,KEY,1,0)!=0)return "Choose your reward before entering the Fight Kiln again.";if(Native950BossState.getInt(p,KEY,0,0)==0)return "TokHaar-Hok requires a one-time sacrifice of a fire cape.";return Native950BossQuestGates.refusal(p,190,"enter the Fight Kiln");}).build();
 Native950BHarAken(){Native950BossWaves.register(KEY,CONTROLLER);Native950BossLairState.register(KEY,68107,3910,v->v==0?68108:v==1?68109:-1,false,5);}
 static int map(int wave){return wave<=10?0:wave<=20?1:wave<=30?2:wave<=33?3:4;}
 static Native950Instances.Template template(int map){return Native950Instances.Template.local(KEY,new WorldTile(31,32,1),new Native950Instances.Copy(504+map*8,632,8,8,1,0,0,1,0));}
 public String key(){return KEY;}public int[] objectIds(){return new int[]{68107,68111};}public int[] npcIds(){return new int[]{15195};}public int[] itemIds(){return new int[]{23653,23654,23655,23656,23657,23658};}
 private static boolean inside(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key());}
 private boolean entrance(WorldObject o){return o!=null&&o.getId()==68107&&o.getX()==4742&&o.getY()==5175&&o.getPlane()==0;}
 private boolean exit(Player p,WorldObject o){if(!inside(p)||o==null||o.getId()!=68111)return false;WorldTile source=Native950BossAreas.sourceOf(Native950BossInstances.of(p).instance(),o);return source!=null&&source.getPlane()==1&&(source.getX()&63)==31&&(source.getY()&63)==51;}
 public boolean acceptsObject(Player p,WorldObject o,int option){return option>=1&&option<=3&&(entrance(o)||exit(p,o));}
 public WorldTile approach(Player p,WorldObject o,int option){return entrance(o)&&option>=1&&option<=3?new WorldTile(OUTSIDE):null;}
 public boolean matches(WorldObject o,int id,Player p){return entrance(o)&&Native950BossLairState.matches(o,id,p);}
 public void useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return;if(exit(p,o)){if(option==3){p.sendMessage("This passage is not part of the Fight Kiln challenge.");return;}p.getDialogueManager().startDialogue(new Native950KilnDialogue(this,3));return;}
  if(option==3){int current=Native950BossState.getInt(p,KEY,4,1);Native950BossState.setInt(p,KEY,4,1,1-current);p.sendMessage(current==0?"You will skip the TokHaar introductions.":"You will hear the TokHaar introductions.");return;}
  if(Native950BossState.getInt(p,KEY,1,0)!=0){rewardDialogue(p);return;}
  if(Native950BossState.getInt(p,KEY,0,0)==0){p.getDialogueManager().startDialogue(new Native950KilnDialogue(this,0));return;}
  if(option==2){Native950BossState.setInt(p,KEY,4,0,1);enter(p,Math.max(1,Native950BossWaves.resumeWave(p,KEY)));}else p.getDialogueManager().startDialogue(new Native950KilnDialogue(this,1));
 }
 boolean sacrifice(Player p){if(Native950BossState.getInt(p,KEY,0,0)==1)return true;int slot=-1;for(int i=0;i<p.getInventory().items.getSize();i++){Item item=p.getInventory().items.get(i);if(item!=null&&item.getId()==6570){slot=i;break;}}if(slot<0){p.sendMessage("Bring a fire cape in your backpack to sacrifice to TokHaar-Hok.");return false;}Native950BossState.Prepared saved=Native950BossState.prepare(p,KEY,0,new byte[]{0,0,0,1});if(!Native950Skilling.exchangeSlot(p,slot,6570,1,new Item[0]))return false;saved.next.commit(p);return true;}
 void enter(Player p,int wave){if(wave<1||wave>37)wave=1;if(Native950BossState.getInt(p,KEY,1,0)!=0){rewardDialogue(p);return;}if(wave==1&&Native950BossWaves.resumeWave(p,KEY)==0){Native950BossState.set(p,KEY,2,null);Native950BossState.set(p,KEY,3,null);Native950BossState.set(p,KEY,14,null);}Native950BossWaves.saveResume(p,KEY,wave);Native950BossInstances.create(p,spec,new Native950BossInstances.Settings());}
 private void begin(Player p,int wave){Native950BossInstances.Session s=Native950BossInstances.of(p);Native950BossWaves.Run run=Native950BossWaves.start(s,p,TABLE,wave,new Native950BossWaves.Listener(){
  public void cleared(Native950BossWaves.Run run,int wave){int crystal=crystalAfter(wave);if(crystal>0)Native950BossLoot.dropAuthored(KEY,run.player(),run.session().instance().tileOf(new WorldTile(4032+64*map(wave)+32,5088,1)),new Item(crystal));}
  public void finished(Native950BossWaves.Run run){Player p=run.player();try{if(!p.isDead()&&!p.hasFinished()){Native950BossState.setInt(p,KEY,1,0,0x10|capeMask(p));if(run.battle().random().chance(.1)){Native950BossLoot.completion(run.battle(),p,OUTSIDE,Collections.singletonList(new Item(63067)));p.sendMessage("As Har-Aken is defeated you recover a Har-Aken trophy.");}cleanup(p,false);rewardDialogue(p);}}finally{run.battle().close();Native950BossInstances.leave(p);}}
  public void died(Native950BossWaves.Run run,Player p){p.sendMessage("You have been defeated. Your belongings are safe.");cleanup(p,false);}
 });for(int id=15201;id<=15214;id++)run.battle().setAddRewards(id,Native950BossBattle.AddRewards.TASKS_ONLY);
  run.battle().setLootPolicy(Native950BossLoot.Policy.custom((b,n,k)->{if(n==null||n.getId()!=15211||p.getInventory().getFreeSlots()<1)return;Item token=Native950BossPets.select(p,b.key(),15211,false,1D,k.random());if(token!=null)k.award(p,Collections.singletonList(token),Native950BossLoot.Destination.BACKPACK);}));
  int crystal=Native950BossState.getInt(p,KEY,3,0),remaining=Native950BossState.getInt(p,KEY,3,1);if(crystal>=23653&&crystal<=23658&&remaining>0)CRYSTALS.put(p,new Crystal(crystal,Native950BossClock.now()+remaining));
 }
 static int crystalAfter(int wave){if(wave>=1&&wave<=35&&wave%2==1)return 23653+((wave-1)/2)%6;return -1;}
 public void onLogin(Player p){Native950BossLairState.set(p,3910,1);}
 public void playerTick(Player p){if(!inside(p))return;Crystal c=CRYSTALS.get(p);if(c==null)return;long remaining=c.expires-Native950BossClock.now();if(remaining<=0){deactivate(p,c.id);CRYSTALS.remove(p);Native950BossState.set(p,KEY,3,null);return;}hold(p,c.id);Native950BossState.setInt(p,KEY,3,1,(int)remaining);}
 public boolean handlesItem(Player p,int id,String option){return id>=23653&&id<=23658&&"Activate".equalsIgnoreCase(option);}
 public void useInventory(Player p,int slot,int id,String option){if(!handlesItem(p,id,option)||!inside(p)||Native950BossWaves.of(p)==null)return;Crystal old=CRYSTALS.get(p);if(old!=null&&old.expires>Native950BossClock.now()){p.sendMessage("Only one crystal can be active at a time.");return;}if(!Native950Skilling.exchangeSlot(p,slot,id,1,new Item[0]))return;
  if(id==23654){restoreStats(p);p.heal(p.getMaxHitpoints());p.getPrayer().setPrayerpoints(p.getSkills().getLevelForXp(Skills.PRAYER)*10);return;}
  Native950AchievementCombat.waveFlag(p,KEY,Native950AchievementCombat.CRYSTAL);int ticks=id==23653?50:350;CRYSTALS.put(p,new Crystal(id,Native950BossClock.now()+ticks));Native950BossState.setInt(p,KEY,3,0,id);Native950BossState.setInt(p,KEY,3,1,ticks);hold(p,id);if(id==23658)p.setHitpoints(p.getMaxHitpoints());
 }
 private static void hold(Player p,int id){if(id>=23655&&id<=23657){int selected=id==23655?Skills.MAGIC:id==23656?Skills.RANGE:Skills.STRENGTH;for(int skill:new int[]{Skills.MAGIC,Skills.RANGE,Skills.STRENGTH,Skills.DEFENCE})p.getSkills().set(skill,(int)Math.floor(p.getSkills().getLevelForXp(skill)*(skill==selected?1.5:.5)));}else if(id==23658)p.getSkills().set(Skills.HITPOINTS,(int)Math.floor(p.getSkills().getLevelForXp(Skills.HITPOINTS)*1.5));}
 private static void restoreStats(Player p){for(int skill=0;skill<Skills.SKILL_COUNT;skill++)if(skill!=Skills.SUMMONING)p.getSkills().set(skill,p.getSkills().getLevelForXp(skill));}
 private static void deactivate(Player p,int id){if(id>=23655&&id<=23657)for(int skill:new int[]{Skills.MAGIC,Skills.RANGE,Skills.STRENGTH,Skills.DEFENCE})p.getSkills().set(skill,p.getSkills().getLevelForXp(skill));if(id==23658){p.getSkills().set(Skills.HITPOINTS,p.getSkills().getLevelForXp(Skills.HITPOINTS));p.setHitpoints(p.getMaxHitpoints());}}
 static void cleanup(Player p,boolean preserve){Crystal c=CRYSTALS.remove(p);if(c!=null){if(preserve)Native950BossState.setInt(p,KEY,3,1,(int)Math.max(0,c.expires-Native950BossClock.now()));deactivate(p,c.id);}if(preserve)return;Native950BossState.set(p,KEY,3,null);for(int slot=0;slot<p.getInventory().items.getSize();slot++){Item item=p.getInventory().items.get(slot);if(item!=null&&item.getId()>=23653&&item.getId()<=23658)Native950Skilling.exchangeSlot(p,slot,item.getId(),item.getAmount(),new Item[0]);}Native950FamiliarStorage.removeScoped(p,23653,23658);}
 static void recordStyle(Native950BossWaves.Run run,Native950BossFight f,Native950BossFight.Incoming hit){int style=hit.style();if(hit.source()!=run.player()||style<0||style>3||hit.lifePoints()<=0)return;int previous=Native950BossState.getInt(run.player(),KEY,2,style);int amount=(int)Math.min(f.lifePoints(),hit.lifePoints());Native950BossState.setInt(run.player(),KEY,2,style,(int)Math.min(Integer.MAX_VALUE,(long)Math.max(0,previous)+amount));}
 static int capeMask(Player p){int[] damage=new int[4];int max=0;for(int s=0;s<4;s++){damage[s]=Math.max(0,Native950BossState.getInt(p,KEY,2,s));max=Math.max(max,damage[s]);}if(max==0)return 1;int mask=0;for(int s=0;s<4;s++)if(damage[s]>0&&damage[s]>=max*.9)mask|=1<<s;return mask;}
 void rewardDialogue(Player p){p.getDialogueManager().startDialogue(new Native950KilnDialogue(this,2));}
 boolean claim(Player p,int item){int mask=Native950BossState.getInt(p,KEY,1,0);if(mask==0)return false;boolean permitted=item==6571;for(int s=0;s<4;s++)if(item==CAPES[s]&&(mask&(1<<s))!=0)permitted=true;if(!permitted)return false;if(p.getInventory().getFreeSlots()<1){p.sendMessage("We have a reward for you...but you'll need to make room in your inventory first. Return to us when you can accept it.");return false;}Native950QuestPinFile.verify(Native950BossDataTable.path(KEY,"pins.properties"));Native950BossState.Prepared saved=Native950BossState.prepare(p,KEY,1,null);if(!Native950Skilling.giveItems(p,new Item[]{new Item(item)}))return false;saved.next.commit(p);Native950BossRecords.recordDrop(p,15211,item,1);return true;}
 public boolean handlesNpc(Player p,NPC n,int option){return n!=null&&n.getId()==15195&&option==1&&inside(p);}
 public void interactNpc(Player p,NPC n,int option){if(handlesNpc(p,n,option)){if(Native950BossState.getInt(p,KEY,1,0)!=0)rewardDialogue(p);else p.sendMessage("Fight until the TokHaar are defeated, or leave to forfeit this attempt.");}}
 public boolean visible(Player p,NPC npc){Native950BossFight f=Native950BossCombat.fight(npc);return npc.getId()!=15211||f==null||f.state()!=Native950BossFight.State.HIDDEN;}
 public String safeDeath(Player p){return inside(p)?"The Fight Kiln is a safe death. You keep your belongings.":null;}
 public WorldTile graveTile(Player p){return inside(p)?new WorldTile(OUTSIDE):null;}public WorldTile respawnTile(Player p){return inside(p)?new WorldTile(OUTSIDE):null;}
 public String teleportRefusal(Player p,WorldTile destination){return inside(p)?"Leave through the Kiln entrance to forfeit this attempt.":null;}
 public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}public WorldTile devTile(){return new WorldTile(OUTSIDE);}
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossLairState.verify();}
}