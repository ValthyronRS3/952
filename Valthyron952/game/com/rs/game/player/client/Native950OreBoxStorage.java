package com.rs.game.player.client;
import com.rs.cache.loaders.ItemDefinitions;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Bank;import com.rs.game.player.Player;import java.util.*;
/** Explicit ore-box transfers; all shared stock and container changes are guarded as one transaction. */
public final class Native950OreBoxStorage {
 private Native950OreBoxStorage(){}
 public static boolean box(int id){return Native950MiningData.box(id)!=null;}
 static boolean plain(Item i){try{return i!=null&&Native950ItemState.capture(i).isEmpty();}catch(IllegalArgumentException e){return false;}}
 static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&p.getNextWorldTile()==null&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950Skilling.containers(p)!=null;}
 static final class Guard {
  final Player p;final Map<Integer,Integer> map,before;final Object controller,action,channel;final WorldTile tile;
  Guard(Player p){this.p=p;map=p.getOreBoxContents();before=new TreeMap<>(map);controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();channel=p.getRealChannel();tile=new WorldTile(p);}
  boolean current(){return live(p)&&p.getOreBoxContents()==map&&before.equals(map)&&controller==p.getControlerManager().getControler()&&action==p.getActionManager().getAction()&&channel==p.getRealChannel()&&tile.matches(p);}
 }
 static void verify(int id){ItemDefinitions d=Native950CacheItems.definition(id);if(!Native950MiningData.verifiedItem(id)||d==null||!"Empty - ore".equals(d.clientScriptData.get(1264))||!"Empty - stone spirits".equals(d.clientScriptData.get(1265)))throw new IllegalStateException("Changed ore box bank menus "+id);}
 static int canonical(int id){ItemDefinitions d=Native950CacheItems.definition(id);return d==null?-1:d.isNoted()?d.getCertId():id;}
 public static boolean pair(int a,int b){int resource=box(a)?b:box(b)?a:-1;return resource>=0&&Native950MiningData.boxItem(canonical(resource))!=null;}
 public static boolean use(Player p,int boxSlot,int resourceSlot){return fill(p,boxSlot,resourceSlot);}
 public static boolean fill(Player p,int boxSlot,int resourceSlot){
  if(!live(p)||boxSlot<0||boxSlot>=28||resourceSlot>=28||resourceSlot==boxSlot)return false;Item box=p.getInventory().getItem(boxSlot);if(!plain(box)||!box(box.getId())||box.getAmount()!=1)return false;verify(box.getId());
  Native950MiningData.OreBoxTier tier=Native950OreBox.held(p);if(tier==null){p.sendMessage("I can't hold all these ore boxes!");return false;}
  Item selected=resourceSlot<0?null:p.getInventory().getItem(resourceSlot);if(resourceSlot>=0&&!plain(selected))return false;int selectedId=selected==null?-1:selected.getId();Guard guard=new Guard(p);Map<Integer,Integer> next=new TreeMap<>(guard.before);List<Integer> slots=new ArrayList<>(),ids=new ArrayList<>(),counts=new ArrayList<>();long moved=0;
  for(int slot=0;slot<28;slot++){Item item=p.getInventory().getItem(slot);if(!plain(item)||selectedId>=0&&selectedId!=item.getId())continue;ItemDefinitions d=Native950CacheItems.definition(item.getId());if(d==null||d.isNoted()&&selectedId<0)continue;int id=canonical(item.getId());Native950MiningData.OreBoxItem row=Native950MiningData.boxItem(id);if(row==null)continue;
   int n=(int)Math.min(item.getAmount(),Math.max(0L,(long)Native950OreBox.capacity(p,tier,row)-next.getOrDefault(id,0)));if(n<=0)continue;next.put(id,next.getOrDefault(id,0)+n);slots.add(slot);ids.add(item.getId());counts.add(n);moved+=n;}
  if(moved==0){p.sendMessage("You have no ore or stone spirits that can be added to this ore box.");return true;}
  Native950Containers.EquipmentChange change=Native950Skilling.containers(p).prepareItemExchange(ints(slots),ints(ids),ints(counts),new Item[0]);if(change.result.moved==0)return false;
  for(int i=0;i<ids.size();i++)if(!p.getControlerManager().canDeleteInventoryItem(ids.get(i),counts.get(i)))return false;
  if(!guard.current()||p.getInventory().getItem(boxSlot)!=box||Native950OreBox.held(p)!=tier||change.commit().moved==0)return false;
  guard.map.clear();guard.map.putAll(next);p.getInventory().refresh();p.sendMessage("You add "+moved+" items to your ore box.",true);return true;
 }
 static int[] ints(List<Integer> xs){int[] out=new int[xs.size()];for(int i=0;i<out.length;i++)out[i]=xs.get(i);return out;}
 /** Empty all shared stock of one kind; banked boxes and overflow retain the remaining stock. */
 public static boolean emptyBank(Player p,int id,boolean spirits){
  if(!live(p)||!box(id))return false;verify(id);Guard guard=new Guard(p);Item[][] tabs=p.getBank().bankTabs;if(tabs==null||tabs.length!=1||tabs[0]==null)return false;Item[] original=tabs[0],before=new Item[original.length];List<Item> next=new ArrayList<>();for(int i=0;i<original.length;i++){before[i]=Native950ItemState.copy(original[i]);next.add(Native950ItemState.copy(original[i]));}
  Map<Integer,Integer> left=new TreeMap<>(guard.before);long total=0;for(Map.Entry<Integer,Integer> e:guard.before.entrySet()){Native950MiningData.OreBoxItem row=Native950MiningData.boxItem(e.getKey());if(row==null||row.spirit!=spirits)continue;int found=-1;for(int i=0;i<next.size();i++)if(next.get(i).getId()==e.getKey()&&plain(next.get(i))){found=i;break;}if(found<0&&next.size()>=Bank.MAX_BANK_SIZE)continue;long n=(found<0?0L:next.get(found).getAmount())+e.getValue();if(n>Integer.MAX_VALUE)continue;if(found<0)next.add(new Item(e.getKey(),e.getValue()));else next.set(found,new Item(e.getKey(),(int)n));left.remove(e.getKey());total+=e.getValue();}
  if(total==0)return true;Native950Containers.EquipmentChange check=Native950Skilling.containers(p).prepareStateCheck();for(Map.Entry<Integer,Integer> e:guard.before.entrySet())if(!left.containsKey(e.getKey())&&!p.getControlerManager().canAddInventoryItem(e.getKey(),e.getValue()))return false;
  if(!guard.current()||p.getBank().bankTabs!=tabs||tabs[0]!=original)return false;for(int i=0;i<original.length;i++)if(!Native950ItemState.same(original[i],before[i]))return false;if(check.commit().moved==0)return false;
  p.getBank().bankTabs=new Item[][]{next.toArray(new Item[0])};guard.map.clear();guard.map.putAll(left);p.getBank().refreshItems();p.sendMessage("You empty "+total+" items from your ore box into your bank.",true);return true;
 }
 /** Exact all-or-nothing stored-resource debit, available only with a valid carried ore box. */
 public static boolean consume(Player p,int id,int amount){
  if(!live(p)||amount<=0||Native950MiningData.boxItem(id)==null||Native950OreBox.held(p)==null)return false;int slot=-1;Item box=null;for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(i!=null&&i.getAmount()==1&&box(i.getId())&&plain(i)){slot=n;box=i;break;}}if(box==null)return false;verify(box.getId());Guard guard=new Guard(p);int before=guard.before.getOrDefault(id,0);if(before<amount)return false;Native950Containers.EquipmentChange check=Native950Skilling.containers(p).prepareStateCheck();
  if(!p.getControlerManager().canDeleteInventoryItem(id,amount)||!guard.current()||p.getInventory().getItem(slot)!=box||Native950OreBox.held(p)==null||check.commit().moved==0)return false;int remaining=before-amount;if(remaining==0)guard.map.remove(id);else guard.map.put(id,remaining);return true;
 }
 public static void deposited(Player p,int id){if(box(id))emptyBank(p,id,false);}
}
