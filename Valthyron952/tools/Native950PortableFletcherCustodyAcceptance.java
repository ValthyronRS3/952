package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual portable Make-X submissions followed by adversarial delivery-policy callbacks. */
public final class Native950PortableFletcherCustodyAcceptance {
    static int checks;
    static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    static final class Replacement extends Action {
        int stopped;
        public boolean start(Player p){setActionDelay(p,40);return true;}
        public boolean process(Player p){return true;}
        public int processWithDelay(Player p){return 40;}
        public void stop(Player p){stopped++;}
    }
    static void select(Native950ProductionUiAcceptance.Fixture f,int output){
        Native950ProductionMenu m=f.menu();check(m.isNativeOpen(),"Portable opens native Make-X");
        Native950ProductionUiCatalog.Category c=Native950ProductionUiCatalog.byId(m.currentCategoryId());
        for(int i=0;i<c.displayIds.length;i++)if(Native950ProductionUiCatalog.outputId(c.displayIds[i])==output){
            f.nativeButton(1371,22,1+4*i,c.displayIds[i]);check(Native950ProductionUiCatalog.outputId(m.selectedDisplayId())==output,"Actual native output selected");
            f.nativeButton(1371,20,0,-1);f.response(1370,30);return;
        }
        throw new AssertionError("Missing native output "+output);
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            java.util.function.IntSupplier old=Native950PortableFletcher.rolls;
            java.util.function.DoubleSupplier knife=Native950FletchingPerks.random;
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}
            finally{Native950PortableFletcher.rolls=old;Native950FletchingPerks.random=knife;}return null;
        }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" portable Fletching completion custody checks; native Make-X, callback action/level/unlock/input guards and replacement preservation");
    }
    static void run(Native950ProductionUiAcceptance.Fixture f){
        WorldObject station=f.station(106598);Native950ProductionPortables.spawn(station);
        for(int mode=0;mode<9;mode++){
            Native950PortableFletcherAcceptance.reset(f);Native950PortableFletcherAcceptance.near(f,station);
            Native950FletchingGates.restore(f.player,Native950FletchingGates.BROAD_AMMUNITION);
            Native950Production.Recipe r=Native950PortableFletcherAcceptance.row(mode==4||mode==5?4160:50);
            Native950PortableFletcherAcceptance.give(f,r,1);
            final int test=mode;final Replacement replacement=new Replacement();final boolean[] called={false};
            final int source=r.consumed()[0].getId(),slot=f.slot(source);final Item original=f.player.getInventory().getItem(slot);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}
                public boolean canAddInventoryItem(int id,int n){
                    if(called[0])return true;called[0]=true;
                    if(test==1)return false;
                    if(test==2)f.player.getActionManager().setAction(replacement);
                    if(test==3)f.player.getActionManager().forceStop();
                    if(test==4)Native950FletchingGates.restore(f.player,0);
                    if(test==5)f.player.getSkills().setLevelWithoutRefresh(Skills.FLETCHING,1);
                    if(test==6)f.player.getInventory().items.set(slot,new Item(original.getId(),original.getAmount()));
                    if(test==7)f.player.getControlerManager().removeControlerWithoutCheck();
                    if(test==8){f.player.getActionManager().setAction(replacement);return false;}
                    return true;
                }
            });
            double xp=f.xp(Skills.FLETCHING);f.run(2);
            f.useObject(source,slot,(1473<<16)|5,station);f.run(3);select(f,r.produced()[0].getId());
            check(f.player.getActionManager().getAction() instanceof Native950ProductionAction,"Native Make submits the ordinary production action "+mode);
            f.run(5);check(called[0],"Delivery callback reached "+mode);
            if(mode==0){check(f.amount(50)==1&&f.amount(1511)==0,"Normal native production commits once");check(Math.abs(f.xp(Skills.FLETCHING)-xp-r.xp*1.1)<.001,"Normal portable XP remains unchanged");}
            else{
                for(Item input:r.consumed())check(f.amount(input.getId())==input.getAmount(),"Refused completion preserves input "+mode+"/"+input.getId());
                check(f.amount(r.produced()[0].getId())==0&&f.xp(Skills.FLETCHING)==xp,"Refused completion gives no output or XP "+mode);
                if(mode!=6)check(f.player.getInventory().getItem(slot)==original,"Exact original input retained "+mode);
                if(mode==2||mode==8)check(f.player.getActionManager().getAction()==replacement&&replacement.stopped==0,"Replacement action is preserved "+mode);
                if(mode==3)check(f.player.getActionManager().getAction()==null,"Stopped action stays stopped");
                if(mode==6)check(f.player.getInventory().getItem(slot)!=original,"Callback replacement input remains untouched");
            }
        }
    }
}
