package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.dialogue.Dialogue;
import java.nio.ByteBuffer;
import java.util.*;

/** Brooch of the Gods37128451: account-owned empty urn/effigy storage,1000 of each type. */
public final class Native950BroochOfTheGods {
 static final int NEW=50462,WORN=50464,TAG=226;
 static final int[] IDS={20376,59126,40800,59135,40840,59145,20346,59155,40880,59164,20406,59174,40920,59183,44770,59193,39012,59202,50508,50514,50511,50517};
 private static final Object APPROVAL=new Object();private static Object verified;
 private Native950BroochOfTheGods(){}
 public static void verify(){if(Cache.STORE==null||verified==Cache.STORE)return;Native950QuestPinFile.verify("/native950/brooch-of-the-gods-950.properties");verified=Cache.STORE;}
 static boolean supported(int id){for(int n:IDS)if(n==id)return true;return false;}
 static boolean valid(byte[] data){try{decode(data);return true;}catch(RuntimeException e){return false;}}
 static Map<Integer,Integer> decode(byte[] data){Map<Integer,Integer> out=new TreeMap<>();if(data==null)return out;if(data.length<2||data[0]!=1)throw new IllegalArgumentException();ByteBuffer b=ByteBuffer.wrap(data);b.get();int count=b.get()&255;if(count>IDS.length||data.length!=2+count*6)throw new IllegalArgumentException();int last=0;for(int i=0;i<count;i++){int id=b.getInt(),n=b.getShort()&65535;if(id<=last||!supported(id)||n<1||n>1000)throw new IllegalArgumentException();out.put(id,n);last=id;}return out;}
 static byte[] encode(Map<Integer,Integer> rows){if(rows.isEmpty())return null;ByteBuffer b=ByteBuffer.allocate(2+6*rows.size());b.put((byte)1).put((byte)rows.size());for(Map.Entry<Integer,Integer> e:new TreeMap<>(rows).entrySet()){b.putInt(e.getKey()).putShort((short)(int)e.getValue());}byte[] data=b.array();if(!valid(data))throw new IllegalArgumentException("Invalid brooch storage");return data;}
 static int stored(Player p,int id){return decode(Native950FeatureState.stored(p).get(TAG)).getOrDefault(id,0);}
 static Item worn(Player p){if(p==null||p.getEquipment()==null)return null;Item item=p.getEquipment().getItem(Equipment.SLOT_POCKET);return item!=null&&item.getId()==WORN&&item.getAmount()==1&&Native950Nexus.ordinary(item)?item:null;}
 static boolean available(Player p,int id){return worn(p)!=null&&supported(id)&&stored(p,id)>0;}
 static boolean approved(Player p,Item item){return item.getId()!=NEW||p.getTemporaryAttributtes().get(APPROVAL)==item;}
 static boolean requestEquip(Player p,int slot,int id,int option){if(id!=NEW)return false;if(!Native950RunePouches.live(p)||slot<0||slot>=28)return true;Item held=p.getInventory().getItem(slot);if(!Native950Nexus.ordinary(held))return true;WorldTile at=new WorldTile(p);Object channel=p.getRealChannel();
  p.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Wearing this brooch will make it permanently untradeable.","Continue","Cancel");}public void run(int face,int button){boolean yes=button==OPTION_1;end();if(!yes||!at.matches(player)||player.getRealChannel()!=channel||player.getInventory().getItem(slot)!=held)return;player.getTemporaryAttributtes().put(APPROVAL,held);try{Native950EquipmentActions.Result result=Native950EquipmentActions.equip(player,Native950Skilling.containers(player),slot,id,option);if(!result.accepted)player.sendMessage(result.reason);}finally{player.getTemporaryAttributtes().remove(APPROVAL);}}public void finish(){}});return true;
 }
 static boolean handlesUse(int a,int b){return (a==WORN||a==NEW)&&supported(b)||(b==WORN||b==NEW)&&supported(a);}
 static boolean use(Player p,int a,int b){if(!Native950RunePouches.live(p))return false;Item x=p.getInventory().getItem(a),y=p.getInventory().getItem(b);if(x==null||y==null||!handlesUse(x.getId(),y.getId()))return false;int brooch=x.getId()==WORN||x.getId()==NEW?a:b,source=brooch==a?b:a;Item held=p.getInventory().getItem(brooch),empty=p.getInventory().getItem(source);if(held.getId()==NEW){p.sendMessage("Wear your brooch once before storing urns or effigies.");return true;}if(!Native950Nexus.ordinary(held)||!Native950Nexus.ordinary(empty))return false;
  verify();Native950FeatureState before=Native950FeatureState.stored(p);Map<Integer,Integer> rows=decode(before.get(TAG));int n=Math.min(empty.getAmount(),1000-rows.getOrDefault(empty.getId(),0));if(n<=0){p.sendMessage("The brooch already holds 1,000 of that type.");return true;}rows.put(empty.getId(),rows.getOrDefault(empty.getId(),0)+n);
  Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{source},new int[]{empty.getId()},new int[]{n},new Item[0]);
  if(!Native950GraceOfTheElves.commit(p,plan,before,before.with(TAG,encode(rows)),new Item[]{new Item(empty.getId(),n)},new Item[0],()->p.getInventory().getItem(brooch)==held,()->{}))return false;p.sendMessage("You store "+n+" "+Native950Production.name(empty.getId())+" in your brooch.");return true;
 }
 static boolean inventory(Player p,int slot,int id,String option){if(id!=WORN)return false;if("Inspect".equalsIgnoreCase(option)){inspect(p,slot,false);return true;}if("Information".equalsIgnoreCase(option)){information(p);return true;}return false;}
 static boolean equipped(Player p,int slot,int id,int op){if(slot!=Equipment.SLOT_POCKET||id!=WORN||worn(p)==null)return false;if(op==2){inspect(p,slot,true);return true;}if(op==3){information(p);return true;}return false;}
 static void information(Player p){p.sendMessage("The Brooch of the Gods stores up to 1,000 of each empty decorated or exquisite urn and incubated effigy. While worn, stored effigies take priority over urns. It doubles portable station effects, enhances several skilling effects, and attracts divine blessings after unlocking Invention.");}
 static void inspect(Player p,int slot,boolean equipped){Native950ProductionHeadwear.Anchor anchor=new Native950ProductionHeadwear.Anchor(p,slot,equipped);if(!anchor.current()||anchor.id!=WORN)return;Map<Integer,Integer> rows=decode(Native950FeatureState.stored(p).get(TAG));if(rows.isEmpty()){p.sendMessage("Your brooch contains no urns or effigies.");return;}List<Native950ProductionMenu.Choice> choices=new ArrayList<>();for(Map.Entry<Integer,Integer> e:rows.entrySet()){final int id=e.getKey();String label=Native950Production.name(id)+": "+e.getValue()+" / 1,000";if(equipped)p.sendMessage(label);else choices.add(new Native950ProductionMenu.Choice("Withdraw "+label,()->{if(anchor.current())withdraw(p,anchor,id);}));}if(!equipped&&p.getInterfaceManager().getNative950ProductionMenu()!=null)p.getInterfaceManager().getNative950ProductionMenu().openChoices("Brooch contents",choices);}
 static boolean withdraw(Player p,Native950ProductionHeadwear.Anchor anchor,int id){if(!Native950RunePouches.live(p)||!anchor.current()||anchor.worn||anchor.id!=WORN)return false;Native950FeatureState before=Native950FeatureState.stored(p);Map<Integer,Integer> rows=decode(before.get(TAG));int n=rows.getOrDefault(id,0);if(n==0)return false;Native950Containers c=Native950Skilling.containers(p);while(n>0&&!c.canReceiveItems(new Item[]{new Item(id,n)}))n--;if(n==0)return false;int left=rows.get(id)-n;if(left==0)rows.remove(id);else rows.put(id,left);Item[] out={new Item(id,n)};return Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[0],new int[0],new int[0],out),before,before.with(TAG,encode(rows)),new Item[0],out,anchor::current,()->{});}
 /** Start one partial from the shared store. Existing carried/banked partials are resolved by the caller first. */
 static boolean activate(Player p,int empty,int partial){if(!available(p,empty))return false;Item brooch=worn(p);Native950FeatureState before=Native950FeatureState.stored(p);Map<Integer,Integer> rows=decode(before.get(TAG));int left=rows.get(empty)-1;if(left==0)rows.remove(empty);else rows.put(empty,left);Item[] out={new Item(partial)};Native950Containers c=Native950Skilling.containers(p);if(c==null)return false;return Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[0],new int[0],new int[0],out),before,before.with(TAG,encode(rows)),new Item[0],out,()->worn(p)==brooch,()->{});}
 /** Resume the one banked in-progress effigy before consuming another empty. */
 static int restoreEffigy(Player p,int skill){
  if(p.getBank()==null||p.getBank().bankTabs==null||p.getBank().bankTabs.length!=1)return -2;
  Item[] bank=p.getBank().bankTabs[0];
  for(int index=0;index<bank.length;index++){Item held=bank[index];if(held==null)continue;Native950DndEffigy.Effigy e=Native950DndEffigy.Effigy.byItem(held.getId());if(e==null||held.getId()!=e.charged||!e.learns(skill))continue;
   if(!(p.getInventory().containsItem(e.empty,1)||available(p,e.empty))||held.getAmount()!=1||held.getCharges()<0||held.getCharges()>Native950DndEffigy.FULL_TENTHS||p.getInventory().getFreeSlots()<1)return -1;
   Native950Containers c=Native950Skilling.containers(p);if(c==null)return -1;Native950Containers.Snapshot inventory=c.inventorySnapshot().detachedCopy();Native950ItemState state=Native950ItemState.capture(held);Object controller=p.getControlerManager().getControler(),channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
   if(!p.getControlerManager().canAddInventoryItem(held.getId(),1)||!Native950RunePouches.live(p)||p.getControlerManager().getControler()!=controller||p.getRealChannel()!=channel||!origin.matches(p)||p.getBank()==null||p.getBank().bankTabs==null||p.getBank().bankTabs.length!=1||p.getBank().bankTabs[0]!=bank||bank[index]!=held||!state.equals(Native950ItemState.capture(held))||!inventory.same(c.inventorySnapshot())||!(p.getInventory().containsItem(e.empty,1)||available(p,e.empty)))return -1;
   if(c.withdraw(index,held.getId(),1).moved!=1)return -1;p.getInventory().refresh();p.getBank().refreshItems();for(int i=0;i<28;i++){Item item=p.getInventory().getItem(i);if(item!=null&&item.getId()==held.getId()&&state.equals(Native950ItemState.capture(item)))return i;}return -1;
  }return -2;
 }
}
