package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Native blossom consumers for the cache's canonical juju flask ladders. */
public final class Native950HerbloreJujuUseAcceptance {
    static int checks, inputs;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{hunter();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Native950HerbloreJujuUseAcceptance: "+checks+" checks / "+inputs+" encrypted blossom inputs");System.exit(0);
    }
    static void reset(Native950InventionP2Fixture f,WorldObject blossom){
        Native950HerbloreDoseCustodyAcceptance.reset(f);f.place(new WorldTile(blossom.getX()-1,blossom.getY(),blossom.getPlane()));
        Native950DndJadinko.jujuUntil=-1;
    }
    static void give(Native950InventionP2Fixture f,int... ids){Native950HerbloreDoseCustodyAcceptance.give(f,ids);}
    static void use(Native950InventionP2Fixture f,WorldObject object,int slot){
        int source=f.player.getInventory().getItem(slot).getId(),hash=(1473<<16)|5;
        ByteBuf b=Unpooled.buffer(19);b.writeByte((90+f.clientCipher.getAsInt())&255);
        b.writeByte(0);b.writeByte(object.getX()>>>8);b.writeByte(object.getX()+128);b.writeShort(slot);
        b.writeByte(object.getY()+128);b.writeByte(object.getY()>>>8);b.writeMediumLE(source);b.writeIntLE(object.getId());
        b.writeByte(hash>>>8);b.writeByte(hash);b.writeByte(hash>>>24);b.writeByte(hash>>>16);f.send(b);inputs++;f.run(3);
    }
    static void hunter(){
        try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("jujubloom80")){
            WorldObject blossom=f.objectAt(113942,5426,2280,0);check(blossom!=null,"Actual authored red vine blossom");
            Native950DndJadinko module=Native950DndJadinko.live();check(module!=null,"Real Jadinko module registered");
            for(int anchor:new int[]{20023,23161}){
                Native950HerbloreDoses.Chain c=Native950HerbloreDoses.chain(anchor);
                for(int dose=1;dose<=c.cap;dose++){
                    reset(f,blossom);give(f,c.at(dose),c.at(dose));Item unselected=f.player.getInventory().getItem(0);double xp=f.player.getSkills().getXp(Skills.HUNTER);
                    use(f,blossom,1);
                    check(f.player.getInventory().getItem(0)==unselected&&f.amount(c.at(dose))==1,"Only selected hunter potion consumed "+c.family+"/"+dose);
                    check(dose>1?f.amount(c.at(dose-1))==1:c.empty>0?f.amount(c.empty)==1:f.player.getInventory().getFreeSlots()==27,"Correct hunter dose/container remainder "+dose);
                    check(Native950DndJadinko.jujuUntil==module.tick+1000&&module.jujuActive(),"Actual blossom activated ten-minute world effect");
                    check(f.player.getSkills().getXp(Skills.HUNTER)==xp,"Applying hunter potion gives no XP");
                }
            }
            reset(f,blossom);give(f,23166);f.object(blossom,1);inputs++;f.run(3);
            check(f.amount(23166)==0&&f.amount(19996)==0&&module.jujuActive(),"Add-potion object option also accepts and exhausts hunter flask");
            callbacks(f,module,blossom);
            reset(f,blossom);give(f,23161);f.player.getInventory().getItem(0).setCharges(1);
            check(!module.addPotion(f.player,blossom,0,23161)&&f.amount(23161)==1&&!module.jujuActive(),"Typed hunter potion refuses without mutation");
            f.player.getInventory().getItem(0).setCharges(0);
            f.place(new WorldTile(5420,2280,0));check(!module.addPotion(f.player,blossom,0,23161)&&f.amount(23161)==1,"Remote blossom refused");
            check(f.transport.unhandledFrameCount()==0,"Every native blossom input mapped");
        }
    }
    static void callbacks(Native950InventionP2Fixture f,Native950DndJadinko module,WorldObject blossom){
        for(int phase=0;phase<2;phase++)for(int mode=0;mode<8;mode++){
            reset(f,blossom);give(f,23161);final int test=mode,callback=phase;final boolean[] called={false};final Item selected=f.player.getInventory().getItem(0);
            final Native950HerbloreDoseCustodyAcceptance.Replacement replacement=new Native950HerbloreDoseCustodyAcceptance.Replacement();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}
                boolean decide(){if(called[0])return true;called[0]=true;
                    if(test==0)return false;
                    if(test==1)player.getInventory().items.set(0,new Item(23161));
                    if(test==2)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(test==3)player.getControlerManager().removeControlerWithoutCheck();
                    if(test==4)player.getActionManager().setAction(replacement);
                    if(test==5)Native950InventionScreens.openCentral(player,848,400,240);
                    if(test==6)Native950DndJadinko.jujuUntil=7;
                    if(test==7)check(!module.addPotion(player,blossom,0,23161),"Nested blossom exchange refused");
                    return true;
                }
                public boolean canDeleteInventoryItem(int id,int n){return callback==0?decide():true;}
                public boolean canAddInventoryItem(int id,int n){return callback==1?decide():true;}
            });
            use(f,blossom,0);check(called[0],"Actual blossom transaction callback reached "+phase+"/"+mode);
            if(mode==7)check(f.amount(23162)==1&&Native950DndJadinko.jujuUntil==module.tick+1000,"Reentry cannot double-consume hunter dose");
            else{
                check(f.amount(23161)==1&&f.amount(23162)==0&&Native950DndJadinko.jujuUntil==(mode==6?7:-1),"Callback refusal preserves dose and timer "+phase+"/"+mode);
                if(mode!=1)check(f.player.getInventory().getItem(0)==selected,"Selected hunter object remains exact");
                if(mode==4)check(f.player.getActionManager().getAction()==replacement&&replacement.stops==0,"Replacement action retained");
                if(mode==5)check(Native950InventionScreens.isOpen(f.player,848),"Replacement modal retained");
            }
        }
    }
}
