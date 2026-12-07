package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;
/** Persistent KC/reputation and authentic plane-one Heart population. */
final class Native950BSysHeartOfGielinor implements Native950BossModule {
 static final String KEY="sys:heart-of-gielinor";static final String[] GODS={"Zaros","Seren","Zamorak","Sliske"};static final String PROFILE_KEY="heart-of-gielinor";private final Set<Integer> populated=new HashSet<>();
 public String key(){return KEY;}
 static int count(Player p,int f){return Math.max(0,Math.min(200,Native950BossState.getInt(p,KEY,0,f)));}
 static void setCount(Player p,int f,int n){if(!Native950BossState.setInt(p,KEY,0,f,Math.max(0,Math.min(200,n))))throw new IllegalStateException("Unable to save Heart kill count");}
 static int reputation(Player p,int f){return Math.max(0,Math.min(2000,Native950BossState.getInt(p,KEY,0,4+f)));}
 static void addReputation(Player p,int faction,int amount){amount=Native950ArchaeologyRelicEffects.diplomacy(p,amount); // BIG8P2 archaeology: Unexpected Diplomacy relic (+10%)
  amount*=Native950LeagueRelics.reputationMultiplier(p); // Equilibrium Tier 2: +400% reputation
  if(!Native950BossState.setInt(p,KEY,0,4+faction,Math.min(2000,reputation(p,faction)+Math.max(0,amount))))throw new IllegalStateException("Unable to save Heart reputation");}
 static int cost(Player p,int f){return reputation(p,f)>=2000?20:40;}
 static String skillRefusal(Player p,int f){int skill=Native950HeartRoom.ALL[f].skill;return p.getSkills().getLevel(skill)<80?"You need level 80 "+Skills.SKILL_NAME[skill]+" to enter this encounter.":null;}
 static String entryRefusal(Player p,int f,boolean existingAllowed){String skill=skillRefusal(p,f);if(skill!=null)return skill;if(existingAllowed&&Native950BossInstances.owned(p.getUsername(),Native950HeartRoom.ALL[f].key)!=null)return null;
  return count(p,f)<cost(p,f)?"You need "+cost(p,f)+" "+GODS[f]+" kill count to create this encounter.":null;}
 static int faction(int id){if(id>=22496&&id<=22502)return 0;if(id>=22470&&id<=22477)return 1;if(id>=22486&&id<=22495)return 2;if(id>=22478&&id<=22485)return 3;return -1;}
 public int[] npcIds(){int[] ids=new int[37];for(int i=0;i<33;i++)ids[i]=22470+i;for(int i=0;i<4;i++)ids[33+i]=22433+i;return ids;}
 public void onNpcDeath(Player p,NPC n){int f=faction(n.getId());if(p!=null&&f>=0&&n.getPlane()==1&&Native950BossBattle.of(n)==null)setCount(p,f,count(p,f)+(n.getId()==22501?3:1));}
 public int[] objectIds(){return new int[]{101766,101865};}
 public boolean acceptsObject(Player p,WorldObject o,int option){return o!=null&&option==1&&(o.getId()==101766&&o.getX()==3376&&o.getY()==2879&&o.getPlane()==0||o.getId()==101865&&o.getX()==3198&&o.getY()==6935&&o.getPlane()==1);}
 public WorldTile approach(Player p,WorldObject o,int option){return acceptsObject(p,o,option)?o.getId()==101766?new WorldTile(3376,2885,0):Native950HeartRoom.tile(3197,6936):null;}
 public void useObject(Player p,WorldObject o,int option){if(acceptsObject(p,o,option))Native950BHeartGeneral.move(p,o.getId()==101766?Native950HeartRoom.tile(3197,6936):new WorldTile(3376,2885,0));}
 public java.util.List<Native950BossStanding.Row> standing(){java.util.List<Native950BossStanding.Row> out=new ArrayList<>();for(int[] r:Native950HeartSpawns.ROWS)out.add(new Native950BossStanding.Row(r[0],r[1],r[2],r[3],Native950BossStanding.Action.SUPPRESS,KEY,"The Heart is on plane one; lore forms do not replace the instanced generals"));return out;}
 public int populateRegion(int region){if(!populated.add(region))return 0;int count=0;for(int[] r:Native950HeartSpawns.ROWS){if(r[0]==22309||r[0]==22313)continue;WorldTile t=Native950HeartRoom.tile(r[1],r[2]);if(t.getRegionId()!=region)continue;Native950NpcCombatProfile profile=faction(r[0])>=0?Native950BossProfiles.profile(PROFILE_KEY,r[0]):null;if(!Native950BossAreas.floorFree(t,profile==null?1:profile.size))continue;NPC n=NPC.createNative950Diagnostic(r[0],t);Native950World.getInstance().addAuthoredNpc(n,profile,r[4]);count++;}return count;}
 public boolean isAuthoredRow(int id,int x,int y,int plane){if(plane!=1)return false;for(int[] r:Native950HeartSpawns.ROWS)if(r[0]==id&&r[1]==x&&r[2]==y)return true;return false;}
 public void worldCleared(){populated.clear();}

 public void verifyCacheBindings(){Native950BossProfiles.verify(PROFILE_KEY);}
 public String attackRefusal(Player p,NPC n){int needed=n.getId()==22496?85:n.getId()==22497?80:n.getId()==22486?50:0;return p.getSkills().getLevelForXp(Skills.SLAYER)<needed?"You need level "+needed+" Slayer to harm this creature.":null;}
 static int representative(int id){return id==22436?0:id==22435?1:id==22434?2:id==22433?3:-1;}
 public int[] itemIds(){return Native950HeartLoot.SEALS.clone();}
 public boolean handlesNpc(Player p,NPC n,int option){return representative(n.getId())>=0&&(option==1||option==3);}
 public void interactNpc(Player p,NPC n,int option){int f=representative(n.getId());if(f<0)return;if(option==3){p.sendMessage(GODS[f]+" reputation: "+reputation(p,f)+"/2,000.");return;}p.getDialogueManager().startDialogue(new Native950HeartReputationDialogue(n,f));}
 public boolean acceptsItemOnNpc(Player p,NPC n,int id){int f=representative(n.getId());if(f<0)return false;for(int seal:Native950HeartLoot.SEALS)if(seal==id)return true;return false;}
 public void useItemOnNpc(Player p,NPC n,int slot,int id){int f=representative(n.getId());if(f>=0)handIn(p,f,id);}
 static void handIn(Player p,int faction,int selected){
  if(faction<0||faction>3||p==null||p.isDead()||p.hasFinished())return;int needed=(2000-reputation(p,faction)+4)/5;if(needed<=0){p.sendMessage("You already have maximum reputation with "+GODS[faction]+".");return;}
  List<com.rs.game.item.Item> spent=new ArrayList<>();int total=0;for(int other=0;other<4;other++){int id=Native950HeartLoot.SEALS[other];if(other==faction||selected>0&&selected!=id)continue;int n=Math.min(needed-total,p.getInventory().getItems().getNumberOf(id));if(n>0){spent.add(new com.rs.game.item.Item(id,n));total+=n;}if(total==needed)break;}
  if(total==0){p.sendMessage("Bring me seals from an opposing faction.");return;}byte[] old=Native950BossState.get(p,KEY,0),next=Arrays.copyOf(old==null?new byte[0]:old,Math.max(36,old==null?0:old.length));java.nio.ByteBuffer.wrap(next).putInt((4+faction)*4,Math.min(2000,reputation(p,faction)+total*5));Native950BossState.Prepared saved;try{saved=Native950BossState.prepare(p,KEY,0,next);}catch(IllegalArgumentException full){p.sendMessage("Your reputation cannot be saved right now.");return;}
  if(!Native950Skilling.exchange(p,spent.toArray(new com.rs.game.item.Item[0]),new com.rs.game.item.Item[0]))return;saved.next.commit(p);p.sendMessage("Your "+GODS[faction]+" reputation is now "+reputation(p,faction)+"/2,000.");
 }
 public String describe(Player p){return "Heart kill count: Zaros "+count(p,0)+", Seren "+count(p,1)+", Zamorak "+count(p,2)+", Sliske "+count(p,3)+".";}
}
