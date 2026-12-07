package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationHall.*;
/** Original recovery1243, actual encrypted Check-recovery and native buttons, earned state and source lifetime. */
public final class Native950DivinationHallUiAcceptance {
    static int checks,inputs;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS Archivist native1243: "+checks+" checks / "+inputs+" encrypted inputs; six earned stages, original53pins, current recovery refresh and source/controller/close custody. No rendered-client or cinematic/voice claim.");System.exit(0);
    }
    static void open(Native950QuestTestFixture f,NPC n){f.approachNpc(n);f.frames.clear();f.npcClick(n,3);inputs++;f.run(3);check(Native950DivinationHallUi.isOpen(f.player),"Encrypted Check-recovery mounted");}
    static void click(Native950QuestTestFixture f,int row){f.button(1243,2+row*5,1,-1,-1);inputs++;f.run(1);}
    static void run()throws Exception{
        Native950DivinationSkills11Acceptance.fresh();Native950DivinationHallUi.verify();
        try(Native950QuestTestFixture f=new Native950QuestTestFixture("hall-native-ui",HALL_ARRIVAL)){
            f.level(Skills.DIVINATION,99);NPC n=archivist();check(n!=null,"Actual Hall Archivist");
            for(int recovered=0;recovered<=5;recovered++){
                State s=new State();s.welcomed=true;s.botsDone=recovered;s.botIssued=false;s.coresSeen=(1<<recovered)-1;s.jarProgress=137;save(f.player,s);f.clearInventory();
                byte[] before=s.encode();double xp=f.xp(Skills.DIVINATION);open(f,n);
                check(f.opened(1477,736,1243)&&f.player.getVarsManager().getBitValue(40686)==recovered+1,"Authored face/state uses strict greater-than row threshold "+recovered);
                check(Native950HunterMarkShopAcceptance.script(f,4476),"Original five-panel initializer "+recovered);
                check(Arrays.equals(before,state(f.player).encode())&&f.xp(Skills.DIVINATION)==xp,"Read-only without holding bot "+recovered);
                for(int locked=recovered;locked<5;locked++){click(f,locked);check(Native950DivinationHallUi.isOpen(f.player)&&Arrays.equals(before,state(f.player).encode()),"Unrecovered forged button refused "+locked);}
                f.button(1243,2,2,-1,-1);inputs++;f.button(1243,2,1,0,-1);inputs++;f.button(1243,2,1,-1,42902);inputs++;
                check(Native950DivinationHallUi.isOpen(f.player)&&Arrays.equals(before,state(f.player).encode()),"Wrong op/slot/item refused");
                f.button(1243,31,1,-1,-1);inputs++;check(!Native950DivinationHallUi.isOpen(f.player),"Native X closes");
                for(int row=0;row<recovered;row++){open(f,n);click(f,row);check(!Native950DivinationHallUi.isOpen(f.player)&&Arrays.equals(before,state(f.player).encode())&&f.xp(Skills.DIVINATION)==xp,"Unlocked view delegates baseline without duplicate XP "+row);}
            }
            State s=state(f.player);s.botsDone=0;s.coresSeen=0;save(f.player,s);open(f,n);s.botsDone=1;s.coresSeen=1;save(f.player,s);f.run(1);
            check(Native950DivinationHallUi.isOpen(f.player)&&f.player.getVarsManager().getBitValue(40686)==2,"Actual recovery change refreshes existing screen");
            f.input.walking();check(!Native950DivinationHallUi.isOpen(f.player),"Walking closes recovery owner");open(f,n);f.player.setLocation(new WorldTile(3217,3258,0));f.run(1);check(!Native950DivinationHallUi.isOpen(f.player),"Remote screen retired");
            f.approachNpc(n);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){return a!=1243;}});
            open(f,n);click(f,0);check(Native950DivinationHallUi.isOpen(f.player),"Controller veto retains owned panel");Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processButtonClick(int a,int b,int c,int d,int e){if(a==1243){State x=state(player);x.jarProgress++;save(player,x);}return true;}});
            open(f,n);int jar=state(f.player).jarProgress;click(f,0);check(Native950DivinationHallUi.isOpen(f.player)&&state(f.player).jarProgress==jar+1,"Callback state mutation retained; selected action refused");Native950InventionScreens.closeAll(f.player);f.player.getControlerManager().forceStop();
            f.approachNpc(n);f.player.getActionManager().setAction(new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 10;}public void stop(Player p){Native950InventionScreens.openCentral(p,1709,512,334);}});
            check(!Native950DivinationHallUi.open(f.player,n)&&Native950InventionScreens.isOpen(f.player,1709),"Cleanup-created modal preserved");Native950InventionScreens.closeAll(f.player);
            open(f,n);java.lang.reflect.Field key=Native950InventionScreens.class.getDeclaredField("KEY");key.setAccessible(true);
            f.player.getTemporaryAttributtes().put(key.get(null),new Native950InventionScreens.Central(1243,f.channel));Native950DivinationHallUi.close(f.player);
            check(Native950InventionScreens.isOpen(f.player,1243),"Stale close preserves replacement same-face owner");Native950InventionScreens.closeAll(f.player);
            f.approachNpc(n);check(!Native950DivinationHallUi.open(f.player,NPC.createNative950(ARCHIVIST,new WorldTile(n),1)),"Unregistered same-id NPC cannot own recovery");
            open(f,n);f.closeModal();check(Native950DivinationHallUi.isOpen(f.player),"Initial native CloseModal settling packet retained");
        }finally{Native950DivinationHall.resetWorld();}
    }
}
