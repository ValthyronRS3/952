package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.Dialogue;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual encrypted item-on-NPC movement and exact clicked-pair custody. */
public final class Native950LeprechaunApproachAcceptance {
    static int checks;
    static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
    public static void main(String[]args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        System.setProperty(Native950Cities.OVERLAY_PROPERTY,"true");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS leprechaun item approach: "+checks+" checks; actual actor/movement, tools, notes, source/actor/controller/close/reset custody and native763 unchanged");System.exit(0);
    }
    static void reset(Native950QuestTestFixture f,NPC n){f.input.walking();f.player.getControlerManager().forceStop();f.player.getDialogueManager().finishDialogue();f.clearInventory();Native950FeatureState.put(f.player,5,null);f.approachNpc(n);f.run(2);f.frames.clear();}
    static void remote(Native950QuestTestFixture f,NPC n){
        for(int radius=5;radius<=7;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
            if(Math.max(Math.abs(dx),Math.abs(dy))!=radius||!World.isFloorFree(n.getPlane(),n.getX()+dx,n.getY()+dy,1))continue;
            f.move(n.getX()+dx,n.getY()+dy,n.getPlane());
            int count=com.rs.game.route.RouteFinder.findRoute(0,f.player.getX(),f.player.getY(),f.player.getPlane(),1,Native950NpcReach.strategy(n),false);
            if(count>0&&!com.rs.game.route.RouteFinder.lastIsAlternative()&&f.view.canInteract(f.player,n.getIndex()))return;
        }throw new AssertionError("No reachable remote fixture");
    }
    static void use(Native950QuestTestFixture f,NPC n,int id){f.run(1);f.sync();f.frames.clear();f.useItemOnNpc(id,n);}
    static int stored(Native950QuestTestFixture f,int row){return Native950Leprechaun.stored(f.player,row);}
    static void run()throws Exception{
        NPC n=Native950LeprechaunPotionsAcceptance.population();
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("lepwalk62",new WorldTile(2953,2907,0))){
            for(int id:new int[]{1925,1926,5336,7409,1942,199,249}){
                reset(f,n);f.give(id,id==1926?7:1);remote(f,n);WorldTile from=new WorldTile(f.player);Item source=f.player.getInventory().getItem(f.slot(id));
                use(f,n,id);check(f.amount(id)==source.getAmount(),"No item removed before approach "+id);check(f.player.hasWalkSteps(),"Click queued actual walking "+id);
                f.run(30);check(!from.matches(f.player)&&Native950Leprechaun.ready(f.player,n),"Player actually reached actor "+id);
                if(id==1925||id==1926)check(stored(f,1)==(id==1926?7:1)&&f.amount(id)==0,"Approached bucket storage "+id);
                if(id==5336)check(Native950Leprechaun.read(f.player).can==5336&&f.amount(id)==0,"Precise watering-can form after walk");
                if(id==7409)check(Native950Leprechaun.read(f.player).item(13)==7409&&f.amount(id)==0,"Magic secateurs after walk");
                if(id==1942||id==199||id==249)check(f.amount(id)==0&&f.amount(id+1)==1,"Actual noted output after walk "+id);
                int count=stored(f,1);f.run(5);check(stored(f,1)==count,"Completion not replayed "+id);
            }
            // Exact source replacement/mutation during travel must not consume a new equivalent item.
            for(int mode=0;mode<5;mode++){
                reset(f,n);f.give(1926,7);remote(f,n);int slot=f.slot(1926);Item source=f.player.getInventory().getItem(slot);use(f,n,1926);
                if(mode==0)f.player.getInventory().items.set(slot,new Item(1926,7));
                if(mode==1)source.setAmount(6);
                if(mode==2)f.input.walking();
                if(mode==3)f.player.reset(true);
                if(mode==4)f.player.getControlerManager().startControler(new Controller(){public void start(){}});
                f.run(30);check(stored(f,1)==0&&f.amount(1926)==(mode==1?6:7),"Travel replacement/count/cancel/reset/controller refused "+mode);
                java.lang.reflect.Field pending=Native950Interactions.class.getDeclaredField("pendingLeprechaunUse");pending.setAccessible(true);check(pending.get(f.input)==null,"Invalid approach releases clicked pair "+mode);
            }
            reset(f,n);f.give(1925,1);remote(f,n);WorldTile npcAt=new WorldTile(n);use(f,n,1925);n.setLocation(n.transform(1,0,0));World.updateEntityRegion(n);f.run(30);
            check(stored(f,1)==0&&f.amount(1925)==1,"Actor relocation while approaching refuses former clicked position");n.setLocation(npcAt);World.updateEntityRegion(n);
            reset(f,n);f.player.getInventory().items.set(0,new Item(1925,1,7));remote(f,n);use(f,n,1925);f.run(30);check(stored(f,1)==0&&f.player.getInventory().getItem(0).getCharges()==7,"Metadata source never enters ordinary storage");
            // Controller item-on-NPC decision is now applied once, at arrival, before inventory callbacks.
            for(int mode=0;mode<9;mode++){
                reset(f,n);f.give(1926,7);remote(f,n);final int m=mode,slot=f.slot(1926);final int[] calls={0};
                final WorldTile actorAt=new WorldTile(n);final Native950Containers containers=Native950Skilling.containers(f.player);
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemOnNPC(NPC npc,Item item){
                    calls[0]++;if(m==0)return false;if(m==1)player.getInventory().items.set(slot,new Item(item.getId(),item.getAmount()));
                    if(m==2)item.setAmount(6);if(m==3)player.getControlerManager().forceStop();if(m==4)f.input.walking();
                    if(m==5)player.reset(true);if(m==6){npc.setLocation(npc.transform(1,0,0));World.updateEntityRegion(npc);}
                    if(m==7)Native950Skilling.detach(player);
                    if(m==8)player.getDialogueManager().startDialogue(new Dialogue(){public void start(){sendOptionsDialogue("Other conversation","Stay","Leave");}public void run(int a,int b){}public void finish(){}});
                    return true;
                }});
                use(f,n,1926);f.run(30);check(calls[0]==1,"Controller callback happened once on arrival "+mode);
                check(stored(f,1)==0&&f.amount(1926)==(mode==2?6:7),"Item-on-NPC callback changed claim; nothing deposited "+mode);
                if(mode==6){n.setLocation(actorAt);World.updateEntityRegion(n);}if(mode==7)Native950Skilling.attach(f.player,containers);
            }
            for(int mode=0;mode<5;mode++){
                reset(f,n);f.give(1942,2);remote(f,n);final int m=mode,slot=f.slot(1942);final int[] decisions={0};
                f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){
                    decisions[0]++;if(m==0)return false;if(m==1)f.input.walking();if(m==2)player.reset(true);
                    if(m==3)player.getInventory().items.set(slot,new Item(id));if(m==4)Native950FeatureState.put(player,60021,new byte[]{1});return true;
                }});
                use(f,n,1942);f.run(30);check(decisions[0]==1,"Inventory callback reached once "+mode);check(f.amount(1942)==2&&f.amount(1943)==0,"Output transaction refuses reentrancy "+mode);
            }
            reset(f,n);f.give(1925,1);remote(f,n);final int[] calls={0};f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processItemOnNPC(NPC npc,Item item){calls[0]++;return true;}});
            use(f,n,1925);f.run(30);check(calls[0]==1&&stored(f,1)==1&&f.amount(1925)==0,"Permitted controller completes exactly once");
            reset(f,n);f.give(1511,1);remote(f,n);use(f,n,1511);f.run(30);check(f.amount(1511)==1&&f.dialogue()==1184&&f.text(1184,10).contains("no banknotes"),"Unsupported item reaches genuine refusal without consumption");
            reset(f,n);f.give(20012,1);remote(f,n);use(f,n,20012);f.run(30);check(f.amount(20012)==1&&!Native950InventionScreens.isOpen(f.player,763),"Unproven potion shortcut remains absent");
            reset(f,n);f.give(20012,1);Native950LeprechaunPotionsAcceptance.open(f,n);Native950LeprechaunPotionsAcceptance.click(f,1,true,1);check(Native950LeprechaunPotions.stock(f.player)[1]==1&&f.amount(20012)==0,"Proven Exchange/native763 path still works");
        }
    }
}
