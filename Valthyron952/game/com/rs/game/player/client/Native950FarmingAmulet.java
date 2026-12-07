package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.ItemDefinitions;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.dialogue.Dialogue;import java.security.MessageDigest;import java.util.*;
/** Charged amulet of farming: shared allotment/flower binding independent of the nature amulet. */
public final class Native950FarmingAmulet {
 public static final int TAG=202;private static final String SEEN="native950.farmingamulet.seen";private static Object verified;
 private Native950FarmingAmulet(){}
 public static boolean amulet(int id){return id>=12608&&id<=12622&&(id&1)==0;}
 public static boolean handles(int id,String option){return amulet(id)&&"Rub".equalsIgnoreCase(option);}
 static int charges(int id){return amulet(id)?1+(id-12608)/2:0;}
 static boolean supported(int id){int family=Native950Farming.family(id);return (family==0||family==3)&&id!=66572&&id!=37988;}
 static Native950FarmingNatureAmulet.Binding decode(byte[] data){Native950FarmingNatureAmulet.Binding b=Native950FarmingNatureAmulet.decode(data);return b!=null&&supported(b.id)?b:null;}
 static Native950FarmingNatureAmulet.Binding binding(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
 static boolean plain(Item i){try{return i!=null&&amulet(i.getId())&&i.getAmount()==1&&Native950ItemState.capture(i).isEmpty();}catch(IllegalArgumentException malformed){return false;}}
 static final class Anchor {
  final Player p;final int slot;final boolean worn;final Item item;final int id;final Object controller,channel;final WorldTile origin;final byte[] binding;
  Anchor(Player p,int slot,boolean worn){this.p=p;this.slot=slot;this.worn=worn;item=worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot);id=item==null?-1:item.getId();controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);binding=Native950FeatureState.stored(p).get(TAG);}
  boolean current(){return Native950FarmingNatureAmulet.ready(p)&&plain(item)&&item.getId()==id&&item==(worn?p.getEquipment().getItem(slot):p.getInventory().getItem(slot))&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&origin.matches(p)&&Arrays.equals(binding,Native950FeatureState.stored(p).get(TAG));}
 }
 public static boolean bind(Player p,WorldObject o,int id){
  if(!Native950FarmingNatureAmulet.ready(p)||!Native950Farming.inReach(p,o)||!amulet(id))return false;verify();
  if(!supported(o.getId())){p.sendMessage("This amulet can only be bound to a regular allotment or flower patch.");return true;}
  if(p.isAtDynamicRegion()||Native950Instances.inside(p)||Native950Instances.byRegion(o.getRegionId())!=null||World.getRegion(o.getRegionId()) instanceof DynamicRegion){p.sendMessage("You cannot bind the amulet to an instanced patch.");return false;}
  if(Native950FeatureState.stored(p).get(TAG)!=null&&binding(p)==null){p.sendMessage("Your saved amulet binding is unavailable.");return false;}
  int slot=p.getInventory().items.lookupSlot(id);if(slot<0)return false;Anchor a=new Anchor(p,slot,false);if(!a.current())return false;
  Native950FarmingNatureAmulet.Binding b=new Native950FarmingNatureAmulet.Binding(o.getId(),o.getX(),o.getY(),o.getPlane(),p.getX(),p.getY(),p.getPlane());byte[] data=Native950FarmingNatureAmulet.encode(b);
  try{Native950FeatureState.stored(p).with(TAG,data);}catch(IllegalArgumentException full){return false;}
  if(!a.current()||!Native950Farming.inReach(p,o))return false;Native950FeatureState.put(p,TAG,data);p.getTemporaryAttributtes().remove(SEEN);p.sendMessage("Your amulets of farming are now bound to this "+Native950FarmingPatches.label(Native950Farming.family(b.id))+" patch.");return true;
 }
 public static void item(Player p,int slot,boolean worn){
  if(!Native950FarmingNatureAmulet.ready(p)||slot<0||slot>=(worn?19:28))return;verify();Anchor selected=new Anchor(p,slot,worn);if(!selected.current())return;
  if(binding(p)==null){p.sendMessage(Native950FeatureState.stored(p).get(TAG)==null?"Use the amulet on an allotment or flower patch to bind it.":"Your saved amulet binding is unavailable.");return;}
  // The Rub source stays exact; the least-charged carried amulet pays when reading the status.
  int spendSlot=slot;if(!worn)for(int i=0;i<28;i++){Item candidate=p.getInventory().getItem(i);if(plain(candidate)&&candidate.getId()<p.getInventory().getItem(spendSlot).getId())spendSlot=i;}
  Anchor spend=new Anchor(p,spendSlot,worn);
  p.getDialogueManager().startDialogue(new Dialogue(){int stage;public void start(){sendDialogue("You rub the amulet of farming. Continue to learn how your bound patch is doing.");}
   public void run(int face,int component){if(face!=1186||component!=8)return;if(stage!=0){end();return;}if(!selected.current()||!spend.current()){end();return;}
    Native950Farming.Plot plot=Native950FarmingNatureAmulet.plot(player,binding(player));if(plot==null){end();player.sendMessage("The bound patch cannot currently be inspected.");return;}
    if(!consume(selected,spend,plot)){end();return;}stage=1;sendDialogue(Native950FarmingNatureAmulet.description(plot));
   }public void finish(){}
  });
 }
 static boolean consume(Anchor selected,Anchor spend,Native950Farming.Plot expected){Player p=selected.p;java.util.function.BooleanSupplier context=()->selected.current()&&spend.current()&&Native950Farming.same(expected,Native950FarmingNatureAmulet.plot(p,binding(p)));if(!context.getAsBoolean())return false;
  if(!spend.worn)for(int i=0;i<28;i++){Item candidate=p.getInventory().getItem(i);if(plain(candidate)&&candidate.getId()<spend.id)return false;}
  if(spend.worn){p.getEquipment().getItems().set(spend.slot,charges(spend.id)==1?null:new Item(spend.id-2));p.getEquipment().refresh(spend.slot);p.getAppearence().generateAppearenceData();}
  else{Native950Leprechaun.Tx tx=new Native950Leprechaun.Tx(p,context);if(!tx.remove(spend.slot,1)||charges(spend.id)>1&&!tx.add(spend.id-2,1)||!tx.commit(TAG,null,false))return false;}
  if(charges(spend.id)==1)p.sendMessage("Your amulet of farming crumbles to dust as its final charge is used.");return true;
 }
 /** Only an online, worn state transition hums; opening a new session establishes a silent baseline. */
 public static void poll(Player p){if(!Native950FarmingNatureAmulet.live(p)||!plain(p.getEquipment().getItem(2))){if(p!=null)p.getTemporaryAttributtes().remove(SEEN);return;}Native950FarmingNatureAmulet.Binding b=binding(p);if(b==null)return;Native950Farming.Plot a=Native950FarmingNatureAmulet.plot(p,b);int status=Native950FarmingNatureAmulet.status(a);String signature=b.id+":"+b.x+":"+b.y+":"+status;Object old=p.getTemporaryAttributtes().put(SEEN,signature);if(old!=null&&!signature.equals(old)&&status>=0)p.sendMessage("A low hum resonates from your amulet of farming - it seeks audience with you.");}
 static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;String[] pins={"fad01b4092e48a80ff960d27f8d1bc4246542faea0c4fca3e903a2782772b359","060b2bf1d6e3a7a8097331a4d2bc1c74fff1ebd4802afa4e3b4ac4a195e4c0a2","1d1edd58273b1e4a3b41b276938bd5b0e2682ae2c15a6849325f67c3de60843f","3d84eaf4440a69e9e30ae71b9aac3a0b1bc4ab533fc2fb89665c670919afc0ee","e45192ad9b1b2f94cbbcdf46cc3c701432c658b0f9f1efce571135ce8ab63683","6ee4d834184305f3cc1ec80e6d28a0720de10e777e37ace93cf84d8d2ca87d2a","a9fa005717565812666055c7baf9f64d6b7d01e610e2a02c81a8516d225f4c63","dd024104ec431041851ae27ea109a194a449dffaacb04abf7b209eccd1ea1f22"};
  try{for(int i=0;i<8;i++){int id=12608+i*2;byte[] data=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))hash.append(String.format("%02x",b&255));ItemDefinitions d=Native950CacheItems.definition(id);if(!pins[i].equals(hash.toString())||!("Amulet of farming ("+(i+1)+")").equals(d.name)||!"Rub".equals(d.inventoryOptions[0])||!"Wear".equals(d.inventoryOptions[1])||!"Rub".equals(d.getEquipmentOptions()[1]))throw new IllegalStateException("Changed farming amulet cache "+id);}}catch(Exception e){throw new IllegalStateException(e);}verified=Cache.STORE;
 }
}
