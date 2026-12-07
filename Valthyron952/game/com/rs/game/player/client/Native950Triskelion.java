package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.IntUnaryOperator;

/** Wiki Triskelion Treasures37188994: published907-weight table; durable custody before reward collection. */
public final class Native950Triskelion {
 static final int TAG=227,KEY=28550,ROCK=84472;
 static final int[] WEIGHTS={1,100,6,94,3,100,100,100,100,100,3,100,100};
 static IntUnaryOperator random=com.rs.utils.Utils::random;
 private static final Object PENDING=new Object();private static Object verified;
 private Native950Triskelion(){}
 static final class Rewards {boolean notes;final LinkedHashMap<Integer,Integer> items=new LinkedHashMap<>();}
 static Rewards decode(byte[] bytes){Rewards r=new Rewards();if(bytes==null)return r;if(bytes.length<3||bytes[0]!=1||(bytes[1]&255)>1||(bytes[2]&255)>16||bytes.length!=3+8*(bytes[2]&255))throw new IllegalArgumentException("Invalid triskelion reward state");r.notes=bytes[1]==1;ByteBuffer b=ByteBuffer.wrap(bytes);b.position(3);while(b.hasRemaining()){int id=b.getInt(),n=b.getInt();if(id<1||id>65534||n<1||n>1000||r.items.put(id,n)!=null)throw new IllegalArgumentException("Invalid triskelion reward row");}return r;}
 static byte[] encode(Rewards r){if(r.items.size()>16)throw new IllegalArgumentException("Too many reward rows");ByteBuffer b=ByteBuffer.allocate(3+8*r.items.size());b.put((byte)1).put((byte)(r.notes?1:0)).put((byte)r.items.size());for(Map.Entry<Integer,Integer> e:r.items.entrySet())b.putInt(e.getKey()).putInt(e.getValue());byte[] bytes=b.array();decode(bytes);return bytes;}
 static Rewards rewards(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
 public static void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/triskelion-950.properties");verified=Cache.STORE;}
 static boolean fragment(int id){return id>=28547&&id<=28549;}
 static boolean handles(int id,String option){return fragment(id)&&"Assemble".equalsIgnoreCase(option)||id==KEY&&"Locate".equalsIgnoreCase(option);}
 static void item(Player p,int slot,int id,String option){if(!handles(id,option)||slot<0||slot>=28||!Native950RunePouches.live(p))return;Item held=p.getInventory().getItem(slot);if(held==null||held.getId()!=id||!Native950Nexus.ordinary(held))return;verify();if(id==KEY){p.sendMessage("The triskelion points to the rock face south of the Fremennik Slayer Dungeon, south-east of fairy ring AJR.");return;}assemble(p,slot);}
 static boolean assemble(Player p,int selected){if(!Native950RunePouches.live(p)||selected<0||selected>=28)return false;Item source=p.getInventory().getItem(selected);if(source==null||!fragment(source.getId())||!Native950Nexus.ordinary(source))return false;int[] counts=new int[3];for(Item i:p.getInventory().items.getItems())if(i!=null&&fragment(i.getId())&&i.getAmount()==1&&Native950Nexus.ordinary(i))counts[i.getId()-28547]++;int n=Math.min(counts[0],Math.min(counts[1],counts[2]));if(n==0){p.sendMessage("You need all three crystal triskelion fragments in your backpack.");return false;}
  List<Integer> slots=new ArrayList<>();List<Item> inputs=new ArrayList<>();int[] used=new int[3];for(int j=-1;j<28;j++){int slot=j<0?selected:j;if(j==selected)continue;Item i=p.getInventory().getItem(slot);if(i!=null&&fragment(i.getId())&&i.getAmount()==1&&Native950Nexus.ordinary(i)&&used[i.getId()-28547]<n){slots.add(slot);inputs.add(i);used[i.getId()-28547]++;}}
  int[] ss=new int[slots.size()],ids=new int[ss.length],amounts=new int[ss.length];for(int j=0;j<ss.length;j++){ss[j]=slots.get(j);ids[j]=inputs.get(j).getId();amounts[j]=1;}Item[] out=new Item[n];for(int j=0;j<n;j++)out[j]=new Item(KEY);Native950Containers c=Native950Skilling.containers(p);Native950FeatureState before=Native950FeatureState.stored(p);final int made=n;
  if(!Native950GraceOfTheElves.commit(p,c.prepareItemExchange(ss,ids,amounts,out),before,before,inputs.toArray(new Item[0]),out,()->p.getInventory().getItem(selected)==source,()->p.getSkills().addXp(Skills.CRAFTING,10.5D*made)))return false;p.sendMessage("You assemble "+n+" crystal triskelion"+(n==1?".":"s."));return true;
 }
 static boolean handles(WorldObject o,int option){return o!=null&&o.getId()==ROCK&&o.getX()==2787&&o.getY()==3585&&o.getPlane()==0&&option==1;}
 static com.rs.game.WorldTile approach(WorldObject o,int option){return handles(o,option)?new com.rs.game.WorldTile(2786,3585,0):null;}
 static boolean beside(Player p,WorldObject o){return Native950RunePouches.live(p)&&handles(o,1)&&Native950Mining.current(o)&&!p.hasWalkSteps()&&p.getPlane()==0&&p.getX()==2786&&p.getY()==3585;}
 static void object(Player p,WorldObject o){if(!beside(p,o))return;verify();if(!rewards(p).items.isEmpty()){Native950TriskelionUi.open(p,o);return;}if(unlock(p,o))Native950TriskelionUi.open(p,o);}
 @SuppressWarnings("unchecked") static Map<Item,Rewards> pending(Player p){Object v=p.getTemporaryAttributtes().get(PENDING);if(v instanceof Map)return (Map<Item,Rewards>)v;Map<Item,Rewards> map=new IdentityHashMap<>();p.getTemporaryAttributtes().put(PENDING,map);return map;}
 static boolean unlock(Player p,WorldObject o){return unlock(p,o,-1);}
 static boolean unlock(Player p,WorldObject o,int selected){if(!beside(p,o)||!rewards(p).items.isEmpty())return false;int slot=-1;for(int j=0;j<28;j++){if(selected>=0&&selected!=j)continue;Item i=p.getInventory().getItem(j);if(i!=null&&i.getId()==KEY&&i.getAmount()==1&&Native950Nexus.ordinary(i)){slot=j;break;}}if(slot<0){p.sendMessage("You need a complete crystal triskelion to open the rock face.");return false;}final int at=slot;Item source=p.getInventory().getItem(slot);Map<Item,Rewards> cache=pending(p);cache.keySet().removeIf(i->{for(Item held:p.getInventory().items.getItems())if(held==i)return false;return true;});Rewards next=cache.get(source);if(next==null){next=roll(p);cache.put(source,next);}next.notes=rewards(p).notes;Native950FeatureState before=Native950FeatureState.stored(p);Native950Containers c=Native950Skilling.containers(p);
  if(!Native950GraceOfTheElves.commit(p,c.prepareItemExchange(new int[]{slot},new int[]{KEY},new int[]{1},new Item[0]),before,before.with(TAG,encode(next)),new Item[]{source},new Item[0],()->beside(p,o)&&p.getInventory().getItem(at)==source&&rewards(p).items.isEmpty(),()->{}))return false;cache.remove(source);p.sendMessage("The crystal triskelion opens the hidden chest.");return true;
 }
 static int category(int sample){if(sample<0||sample>=907)throw new IllegalArgumentException();for(int i=0;i<WEIGHTS.length;i++){if(sample<WEIGHTS[i])return i;sample-=WEIGHTS[i];}throw new AssertionError();}
 static void add(Rewards r,int id,int n){r.items.put(id,r.items.getOrDefault(id,0)+n);}
 static Rewards roll(Player p){Rewards r=new Rewards();add(r,1631,5);add(r,random.applyAsInt(100)==0?42010:42009,1);int category=category(random.applyAsInt(907));switch(category){
 case 0:add(r,new int[]{28541,28539,28543,28537,28545}[random.applyAsInt(5)],1);break;
 case 1:for(int id:new int[]{5302,5303,5304})add(r,id,3);break;
 case 2:add(r,48768,2);add(r,48764,2);break;
 case 3:for(int id:new int[]{5288,5289,5290})add(r,id,3);break;
 case 4:add(r,random.applyAsInt(2)==0?15259:6739,1);break;
 case 5:add(r,1514,125);int key=random.applyAsInt(3);add(r,new int[]{989,985,987}[key],key==0?1:2);break;
 case 6:add(r,5315,2);add(r,5316,1);break;
 case 7:add(r,44813,15);add(r,57174,15);break;
 case 8:add(r,44814,5);add(r,44815,5);break;
 case 9:for(int[] row:new int[][]{{220,10},{3052,15},{2486,10},{218,10},{212,15}})add(r,row[0],row[1]);break;
 case 10:add(r,6571,1);break;
 case 11:add(r,Native950CrystalGeodes.fragment(p),1);add(r,993,1);add(r,1618,15);add(r,1620,15);break;
 case 12:add(r,12160,100);add(r,12163,80);break;
 default:throw new AssertionError();}
  if(random.applyAsInt(64)==0)add(r,18778,1);return r;
 }
 static int deliveryId(int id,boolean notes){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);if(d.isNoted())id=d.getCertId();d=ItemDefinitions.getItemDefinitions(id);if(notes&&d.getCertId()>0){ItemDefinitions n=ItemDefinitions.getItemDefinitions(d.getCertId());if(n.isNoted()&&n.getCertId()==id)return n.getId();}return id;}
 /** Claim as much as fits, atomically reducing the persisted ledger with the destination mutation. */
 static boolean claim(Player p,WorldObject rock,boolean bank,int selected){if(!beside(p,rock))return false;Native950FeatureState before=Native950FeatureState.stored(p);Rewards r=decode(before.get(TAG));if(r.items.isEmpty())return false;Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange plan=c.prepareStateCheck();List<Item> outputs=new ArrayList<>();
  Item[][] tabs=p.getBank().bankTabs;if(tabs==null||tabs.length!=1)return false;Item[] original=tabs[0],identities=original.clone(),snapshot=new Item[original.length];List<Item> nextBank=new ArrayList<>();for(int i=0;i<original.length;i++){snapshot[i]=Native950ItemState.copy(original[i]);nextBank.add(Native950ItemState.copy(original[i]));}
  for(int stored:new ArrayList<>(r.items.keySet())){if(selected>=0&&stored!=selected)continue;int id=deliveryId(stored,!bank&&r.notes),total=r.items.get(stored),moved=0;boolean stack=ItemDefinitions.getItemDefinitions(id).isStackable();
   if(bank){int target=-1;for(int j=0;j<nextBank.size();j++)if(nextBank.get(j).getId()==id&&(Native950Nexus.ordinary(nextBank.get(j))||nextBank.get(j).getAmount()==0&&Native950ItemState.capture(nextBank.get(j)).isEmpty())){target=j;break;}if(Native950AncientEffigies.effigy(id)&&target>=0&&nextBank.get(target).getAmount()!=0)target=-1;
    int held=target<0?0:nextBank.get(target).getAmount();if(target<0&&nextBank.size()>=Bank.MAX_BANK_SIZE)continue;moved=(int)Math.min(total,(long)Integer.MAX_VALUE-held);if(moved<=0)continue;Item item=Native950AncientEffigies.effigy(id)?Native950AncientEffigies.initialized(id,random.applyAsInt(8)):new Item(id,held+moved);if(target<0)nextBank.add(item);else nextBank.set(target,item);outputs.add(new Item(id,moved));
   }else if(stack){int held=0;boolean found=false,free=false;for(Item i:plan.nextInventory){if(i==null)free=true;else if(i.getId()==id&&Native950Nexus.ordinary(i)){held=i.getAmount();found=true;}}if(!found&&!free)continue;moved=(int)Math.min(total,(long)Integer.MAX_VALUE-held);if(moved<=0||!c.addPlannedOutput(plan,new Item(id,moved)))continue;outputs.add(new Item(id,moved));
   }else{while(moved<total){Item item=Native950AncientEffigies.effigy(id)?Native950AncientEffigies.initialized(id,random.applyAsInt(8)):new Item(id);if(!c.addPlannedOutput(plan,item))break;outputs.add(item);moved++;}}
   if(moved==total)r.items.remove(stored);else if(moved>0)r.items.put(stored,total-moved);
  }
  if(outputs.isEmpty()){p.sendMessage(bank?"Your bank has no room for these rewards.":"Your backpack has no room for these rewards.");return false;}Item[][] result=new Item[][]{nextBank.toArray(new Item[0])};return Native950GraceOfTheElves.commit(p,plan,before,before.with(TAG,encode(r)),new Item[0],outputs.toArray(new Item[0]),()->{if(!beside(p,rock))return false;if(!bank)return true;if(p.getBank().bankTabs!=tabs||tabs[0]!=original)return false;for(int j=0;j<original.length;j++)if(original[j]!=identities[j]||!Native950ItemState.same(original[j],snapshot[j]))return false;return true;},()->{if(bank)p.getBank().bankTabs=result;});
 }
}
