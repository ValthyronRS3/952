package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual encrypted item-on-NPC inputs, isolated inventories, and the complete in-memory save codec. */
public final class Native950FishingReleaseAcceptance {
    static int checks;
    static void check(boolean value,String why){if(!value)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static NPC npc(int id,int x,int y){NPC n=NPC.createNative950(id,new WorldTile(x,y,0),1);World.addNative950Npc(n);World.updateEntityRegion(n);return n;}
    static boolean done(Native950QuestTestFixture f){return Native950Achievements.complete(f.player,2679);}
    static Native950QuestTestFixture fixture(String n)throws Exception{return new Native950QuestTestFixture(n,new WorldTile(2855,3424,0));}
    static void use(Native950QuestTestFixture f,NPC n,int id){f.useItemOnNpc(id,n);f.run(3);}
    static Object claim(Native950QuestTestFixture f)throws Exception{Field p=Native950Interactions.class.getDeclaredField("pendingFishingRelease");p.setAccessible(true);return p.get(f.input);}
    static void walkFrom(Native950QuestTestFixture f,NPC n){
        f.approachNpc(n);
        for(int radius=4;radius<=7;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            if(Math.max(Math.abs(dx),Math.abs(dy))!=radius||!World.isFloorFree(0,n.getX()+dx,n.getY()+dy,1))continue;
            f.move(n.getX()+dx,n.getY()+dy,0);
            int count=com.rs.game.route.RouteFinder.findRoute(0,f.player.getX(),f.player.getY(),0,1,new com.rs.game.route.strategy.EntityStrategy(n),false);
            if(count>0&&!com.rs.game.route.RouteFinder.lastIsAlternative()&&f.view.canInteract(f.player,n.getIndex()))return;
        }
        throw new AssertionError("No walkable approach fixture");
    }
    static void positive()throws Exception{
        Native950QuestTestFixture f=fixture("release");NPC n=npc(322,2855,3423);
        try{
            f.approachNpc(n);f.give(317,2);f.give(395,1);f.give(995,57);Item untouched=f.player.getInventory().getItem(f.slot(995));
            int clicked=f.slot(317);Item other=f.player.getInventory().getItem(clicked+1);
            use(f,n,317);check(done(f)&&f.amount(317)==1&&f.player.getInventory().getItem(clicked)==null,"Encrypted release consumes the selected raw shrimp and earns2679 at level1");
            check(f.player.getInventory().getItem(clicked+1)==other&&f.player.getInventory().getItem(f.slot(995))==untouched&&untouched.getAmount()==57,"Duplicate fish and unrelated item objects remain unchanged");
            check(f.said("release the shrimps")&&f.said("floats away")&&f.said("Did you actually think"),"Real release publishes all ordinary fish messages");
            com.rs.cache.loaders.VarBitDefinitions bit=com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(42421);
            check(((f.varps.getOrDefault(bit.baseVar,0)>>>bit.startBit)&1)==1,"Earned cache varbit42421 reaches client through parsed parent varp");
            byte[] journal=Native950FeatureState.stored(f.player).get(301);use(f,n,395);
            check(f.amount(395)==0&&f.said("A turtle has made it to the water! Kind of."),"Sea turtle consumes itself and publishes the special final message");
            check(Arrays.equals(journal,Native950FeatureState.stored(f.player).get(301)),"Repeated releases do not duplicate journal progress");
            f=f.relog("release-save");check(done(f)&&f.amount(317)==1&&f.amount(395)==0&&f.amount(995)==57,"Full codec relog preserves award and actual inventory loss");
            f.approachNpc(n);use(f,n,317);check(f.amount(317)==0&&done(f),"Release remains functional after relog");
        }finally{World.removeNative950Npc(n);f.close();}
        try(Native950QuestTestFixture x=fixture("raw-identities")){
            NPC spot=npc(322,2855,3423);
            try{x.approachNpc(spot);
                int[] ids={317,321,327,331,335,338,341,345,349,353,359,363,371,377,383,389,395,2148,3142,3150,3379,5001,7944,10138,11328,11330,11332,13435,15264,15270,19947,21520,30076,34727,35106,37762,37764,37766,37768,40287,40289,40291,42249,42256,42265,51306,55302,60684,64011,64016};
                for(int id:ids){x.give(id,1);use(x,spot,id);check(x.amount(id)==0&&done(x),"Pinned raw fish releases across catch methods "+id);}
            }finally{World.removeNative950Npc(spot);}
        }
    }
    static void invalid()throws Exception{
        try(Native950QuestTestFixture f=fixture("invalid-fish")){
            NPC n=npc(322,2855,3423);
            try{f.approachNpc(n);
                for(int id:new int[]{315,318,401,405,407,1059,1061,5004,35721,2132,7186,42252,43856,43861,43867,43873,17815,27297,2514}){
                    f.give(id,1);Item item=f.player.getInventory().getItem(f.slot(id));use(f,n,id);
                    check(f.amount(id)==1&&f.player.getInventory().getItem(f.slot(id))==item&&!done(f),"Nonraw/note/junk/DG/visual variant leaves inventory and achievement untouched "+id);
                    f.player.getInventory().items.set(f.slot(id),null);
                }
                f.give(317,1);Item fish=f.player.getInventory().getItem(f.slot(317));fish.setAmount(2);use(f,n,317);
                check(fish.getAmount()==2&&!done(f),"Malformed nonstackable fish quantity cannot be consumed");fish.setAmount(1);
                for(int id:new int[]{2859,25215,25216,25217,25218,8864}){
                    NPC bad=npc(id,2856,3423);try{f.sync();use(f,bad,317);check(f.amount(317)==1&&!done(f),"DG, magical or nonspot NPC cannot release fish "+id);}finally{World.removeNative950Npc(bad);}
                }
            }finally{World.removeNative950Npc(n);}
        }
    }
    static void callbacks()throws Exception{
        for(int mutation=0;mutation<8;mutation++){
            final int mode=mutation;try(Native950QuestTestFixture f=fixture("callback"+mode)){
                NPC n=npc(322,2855,3423);try{f.approachNpc(n);f.give(317,1);final int slot=f.slot(317);
                    f.player.getControlerManager().startControler(new Controller(){public void start(){}
                        public boolean processItemOnNPC(NPC target,Item item){
                            if(mode==0)return false;
                            if(mode==1)f.player.getInventory().items.set(slot,new Item(317));
                            if(mode==2){target.setLocation(new WorldTile(2857,3423,0));World.updateEntityRegion(target);}
                            if(mode==3)f.player.getControlerManager().removeControlerWithoutCheck();
                            return true;
                        }
                        public boolean canDeleteInventoryItem(int id,int amount){
                            if(mode==4)return false;
                            if(mode==5)f.player.getInventory().items.set(slot,new Item(317));
                            if(mode==6){n.setLocation(new WorldTile(2857,3423,0));World.updateEntityRegion(n);}
                            if(mode==7)f.input.walking();
                            return true;
                        }
                    });
                    use(f,n,317);check(f.amount(317)==1&&!done(f),"Controller veto/replacement/movement/interruption is revalidated before commit "+mode);
                }finally{f.player.getControlerManager().removeControlerWithoutCheck();World.removeNative950Npc(n);}
            }
        }
    }
    static void walking()throws Exception{
        for(int mutation=0;mutation<7;mutation++){
            final int mode=mutation;try(Native950QuestTestFixture f=fixture("walk"+mode)){
                NPC n=npc(322,2855,3423);try{walkFrom(f,n);f.give(317,1);f.sync();f.useItemOnNpc(317,n);
                    check(claim(f)!=null&&!done(f)&&f.amount(317)==1,"Walking stores a claim without consuming or awarding "+mode);
                    if(mode==0)f.player.getInventory().items.set(f.slot(317),new Item(317));
                    if(mode==1){n.setLocation(new WorldTile(2856,3423,0));World.updateEntityRegion(n);}
                    if(mode==2)f.input.walking();
                    if(mode==3)f.player.getControlerManager().startControler(new Controller(){public void start(){}});
                    if(mode==4)World.removeNative950Npc(n);
                    if(mode==5){Object c=claim(f);Field at=c.getClass().getDeclaredField("created");at.setAccessible(true);at.setLong(c,System.nanoTime()-61000000000L);}
                    if(mode==6){n.setCantInteract(true);}
                    f.run(15);check(f.amount(317)==1&&!done(f),"Stale walked release cannot complete "+mode);
                }finally{f.player.getControlerManager().removeControlerWithoutCheck();if(World.containsNPC(n))World.removeNative950Npc(n);}
            }
        }
        try(Native950QuestTestFixture f=fixture("walk-success")){
            NPC n=npc(322,2855,3423);try{walkFrom(f,n);f.give(317,1);f.sync();f.useItemOnNpc(317,n);f.run(15);
                check(done(f)&&f.amount(317)==0&&Native950FishingRelease.near(f.player,n),"Actual route arrival commits release once");
            }finally{World.removeNative950Npc(n);}
        }
        Native950QuestTestFixture f=fixture("closed-release");NPC n=npc(322,2855,3423);
        try{walkFrom(f,n);f.give(317,1);f.sync();f.useItemOnNpc(317,n);Native950FishingRelease.Claim c=(Native950FishingRelease.Claim)claim(f);
            check(c!=null,"Closed-session test begins from encrypted walked claim");f.channel.close();c.complete(()->true);
            check(f.amount(317)==1&&!done(f)&&!c.current(),"Closed channel invalidates the captured claim");
        }finally{World.removeNative950Npc(n);f.close();}
    }
    static void noCommit()throws Exception{
        try(Native950QuestTestFixture f=fixture("journal-full")){
            NPC n=npc(322,2855,3423);try{f.approachNpc(n);f.give(317,1);
                TreeMap<Integer,Integer> events=new TreeMap<>();for(int i=1;i<=Native950AchievementEvents.MAX_ENTRIES;i++)events.put(i,1);
                Native950FeatureState.put(f.player,301,Native950AchievementEvents.encode(events));byte[] before=Native950FeatureState.stored(f.player).get(301);
                use(f,n,317);check(f.amount(317)==1&&!done(f)&&Arrays.equals(before,Native950FeatureState.stored(f.player).get(301)),"A full event journal preserves the fish and all saved progress");
            }finally{World.removeNative950Npc(n);}
        }
        try(Native950QuestTestFixture f=fixture("unreachable-release")){
            NPC n=npc(322,2855,3423);try{f.move(2849,3424,0);f.give(317,1);f.sync();use(f,n,317);
                check(f.amount(317)==1&&!done(f)&&claim(f)==null,"Inaccessible route rejects release before any commit");
            }finally{World.removeNative950Npc(n);}
        }
    }
    static void stopCallbacks()throws Exception{
        for(int mode=0;mode<3;mode++){
            final int mutation=mode;try(Native950QuestTestFixture f=fixture("stop-release"+mode)){
                NPC n=npc(322,2855,3423);try{f.approachNpc(n);f.give(317,1);final int slot=f.slot(317);final int[] stopped={0};
                    f.player.getActionManager().setAction(new com.rs.game.player.actions.Action(){
                        public boolean start(com.rs.game.player.Player p){return true;}
                        public boolean process(com.rs.game.player.Player p){return true;}
                        public int processWithDelay(com.rs.game.player.Player p){return 1;}
                        public void stop(com.rs.game.player.Player p){stopped[0]++;
                            if(mutation==0)p.getInventory().items.set(slot,new Item(317));
                            if(mutation==1){n.setLocation(new WorldTile(2856,3423,0));World.updateEntityRegion(n);}
                            if(mutation==2)p.getControlerManager().startControler(new Controller(){public void start(){}});
                        }
                    });
                    use(f,n,317);check(stopped[0]==1&&f.amount(317)==1&&!done(f),"Original click survives stop callback identity/context mutation "+mode);
                }finally{f.player.getControlerManager().removeControlerWithoutCheck();World.removeNative950Npc(n);}
            }
        }
    }
    public static void main(String[] args){try{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().manualTicksForTest(true);
        Native950World.getInstance().execute(()->{Native950FishingRelease.verify();positive();invalid();callbacks();walking();noCommit();stopCallbacks();return null;}).get(600,TimeUnit.SECONDS);
        System.out.println("PASS Native950FishingReleaseAcceptance "+checks+" checks");System.exit(0);
    }catch(Throwable bad){bad.printStackTrace();System.exit(1);}}
}
