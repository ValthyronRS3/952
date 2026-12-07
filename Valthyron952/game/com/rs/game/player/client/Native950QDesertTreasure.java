package com.rs.game.player.client;
import com.rs.cache.loaders.*;
import com.rs.game.*;import com.rs.game.item.*;import com.rs.game.item.floor.FloorItem;import com.rs.game.npc.NPC;import com.rs.game.player.*;
import java.util.*;

/** Genuine four-diamond quest, paired cache135; Wiki37182698/transcript37098141. */
final class Native950QDesertTreasure extends Native950QuestBase {
 static final int KEY=30,DEFINITION=135,STARTED=1,MIRRORS=10,PYRAMID=13,COMPLETE=15;
 static final int MATERIAL_MASK=127,INSTALLED_SHIFT=22,INSTALLED_MASK=15<<22,INTRO_SHIFT=26,INTRO_MASK=15<<26;
 static final int BLOOD=4670,ICE=4671,SMOKE=4672,SHADOW=4673;
 static final int[] DIAMONDS={BLOOD,ICE,SMOKE,SHADOW};
 static final Native950QuestRewards.Reward REWARD=Native950QuestRewards.Reward.none().xp(Skills.MAGIC,20000);
 final Native950QDesertBlood blood=new Native950QDesertBlood(this);
 final Native950QDesertIce ice=new Native950QDesertIce(this);
 final Native950QDesertSmoke smoke=new Native950QDesertSmoke(this);
 final Native950QDesertShadow shadow=new Native950QDesertShadow(this);
 final Native950QDesertIntroduction introduction=new Native950QDesertIntroduction(this);
 final Native950QDesertPyramid pyramid=new Native950QDesertPyramid(this);
 final Native950QDesertBranch[] branches={blood,ice,smoke,shadow};
 final Native950QuestModule[] parts={introduction,blood,ice,smoke,shadow,pyramid};
 Native950QDesertTreasure(){super(KEY,DEFINITION,"Desert Treasure");}
 static boolean ownsDrops(NPC n){
  if(n==null)return false;int id=n.getId();if(id!=1913&&id!=1914&&id!=1915&&id!=1919&&id!=1944&&id!=1946&&id!=1974&&id!=1975&&id!=1977)return false;
  Native950BossFight f=Native950BossCombat.fight(n);if(f==null||f.npc()!=n||!(f.encounter() instanceof Native950QDesertCombat.Actor))return false;
  Native950QDesertCombat.Actor a=(Native950QDesertCombat.Actor)f.encounter();return a.f==f&&a.n==n&&Native950QuestNpcs.owner(n)==a.p&&Native950QuestKills.find(a.p,a.branch,a.tag)==n;
 }
 static Native950QDesertTreasure module(){return (Native950QDesertTreasure)Native950QuestRegistry.implementation(KEY);}
 static WorldTile t(int x,int y,int z){return new WorldTile(x,y,z);}
 final boolean ready(Player p){return valid(p)&&Native950QDesertTrace.valid(p)&&(stage(p)==MIRRORS||stage(p)==PYRAMID);}
 final int intro(Player p){return (flags(p)&INTRO_MASK)>>>INTRO_SHIFT;}
 final int introFlags(Player p,int next){return (flags(p)&~INTRO_MASK)|(next<<INTRO_SHIFT);}
 final int installedMask(Player p){return (flags(p)&INSTALLED_MASK)>>>INSTALLED_SHIFT;}
 final boolean installed(Player p,int id){for(int i=0;i<4;i++)if(DIAMONDS[i]==id)return (installedMask(p)&(1<<i))!=0;return false;}
 final boolean diamondsWon(Player p){if(!valid(p))return false;for(Native950QDesertBranch b:branches)if(!b.finished(p))return false;return true;}
 @Override protected boolean legal(int stage,int flags){
  if(stage==0)return flags==0;if(flags<0||(flags&~0x3fffffff)!=0)return false;
  int intro=(flags&INTRO_MASK)>>>INTRO_SHIFT;if(intro>11)return false;
  if(stage==STARTED)return Native950QDesertIntroduction.legalMaterials(intro,flags&~INTRO_MASK);
  for(Native950QDesertBranch b:branches)if(!b.validState((flags&b.mask)>>>b.shift))return false;
  if(stage!=MIRRORS&&stage!=PYRAMID&&stage!=COMPLETE)return false;
  if((flags&MATERIAL_MASK)!=MATERIAL_MASK||intro<7||stage==MIRRORS&&intro!=7||stage==COMPLETE&&intro>8)return false;
  if(stage==MIRRORS)return (flags&INSTALLED_MASK)==0;
  for(Native950QDesertBranch b:branches)if(((flags&b.mask)>>>b.shift)!=b.completeState)return false;
  return stage==PYRAMID?(intro==7||(flags&INSTALLED_MASK)==INSTALLED_MASK):(flags&INSTALLED_MASK)==INSTALLED_MASK;
 }
 @Override public int[] completedState(){int f=MATERIAL_MASK|INSTALLED_MASK|(7<<INTRO_SHIFT)|Native950QuestRewards.DELIVERED;for(Native950QDesertBranch b:branches)f|=b.completeState<<b.shift;return new int[]{COMPLETE,f};}
 @Override public boolean start(Player p){return introduction.startQuest(p);}
 @Override protected List<String> journal(Player p,int s,int f){
  if(s==0)return Arrays.asList("Asgarnia Smith is excavating at the Bedabin Camp.","I need The Dig Site and Troll Stronghold, 10 Slayer, 50 Firemaking, 50 Magic and 53 Thieving.");
  if(s==COMPLETE)return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>","I freed Azzanadra and learned the Ancient Magicks.");
  if(s==STARTED)return introduction.journal(p);
  List<String> out=new ArrayList<>();out.add("Eblis made mirrors to locate the four diamonds of Azzanadra.");
  String[] names={"blood","ice","smoke","shadow"};for(int i=0;i<4;i++)out.add(branches[i].finished(p)?"I recovered the "+names[i]+" diamond.":"I must recover the "+names[i]+" diamond.");
  if(s==PYRAMID)out.add("I must put the diamonds into the pyramid's corner obelisks and find Azzanadra inside.");return out;
 }
 @Override protected void extraVars(Player p){if(!valid(p))return;writeBit(p,9516,stage(p)>=MIRRORS?1:0);writeBit(p,9515,stage(p)==COMPLETE&&intro(p)==8?1:0);int[]bits={9514,9513,9511,9512};for(int i=0;i<4;i++)writeBit(p,bits[i],(installedMask(p)>>>i)&1);for(Native950QuestModule b:parts)b.publish(p);}
 @Override protected void verifyMore(Native950QuestCatalog.Quest def){
  if(variable()!=9482||!varbit()||started()!=1||completed()!=15||def.points!=3||def.number(7158,-1)!=32||!def.prerequisites.equals(Arrays.asList(273,85)))throw new IllegalStateException("Desert Treasure quest binding changed");
  int[][]required={{Skills.SLAYER,10},{Skills.FIREMAKING,50},{Skills.MAGIC,50},{Skills.THIEVING,53}};if(def.skills.size()!=required.length)throw new IllegalStateException("Desert skills changed");for(int i=0;i<required.length;i++)if(!Arrays.equals(def.skills.get(i),required[i]))throw new IllegalStateException("Desert skill changed");
  Native950AchievementDefinitions.Definition a=Native950AchievementDefinitions.get(32);if(a==null||a.removed||!"Desert Treasure".equals(a.name)||a.completion.size()!=1)throw new IllegalStateException("Desert achievement changed");Native950AchievementDefinitions.Condition c=a.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.QUEST||c.target!=1||!Arrays.equals(c.ids,new int[]{DEFINITION}))throw new IllegalStateException("Desert achievement condition changed");
  for(Native950QuestModule b:parts)b.verifyCacheBindings();
 }
 private int[] union(int kind){Set<Integer> ids=new LinkedHashSet<>();for(Native950QuestModule b:parts)for(int id:kind==0?b.npcIds():kind==1?b.objectIds():b.itemIds())ids.add(id);int[] out=new int[ids.size()];int i=0;for(int id:ids)out[i++]=id;return out;}
 @Override public int[] npcIds(){int[] a=union(0);int[] b=Arrays.copyOf(a,a.length+1);b[a.length]=1919;return b;}@Override public int[] objectIds(){return union(1);}@Override public int[] itemIds(){return union(2);}
 @Override public int populateRegion(int region){int count=0;for(Native950QuestModule b:parts)count+=b.populateRegion(region);return count;}
 @Override public WorldTile devTile(){return t(3178,3043,0);}
 @Override public String topic(Player p,NPC n){return "Desert Treasure";}
 @Override public List<Native950QuestSpawns.Spawn> spawns(){List<Native950QuestSpawns.Spawn> out=new ArrayList<>();for(Native950QuestModule b:parts)out.addAll(b.spawns());return out;}
 @Override public boolean handlesNpc(Player p,NPC n,int op){for(Native950QuestModule b:parts)if(b.handlesNpc(p,n,op))return true;return false;}
 @Override public void interactNpc(Player p,NPC n,int op){for(Native950QuestModule b:parts)if(b.handlesNpc(p,n,op)){b.interactNpc(p,n,op);return;}}
 @Override public boolean acceptsItemOnNpc(Player p,NPC n,int id){for(Native950QuestModule b:parts)if(b.acceptsItemOnNpc(p,n,id))return true;return false;}
 @Override public void useItemOnNpc(Player p,NPC n,int slot,int id){for(Native950QuestModule b:parts)if(b.acceptsItemOnNpc(p,n,id)){b.useItemOnNpc(p,n,slot,id);return;}}
 @Override public boolean acceptsObject(Player p,WorldObject o,int op){for(Native950QuestModule b:parts)if(b.acceptsObject(p,o,op))return true;return false;}
 @Override public void useObject(Player p,WorldObject o,int op){for(Native950QuestModule b:parts)if(b.acceptsObject(p,o,op)){b.useObject(p,o,op);return;}}
 @Override public boolean acceptsItemOnObject(Player p,WorldObject o,int id){for(Native950QuestModule b:parts)if(b.acceptsItemOnObject(p,o,id))return true;return false;}
 @Override public void useItemOnObject(Player p,WorldObject o,int slot,int id){for(Native950QuestModule b:parts)if(b.acceptsItemOnObject(p,o,id)){b.useItemOnObject(p,o,slot,id);return;}}
 @Override public boolean handlesItem(Player p,int id,String option){for(Native950QuestModule b:parts)if(b.handlesItem(p,id,option))return true;return false;}
 @Override public void useInventory(Player p,int slot,int id,String option){for(Native950QuestModule b:parts)if(b.handlesItem(p,id,option)){b.useInventory(p,slot,id,option);return;}}
 @Override public boolean handlesPair(Player p,int a,int b){for(Native950QuestModule x:parts)if(x.handlesPair(p,a,b))return true;return false;}
 @Override public boolean combine(Player p,int sa,int a,int sb,int b){for(Native950QuestModule x:parts)if(x.handlesPair(p,a,b)||x.handlesPair(p,b,a))return x.combine(p,sa,a,sb,b);return false;}
 @Override public WorldTile approach(Player p,WorldObject o,int op){for(Native950QuestModule b:parts)if(b.acceptsObject(p,o,op)){WorldTile tile=b.approach(p,o,op);if(tile!=null)return tile;}return null;}
 @Override public boolean matches(WorldObject o,int id,Player p){for(Native950QuestModule b:parts)if(b.matches(o,id,p))return true;return false;}
 @Override public boolean visible(Player p,NPC n){for(Native950QuestModule b:parts)if(!b.visible(p,n))return false;return true;}
 @Override public String attackRefusal(Player p,NPC n){for(Native950QuestModule b:parts){String r=b.attackRefusal(p,n);if(r!=null)return r;}return Native950QDesertStranger.attackRefusal(p,n);}
 @Override public String equipRefusal(Player p,int item){for(Native950QuestModule b:parts){String r=b.equipRefusal(p,item);if(r!=null)return r;}return null;}
 @Override public int damage(Player p,NPC n,int amount,Hit.HitLook look){for(Native950QuestModule b:parts)amount=b.damage(p,n,amount,look);return amount;}
 @Override public boolean canTake(Player p,FloorItem i){for(Native950QuestModule b:parts)if(!b.canTake(p,i))return false;return true;}
 @Override public boolean groundVisible(Player p,FloorItem i){for(Native950QuestModule b:parts)if(!b.groundVisible(p,i))return false;return true;}
 @Override public void taken(Player p,FloorItem i){for(Native950QuestModule b:parts)b.taken(p,i);}
 @Override public void onNpcDeath(Player p,NPC n){for(Native950QuestModule b:parts)b.onNpcDeath(p,n);}
 @Override public void playerTick(Player p){for(Native950QuestModule b:parts)b.playerTick(p);Native950QDesertStranger.tick(p,this);}
 @Override public void afterMovement(Player p,int x,int y,int z){for(Native950QuestModule b:parts)b.afterMovement(p,x,y,z);if(p.hasTeleported()||z!=p.getPlane()||Math.abs(x-p.getX())>2||Math.abs(y-p.getY())>2)Native950QDesertStranger.clear(p);}
 @Override public void onLogout(Player p){for(Native950QuestModule b:parts)b.onLogout(p);Native950QDesertStranger.clear(p);}
 @Override public void onPlayerDeath(Player p){for(Native950QuestModule b:parts)b.onPlayerDeath(p);Native950QDesertStranger.clear(p);}
}
