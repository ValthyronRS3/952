package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.Equipment;import com.rs.game.player.Player;import com.rs.game.player.Skills;import java.security.MessageDigest;import java.util.*;import java.util.concurrent.ThreadLocalRandom;import java.util.function.BooleanSupplier;import java.util.function.IntUnaryOperator;
/** Earned eternal-tree masterwork materials. Sap's achievement predicate is supplied by its Fletching owner. */
public final class Native950WoodcuttingMasterwork {
 public static final int BRANCH=58147,SAP=58141,BUCKET=1925,KNIFE=946,USE_MODE=186;
 public static final String BRANCH_RATE_PROPERTY="native950.woodcutting.perfect-branch-denominator";
 /** The Wiki publishes only 'Very rare', not a numeric rate. This provisional rate is configurable. */
 public static final int PROVISIONAL_BRANCH_DENOMINATOR=1000;
 private static Object verified;private Native950WoodcuttingMasterwork(){}
 static int denominator(){int n=Integer.getInteger(BRANCH_RATE_PROPERTY,PROVISIONAL_BRANCH_DENOMINATOR);return n>=1&&n<=1000000?n:PROVISIONAL_BRANCH_DENOMINATOR;}
 static boolean live(Player p){return Native950FarmingNatureAmulet.ready(p);}
 static boolean eternal(Player p,WorldObject o){Native950WoodcuttingTables.Tree row=Native950Woodcutting.row(p,o);return row!=null&&"eternal_magic".equals(row.familyName)&&Native950Woodcutting.current(o);}
 public static boolean accepts(WorldObject o,int id){return id==BUCKET&&eternal(null,o);}
 public static boolean handles(int id,String option){return id==SAP&&"Empty".equalsIgnoreCase(option);}
 static boolean plain(Item i){try{return i!=null&&i.getAmount()==1&&Native950ItemState.capture(i).isEmpty();}catch(IllegalArgumentException bad){return false;}}
 static final class Guard {final Player p;final WorldObject tree;final WorldTile origin;final Object controller,channel,action;Guard(Player p,WorldObject tree){this.p=p;this.tree=tree;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();action=p.getActionManager().getAction();}boolean current(){return live(p)&&origin.matches(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&action==p.getActionManager().getAction()&&(tree==null||eternal(p,tree)&&Native950Woodcutting.inReach(p,tree));}}
 static final class Knife {final Player p;final boolean belt,worn;final Item item;final Native950ItemState state;final int slot,id;Knife(Player p,boolean belt,boolean worn,int slot,Item item){this.p=p;this.belt=belt;this.worn=worn;this.slot=slot;this.item=item;id=item==null?KNIFE:item.getId();state=item==null?null:Native950ItemState.capture(item);}boolean current(){if(belt)return Native950Toolbelt.has(p,KNIFE);Item now=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);return now==item&&item!=null&&item.getId()==id&&state.equals(Native950ItemState.capture(now))&&(id==KNIFE?plain(item):Native950FletchingKnife.valid(item));}}
 static Knife knife(Player p){if(Native950Toolbelt.has(p,KNIFE))return new Knife(p,true,false,-1,null);for(int slot=0;slot<28;slot++){Item i=p.getInventory().getItem(slot);if(i!=null&&i.getId()==KNIFE&&plain(i))return new Knife(p,false,false,slot,i);}Item crystal=Native950FletchingKnife.active(p);if(crystal==null)return null;if(p.getEquipment().getItem(Equipment.SLOT_WEAPON)==crystal)return new Knife(p,false,true,Equipment.SLOT_WEAPON,crystal);for(int slot=0;slot<28;slot++)if(p.getInventory().getItem(slot)==crystal)return new Knife(p,false,false,slot,crystal);return null;}
 public static boolean sap(Player p,WorldObject tree,int slot,BooleanSupplier achievement){
  if(!live(p)||slot<0||slot>=28||!eternal(p,tree)||!Native950Woodcutting.inReach(p,tree))return false;verify();Item bucket=p.getInventory().getItem(slot);if(!plain(bucket)||bucket.getId()!=BUCKET)return false;
  if(p.getSkills().getLevel(Skills.WOODCUTTING)<100){p.sendMessage("You need a Woodcutting level of 100 to collect eternal magic sap.");return false;}
  if(achievement==null||!achievement.getAsBoolean()){p.sendMessage("Complete the Fletch Quest achievement before collecting eternal magic sap.");return false;}
  Knife tool=knife(p);if(tool==null){p.sendMessage("You need a knife in your backpack or tool belt to collect the sap.");return false;}
  Guard guard=new Guard(p,tree);Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,()->guard.current()&&tool.current()&&achievement.getAsBoolean()&&p.getSkills().getLevel(Skills.WOODCUTTING)>=100);
  if(!tx.remove(slot,1)||!tx.add(SAP,1)||!tx.commit(0,null,false))return false;
  p.getSkills().addXp(Skills.WOODCUTTING,10);p.sendMessage(tool.belt?"You cut the eternal magic tree with the knife on your tool belt, and allow its sap to drip into your bucket.":"You cut the eternal magic tree with your knife, and allow its sap to drip into your bucket.");return true;
 }
 public static boolean empty(Player p,int slot){if(!live(p)||slot<0||slot>=28)return false;Item i=p.getInventory().getItem(slot);if(!plain(i)||i.getId()!=SAP)return false;verify();Guard guard=new Guard(p,null);Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,guard::current);if(!tx.remove(slot,1)||!tx.add(BUCKET,1)||!tx.commit(0,null,false))return false;p.sendMessage("You empty the eternal magic sap from the bucket.");return true;}
 /** One roll after a successful committed native chop, including Furnace/Always Adze log disposal. */
 public static boolean branch(Player p,WorldObject tree){return branch(p,tree,bound->ThreadLocalRandom.current().nextInt(bound));}
 static boolean branch(Player p,WorldObject tree,IntUnaryOperator random){
  if(!live(p)||!eternal(p,tree)||!Native950Woodcutting.inReach(p,tree)||p.getSkills().getLevelForXp(Skills.WOODCUTTING)<110)return false;verify();if(random.applyAsInt(denominator())!=0)return false;Guard guard=new Guard(p,tree);
  Native950Containers.EquipmentChange move=Native950Skilling.containers(p).prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{new Item(BRANCH)});
  if(!p.getControlerManager().canAddInventoryItem(BRANCH,1)||!guard.current()||p.getSkills().getLevelForXp(Skills.WOODCUTTING)<110)return false;
  if(move.result.moved>0){if(move.commit().moved==0)return false;p.sendMessage("<col=00ff00>You find an eternal magic tree branch.</col>",true);/* SKILLS15 woodcutting: Transcript:Eternal magic tree */return true;}
  // Follow the existing owner-only tertiary-drop fallback when a rare reward cannot fit.
  Native950Containers.EquipmentChange unchanged=Native950Skilling.containers(p).prepareStateCheck();if(!guard.current()||unchanged.commit().moved==0)return false;
  World.addGroundItem(new Item(BRANCH),new WorldTile(p),p,true,120,0,false);p.sendMessage("A perfect eternal magic branch falls at your feet because your backpack is full.",true);return true;
 }
 static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;int[] ids={BRANCH,SAP,BUCKET,KNIFE};String[] names={"Perfect eternal magic branch","Eternal magic sap","Bucket","Knife"};String[] pins={"5b389a9c3fa4138e7d8c217b13c43c182087300e65601b2a8cc8bbcb0869e899","99b5a23d465fd132732f7f53d4374de3648ef14b844205caa4f2ac6faec53c5f","d85a05b95ac1c013f5c17c73be84c1883c3fbe85ff19a5ad293bf9aa1016bce8","be1c8be55620e39738d47959ab8f046605cfdd9bdf885dd7e747fe86c027a034"};try{for(int n=0;n<ids.length;n++){int id=ids[n];byte[] raw=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));ItemDefinitions d=Native950CacheItems.definition(id);if(!pins[n].equals(hash.toString())||!names[n].equals(d.name))throw new IllegalStateException("Changed masterwork gathering item "+id);}if(!"Empty".equals(Native950CacheItems.definition(SAP).inventoryOptions[3]))throw new IllegalStateException("Changed sap Empty option");}catch(Exception e){throw new IllegalStateException(e);}verified=Cache.STORE;}
}
