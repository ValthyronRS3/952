package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.item.Item;import com.rs.game.player.*;import java.util.*;
/** The Great Brain Robbery final-battle scene; distinct from the Dominion Tower actor. */
final class Native950BBarrelchest implements Native950BossModule {
 static final String KEY="barrelchest";static final int ANCHOR=10888;
 static final WorldTile DOOR=new WorldTile(3805,2844,0),OUTSIDE=new WorldTile(3804,2844,0),ARRIVAL=new WorldTile(3807,2844,0),HOME=new WorldTile(3810,2843,0),MIGOR=new WorldTile(3814,2844,0),MONK=new WorldTile(3787,2824,0),MOS_MONK=new WorldTile(3681,2963,0),SMITH=new WorldTile(3689,2954,0);
 static final Native950BossAreas.Area AREA=Native950BossAreas.rect(3804,2840,3817,2848,0);
 final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).localSolo().timerMaxPlayers(0)
  .template(Native950Instances.Template.local(KEY,new WorldTile(7,12,0),new Native950Instances.Copy(475,354,4,4,0,0,0,0,0)))
  .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).entryRefusal(Native950BBarrelchest::refusal)
  .onBuilt(s->{Native950BossBattle b=s.open(AREA,Native950BossRandom.live());b.setManualCredit(true);b.setAddRewards(5666,Native950BossBattle.AddRewards.TASKS_ONLY);b.place(5613,MIGOR);}).build();
 private final Map<Integer,List<NPC>> support=new HashMap<Integer,List<NPC>>();
 public String key(){return KEY;}public int[] npcIds(){return new int[]{5666,5613,5617,3162};}public int[] objectIds(){return new int[]{22119};}
 static boolean defeated(Player p){return Native950BossState.getInt(p,KEY,0,0)!=0;}
 static String refusal(Player p){if(defeated(p))return "You have already defeated Barrelchest. You can fight him again in the Dominion Tower.";
  for(int[] rule:new int[][]{{Skills.CONSTRUCTION,30},{Skills.CRAFTING,16},{Skills.PRAYER,50}})if(p.getSkills().getLevelForXp(rule[0])<rule[1])return "You need level "+rule[1]+" "+Skills.SKILL_NAME[rule[0]]+" to confront Mi-Gor.";
  Native950QuestCatalog.Quest quest=Native950QuestCatalog.get(120);for(int def:quest.prerequisites){Native950QuestCatalog.Quest q=Native950QuestCatalog.byDefinition(def);if(q!=null&&Native950QuestRegistry.implemented(q.key)&&Native950QuestRegistry.status(p,q.key)!=2)return "You must complete "+q.name+" first.";}
  if(!worn(p,7534)||!worn(p,7535))return "You need to wear your fishbowl helmet and diving apparatus to enter the gas-filled monastery.";return null;
 }
 static boolean ownsAnchor(Player p){if(worn(p,10887)||worn(p,10888))return true;for(Item i:p.getInventory().items.getItems())if(i!=null&&(i.getId()==10887||i.getId()==10888))return true;for(Item[] tab:p.getBank().bankTabs)for(Item i:tab)if(i!=null&&(i.getId()==10887||i.getId()==10888))return true;return false;}
 static boolean worn(Player p,int id){for(Item i:p.getEquipment().getItems().getItems())if(i!=null&&i.getId()==id)return true;return false;}
 static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
 static Native950BossInstances.Session session(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?s:null;}
 public boolean acceptsObject(Player p,WorldObject o,int option){if(o==null||option!=1||o.getId()!=22119)return false;Native950BossInstances.Session s=session(p);return s==null?same(o,DOOR):same(o,s.instance().tileOf(DOOR));}
 public boolean matches(WorldObject o,int id,Player p){return acceptsObject(p,o,1)&&(id==22119||id>=22113&&id<=22118);}
 public WorldTile approach(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return null;Native950BossInstances.Session s=session(p);return s==null?new WorldTile(OUTSIDE):s.instance().tileOf(ARRIVAL);}
 public void useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return;if(session(p)!=null)Native950BossInstances.leave(p);else Native950BossInstances.create(p,spec,new Native950BossInstances.Settings());}
 public boolean handlesNpc(Player p,NPC n,int option){if(n==null)return false;if(supportNpc(n))return n.getId()==5617?(option==1||option==3):option==1;Native950BossInstances.Session s=session(p);return option==1&&s!=null&&n.getId()==5613&&Native950BossBattle.of(n)==s.battle();}
 boolean supportNpc(NPC n){List<NPC> list=support.get(n.getRegionId());return list!=null&&list.contains(n);}
 public void interactNpc(Player p,NPC n,int option){if(!handlesNpc(p,n,option))return;if(supportNpc(n)){
  if(n.getId()==3162){if(!defeated(p)){p.sendMessage("Bring me Barrelchest's broken anchor when you have defeated him.");return;}p.getDialogueManager().startDialogue(new Native950BarrelSmithDialogue(n));return;}
  if(option==3){if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);boolean harmony=n.getRegionId()==MOS_MONK.getRegionId();p.setNextWorldTile(harmony?MONK.transform(1,0,0):MOS_MONK.transform(1,0,0));if(harmony)Native950LeaguesGlobal.harmony(p);else Native950LeaguesGlobal.mosLeHarmless(p);return;}
  if(!defeated(p)){p.sendMessage("Mi-Gor is waiting in the monastery. Take your diving gear before confronting him.");return;}if(ownsAnchor(p)){p.sendMessage("You already have Barrelchest's anchor.");return;}if(Native950Skilling.giveItems(p,new Item[]{new Item(ANCHOR)}))p.sendMessage("Brother Tranquillity gives you another broken anchor. Smith can repair it on Mos Le'Harmless.");return;}
  Native950BossInstances.Session s=session(p);if(s==null)return;String no=refusal(p);if(no!=null){p.sendMessage(no);return;}Native950BossBattle b=s.battle();for(NPC actor:b.npcs())if(actor.getId()==5666)return;b.remove(n);NPC boss=b.spawn(5666,HOME,new Native950BBarrelchestEncounter());b.fight(boss).setTarget(p);p.sendMessage("Mi-Gor unleashes Barrelchest!");}
 public boolean acceptsItemOnNpc(Player p,NPC n,int item){return item==ANCHOR&&n!=null&&n.getId()==3162&&supportNpc(n);}
 public void useItemOnNpc(Player p,NPC n,int slot,int item){if(acceptsItemOnNpc(p,n,item))interactNpc(p,n,1);}
 public int populateRegion(int region){if(support.containsKey(region))return 0;List<NPC> list=new ArrayList<NPC>();WorldTile[] places={MONK,MOS_MONK,SMITH};for(int i=0;i<places.length;i++){if(places[i].getRegionId()!=region)continue;NPC n=NPC.createNative950Diagnostic(i==2?3162:5617,places[i]);Native950World.getInstance().addAuthoredNpc(n,null,0);list.add(n);}if(!list.isEmpty())support.put(region,list);return list.size();}
 public boolean isAuthoredRow(int id,int x,int y,int z){return z==0&&(id==5617&&(x==MONK.getX()&&y==MONK.getY()||x==MOS_MONK.getX()&&y==MOS_MONK.getY())||id==3162&&x==SMITH.getX()&&y==SMITH.getY());}public void worldCleared(){support.clear();}
 public WorldTile graveTile(Player p){return session(p)==null?null:new WorldTile(OUTSIDE);}public WorldTile devTile(){return new WorldTile(OUTSIDE);}
 public void verifyCacheBindings(){Native950QuestPinFile.verify("/native950/bosses/barrelchest/pins.properties");Native950BossProfiles.verify(KEY);if(!Native950BossAreas.floorFree(HOME,3)||!Native950BossAreas.floorFree(ARRIVAL,1)||!Native950BossAreas.floorFree(MONK,1)||!Native950BossAreas.floorFree(MOS_MONK,1)||!Native950BossAreas.floorFree(SMITH,1))throw new IllegalStateException("Barrelchest map changed");}
}
