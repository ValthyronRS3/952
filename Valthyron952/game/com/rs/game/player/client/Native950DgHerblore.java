package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Original Daemonheim Herblore Make-X6861: nine herbs, nine unfinished and forty finished potions.
 * Cleaning is one tick; mixing six. The new overload's page omits timing, so it retains that family cadence.
 * No scroll-of-cleansing, surface outfit or portable effects operate inside Daemonheim.
 */
final class Native950DgHerblore {
 static final int VIAL=17490,WATER=17492,USE_MODE=191;
 static final int[] TROUGHS={49937,49938,49939,51059,51607,52152,54883,54949,55811,55841};
 private static final Object USE=new Object();
 static final class Row {int category,id,level,ticks;String name;double xp;int[] inputs;
  boolean contains(int id){for(int i:inputs)if(i==id)return true;return false;}
  boolean pair(int a,int b){return a!=b&&contains(a)&&contains(b);}
 }
 static final Row[] ROWS=read();
 static Row[] read(){try(InputStreamReader in=new InputStreamReader(Native950DgHerblore.class.getResourceAsStream("/native950/dg-herblore-950.json"),StandardCharsets.UTF_8)){
  Row[] r=new Gson().fromJson(in,Row[].class);if(r.length!=58)throw new IllegalStateException("Dungeon Herblore roster");return r;
 }catch(Exception e){throw new IllegalStateException("Dungeon Herblore data",e);}}
 static Row row(int id){for(Row r:ROWS)if(r.id==id)return r;return null;}
 static boolean isDungeonItem(int id){if(id==VIAL||id==WATER)return true;for(Row r:ROWS)if(r.id==id||r.contains(id))return true;return false;}
 static boolean handles(int id,String option){if("Empty".equalsIgnoreCase(option))return id==WATER||row(id)!=null&&row(id).category>=6864;
  if("Drink".equalsIgnoreCase(option)||"Apply".equalsIgnoreCase(option))return row(id)!=null&&row(id).category>=6865;
  if("Clean".equalsIgnoreCase(option)){for(Row r:ROWS)if(r.category==6863&&r.contains(id))return true;}
  return "Make".equalsIgnoreCase(option)&&id==WATER||"Mix".equalsIgnoreCase(option)&&row(id)!=null&&row(id).category==6864;
 }
 static boolean pair(int a,int b){for(Row r:ROWS)if(r.pair(a,b))return true;return false;}
 static void verify(){Native950QuestPinFile.verify("/native950/dg-herblore-950.properties");Native950ProductionMenu.verifyCacheBindings();
  int[] counts=new int[5];for(Row r:ROWS){ItemDefinitions d=Native950CacheItems.definition(r.id);
   if(r.category<6863||r.category>6867||!r.name.equals(d.name)||d.getCSOpcode(2640,0)!=9||d.getCSOpcode(2641,0)!=62||d.getCSOpcode(2646,0)!=5
    ||d.getCSOpcode(2645,0)!=r.level||d.getCSOpcode(2697,0)!=Math.round(r.xp*10)||r.ticks!=(r.category==6863?1:6)
    ||Native950ProductionUiCatalog.byId(r.category).displayIds[counts[r.category-6863]++]!=r.id)throw new IllegalStateException("Changed dungeon Herblore "+r.id);
   for(int n=0;n<10;n++)if(d.getCSOpcode(2655+n,0)!=(n<r.inputs.length?r.inputs[n]:0)||n<r.inputs.length&&d.getCSOpcode(2665+n,1)!=1)throw new IllegalStateException("Changed dungeon potion materials");
  }
  if(!Arrays.equals(counts,new int[]{9,9,16,12,12}))throw new IllegalStateException("Missing potion category rows");
 }
 static boolean material(Item i){return i!=null&&i.getAmount()>0&&Native950QuestExchange.ordinary(i);}
 static boolean floor(Player p,boolean high){Native950DgFloor f=Native950DgFloor.of(p);return f!=null&&!f.ended&&f.member(p)&&(f.contains(p)||!high&&Native950DgBinds.costContext(p))&&(!high||f.high)&&Native950QuestExchange.ready(p);}
 static boolean free(Player p){return Native950RunecraftingBow.free(p)&&Native950InventionScreens.centralFree(p)&&!p.getDialogueManager().hasDialogue();}
 static int available(Player p,Row r){if(p.getSkills().getLevel(Skills.HERBLORE)<r.level)return 0;int maximum=60;
  for(int id:r.inputs){int n=0;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==id&&material(i))n=(int)Math.min(60,(long)n+i.getAmount());maximum=Math.min(maximum,n);}return maximum;}
 static final class Context {
  final Native950DgFloor floor;final Object controller,channel;final WorldTile origin;final Native950Containers containers;
  Item[] items;int[] ids,amounts;Native950ItemState[] states;int first=-1,second=-1;
  Context(Player p){floor=Native950DgFloor.of(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();origin=new WorldTile(p);containers=Native950Skilling.containers(p);capture(p);}
  void capture(Player p){items=p.getInventory().items.getItems().clone();ids=new int[28];amounts=new int[28];states=new Native950ItemState[28];for(int n=0;n<28;n++)if(items[n]!=null){ids[n]=items[n].getId();amounts[n]=items[n].getAmount();if(Native950ItemState.supported(items[n]))states[n]=Native950ItemState.capture(items[n]);}}
  boolean held(Player p){if(containers==null||Native950Skilling.containers(p)!=containers||!containers.ownsInventory(p))return false;for(int n=0;n<28;n++){Item i=p.getInventory().getItem(n);if(i!=items[n]||i!=null&&(i.getId()!=ids[n]||i.getAmount()!=amounts[n]||states[n]==null||!Native950ItemState.supported(i)||!states[n].equals(Native950ItemState.capture(i))))return false;}return true;}
  boolean environment(Player p,boolean high){return Native950DgHerblore.floor(p,high)&&Native950DgFloor.of(p)==floor&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler();}
  boolean current(Player p){return environment(p,true)&&origin.matches(p)&&!p.hasWalkSteps()&&!p.isUnderCombat()&&held(p);}
  int[] slots(Player p,int[] cost){int[] out=new int[cost.length];Arrays.fill(out,-1);boolean[] used=new boolean[28];
   for(int k=0;k<cost.length;k++){for(int n:new int[]{first,second})if(n>=0&&!used[n]&&p.getInventory().getItem(n)!=null&&p.getInventory().getItem(n).getId()==cost[k]&&material(p.getInventory().getItem(n))){out[k]=n;break;}
    if(out[k]<0)for(int n=0;n<28;n++)if(!used[n]&&p.getInventory().getItem(n)!=null&&p.getInventory().getItem(n).getId()==cost[k]&&material(p.getInventory().getItem(n))){out[k]=n;break;}
    if(out[k]<0)return null;used[out[k]]=true;}return out;
  }
 }
 static void item(Player p,int slot,String option,Runnable cleanup){verify();Item i=slot<0||slot>=28?null:p.getInventory().getItem(slot);if(!material(i)||!handles(i.getId(),option))return;
  if("Drink".equalsIgnoreCase(option)||"Apply".equalsIgnoreCase(option)){Native950DgPotions.drink(p,slot,i.getId());return;}
  Context c=new Context(p);c.first=slot;if(!c.current(p))return;cleanup.run();if(!c.current(p)||!free(p)||p.getActionManager().getAction()!=null)return;
  if("Empty".equalsIgnoreCase(option)){exchange(p,c,new int[]{i.getId()},new Item[]{new Item(VIAL)},()->c.current(p)&&free(p)&&p.getActionManager().getAction()==null);return;}
  open(p,c,i.getId(),-1);
 }
 static void use(Player p,int first,int second,Runnable cleanup){verify();Item a=p.getInventory().getItem(first),b=p.getInventory().getItem(second);if(first==second||!material(a)||!material(b)||!pair(a.getId(),b.getId()))return;
  Context c=new Context(p);c.first=first;c.second=second;if(!c.current(p))return;cleanup.run();if(!c.current(p)||!free(p)||p.getActionManager().getAction()!=null)return;open(p,c,a.getId(),b.getId());
 }
 private static void open(Player p,Context c,int a,int b){List<Native950ProductionMenu.Choice> choices=new ArrayList<>();Row preferred=null;
  for(int pass=0;pass<2;pass++)for(Row r:ROWS){boolean match=b<0?r.contains(a):r.pair(a,b);if(match!=(pass==0))continue;if(match&&preferred==null)preferred=r;
   choices.add(Native950ProductionMenu.Choice.nativeProduct(r.name,r.id,()->c.current(p)?available(p,r):0,
    ()->!c.current(p)?"Your dungeon or ingredients have changed.":p.getSkills().getLevel(Skills.HERBLORE)<r.level?"You need Herblore level "+r.level+".":available(p,r)==0?"You do not have the ingredients.":null,
    n->{if(c.current(p))p.getActionManager().setAction(new Work(c,r,n));}));
  }
  if(preferred==null)return;Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();menu.openChoices("Mix",choices);menu.preferNativeProduct(preferred.id);
 }
 static boolean exchange(Player p,Context c,int[] cost,Item[] output,java.util.function.BooleanSupplier guard){if(!guard.getAsBoolean()||!c.held(p))return false;int[] slots=c.slots(p,cost);if(slots==null)return false;int[] n=new int[cost.length];Arrays.fill(n,1);
  Native950Containers.EquipmentChange change=c.containers.prepareItemExchange(slots,cost,n,output);if(change.result.moved==0)return false;
  for(int id:cost)if(!p.getControlerManager().canDeleteInventoryItem(id,1)||!guard.getAsBoolean()||!c.held(p))return false;
  for(Item i:output)if(!p.getControlerManager().canAddInventoryItem(i.getId(),i.getAmount())||!guard.getAsBoolean()||!c.held(p))return false;
  return guard.getAsBoolean()&&c.held(p)&&change.commit().moved>0;
 }
 static final class Work extends Action {final Context c;final Row row;int left;boolean busy,stopped;
  Work(Context c,Row r,int n){this.c=c;row=r;left=n;}
  public boolean start(Player p){if(left<1||left>60||!c.current(p)||available(p,row)<left)return false;setActionDelay(p,row.ticks-1);return true;}
  public boolean process(Player p){return !stopped&&left>0&&p.getActionManager().getAction()==this&&c.current(p)&&free(p)&&available(p,row)>0;}
  public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return end(p);busy=true;try{final int level=p.getSkills().getLevel(Skills.HERBLORE);
   if(!exchange(p,c,row.inputs,new Item[]{new Item(row.id)},()->process(p)&&p.getSkills().getLevel(Skills.HERBLORE)==level))return end(p);
   left--;c.first=c.second=-1;c.capture(p);if(row.category!=6863)p.setNextAnimation(new Animation(363));if(row.xp>0)p.getSkills().addXp(Skills.HERBLORE,row.xp);if(row.category>=6865)p.addPotionsMade();return left>0?row.ticks-1:end(p);
  }finally{busy=false;}}
  int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}public void stop(Player p){stopped=true;}
 }
 static boolean trough(WorldObject o){if(o==null)return false;for(int id:TROUGHS)if(o.getId()==id)return true;return false;}
 static boolean station(Player p,WorldObject o,boolean reach){Native950DgFloor f=Native950DgFloor.of(p);return floor(p,false)&&f.contains(o)&&trough(o)&&Native950Mining.current(o)&&(!reach||Native950Mining.inReach(p,o));}
 static boolean handles(WorldObject o,int option){return option==1&&trough(o)&&Native950DgFloor.at(o)!=null;}
 static boolean accepts(Player p,WorldObject o,int id){return id==VIAL&&station(p,o,false);}
 static final class Use {final Context c;final WorldObject o;final int id,type,rotation,slot;final WorldTile tile;
  Use(Player p,WorldObject o,int slot){c=new Context(p);this.o=o;id=o.getId();type=o.getType();rotation=o.getRotation();tile=new WorldTile(o);this.slot=slot;}
  boolean current(Player p,boolean reach){return c.environment(p,false)&&c.held(p)&&station(p,o,reach)&&o.getId()==id&&o.getType()==type&&o.getRotation()==rotation&&o.matches(tile)&&World.getObjectWithType(tile,type)==o;}
 }
 static boolean capture(Player p,WorldObject o,int slot,int id){p.getTemporaryAttributtes().remove(USE);if(slot<0||slot>=28||!accepts(p,o,id)||!material(p.getInventory().getItem(slot))||p.getInventory().getItem(slot).getId()!=id)return false;
  Use u=new Use(p,o,slot);p.getTemporaryAttributtes().put(USE,u);return true;}
 static void use(Player p,WorldObject o,int slot,int id){Object raw=p.getTemporaryAttributtes().remove(USE);if(!(raw instanceof Use))return;Use u=(Use)raw;if(u.o==o&&u.slot==slot&&id==VIAL&&u.current(p,true))fill(p,u);}
 static void fill(Player p,WorldObject o){verify();if(station(p,o,true))fill(p,new Use(p,o,-1));}
 private static void fill(Player p,Use u){if(!free(p)||p.getActionManager().getAction()!=null||p.hasWalkSteps()||!u.current(p,true))return;u.c.first=u.slot;p.getActionManager().setAction(new Fill(p,u));}
 static final class Fill extends Action {final Use u;final WorldTile origin;boolean busy,stopped;
  Fill(Player p,Use u){this.u=u;origin=new WorldTile(p);}
  public boolean start(Player p){if(!u.current(p,true)||p.getInventory().getAmountOf(VIAL)<1)return false;setActionDelay(p,0);return true;}
  public boolean process(Player p){return !stopped&&p.getActionManager().getAction()==this&&u.current(p,true)&&origin.matches(p)&&!p.hasWalkSteps()&&free(p)&&p.getInventory().getAmountOf(VIAL)>0;}
  public int processWithDelay(Player p){if(busy)return 0;if(!process(p))return end(p);busy=true;try{if(!exchange(p,u.c,new int[]{VIAL},new Item[]{new Item(WATER)},()->process(p)))return end(p);u.c.first=-1;u.c.capture(p);return p.getInventory().getAmountOf(VIAL)>0?0:end(p);}finally{busy=false;}}
  int end(Player p){stopped=true;return p.getActionManager().getAction()==this?-1:0;}public void stop(Player p){stopped=true;}
 }
}
