package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import io.netty.channel.Channel;
import java.util.*;

/** Wiki36653327: a real Superheat in the public mage enclave; no invented dialogue prerequisite. */
final class Native950GlacorSuperheat {
    static final int TASK=3082,BARRIER=121284;
    static boolean handles(WorldObject o,int option){return o!=null&&option==1&&o.getId()==BARRIER&&o.getX()==1756&&o.getY()==1120&&o.getPlane()==0&&o.getType()==10&&o.getRotation()==0;}
    static WorldTile approach(Player p,WorldObject o){return handles(o,1)&&p!=null&&p.getPlane()==0?new WorldTile(Math.max(1756,Math.min(1762,p.getX())),p.getY()>1120?1121:1119,0):null;}
    static void cross(Player p,WorldObject o){if(!handles(o,1)||!Native950QuestExchange.ready(p)||Native950Instances.of(p)!=null||!Native950Mining.current(o)||p.getPlane()!=0||p.getX()<1756||p.getX()>1762||Math.abs(p.getY()-1120)!=1)return;verify();WorldTile to=new WorldTile(p.getX(),p.getY()>1120?1119:1121,0);if(!Native950BossAreas.floorFree(to,1))return;WorldObject barrier=World.getObjectWithType(o,o.getType());WorldTile from=new WorldTile(p);Channel channel=p.getRealChannel();Object controller=p.getControlerManager().getControler();p.stopAll(false);if(!Native950QuestExchange.ready(p)||Native950Instances.of(p)!=null||!Native950Mining.current(o)||World.getObjectWithType(o,o.getType())!=barrier||!from.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler())return;p.setNextWorldTile(to);}
    static boolean inside(Player p){return p!=null&&p.getPlane()==0&&Native950Instances.of(p)==null&&p.getX()>=1749&&p.getX()<=1769&&p.getY()>=1100&&p.getY()<=1119;}
    static void verify(){Native950QuestPinFile.verify("/native950/bosses/arch-glacor/superheat-pins.properties");ObjectDefinitions d=ObjectDefinitions.getObjectDefinitions(BARRIER);Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(TASK).completion.get(0);if(!"Barrier".equals(d.name)||d.sizeX!=7||d.sizeY!=1||!"Pass through".equals(d.options[0])||c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids[0]!=50353||c.target!=1)throw new IllegalStateException("Glacor Superheat cache drift");}
    static Receipt capture(Player p,Action action,Native950Production.Recipe recipe){if(!inside(p)||!Native950QuestExchange.ready(p)||p.getActionManager().getAction()!=action||Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).getOrDefault(TASK<<16,0)>0)return null;Item[] output=recipe.produced();if(output.length!=1||output[0].getAmount()!=1)return null;boolean bar=false;for(Native950Production.Recipe smelt:Native950Smelting.recipes()){Item[] produced=smelt.produced();if(produced.length==1&&produced[0].getId()==output[0].getId())bar=true;}if(!bar)return null;verify();return new Receipt(p,action);}
    static final class Receipt {
        final Player p;final Action action;final Channel channel;final Object controller;final WorldTile at;boolean used;
        Receipt(Player p,Action action){this.p=p;this.action=action;channel=p.getRealChannel();controller=p.getControlerManager().getControler();at=new WorldTile(p);}
        void completed(){if(used)return;used=true;if(!inside(p)||!Native950QuestExchange.ready(p)||p.getActionManager().getAction()!=action||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!at.matches(p))return;try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> journal=Native950AchievementEvents.decode(before.get(301));journal.put(TASK<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(journal));if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;next.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your Superheat succeeded, but your achievement progress could not fit in saved storage. Try again after freeing saved storage.");}}
    }
    private Native950GlacorSuperheat(){}
}
