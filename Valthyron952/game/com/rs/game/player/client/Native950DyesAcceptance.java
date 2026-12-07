package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Independent expected families plus real paired-cache/ISAAC item-on-item route, never direct callback dispatch. */
public final class Native950DyesAcceptance {
    private static int checks,inputs;
    private static final int HASH=1473<<16|5,A=7,B=23;
    private static void require(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        require(args.length==1&&NativeCacheVerification.isEnforced(),"Usage: verified Native950DyesAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Dyes.verify();families();
        Native950World.getInstance().execute(()->{
            require(World.getPlayers().isEmpty(),"Disposable world required");
            try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
                double capeAward=f.player.getSkills().addXp(Skills.CRAFTING,2.5);
                for(Native950Dyes.Recipe r:Native950Dyes.recipes())for(int reverse=0;reverse<2;reverse++){
                    setup(f,r.input[0],r.input[1]);Item duplicateA=f.player.getInventory().getItem(0),duplicateB=f.player.getInventory().getItem(1);
                    double before=f.xp(Skills.CRAFTING);long transactions=f.input.snapshot().transactions;
                    use(f,reverse==0?A:B,reverse==0?r.input[0]:r.input[1],reverse==0?B:A,reverse==0?r.input[1]:r.input[0],HASH,HASH);
                    require(f.input.snapshot().transactions==transactions+1,"No routed dye transaction "+r.source+" reverse="+reverse);
                    require(f.amount(r.input[0])==1&&f.amount(r.input[1])==1,"Wrong selected consumption "+r.source);
                    require(f.player.getInventory().getItem(0)==duplicateA&&f.player.getInventory().getItem(1)==duplicateB,"Consumed/replaced earlier duplicate "+r.source);
                    require(f.amount(1511)==24,"Dye changed unrelated full-inventory items");
                    for(int out:r.output)require(f.amount(out)==1,"Missing product/by-product "+out+" for "+r.source);
                    require(f.xp(Skills.CRAFTING)-before==(r.xp==0?0:capeAward),"Incorrect dye XP "+r.source);
                    double after=f.xp(Skills.CRAFTING);use(f,A,r.input[0],B,r.input[1],HASH,HASH);
                    require(f.input.snapshot().transactions==transactions+1&&f.xp(Skills.CRAFTING)==after,"Same-tick replay processed replacement slots");
                    f.run(1);
                }
                negatives(f);policies(f);
                require(f.input.snapshot().handlerFailures==0,"Dye handler failure");
            }
            require(World.getPlayers().isEmpty(),"Fixture leaked player");return null;
        }).get(120,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS dyes: "+checks+" checks / "+inputs+" encrypted item-on-item inputs; all74 recipes in both orders, full inventory, exact duplicate slots, XP, vial by-products, metadata/controller/state rejection. No accounts written.");
    }
    private static void families(){
        int[] capes={1007,1023,1021,1031,1027,1029,6959,1019},dyes={1763,1765,1767,1769,1771,1773,6955,4622};
        int expected=0;for(int colour=0;colour<capes.length;colour++)for(int source=0;source<capes.length;source++)if(source!=colour){
            row(capes[source],dyes[colour],colour==7?new int[]{capes[colour],229}:new int[]{capes[colour]},2.5);expected++;}
        int[] mails={9054,9056,287,286,9057,9058,9059,9055};for(int i=0;i<8;i++){row(288,dyes[i],new int[]{mails[i]},0);expected++;}
        int[][] mixes={{1763,1765,1769},{1765,1767,1771},{1763,1767,1773},{1769,1767,57170},{1763,1771,57170},{1765,1773,57170}};
        for(int[] mix:mixes){row(mix[0],mix[1],new int[]{mix[2]},0);expected++;}
        row(1017,1767,new int[]{579},0);row(579,4622,new int[]{1017},0);row(581,1767,new int[]{577},0);row(577,4622,new int[]{581},0);expected+=4;
        require(expected==74&&Native950Dyes.recipes().size()==expected,"Incomplete/extra catalogue");
        require(!Native950Dyes.handlesPair(288,11808),"Aggie whitefish recipe admitted as direct dye");
        require(!Native950Dyes.handlesPair(1038,1763)&&!Native950Dyes.handlesPair(995,1763),"Uncatalogued loyalty/economic recolour");
        for(int i=0;i<8;i++)require(!Native950Dyes.handlesPair(capes[i],dyes[i]),"Redundant same-colour dye consumes material");
    }
    private static void row(int a,int b,int[] output,double xp){Native950Dyes.Recipe r=Native950Dyes.recipe(a,b);require(r!=null&&Arrays.equals(output,r.output)&&r.xp==xp,"Wrong independently audited row "+a+"+"+b);}
    private static void setup(Native950ProductionThirdPassAcceptance.Fixture f,int a,int b){
        f.player.unlock();f.player.closeInterfaceLocked=false;f.player.setXpLocked(false);f.player.getControlerManager().forceStop();f.player.setNextWorldTile(null);f.clear();f.level(Skills.CRAFTING,1);
        for(int slot=0;slot<28;slot++)f.player.getInventory().items.set(slot,new Item(slot==0||slot==A?a:slot==1||slot==B?b:1511,1));f.run(2);
    }
    private static void negatives(Native950ProductionThirdPassAcceptance.Fixture f){
        for(int mode=0;mode<9;mode++){
            setup(f,1021,1763);double xp=f.xp(Skills.CRAFTING);long before=f.input.snapshot().transactions;
            if(mode==0)f.player.lock();if(mode==1)f.player.closeInterfaceLocked=true;
            if(mode==2)f.player.getInventory().getItem(A).setCharges(8);
            if(mode==3)f.player.getInventory().getItem(B).setCharges(8);
            use(f,A,1021,mode==4?A:mode==5?28:B,mode==4?1021:mode==6?1765:1763,mode==7?(517<<16|15):HASH,mode==8?(517<<16|15):HASH);
            require(f.input.snapshot().transactions==before&&f.amount(1007)==0&&f.amount(1021)==2&&f.amount(1763)==2&&f.xp(Skills.CRAFTING)==xp,"Invalid/modified/forged dye accepted mode "+mode);
            f.player.getInventory().getItem(A).setCharges(0);f.player.getInventory().getItem(B).setCharges(0);
        }
        setup(f,288,11808);use(f,A,288,B,11808,HASH,HASH);require(f.amount(11791)==0&&f.amount(288)==2&&f.amount(11808)==2,"Aggie facility bypassed");
        setup(f,1021,1763);f.player.setXpLocked(true);use(f,A,1021,B,1763,HASH,HASH);require(f.amount(1007)==1&&f.xp(Skills.CRAFTING)==0,"XP lock should suppress XP while allowing recolour");
    }
    private static void policies(Native950ProductionThirdPassAcceptance.Fixture f){
        for(int mode=0;mode<17;mode++){
            setup(f,1021,1763);final int m=mode;double xp=f.xp(Skills.CRAFTING);long before=f.input.snapshot().transactions;
            f.player.getControlerManager().startControler(new Controller(){public void start(){}
                public boolean canUseItemOnItem(Item a,Item b){
                    if(m==0)return false;if(m==1)player.lock();if(m==2)player.getInventory().items.set(A,new Item(1021));return true;}
                public boolean canDeleteInventoryItem(int id,int amount){
                    if(m==3)return false;if(m==4)player.lock();if(m==5)player.closeInterfaceLocked=true;
                    if(m==6)player.getInventory().items.set(A,new Item(1021));if(m==7)player.getInventory().items.set(B,new Item(1763));
                    if(m==8)player.getInventory().getItem(A).setCharges(8);
                    if(m==9)player.getInventory().items.set(0,new Item(1021));
                    if(m==10)player.getSkills().setXpWithoutRefresh(Skills.CRAFTING,1);
                    if(m==11)player.setXpLocked(true);
                    if(m==12)player.getControlerManager().forceStop();
                    if(m==13)player.setLocation(new WorldTile(player.getX()+1,player.getY(),player.getPlane()));
                    if(m==14)player.setNextWorldTile(player.transform(1,0,0));return true;}
                public boolean canAddInventoryItem(int id,int amount){if(m==15)return false;if(m==16)player.getInventory().getItem(B).setCharges(8);return true;}
            });
            use(f,A,1021,B,1763,HASH,HASH);
            require(f.input.snapshot().transactions==before&&f.amount(1007)==0&&f.amount(1021)==2&&f.amount(1763)==2,"Controller mutation/refusal committed dye mode "+mode);
            require(f.xp(Skills.CRAFTING)==(m==10?1:xp),"Refused dye granted XP mode "+mode);
            f.player.getControlerManager().forceStop();f.player.getInventory().getItem(A).setCharges(0);f.player.getInventory().getItem(B).setCharges(0);
        }
        // Refusing the secondary output must preserve both ingredients, including when the backpack is full.
        setup(f,1021,4622);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return id!=229;}});
        use(f,A,1021,B,4622,HASH,HASH);require(f.amount(1019)==0&&f.amount(229)==0&&f.amount(1021)==2&&f.amount(4622)==2,"Rejected vial output partially dyed cape");f.player.getControlerManager().forceStop();
    }
    private static void use(Native950ProductionThirdPassAcceptance.Fixture f,int src,int source,int dst,int target,int sourceHash,int targetHash){
        ByteBuf b=Unpooled.buffer(19);b.writeByte((69+f.clientCipher.getAsInt())&255);
        b.writeByte(src>>>8);b.writeByte(src+128);b.writeByte(source>>>16);b.writeByte(source);b.writeByte(source>>>8);
        b.writeByte(sourceHash>>>8);b.writeByte(sourceHash);b.writeByte(sourceHash>>>24);b.writeByte(sourceHash>>>16);b.writeShort(dst);
        b.writeByte(targetHash>>>8);b.writeByte(targetHash);b.writeByte(targetHash>>>24);b.writeByte(targetHash>>>16);b.writeMediumLE(target);f.send(b);inputs++;
    }
}