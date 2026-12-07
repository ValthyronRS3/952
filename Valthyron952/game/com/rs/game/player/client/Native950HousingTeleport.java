package com.rs.game.player.client;

import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;
import com.rs.game.player.actions.Action;import com.rs.game.player.content.Magic;import com.rs.utils.Utils;
import java.util.*;

/** Current House Teleport: normal paid spell until Construction50 + tutorial, then free on all books.
 * Scene, controller and rune custody are prepared before the three-tick departure. Combat is allowed;
 * teleblock, ordinary movement locks and Wilderness level20 still prohibit the spell. */
public final class Native950HousingTeleport {
    public static final int PAID=14760,FREE=53305;
    /** Outside the reworked Rimmington portal (loc139151 at2937,3221; the old2954,3225 was the pre-rework portal). */
    public static final WorldTile PORTAL=new WorldTile(2939,3223,0);
    private Native950HousingTeleport(){}
    public static boolean handles(int struct){return struct==PAID||struct==FREE;}
    public static boolean free(Player p){return p!=null&&p.getSkills().getLevelForXp(Skills.CONSTRUCTION)>=50&&Native950HousingState.get(p).tutorialStage>=Native950HousingTutorial.COMPLETE;}
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
    private static String refusal(Player p,int struct,boolean casting){
        if(!live(p)||!handles(struct))return "You cannot cast House Teleport right now.";
        if(!Native950HousingState.get(p).owned)return "You need your own house before casting House Teleport.";
        if(p.getTeleBlockDelay()>Utils.currentTimeMillis())return "A teleblock prevents you from teleporting.";
        if(Native950Wilderness.contains(p)&&(p.getY()-3520)/8+1>20)return "You cannot use House Teleport above level20 Wilderness.";
        if(p.isNative950ForceMovementActive()||p.getNextForceMovement()!=null||p.getNextWorldTile()!=null||Boolean.TRUE.equals(p.getTemporaryAttributtes().get("teleporting"))||!casting&&(p.isLocked()||p.hasTeleported()))return "Finish your current movement before teleporting.";
        if(struct==FREE&&!free(p))return "Free House Teleport requires50 Construction and There's No Place Like Home...";
        if(!free(p)){
            if(p.getCombatDefinitions().getSpellBook()!=0)return "The rune version of House Teleport requires the normal spellbook.";
            Native950Magic.Spell spell=Native950Magic.spell(PAID);String reason=Native950Magic.costRefusal(p,spell);if(reason!=null)return reason;
        }
        String boss=Native950BossHooks.teleportRefusal(p,null);if(boss!=null)return boss; // BOSSES C0 H31
        return null;
    }
    public static boolean start(Player p,int struct){
        String reason=refusal(p,struct,false);if(reason!=null){if(p!=null)p.sendMessage(reason);return false;}
        Native950Magic.verifyCacheBindings();Native950Magic.Spell paid=Native950Magic.spell(PAID);
        if(paid==null||paid.level!=40||paid.rune(556)!=1||paid.rune(557)!=1||paid.rune(563)!=1||paid.castExperience()!=30.0)throw new IllegalStateException("House Teleport binding changed");
        try{
            Native950Instances.validateReturnTile(Native950HousingPortals.defaultOutside(p));
            Plan plan=new Plan(p);p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new Journey(struct,plan));
        }catch(Exception invalid){System.err.println("[Housing] Teleport preflight refused: "+invalid.getMessage());p.sendMessage("Your house could not be prepared safely. No runes were used.");return false;}
    }
    static final class Plan {
        final Native950HousingScene.Prepared house;final Native950Homesteads.EntryPlan estate;final WorldTile destination;
        final Native950HousingState before;final Native950Instances.Instance prior;final Object priorRegion;final boolean exterior;
        Plan(Player p)throws java.io.IOException{this(p,0);}
        /** mode 0: the saved Arrival preference; 1: inside; 2: outside the portal (tablet Inside/Outside ops). */
        Plan(Player p,int mode)throws java.io.IOException{
            before=Native950HousingState.get(p);prior=Native950Instances.of(p);priorRegion=prior==null?null:prior.region();
            // Native Gameplay > Construction enum14572: House0, Portal1 (varbit1552).
            exterior=mode==2||mode==0&&before.counter("teleport_portal")==1;
            if(exterior){house=null;estate=null;destination=Native950HousingPortals.defaultOutside(p);}
            else if(Native950Homesteads.activeMember(p)){estate=Native950Homesteads.prepareEnter(p,false);house=null;destination=estate.destination();}
            else{house=Native950HousingScene.prepare(p,before);estate=null;destination=house.entryTile();}
        }
        void validate(Player p){
            if(Native950HousingState.get(p).revision!=before.revision||Native950Instances.of(p)!=prior||prior!=null&&prior.region()!=priorRegion)
                throw new IllegalStateException("House changed during teleport");
            if(exterior)Native950Instances.validateReturnTile(destination);else if(estate!=null)estate.validate(p);else house.validate(p);
        }
        void install(Player p){
            Native950Housing.clearBuildMode(p);
            if(exterior){
                Native950HousingUi.close(p);p.setNextWorldTile(destination);
                // The same membership cleanup as a disconnect respects this pending exterior
                // destination and evacuates private-house guests before releasing their scene.
                if(prior!=null)Native950Instances.onLogout(p);
                return;
            }
            Native950Instances.Instance i=estate!=null?Native950Homesteads.installEntry(p,estate):Native950HousingScene.install(p,house);
            i.setReturnTile(p,Native950HousingPortals.defaultOutside(p));Native950HousingUi.enter(p,p,false);p.sendMessage("Welcome home!");
        }
    }
    /** Teleport to house tablet (item8013, ops Break / Inside / Outside; wiki Teleport to house): any Magic level, no runes,
     * no XP; the tablet is consumed when the teleport lands. Teleblock and Wilderness above level20 still prevent it. */
    public static final int TABLET=8013;
    public static boolean handlesTablet(int id,String option){return id==TABLET&&("Break".equalsIgnoreCase(option)||"Inside".equalsIgnoreCase(option)||"Outside".equalsIgnoreCase(option));}
    public static boolean tablet(Player p,int slot,String option){
        if(!live(p)||p.getInventory().getItem(slot)==null||p.getInventory().getItem(slot).getId()!=TABLET)return false;
        Native950HousingState s=Native950HousingState.get(p);
        String reason=!s.owned?"You need your own house before you can use this tablet.":p.getTeleBlockDelay()>Utils.currentTimeMillis()?"A teleblock prevents you from teleporting."
            :Native950Wilderness.contains(p)&&(p.getY()-3520)/8+1>20?"You cannot teleport above level20 Wilderness.":p.isLocked()||p.hasTeleported()||p.getNextWorldTile()!=null?"Finish your current movement before teleporting.":Native950BossHooks.teleportRefusal(p,null);
        if(reason!=null){p.sendMessage(reason);return false;}
        int mode="Inside".equalsIgnoreCase(option)?1:"Outside".equalsIgnoreCase(option)?2:0;
        try{Plan plan=new Plan(p,mode);p.resetWalkSteps();p.setRouteEvent(null);return p.getActionManager().setAction(new TabletJourney(slot,plan));}
        catch(Exception invalid){System.err.println("[Housing] Tablet preflight refused: "+invalid.getMessage());p.sendMessage("Your house could not be prepared safely. The tablet was not used.");return false;}
    }
    static final class TabletJourney extends Action {
        final int slot;final Plan plan;int stage;long ownedLock;Object channel,controller;WorldTile origin;
        TabletJourney(int slot,Plan plan){this.slot=slot;this.plan=plan;}
        private boolean same(Player p){return live(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&origin.matches(p)&&p.getNextWorldTile()==null;}
        @Override public boolean start(Player p){
            channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);
            if(!p.getControlerManager().processMagicTeleport(plan.destination)||!same(p))return false;
            try{plan.validate(p);}catch(IllegalStateException changed){return false;}
            if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS+2);ownedLock=p.getLockDelay();setActionDelay(p,0);return true;
        }
        @Override public boolean process(Player p){return live(p);}
        @Override public int processWithDelay(Player p){
            if(stage++==0)return Native950MagicTeleports.DEPARTURE_TICKS-1;
            if(stage==2){
                if(!same(p)||p.getLockDelay()!=ownedLock||!p.getControlerManager().processMagicTeleport(plan.destination))return -1;
                try{plan.validate(p);}catch(IllegalArgumentException|IllegalStateException changed){p.sendMessage("Your house changed. The tablet was not used.");return -1;}
                if(!Native950Skilling.exchangeSlot(p,slot,TABLET,1,new Item[0])){p.sendMessage("The tablet is no longer in your backpack.");return -1;}
                plan.install(p);p.getInventory().refresh();p.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);
                p.setNextFaceWorldTile(plan.destination.transform(0,-1,0));p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));return 1;
            }
            if(ownedLock!=0&&p.getLockDelay()==ownedLock)p.unlock();return -1;
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));Native950PlayerEffects.queueClear(p);if(ownedLock!=0&&p.getLockDelay()==ownedLock)p.unlock();ownedLock=0;}
    }
    private static boolean sameBill(Item[] a,Item[] b){if(a==null||b==null||a.length!=b.length)return false;for(int i=0;i<a.length;i++)if(a[i].getId()!=b[i].getId()||a[i].getAmount()!=b[i].getAmount())return false;return true;}
    static final class Journey extends Action {
        final int struct;final Plan plan;int stage;long ownedLock;
        Object channel,controller;WorldTile origin;
        Journey(int struct,Plan plan){this.struct=struct;this.plan=plan;}
        @Override public boolean start(Player p){
            if(refusal(p,struct,false)!=null)return false;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);
            if(!p.getControlerManager().processMagicTeleport(plan.destination)||!same(p))return false;
            try{plan.validate(p);}catch(IllegalStateException changed){return false;}
            if(p.getNative950Combat()!=null)p.getNative950Combat().stop(p);
            p.setNextAnimation(new Animation(Native950MagicTeleports.RISE_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.RISE_GRAPHIC));
            p.lock(Native950MagicTeleports.DEPARTURE_TICKS+2);ownedLock=p.getLockDelay();setActionDelay(p,0);return true;
        }
        private boolean same(Player p){return live(p)&&p.getRealChannel()==channel&&p.getControlerManager().getControler()==controller&&origin.matches(p)&&p.getNextWorldTile()==null;}
        @Override public boolean process(Player p){return live(p);}
        @Override public int processWithDelay(Player p){
            if(stage++==0)return Native950MagicTeleports.DEPARTURE_TICKS-1;
            if(stage==2){
                String reason=refusal(p,struct,true);if(reason!=null||!same(p)||p.getLockDelay()!=ownedLock){if(reason!=null)p.sendMessage(reason);return -1;}
                boolean free=free(p);Item[] runes=free?new Item[0]:Native950Magic.cost(p,Native950Magic.spell(PAID));
                if(runes==null)return fail(p);
                Native950Containers containers=Native950Skilling.containers(p);if(containers==null||!containers.ownsInventory(p))return fail(p);
                Native950Containers.EquipmentChange payment=Native950Housing.inventoryPlan(p,containers,Arrays.asList(runes),new Item[0]);if(payment==null||payment.result.moved==0)return fail(p);
                if(!p.getControlerManager().processMagicTeleport(plan.destination))return -1;
                for(Item rune:runes)if(!p.getControlerManager().canDeleteInventoryItem(rune.getId(),rune.getAmount()))return -1;
                if(!same(p)||refusal(p,struct,true)!=null||Native950Skilling.containers(p)!=containers||free!=free(p)||!sameBill(runes,free?new Item[0]:Native950Magic.cost(p,Native950Magic.spell(PAID)))||p.getLockDelay()!=ownedLock)return fail(p);
                try{plan.validate(p);Native950Instances.validateReturnTile(PORTAL);}catch(IllegalArgumentException|IllegalStateException changed){return fail(p);}
                if(payment.commit().moved==0)return fail(p);
                plan.install(p);p.getInventory().refresh();p.getControlerManager().magicTeleported(Magic.MAGIC_TELEPORT);
                p.setNextFaceWorldTile(plan.destination.transform(0,-1,0));p.setNextAnimation(new Animation(Native950MagicTeleports.LAND_ANIMATION));p.setNextGraphics(new Graphics(Native950MagicTeleports.LAND_GRAPHIC));
                if(!free)p.getSkills().addXp(Skills.MAGIC,30.0);return 1;
            }
            unlock(p);return -1;
        }
        private int fail(Player p){p.sendMessage("Your house or teleport requirements changed. No runes were used.");return -1;}
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));Native950PlayerEffects.queueClear(p);unlock(p);}
        private void unlock(Player p){if(ownedLock!=0&&p.getLockDelay()==ownedLock)p.unlock();ownedLock=0;}
    }
}
