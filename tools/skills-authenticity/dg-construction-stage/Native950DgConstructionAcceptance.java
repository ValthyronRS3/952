package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import java.util.*;

/** Encrypted native995 controls, generated room assets, real item receipts and shared altar allowance. */
public final class Native950DgConstructionAcceptance {
    static int checks;
    static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}
    public static void main(String[] args){System.setProperty("dg.only","construction");Native950DgPass2Acceptance.main(args);}
    static void tick(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
    static Native950DgConstruction.Facility facility(Player p){return Native950DgConstruction.facility(Native950DgFloor.of(p));}
    static void ready(Native950BossSeamAcceptance.Client a){Player p=a.player;p.getActionManager().forceStop();p.getControlerManager().removeControlerWithoutCheck();p.getDialogueManager().finishDialogue();Native950InventionScreens.closeAll(p);p.getSkills().set(Skills.CONSTRUCTION,99);p.getSkills().set(Skills.FIREMAKING,99);Native950KingBlackDragonAcceptance.level(p,Skills.DIVINATION,99);a.clearInventory();tick(p,1);}
    static void material(Native950BossSeamAcceptance.Client a,int kind){for(int id:Native950DgConstruction.MATERIAL[kind])a.give(id,5);tick(a.player,1);}
    static void open(Native950BossSeamAcceptance.Client a){WorldObject object=facility(a.player).current();Native950DgTasksAcceptance.approach(a,object);int mark=a.frames.size();a.object(object,5,object.getId());tick(a.player,2);check(Native950InventionScreens.isOpen(a.player,995),"Actual Replace opens995 on "+object.getId());check(Native950DgPass2Acceptance.sent(a,mark,com.rs.network.protocol.modern950.Native950Packets.openSub(1477,736,995,false)),"Encrypted native frame mounts original995");check(a.player.getDialogueManager().getDialogue()==null,"Construction uses native cards without skill dialogue");}
    static void select(Native950BossSeamAcceptance.Client a,int kind){a.button(995,Native950DgConstruction.BUTTON[kind],1,-1,-1);tick(a.player,2);}
    static void build(Native950BossSeamAcceptance.Client a,int kind){Player p=a.player;ready(a);material(a,kind);WorldObject old=facility(p).current();double xp=p.getSkills().getXp(Skills.CONSTRUCTION);open(a);select(a,kind);Native950DgConstruction.Facility r=facility(p);
        check(r.kind==kind&&r.current()!=old&&r.current().getId()==Native950DgConstruction.IDS[kind][r.floor.theme],"Build real themed facility "+kind+" theme "+r.floor.theme+" actual="+r.kind+" action="+p.getActionManager().getAction()+" UI="+Native950InventionScreens.isOpen(p,995));
        for(int id:Native950DgConstruction.MATERIAL[kind])check(a.amount(id)==0,"Exact five material consumed "+id);
        check(Math.abs(p.getSkills().getXp(Skills.CONSTRUCTION)-xp-Native950DgConstruction.XP[kind])<0.01,"Published Construction XP "+kind);
        check(!Native950InventionScreens.isOpen(p,995),"Successful card closes native screen");}
    static void run(Native950World w,Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b){Player p=a.player;
        Native950DgConstruction.verify();for(int floor:new int[]{1,12,18,36,48}){
            for(int n=1;n<floor;n++)Native950Dungeoneering.progress(p).complete(n,120);
            Native950DgPass2Acceptance.startHigh(a,floor,440L+floor);Native950DgFloor f=Native950DgFloor.of(p);check(f!=null,"Generated real floor "+floor);
            Native950DgConstruction.Facility r=facility(p);WorldObject portal=r.portal;check(portal.getId()==Native950DgConstruction.IDS[0][f.theme],"Authored portal matches theme");
            build(a,1);check(Native950DgFarming.current(f)==r.current(),"Built Farming patch registered to exact shared scenery");
            WorldObject empty=r.current();a.give(17823,1);tick(p,1);Native950DgTasksAcceptance.approach(a,empty);a.itemOnObject(17823,empty);tick(p,3);
            check(a.amount(17823)==0&&r.current()!=empty,"Actual995-built patch accepts a seed and morphs");tick(p,100);WorldObject ripe=r.current();check("Harvest".equals(ripe.getDefinitions().options[1]),"Constructed patch reaches authored ripe stage");
            Native950DgTasksAcceptance.approach(a,ripe);a.object(ripe,2,ripe.getId());tick(p,18);check(a.amount(17817)==5&&r.current().getId()==Native950DgConstruction.IDS[1][f.theme],"Five real potatoes harvested from actual constructed patch");
            build(a,2);check(Native950DgFarming.current(f)==null,"Replacing patch unregisters crops");
            for(int tier=0;tier<10;tier++){ready(a);WorldObject range=r.current();a.give(17682+2*tier,1);tick(p,1);Native950DgTasksAcceptance.approach(a,range);a.itemOnObject(17682+2*tier,range);tick(p,3);
                check(r.fuel==tier&&r.life==0&&a.amount(17682+2*tier)==0&&r.current().getId()==Native950DgConstruction.IDS[2][f.theme]+1+tier,"Exact branches fill authored range tier "+tier);
                WorldObject loaded=r.current();Native950DgTasksAcceptance.approach(a,loaded);double xp=p.getSkills().getXp(Skills.FIREMAKING);a.object(loaded,1,loaded.getId());tick(p,2);
                check(r.life>0&&r.current().getId()==Native950DgConstruction.IDS[2][f.theme]+11+tier,"Authored Light morph tier "+tier);
                check(Math.abs(p.getSkills().getXp(Skills.FIREMAKING)-xp-Native950DgConstruction.FIRE_XP[tier])<0.01,"Wiki Firemaking XP "+tier);
                int remaining=r.life;for(int i=1;i<remaining;i++)Native950DgConstruction.tick(f);check(r.life==1,"Range remains lit until last retained fuel tick");Native950DgConstruction.tick(f);check(r.life==0&&r.fuel<0&&r.current().getId()==Native950DgConstruction.IDS[2][f.theme],"Fuel exhaustion restores actual empty range");
            }
            Native950DgTasksAcceptance.clearTasks(p);build(a,3);check(Native950DgTasks.progress(p,588)==1,"Building alone earns only first Prayer Opportunity step");
            prayer(a,r);build(a,0);check(r.current().matches(portal)&&r.current().getRotation()==portal.getRotation(),"Restored portal uses original exact anchor/rotation");
            Native950DgTasksAcceptance.leave(a);check(!Native950DgConstruction.FACILITIES.containsKey(f),"Floor retirement clears facility custody");
        }
        guards(a);pools(a,b);check(Native950BossHooks.failures().isEmpty(),"No isolated native module failures");System.out.println("PASS Native950DgConstructionAcceptance: "+checks+" checks");
    }
    static void prayer(Native950BossSeamAcceptance.Client a,Native950DgConstruction.Facility r){Player p=a.player;WorldObject altar=r.current();Native950DgTasksAcceptance.approach(a,altar);
        int max=p.getSkills().getLevelForXp(Skills.PRAYER)*10;p.getPrayer().setPrayerpoints(0);a.object(altar,2,altar.getId());tick(p,2);
        check(p.getPrayer().getPrayerpoints()==max&&Native950DgTasks.done(p,588),"Actual Quick recharge fills prayer and earns second step points="+p.getPrayer().getPrayerpoints()+" max="+max+" task="+Native950DgTasks.progress(p,588)+" spent="+r.prayerSpent.get(p)+" owner="+(r.builder==p)+" claims="+Native950DgConstruction.claims(p,altar,2)+" local="+Native950DgConstruction.local(p,r,true)+" reach="+Native950Mining.inReach(p,altar));
        check(r.prayerSpent.get(p)==max,"First full restore debits shared per-player floor pool");p.getPrayer().setPrayerpoints(0);a.object(altar,1,altar.getId());tick(p,2);check(p.getPrayer().getPrayerpoints()==0,"Small floor cannot recharge beyond shared allowance");
        int spent=r.prayerSpent.get(p);build(a,0);build(a,3);altar=r.current();Native950DgTasksAcceptance.approach(a,altar);a.object(altar,2,altar.getId());tick(p,2);check(r.prayerSpent.get(p)==spent&&p.getPrayer().getPrayerpoints()==0,"Rebuilding altar cannot reset used prayer allowance");
        for(int i=0;i<Native950DgConstruction.BONES.length;i++){ready(a);int id=Native950DgConstruction.BONES[i];a.give(id,2);tick(p,1);altar=r.current();Native950DgTasksAcceptance.approach(a,altar);double xp=p.getSkills().getXp(Skills.PRAYER);a.itemOnObject(id,altar);tick(p,8);
            check(a.amount(id)==0&&Math.abs(p.getSkills().getXp(Skills.PRAYER)-xp-2*Native950DgConstruction.BONE_XP[i])<0.01,"Native altar offers both bones for fourfold XP "+id);}
    }
    static void guards(Native950BossSeamAcceptance.Client a){Player p=a.player;Native950DgPass2Acceptance.startHigh(a,1,909L);Native950DgConstruction.Facility r=facility(p);
        ready(a);material(a,3);p.getSkills().set(Skills.CONSTRUCTION,74);open(a);select(a,3);check(r.kind==0&&a.amount(17692)==5,"Below75 card preserves materials");p.getSkills().set(Skills.CONSTRUCTION,75);select(a,3);check(r.kind==3,"Boosted current Construction level accepted");build(a,0);
        for(int mode=0;mode<5;mode++){ready(a);material(a,3);open(a);final int m=mode;final int[] calls={0};p.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int amount){calls[0]++;if(m==0)return false;if(m==1)player.setLocation(player.transform(1,0,0));if(m==2){Item held=player.getInventory().getItem(a.slot(17692));player.getInventory().items.set(a.slot(17692),new Item(held.getId(),held.getAmount()));}if(m==3)Native950InventionInfoUi.openMaterials(player);if(m==4)player.getActionManager().setAction(new Native950DgRunecraftingAcceptance.Replacement());return true;}});
            // Reopen under the new legitimate controller; the callback mutation itself is the adversary.
            Native950DgConstruction.close(p);open(a);double xp=p.getSkills().getXp(Skills.CONSTRUCTION);select(a,3);
            check(calls[0]>0,"Build debit callback reached "+mode);check(r.kind==0&&a.amount(17692)==5&&a.amount(17660)==5&&p.getSkills().getXp(Skills.CONSTRUCTION)==xp,"Callback cannot consume or build after replacement "+mode);
        }
        ready(a);material(a,1);open(a);Item original=p.getInventory().getItem(a.slot(17684));p.getInventory().items.set(a.slot(17684),new Item(original.getId(),original.getAmount()));select(a,1);check(r.kind==0&&a.amount(17684)==5,"Equal item replacement retires stale995 selection");
        ready(a);material(a,2);open(a);a.button(995,30,1,-1,-1);tick(p,1);select(a,2);check(r.kind==0&&a.amount(17688)==5,"Native Close retires later forged selection");
        Native950DgTasksAcceptance.leave(a);
    }
    static void pools(Native950BossSeamAcceptance.Client a,Native950BossSeamAcceptance.Client b){Player p=a.player,q=b.player;
        for(int size=1;size<=2;size++){
            Native950DgFloor f=Native950DgTasksAcceptance.start(a,1,1,size,Collections.singletonList(p));Native950DgConstruction.Facility r=facility(p);build(a,3);
            Native950KingBlackDragonAcceptance.level(p,Skills.PRAYER,50);WorldObject altar=r.current();Native950DgTasksAcceptance.approach(a,altar);
            for(int n=0;n<=size;n++){p.getPrayer().setPrayerpoints(0);a.object(altar,2,altar.getId());tick(p,2);check(p.getPrayer().getPrayerpoints()==500,"Size "+size+" full prayer refill "+n);}
            p.getPrayer().setPrayerpoints(0);a.object(altar,2,altar.getId());tick(p,2);check(p.getPrayer().getPrayerpoints()==0&&r.prayerSpent.get(p)==500*(size+1),"Shared finite pool exhausted at size "+size);
            Native950KingBlackDragonAcceptance.level(p,Skills.PRAYER,51);a.object(altar,2,altar.getId());tick(p,2);check(p.getPrayer().getPrayerpoints()==10*(size+1),"Prayer level-up immediately adds size-scaled remaining allowance");
            // A second real scenery instance uses the very same per-player pool.
            WorldTile t=Native950DgPass2Acceptance.quietTile(f,f.layout.start());WorldObject natural=new WorldObject(Native950DgConstruction.NATURAL[f.theme],10,0,t);World.spawnObject(natural);Native950DgTasksAcceptance.approach(a,natural);
            p.getPrayer().setPrayerpoints(0);a.object(natural,2,natural.getId());tick(p,2);check(p.getPrayer().getPrayerpoints()==0,"Natural and built altars cannot grant separate pools");World.removeObject(natural);
            Native950DgTasksAcceptance.leave(a);
        }
        Native950KingBlackDragonAcceptance.level(p,Skills.PRAYER,99);Native950KingBlackDragonAcceptance.level(q,Skills.PRAYER,99);
        a.move(Native950Dungeoneering.outside());b.move(Native950Dungeoneering.outside().transform(1,0,0));tick(p,1);Native950DgParty.form(p);Native950DgParty.invite(p,q.getDisplayName());Native950DgParty.accept(q);
        Native950DgFloor f=Native950DgTasksAcceptance.start(a,1,1,0,Native950DgParty.members(p));Native950DgConstruction.Facility r=facility(p);build(a,3);WorldObject altar=r.current();
        Native950DgTasksAcceptance.approach(a,altar);p.getPrayer().setPrayerpoints(0);p.setAttackedByDelay(com.rs.utils.Utils.currentTimeMillis());check(p.isUnderCombat(),"Quick recharge fixture is actually under combat");a.object(altar,2,altar.getId());tick(p,2);check(p.getPrayer().getPrayerpoints()==990,"Quick recharge works during combat");p.setAttackedByDelay(0);
        Native950DgTasksAcceptance.approach(b,altar);q.getPrayer().setPrayerpoints(0);b.object(altar,2,altar.getId());tick(q,2);check(q.getPrayer().getPrayerpoints()==990&&r.prayerSpent.get(p)==990&&r.prayerSpent.get(q)==990,"Party members have independent allowances on same shared altar");
        Native950DgTasksAcceptance.leave(a);check(!f.ended&&Native950DgConstruction.facility(f)==r,"Builder leaving does not destroy the party's altar");q.getPrayer().setPrayerpoints(0);b.object(altar,2,altar.getId());tick(q,2);check(q.getPrayer().getPrayerpoints()==0,"Builder exit cannot reset other member's spent pool");
        Native950DgTasksAcceptance.leave(b);Native950DgParty.leave(p);Native950DgParty.leave(q);
    }
}
