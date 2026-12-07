package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.util.*;
/** Paired original resource-dungeon doors. Landing is a verified door-adjacent policy, not an asserted retail square. */
public final class Native950DgResourceDungeons {
 private Native950DgResourceDungeons(){}
 private static final Object PENDING=new Object(),BUSY=new Object();
 public static void verify(){Native950QuestPinFile.verify("/native950/dg-resource-travel-950.properties");}
 static final class Door {
  final int id,x,y,z,type,rotation;
  Door(int id,int x,int y,int z,int type,int rotation){this.id=id;this.x=x;this.y=y;this.z=z;this.type=type;this.rotation=rotation;}
  WorldTile tile(){return new WorldTile(x,y,z);}
  boolean matches(WorldObject o){return o!=null&&o.getId()==id&&o.getX()==x&&o.getY()==y&&o.getPlane()==z&&o.getType()==type&&o.getRotation()==rotation;}
  WorldObject object(){World.getRegion(tile().getRegionId(),true);WorldObject o=World.getObjectWithId(tile(),id);return matches(o)?o:null;}
 }
 static final class Row {
  final int index;final Door outside,inside;
  Row(int index,int outRotation,int outType,int inId,int x,int y,int z,int rotation){this.index=index;Native950DungeoneeringData.ResourceDungeon d=Native950DungeoneeringData.resourceDungeons().get(index);outside=new Door(d.objectId,d.x,d.y,d.plane,outType,outRotation);inside=new Door(inId,x,y,z,10,rotation);}
  Native950DungeoneeringData.ResourceDungeon data(){return Native950DungeoneeringData.resourceDungeons().get(index);}
 }
 private static List<Row> rows;
 static synchronized List<Row> rows(){if(rows==null){List<Row> r=new ArrayList<>();
 r.add(new Row(0,0,10,52867,991,4586,0,3));
 r.add(new Row(1,2,10,52864,1040,4575,0,2));
 r.add(new Row(2,1,10,52868,1134,4590,0,3));
 r.add(new Row(3,0,10,52869,1186,4599,0,3));
 r.add(new Row(4,0,10,52862,3497,3634,0,3));
 r.add(new Row(5,3,10,52873,1256,4593,0,3));
 r.add(new Row(6,3,10,52866,1052,4522,0,3));
 r.add(new Row(7,2,10,52870,1395,4587,0,0));
 r.add(new Row(8,3,10,52865,999,4522,0,2));
 r.add(new Row(9,1,10,52876,1312,4591,0,3));
 r.add(new Row(10,1,10,52874,1238,4525,0,3));
 r.add(new Row(11,2,10,52872,1181,4516,0,3));
 r.add(new Row(12,2,10,77580,1141,4498,0,0));
 r.add(new Row(13,0,10,64291,4695,5626,3,3));
 r.add(new Row(14,3,10,52875,1296,4510,0,2));
 r.add(new Row(15,0,10,67217,1295,1285,0,1));
 r.add(new Row(16,3,11,94321,1317,4633,0,1));
 r.add(new Row(17,3,10,20416,1167,4613,0,1));
 r.add(new Row(18,0,11,94322,1373,4609,0,1));
 rows=Collections.unmodifiableList(r);}return rows;}
 static Row row(WorldObject o){for(Row r:rows())if(r.outside.matches(o)||r.inside.matches(o))return r;return null;}
 public static boolean handles(WorldObject o,int option){return option==1&&o!=null&&row(o)!=null;}
 private static boolean live(Player p){return Native950Dungeoneering.usable(p)&&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&!p.closeInterfaceLocked&&Native950Instances.of(p)==null&&!Native950Dungeoneering.interrupted(p);}
 private static boolean beside(Player p,WorldObject o){return o!=null&&Native950Mining.current(o)&&Native950Mining.inReach(p,o)&&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,p.getX(),p.getY(),p.getPlane(),p.getSize(),new ObjectStrategy(o),false)==0&&!RouteFinder.lastIsAlternative();}
 static String refusal(Player p,Row r){if(p.getSkills().getLevelForXp(Skills.DUNGEONEERING)<r.data().levelRequired)return "You need Dungeoneering level "+r.data().levelRequired+" to enter the "+r.data().name+".";
  if(r.index==5&&Native950QuestRegistry.status(p,50)==0)return "You need to start Waterfall Quest before entering this resource dungeon.";
  if((r.index==16||r.index==18)&&Native950QuestRegistry.status(p,204)!=2)return "You need to complete Plague's End before entering this resource dungeon.";return null;}
 /** Front edge follows the actual model rotation. Only its two/three adjacent front tiles are eligible. */
 static WorldTile landing(Door d){WorldObject o=d.object();if(o==null)return null;int w=(d.rotation&1)==0?o.getDefinitions().sizeX:o.getDefinitions().sizeY,h=(d.rotation&1)==0?o.getDefinitions().sizeY:o.getDefinitions().sizeX;
  int count=(d.rotation&1)==0?h:w;for(int i=0;i<count;i++){int x=d.x,y=d.y;switch(d.rotation){case 0:x--;y+=i;break;case 1:x+=i;y+=h;break;case 2:x+=w;y+=i;break;default:x+=i;y--;break;}
   WorldTile t=new WorldTile(x,y,d.z);World.getRegion(t.getRegionId(),true);if(World.isFloorFree(d.z,x,y)&&RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER,x,y,d.z,1,new ObjectStrategy(o),false)==0&&!RouteFinder.lastIsAlternative())return t;}
  return null;}
 static String enter(Player p,int index){if(index<0||index>=rows().size())return "That entrance leads nowhere.";Row r=rows().get(index);String gate=p==null?"You cannot enter right now.":refusal(p,r);if(gate!=null)return gate;return travel(p,r,r.outside.object(),true);}
 public static boolean use(Player p,WorldObject o,int option){if(!handles(o,option))return false;Row r=row(o);String reason=travel(p,r,o,r.outside.matches(o));if(reason!=null&&p!=null)p.sendMessage(reason);return true;}
 static String travel(Player p,Row r,WorldObject source,boolean inward){
  tick(p);if(!live(p)||source==null||!beside(p,source)||p.getTemporaryAttributtes().containsKey(BUSY)||p.getTemporaryAttributtes().containsKey(PENDING))return "Stand beside the resource-dungeon passage before using it.";
  if(inward){String gate=refusal(p,r);if(gate!=null)return gate;}verify();Door dest=inward?r.inside:r.outside;WorldTile target=landing(dest);if(target==null)return "The other side of this passage is blocked.";
  final WorldTile origin=new WorldTile(p);final Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue();final Native950DungeoneeringProgress progress=Native950Dungeoneering.progress(p);final Native950InventionScreens.Central central=Native950InventionScreens.central(p);
  p.getTemporaryAttributtes().put(BUSY,Boolean.TRUE);try{
   if(!p.getControlerManager().processObjectTeleport(new WorldTile(target)))return null;
   if(!current(p,r,source,inward,origin,channel,controller,progress)||p.getActionManager().getAction()!=action||p.getDialogueManager().getDialogue()!=dialogue||Native950InventionScreens.central(p)!=central)return null;
   p.stopAll();if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
   if(!current(p,r,source,inward,origin,channel,controller,progress)||p.getActionManager().getAction()!=null||p.getDialogueManager().hasDialogue()||!Native950InventionScreens.centralFree(p)||Native950InventionScreens.central(p)!=null&&Native950InventionScreens.central(p)!=central||!World.isFloorFree(target.getPlane(),target.getX(),target.getY())||dest.object()==null)return null;
   p.resetWalkSteps();p.setRouteEvent(null);Pending pending=new Pending(r,target,origin,controller,channel,progress,inward);p.getTemporaryAttributtes().put(PENDING,pending);p.setNextWorldTile(pending.target);return null;
  }finally{p.getTemporaryAttributtes().remove(BUSY);}
 }
 private static boolean current(Player p,Row r,WorldObject source,boolean inward,WorldTile origin,Object channel,Object controller,Native950DungeoneeringProgress progress){return live(p)&&origin.matches(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&Native950Dungeoneering.progress(p)==progress&&beside(p,source)&&(!inward||refusal(p,r)==null);}
 private static final class Pending{final Row row;final WorldTile target,origin;final Object controller,channel;final Native950DungeoneeringProgress progress;final boolean inward;int ticks;
 Pending(Row r,WorldTile t,WorldTile o,Object c,Object ch,Native950DungeoneeringProgress pr,boolean in){row=r;target=t;origin=o;controller=c;channel=ch;progress=pr;inward=in;}}
 static void tick(Player p){if(p==null)return;Object raw=p.getTemporaryAttributtes().get(PENDING);if(!(raw instanceof Pending))return;Pending n=(Pending)raw;
  if(!p.isActive()||p.hasFinished()||p.isDead()||p.getRealChannel()!=n.channel||p.getControlerManager().getControler()!=n.controller||Native950Dungeoneering.progress(p)!=n.progress||++n.ticks>4){p.getTemporaryAttributtes().remove(PENDING);return;}
  if(p.getNextWorldTile()!=null){if(p.getNextWorldTile()!=n.target)p.getTemporaryAttributtes().remove(PENDING);return;}
  p.getTemporaryAttributtes().remove(PENDING);if(!n.target.matches(p))return;
  if(n.inward&&n.progress.claimResourceDungeon(n.row.index)){p.getSkills().addXp(Skills.DUNGEONEERING,n.row.data().oneTimeXp);p.sendMessage("You discover the "+n.row.data().name+" and gain "+n.row.data().oneTimeXp+" Dungeoneering experience.");}
 }
}
