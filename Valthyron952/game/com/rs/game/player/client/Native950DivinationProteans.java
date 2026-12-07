package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.*;

/** Protean memories are converted at their actual colony; unlike crafted proteans, the rift level is boostable. */
public final class Native950DivinationProteans {
 public static final int NORMAL=37363,UNSTABLE=56663,USE_MODE=184;
 static final double[] XP={18.2,27.5,35,50,85,135,175,225,250,270,300,320,237.5};
 private static Object verified;
 private Native950DivinationProteans(){}
 public static boolean memory(int id){return id==NORMAL||id==UNSTABLE;}
 static int display(int id,int tier){return id==UNSTABLE?56664+tier:tier==12?56757:37364+tier;}
 static int level(int tier){return tier==12?85:new int[]{1,10,20,30,40,50,60,70,80,85,90,95}[tier];}
 static double base(int id,int tier){if(id==NORMAL)return XP[tier];return tier==0?22:tier==11?353:tier==12?261.5:Math.floor(XP[tier]*11+1e-8)/10;}
 static double reward(Player p,int id,int tier){double xp=base(id,tier);if(Native950Divination.boon(p,tier))xp=Math.floor(xp*11+1e-8)/10;return xp;}
 public static synchronized void verify(){if(verified==Cache.STORE&&verified!=null)return;Native950QuestPinFile.verify("/native950/divination-proteans-950.properties");Native950Divination.verifyCacheBindings();for(int id:new int[]{NORMAL,UNSTABLE})for(int tier=0;tier<13;tier++){ItemDefinitions d=ItemDefinitions.getItemDefinitions(display(id,tier));if(d.getCSOpcode(2640,-1)!=Skills.DIVINATION+1||d.getCSOpcode(2645,-1)!=level(tier)||d.getCSOpcode(2655,-1)!=id)throw new IllegalStateException("Changed protean memory proxy "+d.id);}verified=Cache.STORE;}
 static Native950Divination.Colony colony(WorldObject o){if(!Native950Divination.isRift(o)||o.getPlane()!=0)return null;for(Native950Divination.Colony c:Native950Divination.colonies())if(o.getId()==c.riftObjectId&&o.getX()==c.riftX&&o.getY()==c.riftY)return c;return null;}
 public static boolean accepts(WorldObject o,int id){return memory(id)&&colony(o)!=null;}
 static boolean station(Player p,WorldObject o){return Native950ProteanBoosts.live(p)&&colony(o)!=null&&World.getObjectWithType(o,o.getType())==o&&Native950Mining.inReach(p,o);}
 static final class Anchor {
  final Player p;final WorldObject rift;final int slot,id,tier;final Item selected,copy;final Object controller;final io.netty.channel.Channel channel;final WorldTile tile;
  Anchor(Player p,WorldObject rift,int slot){this.p=p;this.rift=rift;this.slot=slot;selected=p.getInventory().getItem(slot);copy=Native950ItemState.copy(selected);id=selected.getId();tier=colony(rift).tier.ordinal();controller=p.getControlerManager().getControler();channel=p.getRealChannel();tile=new WorldTile(p);}
  boolean context(){return station(p,rift)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel()&&tile.matches(p);}
  boolean same(){return context()&&p.getInventory().getItem(slot)==selected&&Native950ItemState.same(selected,copy);}
 }
 static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o,int slot){if(!station(p,o)||slot<0||slot>=28)return Collections.emptyList();Item item=p.getInventory().getItem(slot);if(item==null||!memory(item.getId())||!Native950ItemState.capture(item).isEmpty())return Collections.emptyList();verify();Anchor a=new Anchor(p,o,slot);int display=display(a.id,a.tier);String name=Native950Production.name(display);Native950Production.Recipe r=new Native950Production.Recipe(name,Skills.DIVINATION,level(a.tier),0,21234,7,new Item[]{new Item(a.id)},new Item[0]);return Collections.singletonList(new Native950ProductionMenu.Choice(name,r,display,()->Native950ProteanBoosts.batchLimit(p),count->{if(a.same())p.getActionManager().setAction(new Training(a,count));}));}
 public static boolean open(Player p,WorldObject o,int slot,int id){if(!memory(id))return false;if(!station(p,o)||slot<0||slot>=28)return true;Item i=p.getInventory().getItem(slot);if(i==null||i.getId()!=id)return true;p.getInterfaceManager().getNative950ProductionMenu().openChoices("Convert protean memories",choices(p,o,slot));return true;}
 public static boolean request(Player p,WorldObject o){if(!station(p,o))return false;List<Native950ProductionMenu.Choice> choices=new ArrayList<>();final WorldTile tile=new WorldTile(p);final Object controller=p.getControlerManager().getControler();for(final int id:new int[]{NORMAL,UNSTABLE})if(p.getInventory().items.getNumberOf(id)>0)choices.add(new Native950ProductionMenu.Choice("Convert "+Native950Production.name(id).toLowerCase(Locale.ROOT),()->{if(tile.matches(p)&&controller==p.getControlerManager().getControler())open(p,o,p.getInventory().items.lookupSlot(id),id);}));if(choices.isEmpty())return false;choices.add(new Native950ProductionMenu.Choice("Convert ordinary memories",()->{if(tile.matches(p)&&controller==p.getControlerManager().getControler())Native950Divination.startConvert(p,o,1);}));p.getInterfaceManager().getNative950ProductionMenu().openChoices("Energy rift",choices);return true;}
 public static boolean handles(int id,String option){return memory(id)&&"Information".equalsIgnoreCase(option);}
 public static void information(Player p){p.sendMessage("Use protean memories on an energy rift to gain Divination experience. The rift determines the level requirement and experience; its boon adds 10% experience. Up to 60 memories can be converted per batch, or 120 with a protean prolonger.");}
 static final class Training extends Action {
  final Anchor a;int left;boolean busy;
  Training(Anchor a,int n){this.a=a;left=n;}
  public boolean start(Player p){if(left<1||left>Native950ProteanBoosts.batchLimit(p)||!a.same()||!process(p))return false;animate(p);setActionDelay(p,Native950ProteanBoosts.delay(p,7)-1);return true;}
  public boolean process(Player p){Item i=p.getInventory().getItem(a.slot);return left>0&&a.context()&&p.getSkills().getLevel(Skills.DIVINATION)>=level(a.tier)&&i!=null&&i.getId()==a.id&&i.getAmount()>0&&Native950ItemState.capture(i).isEmpty();}
  public int processWithDelay(Player p){if(busy||!process(p))return -1;busy=true;try{Item selected=p.getInventory().getItem(a.slot),copy=Native950ItemState.copy(selected);Native950Containers.EquipmentChange plan=Native950Skilling.containers(p).prepareItemExchange(new int[]{a.slot},new int[]{a.id},new int[]{1},new Item[0]);if(!p.getControlerManager().canDeleteInventoryItem(a.id,1)||!process(p)||p.getInventory().getItem(a.slot)!=selected||!Native950ItemState.same(selected,copy)||plan.commit().moved==0)return -1;double xp=reward(p,a.id,a.tier);if(Native950DivinationBoosts.overflow(p))xp*=1.05;p.getSkills().addXp(Skills.DIVINATION,Native950DivinationBoosts.experience(p,xp));
   // Memory strands are explicitly eligible; proteans give no physical proxy, energy, urn fill or skilling pet roll.
   // Divine Conversion does not alter this action or consume the remainder of the stack.
   if(--left<1)return -1;animate(p);return Native950ProteanBoosts.delay(p,7)-1;}finally{busy=false;}}
  void animate(Player p){p.faceObject(a.rift);p.setNextAnimation(new Animation(21234));p.setNextGraphics(new Graphics(4240));}
  public void stop(Player p){p.setNextAnimation(new Animation(-1));setActionDelay(p,0);}
 }
}
