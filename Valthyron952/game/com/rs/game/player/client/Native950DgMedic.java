package com.rs.game.player.client;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.Foods;
import com.rs.game.player.content.RouteEvent;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.utils.Utils;
import java.util.IdentityHashMap;
import java.util.Map;

/** Native backpack food on an actual party member. Food identity is held through the approach.
 * The ten ordinary cooked dungeon fish use their existing verified LP table. Other dungeon
 * food families remain outside this adapter until their native food definitions are implemented.
 */
final class Native950DgMedic {
    private Native950DgMedic() { }
    private static final Object PENDING=new Object();
    private static final Map<Player,Claim> BUSY=new IdentityHashMap<>();
    static void cancel(Player p){Object old=p.getTemporaryAttributtes().remove(PENDING);if(old instanceof Claim){Claim c=(Claim)old;if(p.getRouteEvent()==c.route)p.setRouteEvent(null);}}
    static boolean handle(Player p,Native950Actions.ItemOnPlayerAction a,Runnable cancel){
        if(a.sourceInterfaceId()!=1473||a.sourceComponentId()!=5||!Native950DaemonheimResources.isFood(a.sourceItemId()))return false;
        Player target=World.getPlayers().get(a.index());
        if(BUSY.containsKey(p)||target!=null&&BUSY.containsKey(target))return true;
        Claim claim=new Claim(p,target,a.sourceSlot(),a.sourceItemId());
        if(!claim.current()){p.sendMessage("You can only share this food with a nearby member of your active dungeon party.");return true;}
        Native950SkillingfixPins.verifyCacheBindings();
        cancel.run();
        if(!claim.current()||p.getActionManager().getAction()!=null||!claim.origin.matches(p))return true;
        claim.started=true;
        p.setRouteEvent(null);p.resetWalkSteps();p.getTemporaryAttributtes().put(PENDING,claim);
        claim.route=new RouteEvent(target,claim::receive){int ticks;
            @Override public boolean processEvent(Player moving){
                if(++ticks>100||moving.getTemporaryAttributtes().get(PENDING)!=claim||!claim.current()){Native950DgMedic.cancel(moving);return true;}
                boolean done=super.processEvent(moving);if(done&&moving.getTemporaryAttributtes().get(PENDING)==claim)Native950DgMedic.cancel(moving);return done;
            }};
        p.setRouteEvent(claim.route);return true;
    }
    static Object area(Player p,Native950Dungeoneering.Run run){
        if(p==null||run==null||run.generated==null||run.generated.ended)return null;
        if(run.generated.contains(p))return run.generated;
        Native950DgBossEncounter e=Native950BDungeoneeringFloorBosses.of(p);
        return e!=null&&e.run.generated==run.generated&&Native950BDungeoneeringFloorBosses.owns(p)&&e.battle.arena().contains(p)?e:null;
    }
    static boolean live(Player p,Object channel,Object controller,Native950Dungeoneering.Run run,Native950DgFloor floor,Object area){
        return p!=null&&Native950Dungeoneering.usable(p)&&channel!=null&&p.getRealChannel()==channel&&p.getRealChannel().isActive()
                &&World.getPlayers().get(p.getIndex())==p&&p.getControlerManager().getControler()==controller
                &&run!=null&&Native950Dungeoneering.run(p)==run&&run.generated==floor&&floor!=null&&!floor.ended&&area!=null&&area(p,run)==area
                &&floor.members.contains(p)&&p.getNextWorldTile()==null&&!p.hasTeleported()&&p.getNextForceMovement()==null;
    }
    static final class Claim {
        final Player giver,target;final int slot,id;final Item food;final Object channel,targetChannel,controller,targetController;
        final Native950Dungeoneering.Run run,targetRun;final Native950DgFloor floor;final Native950DgParty party;final Object area;
        final Native950Containers containers;final Native950DgSkillerEffects.Claim benefit;final WorldTile origin;boolean started;RouteEvent route;
        Claim(Player p,Player target,int slot,int id){
            giver=p;origin=new WorldTile(p);this.target=target;this.slot=slot;this.id=id;food=slot<0||slot>=28?null:p.getInventory().getItem(slot);
            channel=p.getRealChannel();controller=p.getControlerManager().getControler();targetChannel=target==null?null:target.getRealChannel();targetController=target==null?null:target.getControlerManager().getControler();
            run=Native950Dungeoneering.run(p);targetRun=target==null?null:Native950Dungeoneering.run(target);floor=run==null?null:run.generated;party=Native950DgParty.of(p);area=area(p,run);
            containers=Native950Skilling.containers(p);benefit=new Native950DgSkillerEffects.Claim(p,Native950DgRing.MEDIC,false);
        }
        boolean current(){return target!=giver&&live(giver,channel,controller,run,floor,area)&&live(target,targetChannel,targetController,targetRun,floor,area)
                &&party!=null&&Native950DgParty.of(giver)==party&&Native950DgParty.of(target)==party&&giver.withinDistance(target,16)
                &&containers!=null&&Native950Skilling.containers(giver)==containers&&containers.ownsInventory(giver)
                &&(!started||giver.getActionManager().getAction()==null)&&!giver.getDialogueManager().hasDialogue()
                &&food!=null&&giver.getInventory().getItem(slot)==food&&food.getId()==id&&food.getAmount()==1&&Native950QuestExchange.ordinary(food)&&benefit.current();}
        boolean near(){return RouteFinder.findRoute(0,giver.getX(),giver.getY(),giver.getPlane(),1,new EntityStrategy(target),false)==0&&!RouteFinder.lastIsAlternative();}
        void receive(){
            if(giver.getTemporaryAttributtes().get(PENDING)!=this||!current()||!near()||BUSY.containsKey(giver)||BUSY.containsKey(target))return;
            int hp=target.getHitpoints(),max=target.getMaxHitpoints();long delay=target.getFoodDelay();
            if(hp>=max){giver.sendMessage("As tasty as a "+food.getName().toLowerCase()+" is, "+target.getDisplayName()+" already has full life points");return;}
            if(delay>Utils.currentTimeMillis()){giver.sendMessage("They need to wait a moment before eating again.");return;}
            WorldTile here=new WorldTile(giver),there=new WorldTile(target);Object action=giver.getActionManager().getAction(),targetAction=target.getActionManager().getAction();
            Native950Containers.EquipmentChange plan;
            try{plan=containers.prepareItemExchange(new int[]{slot},new int[]{id},new int[]{1},new Item[0]);}catch(IllegalArgumentException|IllegalStateException bad){return;}
            if(plan==null||plan.result.moved==0)return;
            BUSY.put(giver,this);BUSY.put(target,this);
            try{
                Foods.Food type=Foods.Food.forId(id);
                if(type==null||!giver.getControlerManager().processItemOnPlayer(target,id)||!target.getControlerManager().canEat(type)||!giver.getControlerManager().canDeleteInventoryItem(id,1))return;
                if(!current()||giver.getTemporaryAttributtes().get(PENDING)!=this||!here.matches(giver)||!there.matches(target)||!near()
                        ||target.getHitpoints()!=hp||target.getMaxHitpoints()!=max||target.getFoodDelay()!=delay||target.getFoodDelay()>Utils.currentTimeMillis()
                        ||giver.getActionManager().getAction()!=action||target.getActionManager().getAction()!=targetAction)return;
                try{if(plan.commit().moved==0)return;}catch(IllegalArgumentException|IllegalStateException bad){return;}
                int heal=(int)((long)Native950DaemonheimResources.FOOD_HEAL_LP[(id-18159)/2]*(100+benefit.percent)/1000);
                target.heal(heal,0);target.refreshHitPoints();target.addFoodDelay(1800);target.getActionManager().setActionDelay(4);
                // Native combat ownership is independent of unrelated skilling actions.
                if(giver.getNative950Combat()!=null)giver.getNative950Combat().cancelAttack(giver);
                if(target.getNative950Combat()!=null)target.getNative950Combat().cancelAttack(target);
                giver.resetWalkSteps();target.resetWalkSteps();cancel(target);target.setRouteEvent(null);
                target.setNextAnimationForce(new Animation(target.isUnderCombat()?18002:18001));
                target.sendMessage(giver.getDisplayName()+" gives you a "+food.getName().toLowerCase()+", which you eat.");
                giver.sendMessage("You give "+target.getDisplayName()+" a "+food.getName().toLowerCase()+".");
            }finally{if(BUSY.get(giver)==this)BUSY.remove(giver);if(BUSY.get(target)==this)BUSY.remove(target);}
        }
    }
}
