package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
import static com.rs.game.player.client.Native950DivinationHall.*;
/** Native5828 immutable item progress plus actual harvest, bank, retrieval and callback-safe replacement. */
public final class Native950DivinationHallTooltipAcceptance {
    static int checks;static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Hall item hover: "+checks+" checks; exact native jar/named/generic fields, live harvest, immutable snapshots, full/partial/bank/relog and banked-bot recovery custody.");System.exit(0);
    }
    static int val(Native950Containers.Snapshot s,int slot){int[] v=s.itemVariables()[slot];return v==null||v.length==0?-1:v[1];}
    static void publish(Native950QuestTestFixture f)throws Exception{java.lang.reflect.Method m=Native950Interactions.class.getDeclaredMethod("sendInventory");m.setAccessible(true);m.invoke(f.input);f.drain();}
    static void run()throws Exception{
        Native950DivinationSkills11Acceptance.fresh();Native950DivinationHallTooltip.verify();Native950QuestTestFixture f=new Native950QuestTestFixture("hall-hover-a",HALL_ARRIVAL);
        try{f.level(Skills.DIVINATION,99);Native950Containers c=Native950Skilling.containers(f.player);f.clearInventory();f.give(JAR_PARTIAL,1);
            State s=new State();s.welcomed=true;s.botIssued=true;save(f.player,s);
            for(int n:new int[]{0,1,137,999}){s.jarProgress=n;save(f.player,s);f.frames.clear();publish(f);check(val(c.inventorySnapshot(),0)==n*10,"Native10000 jar scale "+n);check(full(f,93,0)==n*10,"Actual container93 jar fields "+n);}
            Native950Containers.Snapshot before=c.inventorySnapshot();s.jarProgress=50;save(f.player,s);Native950Containers.Snapshot after=c.inventorySnapshot();check(val(before,0)==9990&&val(before.detachedCopy(),0)==9990&&!before.same(after)&&before.sameState(after,0),"Immutable display metadata changes separately from item custody");
            f.frames.clear();f.player.getInventory().refresh(0);f.drain();check(partial(f,93,0)==500,"Actual partial update carries jar progress");
            for(int tier=0;tier<5;tier++){f.clearInventory();f.give(NAMED_BOTS[tier],1);s.botsDone=tier;s.botIssued=true;
                for(int n:new int[]{0,1,249,250}){s.botCount[tier]=n;save(f.player,s);check(val(c.inventorySnapshot(),0)==n,"Named bot native count "+tier+"/"+n);f.frames.clear();publish(f);check(full(f,93,0)==n,"Named bot full packet "+tier+"/"+n);}
                s.botIssued=false;save(f.player,s);check(val(c.inventorySnapshot(),0)==0,"Unissued bot has no recovered data");s.botIssued=true;
            }
            f.clearInventory();f.give(BACKUP_BOT,1);s.botsDone=5;s.botIssued=true;for(int i=0;i<5;i++)s.botCount[i]=i*10;save(f.player,s);int packed=0;for(int i=0;i<5;i++)packed|=i*10<<(i*6);check(val(c.inventorySnapshot(),0)==packed,"Five independent six-bit generic fields");
            for(int i=0;i<5;i++)s.botCount[i]=50;save(f.player,s);check(val(c.inventorySnapshot(),0)==(50|(50<<6)|(50<<12)|(50<<18)|(50<<24)),"All generic memories completed at50 each");
            check(Native950ItemVariables.of(new Item(BACKUP_BOT)).length==0,"Context-free preview cannot borrow another player's progress");f.player.getInventory().getItem(0).setCharges(4);check(val(c.inventorySnapshot(),0)==-1,"Unexpected typed item has no invented projection");f.player.getInventory().getItem(0).setCharges(0);
            s.botsDone=0;s.botCount[0]=123;s.botIssued=true;s.jarProgress=0;save(f.player,s);f.clearInventory();f.give(NAMED_BOTS[0],1);byte[] bankProgress=state(f.player).encode();
            check(c.deposit(0,NAMED_BOTS[0],1).moved==1,"Partially recovered bot can bank");check(val(c.bankSnapshot(),0)==123,"Bank metadata retains recovery");
            f.talk(archivist());check(String.valueOf(f.text(1184,10)).contains("How do you expect me to analyse")&&f.amount(NAMED_BOTS[0])==0&&Arrays.equals(bankProgress,state(f.player).encode()),"Actual Talk refuses duplicate banked bot and preserves progress");f.player.getDialogueManager().finishDialogue();
            f=f.relog("hall-hover-b");c=Native950Skilling.containers(f.player);check(val(c.bankSnapshot(),0)==123&&state(f.player).botCount[0]==123,"Real save/login retains banked bot projection");
            check(c.withdraw(0,NAMED_BOTS[0],1).moved==1&&val(c.inventorySnapshot(),0)==123,"Withdrawal restores carried progress");
            // Missing bot replacement is one guarded grant/reset. Controller-inserted bank custody cannot be duplicated.
            f.clearInventory();final Player player=f.player;final Item callbackBot=new Item(NAMED_BOTS[0],1);byte[] intact=state(player).encode();
            player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){player.getBank().bankTabs[0]=new Item[]{callbackBot};return true;}});
            issueBot(player,state(player));check(f.amount(NAMED_BOTS[0])==0&&player.getBank().bankTabs[0][0]==callbackBot&&Arrays.equals(intact,state(player).encode()),"Callback-created banked bot and original progress preserved");player.getControlerManager().forceStop();player.getBank().bankTabs[0]=new Item[0];
            issueBot(player,state(player));check(f.amount(NAMED_BOTS[0])==1&&state(player).botCount[0]==0&&state(player).botIssued,"Lost bot replacement resets recovery only after committed delivery");
            f.give(JAR_EMPTY,1);f.approachNpc(memories(Memory.LUSTROUS).get(0));f.frames.clear();f.npcClick(memories(Memory.LUSTROUS).get(0),1);for(int i=0;i<10&&state(player).botCount[0]==0;i++)f.run(1);player.getActionManager().forceStop();f.run(1);
            check(state(player).botCount[0]>0&&state(player).jarProgress>0,"Actual encrypted memory harvest fills both current jar and bot");check(full(f,93,f.slot(NAMED_BOTS[0]))==state(player).botCount[0]&&full(f,93,f.slot(JAR_PARTIAL))==state(player).jarProgress*10,"Live automatic container observation publishes both changing fields");
            byte[] saved=Native950FeatureState.stored(player).get(TAG);Native950FeatureState.put(player,TAG,new byte[]{99});check(val(c.inventorySnapshot(),f.slot(JAR_PARTIAL))==-1&&Native950FeatureState.stored(player).get(TAG)[0]==99,"Unknown progress version stays untouched and unpublished");Native950FeatureState.put(player,TAG,saved);
        }finally{f.close();Native950DivinationHall.resetWorld();}
    }
    static int full(Native950QuestTestFixture f,int container,int slot)throws Exception{
        Native950QuestTestFixture.Frame last=null;for(Native950QuestTestFixture.Frame x:f.frames)if(x.kind==ServerPacket.UPDATE_INV_FULL&&((x.body[0]&255)<<8|(x.body[1]&255))==container)last=x;check(last!=null,"Full native item frame exists");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(last.body));in.readUnsignedShort();int flags=in.readUnsignedByte(),size=in.readUnsignedShort(),result=-1;
        for(int i=0;i<size;i++){in.readUnsignedByte();in.readUnsignedShort();int amount=in.readUnsignedByte();if(amount==255)in.readInt();int n=(flags&2)!=0?in.readUnsignedByte():0;for(int j=0;j<n;j++){int id=in.readUnsignedShort(),value=in.readInt();if(i==slot&&id==0)result=value;}}
        check(in.available()==0,"Full item frame boundary");return result;
    }
    static int partial(Native950QuestTestFixture f,int container,int slot)throws Exception{
        Native950QuestTestFixture.Frame last=null;for(Native950QuestTestFixture.Frame x:f.frames)if(x.kind==ServerPacket.UPDATE_INV_PARTIAL&&((x.body[0]&255)<<8|(x.body[1]&255))==container)last=x;check(last!=null,"Partial native item frame exists");
        DataInputStream in=new DataInputStream(new ByteArrayInputStream(last.body));in.readUnsignedShort();int flags=in.readUnsignedByte(),result=-1;
        while(in.available()>0){int i=in.readUnsignedByte();if(i>=128)i=((i-128)<<8)|in.readUnsignedByte();int id=(in.readUnsignedByte()<<16)|in.readUnsignedShort();if(id>0){int amount=in.readUnsignedByte();if(amount==255)in.readInt();int n=(flags&2)!=0?in.readUnsignedByte():0;for(int j=0;j<n;j++){int key=in.readUnsignedShort(),value=in.readInt();if(i==slot&&key==0)result=value;}}}return result;
    }
}
