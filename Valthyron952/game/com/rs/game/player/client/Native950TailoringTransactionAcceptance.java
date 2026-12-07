package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Original station actions, actual typed projects, and hostile inventory-policy callbacks. */
public final class Native950TailoringTransactionAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: atomic Tailoring "+checks+" checks");
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f) {
        Native950Tailoring.Product product=Native950Tailoring.products().get(59062);
        check(product!=null&&product.thread>0,"Pinned ordinary thread-bearing product");
        for(int transition=0;transition<3;transition++) {
            f.clear();f.level(Skills.CRAFTING,110);
            int before=transition==0?product.draftTarget()+20:transition==1?product.draftTarget()-20:product.progress-20;
            Item source=piece(f,product,before,0,false);Object uuid=source.getAttributes().get(com.rs.game.player.TemporaryAttributes.Key.ITEM_UUID);
            WorldObject station=f.station(transition==1?Native950Tailoring.DRAFTING_TABLE:Native950Tailoring.DUMMY);
            Native950Tailoring.Work work=start(f,station);double xp=f.xp(Skills.CRAFTING);int threads=f.amount(1734);
            int result=work.processWithDelay(f.player);Item output=f.player.getInventory().getItem(f.slot(transition==2?product.id:product.unfinished));
            check(output!=null&&f.player.getInventory().getItem(0)!=source,"Committed transition replaces exact source "+transition);
            check(f.amount(1734)==threads-thread(product,before,before+20),"Thread shares atomic progress receipt "+transition);
            check(Math.abs(f.xp(Skills.CRAFTING)-xp-product.xp*20/product.progress)<0.001,"XP follows committed progress "+transition);
            if(transition==2)check(output.getCharges()==0&&output.getAttributes()==null&&result==-1,"Finished armour has no project metadata");
            else check(Native950Tailoring.progress(output)==before+20&&uuid!=null&&java.util.Objects.equals(uuid,output.getAttributes().get(com.rs.game.player.TemporaryAttributes.Key.ITEM_UUID)),"Stage transition preserves project identity "+transition);
        }
        f.clear();f.level(Skills.CRAFTING,110);Native950Tailoring.Product apex=Native950Tailoring.products().get(60626);
        Item apexSource=piece(f,apex,300,0,false);Native950Tailoring.Work apexWork=start(f,f.station(Native950Tailoring.DUMMY));double apexXp=f.xp(Skills.CRAFTING);
        apexWork.processWithDelay(f.player);Item apexOutput=f.player.getInventory().getItem(f.slot(apex.unfinished));
        check(apexSource.getCharges()>Integer.MAX_VALUE/2&&Native950Tailoring.progress(apexOutput)==320,"Large encoded Apex state advances despite legacy additive setter overflow");
        check(Math.abs(f.xp(Skills.CRAFTING)-apexXp-apex.xp*20/apex.progress)<0.001,"Large project progress and XP advance together");
        for(int mode=0;mode<13;mode++) {
            f.clear();f.level(Skills.CRAFTING,110);int before=product.progress-20;
            Item source=piece(f,product,before,0,false);Native950ItemState original=Native950ItemState.capture(source);
            WorldObject station=f.station(Native950Tailoring.DUMMY);Native950Tailoring.Work work=start(f,station);
            int threadSlot=f.slot(1734),threads=f.amount(1734),slot=f.slot(product.unfinished);double xp=f.xp(Skills.CRAFTING);
            final int test=mode;final boolean[] called={false};Action replacement=new Idle();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}
                public boolean canDeleteInventoryItem(int id,int n){return test!=1;}
                public boolean canAddInventoryItem(int id,int n){if(called[0])return true;called[0]=true;
                    if(test==0)return false;
                    if(test==2)player.getInventory().items.set(slot,Native950ItemState.copy(source));
                    if(test==3)source.setCharges(Native950Tailoring.pack(product.id,1,before));
                    if(test==4)player.getActionManager().forceStop();
                    if(test==5)player.getActionManager().setAction(replacement);
                    if(test==6)player.setLocation(player.getX()+1,player.getY(),player.getPlane());
                    if(test==7)player.getSkills().set(Skills.CRAFTING,109);
                    if(test==8){World.removeObject(station);WorldObject copy=new WorldObject(station);World.spawnObject(copy);f.stations.add(copy);}
                    if(test==9)player.getControlerManager().removeControlerWithoutCheck();
                    if(test==10)check(work.processWithDelay(player)==0,"Recursive same-step callback does not enter a second commit");
                    if(test==11)player.getInventory().items.set(threadSlot,new Item(1734,threads));
                    if(test==12)source.setAmount(2);
                    return true;
                }});
            int result=work.processWithDelay(f.player);
            if(mode==10) {
                check(f.amount(product.id)==1&&Math.abs(f.xp(Skills.CRAFTING)-xp-product.xp*20/product.progress)<0.001,"Reentry yields exactly one ordinary completion");
                check(f.amount(1734)==threads-thread(product,before,product.progress),"Reentry consumes only one thread receipt");
            } else {
                check(f.amount(product.id)==0&&f.amount(1734)==threads&&f.xp(Skills.CRAFTING)==xp,"Callback cannot commit output/thread/XP "+mode);
                if(mode!=2&&mode!=3&&mode!=12)check(f.player.getInventory().getItem(slot)==source&&original.equals(Native950ItemState.capture(source)),"Refused transition leaves original typed project "+mode);
                if(mode==5)check(result==0&&f.player.getActionManager().getAction()==replacement,"Replacement action survives refusal");
            }
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        for(int mode=0;mode<2;mode++) {
            f.clear();f.level(Skills.CRAFTING,110);Native950Tailoring.Product design=Native950Tailoring.products().get(59038);
            for(Item input:design.inputs)f.give(input.getId(),input.getAmount());f.run(2);WorldObject pattern=f.station(Native950Tailoring.PATTERN_TABLE);
            final Action[] selected={null};Action replacement=new Idle();final int test=mode;
            final boolean[] called={false};f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){
                if(!called[0]){called[0]=true;if(test==0)player.getActionManager().setAction(replacement);else check(selected[0].processWithDelay(player)==0,"Recursive pattern callback is refused without retiring action");}return true;}});
            check(Native950TailoringUi.start(f.player,pattern,design,1),"Native pattern backend starts");selected[0]=f.player.getActionManager().getAction();
            int result=selected[0].processWithDelay(f.player);
            if(mode==0)check(result==0&&f.player.getActionManager().getAction()==replacement&&f.amount(design.draft)==0,"Pattern callback preserves replacement action and ingredients");
            else check(f.amount(design.draft)==1,"Recursive pattern yields exactly one draft");
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        f.clear();f.level(Skills.CRAFTING,110);Item source=piece(f,product,product.progress,0,false);WorldObject station=f.station(Native950Tailoring.DUMMY);
        Native950Tailoring.Work work=start(f,station);double xp=f.xp(Skills.CRAFTING);int threads=f.amount(1734);work.processWithDelay(f.player);
        check(f.amount(product.id)==1&&f.amount(1734)==threads&&f.xp(Skills.CRAFTING)==xp,"Legacy complete-progress residue finishes without duplicate XP/thread");
        for(int mode=0;mode<4;mode++) {
            f.clear();f.level(Skills.CRAFTING,110);source=piece(f,product,1000,7,true);final Item selected=source;int slot=f.slot(Native950Tailoring.DAMAGED_ARMOUR);
            Native950ItemState original=Native950ItemState.capture(source);final int test=mode;
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){
                if(test==0)return false;if(test==1)player.getInventory().items.set(slot,Native950ItemState.copy(selected));
                if(test==2)player.setLocation(player.getX()+1,player.getY(),player.getPlane());return true;}});
            int repaired=Native950Tailoring.repair(f.player);
            if(mode<3)check(repaired==0&&f.amount(product.unfinished)==0&&Native950Tailoring.miscuts(f.player.getInventory().getItem(slot))==7,"Refused repair retains all seven miscuts "+mode);
            else {Item item=f.player.getInventory().getItem(f.slot(product.unfinished));check(repaired==1&&Native950Tailoring.progress(item)==1000&&Native950Tailoring.miscuts(item)==0,"Repair commits same progress with cleared cuts");}
            if(mode==0)check(original.equals(Native950ItemState.capture(source)),"Repair veto preserves exact saved state");
            f.player.getControlerManager().removeControlerWithoutCheck();
        }
        f.clear();f.level(Skills.CRAFTING,110);source=piece(f,product,product.progress-20,0,false);
        while(f.player.getInventory().getFreeSlots()>0)f.give(1925,1);
        station=f.station(Native950Tailoring.DUMMY);work=start(f,station);work.processWithDelay(f.player);
        check(f.amount(product.id)==1&&f.player.getInventory().getFreeSlots()==0,"Full backpack transforms the consumed exact project slot");
    }
    private static Item piece(Native950ProductionUiAcceptance.Fixture f,Native950Tailoring.Product product,int progress,int cuts,boolean damaged) {
        int id=damaged?Native950Tailoring.DAMAGED_ARMOUR:progress<product.draftTarget()?product.draft:product.unfinished;
        f.give(id,1);f.give(1734,1000);Item item=f.player.getInventory().getItem(f.slot(id));item.setCharges(Native950Tailoring.pack(product.id,cuts,progress));item.generateUUID();f.run(2);return item;
    }
    private static Native950Tailoring.Work start(Native950ProductionUiAcceptance.Fixture f,WorldObject station) {
        f.object(station,1);f.run(2);Action action=f.player.getActionManager().getAction();check(action instanceof Native950Tailoring.Work,"Encrypted station action starts");return (Native950Tailoring.Work)action;
    }
    private static int thread(Native950Tailoring.Product p,int before,int after){return (int)((long)p.thread*after/p.progress-(long)p.thread*before/p.progress);}
    private static final class Idle extends Action {public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 10;}public void stop(Player p){}}
    private static void check(boolean value,String text){checks++;if(!value)throw new AssertionError(text);}
}
