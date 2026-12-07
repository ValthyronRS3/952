package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import com.rs.game.player.content.Magic;
import java.util.*;
import java.util.function.BooleanSupplier;

/** Wiki Skill portal37165985 and destination template36984771; shared garden/Grace attunements. */
public final class Native950SkillPortals {
 static final int TAG=224;
 static final int[] FORMS={92241,92242,92243,92244,92245,92246,92247,92248,92249,92250,92251,92252,98306,99425,100858,109556,110588,111299,117415};
 static final String[] NAMES={"Undirected","Active crystal tree","Jadinko Lair","Lava Flow Mine","Living Rock Caverns","Brilliant wisp colony","Radiant wisp colony","Luminous wisp colony","Incandescent wisp colony","High-level Runespan","Gnome Stronghold spirit tree","Zanaris fairy ring","Puro-Puro","Prifddinas Waterfall","Invention Guild","Menaphos VIP area","Deep sea fishing hub","Overgrown idols","Anachronia Dinosaur Farm"};
 static final int[][] TILES={{0,0,0},{0,0,0},{3034,9230,0},{2179,5664,0},{3012,9831,0},{3396,3307,0},{3816,3559,0},{3319,2655,0},{2292,3055,0},{4296,6041,1},{2462,3444,0},{2411,4434,0},{2592,4319,0},{2293,3403,2},{6169,1041,0},{3186,2744,0},{2135,7106,0},{2949,2978,0},{3665,4294,0}};
 private static final Object SENT=new Object();
 private Native950SkillPortals(){}
 static boolean valid(byte[] b){return b==null||b.length==3&&b[0]==1&&b[1]>=0&&b[1]<FORMS.length&&b[2]>=0&&b[2]<FORMS.length;}
 static byte[] state(Player p){byte[] b=Native950FeatureState.stored(p).get(TAG);if(!valid(b))throw new IllegalArgumentException("Invalid skill portal attunement");return b==null?new byte[]{1,0,0}:b;}
 static int selected(Player p,int portal){return state(p)[portal+1];}
 static int mastered(Player p){int n=0;for(int s=0;s<Skills.SKILL_COUNT;s++)if(p.getSkills().getLevelForXp(s)>=99)n++;return n;}
 static boolean questCape(Player p){for(Native950QuestCatalog.Quest q:Native950QuestCatalog.all())if(!q.miniquest()&&Native950QuestRegistry.status(p,q.key)!=2)return false;return true;}
 static String garden(Player p,int portal){if(Native950QuestRegistry.status(p,204)!=2)return "Complete Plague's End to enter the Max Guild garden.";int n=mastered(p);if(portal==1&&n<15)return "The second skill portal requires level 99 in at least 15 skills.";return n>0||questCape(p)?null:"Reach level 99 in a skill, or earn a wearable quest cape, to enter the Max Guild garden.";}
 static int fee(Player p,int portal,int destination){return selected(p,portal)==0||selected(p,portal)==destination?0:Math.max(50000,100000-(mastered(p)/5)*10000);}
 static boolean level(Player p,int skill,int n){return p.getSkills().getLevelForXp(skill)>=n;}
 static String refusal(Player p,int row){
  if(row<1||row>=FORMS.length)return "Choose a destination first.";
  String quest=null;boolean levels=true;
  switch(row){
   case 1:levels=level(p,Skills.WOODCUTTING,94);break;
   case 2:levels=level(p,Skills.WOODCUTTING,83)&&(level(p,Skills.FLETCHING,83)||level(p,Skills.FIREMAKING,83));break;
   case 3:quest="King of the Dwarves";break;
   case 4:levels=level(p,Skills.MINING,73)||level(p,Skills.FISHING,85);break;
   case 5:levels=level(p,Skills.DIVINATION,75);break;
   case 6:levels=level(p,Skills.DIVINATION,85);quest="Ghosts Ahoy";break;
   case 7:levels=level(p,Skills.DIVINATION,90);break;
   case 8:levels=level(p,Skills.DIVINATION,95);break;
   case 9:levels=level(p,Skills.RUNECRAFTING,66);break;
   case 10:levels=level(p,Skills.AGILITY,85)||level(p,Skills.FARMING,68)||level(p,Skills.WOODCUTTING,90);quest="The Grand Tree";break;
   case 11:quest="A Fairy Tale III - Battle at Ork's Rift";break;
   case 12:levels=level(p,Skills.HUNTER,17);break;
   case 13:levels=level(p,Skills.AGILITY,90)&&level(p,Skills.STRENGTH,90)&&level(p,Skills.RANGE,90);quest="Plague's End";break;
   case 14:return Native950InventionTutorial.phase(p)==Native950InventionTutorial.DONE?null:"Complete the Invention tutorial first.";
   case 15:return "The Menaphos reputation unlock is not available yet.";
   case 16:levels=p.getSkills().getLevel(Skills.FISHING)>=68;break;
   case 17:levels=level(p,Skills.WOODCUTTING,81);break;
   case 18:return "The Anachronia Farmers' Market portal unlock is not available yet.";
  }
  return !levels?"You do not meet the skill requirements for "+NAMES[row]+".":Native950HousingPortals.questRefusal(p,quest);
 }
 static void tick(Player p){if(p==null||Cache.STORE==null||!Cache.isFlatReadOnly()||p.getRealChannel()==null)return;byte[] b=state(p);Object sent=p.getTemporaryAttributtes().get(SENT);if(sent instanceof byte[]&&Arrays.equals(b,(byte[])sent))return;
  Native950GraceOfTheElves.verify();p.getVarsManager().sendVarBit(25054,b[1]);p.getVarsManager().sendVarBit(25055,b[2]);p.getTemporaryAttributtes().put(SENT,b.clone());}
 static int portal(WorldObject o){return o==null?-1:o.getId()==92239?0:o.getId()==92240?1:-1;}
 static boolean location(WorldObject o){return o!=null&&o.getPlane()==1&&o.getX()>=2260&&o.getX()<=2300&&o.getY()>=3290&&o.getY()<=3345;}
 static boolean matches(WorldObject o,int clicked,Player p){int portal=portal(o);return portal>=0&&location(o)&&FORMS[selected(p,portal)]==clicked;}
 static String label(Player p,int portal,int option){int row=selected(p,portal);if(row==0)return option==1?"Tune":null;if(row==11)return option==1?"Enter":option==2?"Other Destination":option==3?"Retune":null;return option==1?"Enter":option==2?"Retune":null;}
 static boolean handles(Player p,WorldObject o,int option){int portal=portal(o);return portal>=0&&location(o)&&label(p,portal,option)!=null;}
 static boolean beside(Player p,WorldObject o){return Native950RunePouches.live(p)&&location(o)&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)&&garden(p,portal(o))==null;}
 static void object(Player p,WorldObject o,int option){int portal=portal(o);if(!handles(p,o,option))return;String why=garden(p,portal);if(why!=null){p.sendMessage(why);return;}if(!beside(p,o))return;
  String label=label(p,portal,option);if("Enter".equals(label))teleport(p,portal,()->Native950Mining.current(o)&&Native950Mining.inReach(p,o),false);else if("Other Destination".equals(label)){Native950FairyRingUi.object(p,o,null,-1,"Configure");}else choose(p,portal,()->beside(p,o),null);
 }
 static boolean fairyReady(Player p,WorldObject o){int portal=portal(o);return portal>=0&&beside(p,o)&&selected(p,portal)==11&&refusal(p,11)==null;}
 static void necklace(Player p,int slot,boolean equipped,int portal){
  if(!Native950RunePouches.live(p))return;Native950ProductionHeadwear.Anchor anchor=new Native950ProductionHeadwear.Anchor(p,slot,equipped);
  if(!anchor.current()||!Native950GraceOfTheElves.necklace(anchor.id))return;
  if(portal<0){Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu!=null)menu.openChoices("Max garden portal",Arrays.asList(new Native950ProductionMenu.Choice("Portal A: "+NAMES[selected(p,0)],()->necklace(p,slot,equipped,0)),new Native950ProductionMenu.Choice("Portal B: "+NAMES[selected(p,1)],()->necklace(p,slot,equipped,1))));return;}
  if(selected(p,portal)==0){if(portal==1){p.sendMessage("Attune your second skill portal in the Max Guild garden first.");return;}choose(p,0,anchor::current,anchor);}
  else teleport(p,portal,anchor::current,true);
 }
 static void choose(Player p,int portal,BooleanSupplier available,Native950ProductionHeadwear.Anchor anchor){
  Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return;
  final byte[] expected=state(p);List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
  for(int row=1;row<NAMES.length;row++){final int destination=row;int cost=fee(p,portal,row);choices.add(new Native950ProductionMenu.Choice(NAMES[row]+(cost>0?" - "+cost+" coins":" - free"),()->{
   if(!available.getAsBoolean()||!Arrays.equals(expected,state(p)))return;attune(p,portal,destination,available,anchor);
  }));}menu.openChoices("Choose skill portal destination",choices);
 }
 static boolean attune(Player p,int portal,int row,BooleanSupplier available,Native950ProductionHeadwear.Anchor anchor){
  if(portal<0||portal>1||!Native950RunePouches.live(p)||!available.getAsBoolean()||anchor!=null&&(portal!=0||selected(p,portal)!=0))return false;
  String why=refusal(p,row);if(why!=null){p.sendMessage(why);return false;}
  int cost=fee(p,portal,row);long money=p.getMoneyPouchValue();boolean pouch=money>=cost;
  Item[] inputs=cost==0||pouch?new Item[0]:new Item[]{new Item(995,cost)};
  Native950Containers c=Native950Skilling.containers(p);Native950Containers.EquipmentChange plan=inputs.length==0?c.prepareStateCheck():Native950RunePouchCosts.plan(p,inputs,new Item[0]);if(plan==null){p.sendMessage("You need "+cost+" coins to retune the portal.");return false;}
  Native950FeatureState before=Native950FeatureState.stored(p);byte[] next=state(p);next[portal+1]=(byte)row;
  boolean bind=anchor!=null&&anchor.id==Native950GraceOfTheElves.NEW;if(bind){Item bound=new Item(Native950GraceOfTheElves.WORN);if(anchor.worn)plan.nextEquipment[anchor.slot]=bound;else plan.nextInventory[anchor.slot]=bound;}
  List<Item> consumed=new ArrayList<>(Arrays.asList(inputs));if(bind)consumed.add(new Item(Native950GraceOfTheElves.NEW));
  if(!Native950GraceOfTheElves.commit(p,plan,before,before.with(TAG,next),consumed.toArray(new Item[0]),bind?new Item[]{new Item(Native950GraceOfTheElves.WORN)}:new Item[0],()->available.getAsBoolean()&&refusal(p,row)==null&&p.getMoneyPouchValue()==money,
   ()->{if(pouch&&cost>0)p.setMoneyPouchValue(money-cost);}))return false;
  tick(p);p.sendMessage("Your skill portal is now attuned to "+NAMES[row]+".");return true;
 }
 static boolean teleport(Player p,int portal,BooleanSupplier available,boolean item){int row=selected(p,portal);String why=refusal(p,row);if(why==null)why=Native950MagicTeleports.refusal(p);if(why!=null){p.sendMessage(why);return false;}WorldTile target=row==1?Native950CrystalTrees.arrival():new WorldTile(TILES[row][0],TILES[row][1],TILES[row][2]);World.getRegion(target.getRegionId(),true);
  if(!World.isFloorFree(target.getPlane(),target.getX(),target.getY(),1)){p.sendMessage("The portal arrival is obstructed.");return false;}p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new Journey(p,portal,row,target,available,item));}
 static final class Journey extends Action {
  final Player player;final int portal,row;final WorldTile target,origin;final BooleanSupplier available;final boolean item;final Object controller,channel;int stage;long lock;
  Journey(Player p,int portal,int row,WorldTile target,BooleanSupplier available,boolean item){player=p;this.portal=portal;this.row=row;this.target=target;this.available=available;this.item=item;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
  boolean current(){return player.isActive()&&!player.hasFinished()&&!player.isDead()&&player.getRealChannel()==channel&&player.getRealChannel().isActive()&&player.getControlerManager().getControler()==controller&&origin.matches(player)&&selected(player,portal)==row&&(row!=1||target.matches(Native950CrystalTrees.arrival()))&&refusal(player,row)==null&&available.getAsBoolean()&&(item||garden(player,portal)==null);}
  boolean allowed(Player p){return item?p.getControlerManager().processItemTeleport(target):p.getControlerManager().processObjectTeleport(target);}
  public boolean start(Player p){if(!current()||!allowed(p)||!current())return false;if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));p.lock(5);lock=p.getLockDelay();setActionDelay(p,0);return true;}
  public boolean process(Player p){return p.isActive()&&!p.hasFinished()&&!p.isDead();}
  public int processWithDelay(Player p){if(stage++==0)return 2;if(stage==2){if(!current()||p.getLockDelay()!=lock||p.getNextWorldTile()!=null||p.hasWalkSteps()||!allowed(p)||!current())return -1;p.setNextWorldTile(new WorldTile(target));p.getControlerManager().magicTeleported(item?Magic.ITEM_TELEPORT:Magic.OBJECT_TELEPORT);p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));return 1;}unlock(p);return -1;}
  public void stop(Player p){p.setNextAnimation(new Animation(-1));Native950PlayerEffects.queueClear(p);unlock(p);}void unlock(Player p){if(lock!=0&&p.getLockDelay()==lock)p.unlock();lock=0;}
 }
}
