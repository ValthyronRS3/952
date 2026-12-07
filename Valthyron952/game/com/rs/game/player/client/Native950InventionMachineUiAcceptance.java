package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import com.rs.game.player.client.Native950InventionMachines.Type;
import com.rs.game.player.client.Native950InventionMachines.Machine;
import com.rs.game.player.client.Native950InventionMachines.State;

/** Actual cache objects and encrypted1901/1902 actions; physical item/state conservation and stale input checks. */
public final class Native950InventionMachineUiAcceptance {
    static int checks;static long hour=900000;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static void button(Native950InventionP2Fixture f,int face,int c,int slot,int id,int op){f.run(1);f.button(face,c,slot,id,op);f.run(1);}
    static void button(Native950InventionP2Fixture f,int face,int c){button(f,face,c,-1,-1,1);}
    static int stored(Player p,int h,int id){Machine m=Native950InventionMachines.machine(p,h);int n=0;for(int i=0;i<3;i++)if(m.inId[i]==id)n+=m.inAmount[i];return n;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{
            try(Native950InventionP2Fixture f=new Native950InventionP2Fixture("machine-ui")){run(f);}return null;
        }).get(180,TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed()==0,"Scheduler errors");
        System.out.println("PASS: "+checks+" native machine UI checks; build layout, manage, quantity custody, caps, hourly production and save.");
    }
    static WorldObject find(Native950InventionP2Fixture f,int id){for(int x=6158;x<6180;x++)for(int y=1055;y<1078;y++){
        WorldObject o=f.objectAt(id,x,y,0);if(o!=null)return o;}throw new AssertionError("Missing guild object "+id);}
    static void contact(Native950InventionP2Fixture f,WorldObject object){Native950InventionScreens.closeAll(f.player);
        for(int dx=-1;dx<=object.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=object.getDefinitions().sizeY;dy++){
            WorldTile tile=object.transform(dx,dy,0);if(!com.rs.game.World.isFloorFree(0,tile.getX(),tile.getY(),1))continue;
            f.place(tile);if(Native950Mining.current(object)&&Native950Mining.inReach(f.player,object)){f.run(2);return;}}
        throw new AssertionError("No contact "+object);}
    static void manage(Native950InventionP2Fixture f,WorldObject object){contact(f,object);f.object(object,1);f.run(5);
        check(Native950InventionMachineUi.opened(f.player)&&Native950InventionMachineUi.view(f.player).face==1902,"Encrypted Manage opens1902 "+f.messages);}
    static boolean bounds(Native950InventionP2Fixture.Script script,int component,int width,int height){
        return script.id==11145&&Arrays.equals(script.args,new Object[]{width,height,0,0,(1477<<16)|component});}
    static void buildLayout(Native950InventionP2Fixture f){
        // CS13678 puts names at x70 and two cost columns against the list's right edge.
        // The list is W-294: the old 512px host left only218px and overlaid those fields.
        int layout=-1,init=-1,wrapper=-1,host=-1;
        for(int i=0;i<f.scripts.size();i++){
            Native950InventionP2Fixture.Script script=f.scripts.get(i);
            if(script.id==1364)layout=i;
            if(bounds(script,733,768,350))wrapper=i;
            if(bounds(script,736,768,334))host=i;
            if(script.id==13677){init=i;break;}
        }
        check(init>=0&&layout>=0&&wrapper>layout&&host>wrapper&&host<init,
                "Build bounds must be restored after root layout and before creating native machine rows");
        check(f.count(13677)==1&&Arrays.equals(f.last(13677).args,new Object[]{1901<<16,(1901<<16)|1}),
                "Build list initialized once on its native click parent and row canvas");
        check(f.last(13680)!=null&&f.last(13680).i(0)==Native950InventionMachineUi.view(f.player).selectedRow,
                "Initial native detail selection matches the server row");
    }
    static void stableBuildTicks(Native950InventionP2Fixture f){
        Native950InventionMachineUi.View view=Native950InventionMachineUi.view(f.player);
        Type selected=view.selected;int row=view.selectedRow;
        byte[] machines=Native950InventionMachines.encode(Native950InventionMachines.state(f.player));
        f.reset();f.run(3);
        check(f.scripts.stream().filter(s->bounds(s,733,768,350)).count()==3
                &&f.scripts.stream().filter(s->bounds(s,736,768,334)).count()==3,
                "Each build tick restores both ancestors without waiting for a client window report");
        check(f.count(13677)==0&&f.count(13680)==0&&f.count(1364)==0&&f.opens.isEmpty()&&f.closes.isEmpty(),
                "Bounds maintenance does not rebuild rows, reset detail/scroll state or remount interfaces");
        check(Native950InventionMachineUi.view(f.player)==view&&view.selected==selected&&view.selectedRow==row
                &&Arrays.equals(machines,Native950InventionMachines.encode(Native950InventionMachines.state(f.player))),
                "Bounds maintenance preserves selected machine and economic state");
    }
    static void noBuildMaintenance(Native950InventionP2Fixture f,String when){
        f.reset();f.run(2);
        check(f.count(11145)==0&&f.count(13677)==0&&f.count(13680)==0,
                "Build sizing/list scripts stop "+when);
    }
    static void run(Native950InventionP2Fixture f){Player p=f.player;f.inventor();Native950InventionDiscovery.discoverAll(p);
        Native950InventionMachines.clockHour=()->hour;Native950InventionMachines.forget(p);
        int[] materials=new int[Native950Invention.MATERIAL_SLOTS];Arrays.fill(materials,5000);Native950Invention.restoreMaterials(p,materials);
        f.place(new WorldTile(6168,1071,0));f.run(2);WorldObject gen=find(f,109779);contact(f,gen);
        double xp=p.getSkills().getXp(Skills.INVENTION);f.object(gen,1);f.run(4);
        check(Native950InventionMachineUi.opened(p)&&f.opened(1901),"Generator Build opens native1901");
        check(Native950InventionMachines.state(p).generator==0&&p.getSkills().getXp(Skills.INVENTION)==xp,"Opening build does not spend materials");
        check(p.getVarsManager().getBitValue(37615)==1,"Generator native hotspotID1");
        buildLayout(f);stableBuildTicks(f);
        button(f,1901,51);check(Native950InventionMachines.state(p).generator==0,"Machine construction waits five ticks");f.run(4);State state=Native950InventionMachines.state(p);
        check(state.generator==1&&p.getSkills().getXp(Skills.INVENTION)-xp==4250,"Build button constructs simple generator and pays WikiXP");
        check(!Native950InventionMachineUi.opened(p),"Completed generator build closes owned screen");
        noBuildMaintenance(f,"after completed build closes the screen");
        f.give(36390,10);f.run(2);f.object(gen,1);f.run(4);check(state.charge==30000,"Existing native Add charges consumes10 divine charges");
        WorldObject hotspot=find(f,109780);contact(f,hotspot);f.reset();f.object(hotspot,1);f.run(4);
        check(Native950InventionMachineUi.opened(p)&&p.getVarsManager().getBitValue(37615)==2,"Machine hotspot opens build using DBhotspot2");
        buildLayout(f);
        // Another feature can replace the registered host before this view's next tick.
        p.getInterfaceManager().unregisterNativeOpen(1901);
        p.getInterfaceManager().registerNativeOpen(500,1477,736);
        noBuildMaintenance(f,"when a foreign interface owns the central host");
        check(Native950InventionMachineUi.view(p)==null&&p.getInterfaceManager().getInterfaceParentId(500)==((1477<<16)|736)
                &&f.opens.isEmpty()&&f.closes.isEmpty(),"Retiring stale build leaves the replacement interface mounted");
        p.getInterfaceManager().unregisterNativeOpen(500);
        f.reset();f.object(hotspot,1);f.run(4);buildLayout(f);
        button(f,1901,0,6,-1,1);check(Native950InventionMachineUi.view(p).selected==Type.ALCHEMISER,"Native dynamic row selects Alchemiser");
        stableBuildTicks(f);
        button(f,1901,51);f.run(4);check(state.hotspots[0].type==Type.ALCHEMISER&&state.powerUsed()==20,"Selected machine constructed");
        manage(f,hotspot);check(p.getVarsManager().getBitValue(37614)==15,"Native current-machine field");
        noBuildMaintenance(f,"while the management screen is open");
        check(p.getVarsManager().getBitValue(37612)==100&&p.getVarsManager().getBitValue(37613)==20,"Native power allotment and use");
        button(f,1902,61);check(f.opens.stream().anyMatch(o->Arrays.equals(o,Native950Packets.openSub(1902,4,1903,false).payload()))&&p.getInterfaceManager().getInterfaceParentId(1903)==((1902<<16)|4),"Native machine help overlay");
        button(f,1903,61);check(!Native950InventionMachineUi.view(p).help&&Native950InventionMachineUi.opened(p),"Help Continue returns to live machine");
        f.give(1320,40);f.give(561,1600);f.give(554,7600);f.run(2);
        button(f,1902,51,f.slot(1320),1320,2);check(stored(p,0,Native950Invention.baseItem(1320))==1&&f.amount(1320)==39,"Deposit-one preserves39 noted rune scimitars: stored="+stored(p,0,Native950Invention.baseItem(1320))+",held="+f.amount(1320)+",open="+Native950InventionMachineUi.opened(p)+",messages="+f.messages+",ids="+Arrays.toString(state.hotspots[0].inId));
        button(f,1902,51,f.slot(1320),1320,3);check(Native950InventionMachineUi.inputActive(p),"Deposit-X owns native numeric input");
        f.count(7L);f.run(1);check(stored(p,0,Native950Invention.baseItem(1320))==8&&f.amount(1320)==32,"Typed deposit seven");
        f.count(7L);check(stored(p,0,Native950Invention.baseItem(1320))==8,"Replayed count inert");
        button(f,1902,51,f.slot(561),561,1);button(f,1902,51,f.slot(554),554,1);
        Machine m=state.hotspots[0];check(m.nature==1500&&m.fire==7500&&f.amount(561)==100&&f.amount(554)==100,"Native secondary caps1500 nature/7500 fire");
        check(p.getVarsManager().getBitValue(37616)==1500&&p.getVarsManager().getBitValue(37617)==7500,"Native secondary bars publish exact balances");
        button(f,1902,14,1,561,2);check(m.nature==1499&&f.amount(561)==101,"Secondary icon Withdraw1: stored="+m.nature+",held="+f.amount(561)+",live="+Native950InventionMachines.machine(p,0).nature+",open="+Native950InventionMachineUi.opened(p));
        button(f,1902,14,3,554,3);f.count(20L);f.run(1);check(m.fire==7480&&f.amount(554)==120,"Secondary icon WithdrawX");
        button(f,1902,30,0,Native950Invention.baseItem(1320),2);check(stored(p,0,Native950Invention.baseItem(1320))==7&&f.amount(1320)==33,"Input Withdraw1 returns noted item");
        button(f,1902,30,0,Native950Invention.baseItem(1320),3);f.count(3L);f.run(1);check(stored(p,0,Native950Invention.baseItem(1320))==4&&f.amount(1320)==36,"Input WithdrawX returns three");
        button(f,1902,51,f.slot(1320),1320,3);f.give(995,1);f.count(9L);f.run(1);
        check(stored(p,0,Native950Invention.baseItem(1320))==4&&f.amount(1320)==36&&!Native950InventionMachineUi.inputActive(p),"Changed backpack cancels typed deposit without debit");
        button(f,1902,51,f.slot(1320),1320,3);f.send(io.netty.buffer.Unpooled.buffer(1).writeByte((11+f.clientCipher.getAsInt())&255));f.count(9L);f.run(1);check(stored(p,0,Native950Invention.baseItem(1320))==4,"Escape cancels typed input");
        button(f,1902,51,f.slot(1320),1320,3);f.count(-1L);check(stored(p,0,Native950Invention.baseItem(1320))==4,"Negative count refused");
        button(f,1902,51,f.slot(1320),1320,3);f.count(2147483648L);check(stored(p,0,Native950Invention.baseItem(1320))==4,"Overflow count refused");
        long charge=state.charge;int nature=m.nature,fire=m.fire;hour++;f.run(1);
        int coins=4*Native950MagicUtility.alchemyCoins(Native950Invention.baseItem(1320),true);
        check(m.inputTotal()==0&&m.outAmount[0]==coins&&state.charge==charge-23,"Hourly production refreshes live UI and chargesceil(45*4/8)");
        check(m.nature==nature-4&&m.fire==fire-20&&p.getVarsManager().getValue(7270)==0,"Hour consumes actual secondaries and native capacity drops0");
        button(f,1902,24,0,995,3);f.count(100L);f.run(1);check(m.outAmount[0]==coins-100&&f.amount(995)==101,"Output Withdraw-X transfers100coins");
        button(f,1902,44);check(m.outAmount[0]==0&&f.amount(995)==coins+1,"Native Withdraw Output claims remainder");
        // Full inventory cannot erase unprocessed items or secondary ingredients.
        f.clearInventory();f.give(1320,5);f.run(2);button(f,1902,51,f.slot(1320),1320,1);
        for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(1511));p.getInventory().refresh();f.run(2);
        int before=m.nature;button(f,1902,30,0,Native950Invention.baseItem(1320),1);button(f,1902,14,1,561,1);
        check(stored(p,0,Native950Invention.baseItem(1320))==5&&m.nature==before,"Full backpack preserves input and secondary balances");
        byte[] saved=Native950InventionMachines.encode(state);Native950FeatureState features=Native950FeatureState.capture(p);Native950InventionScreens.closeAll(p);
        features.restore(p);Native950InventionMachines.forget(p);check(Arrays.equals(saved,Native950InventionMachines.encode(Native950InventionMachines.state(p))),"Save/restore retains all machine custody");
        manage(f,hotspot);WorldTile at=new WorldTile(p);p.setLocation(at.transform(1,0,0));button(f,1902,14,1,561,1);
        check(!Native950InventionMachineUi.opened(p)&&Native950InventionMachines.machine(p,0).nature==before,"Walking rejects stale withdrawal");
        f.place(at);manage(f,hotspot);button(f,1902,5);check(!Native950InventionMachineUi.opened(p),"Native Close button");
        // A noted vial is admitted as a secondary; bounded counts survive family changes elsewhere.
        f.clearInventory();check(Native950InventionMachines.build(p,1,Type.POTION_PRODUCER),"Potion producer fixture");f.give(228,4000);f.run(2);
        check(Native950InventionMachines.deposit(p,1,228)==3750&&f.amount(228)==250,"Noted vials stored to exact potion capacity");
        check(Native950InventionMachines.withdrawSecondary(p,1,227,23)==23&&f.amount(228)==273,"Secondary vials withdraw noted");
        check(Native950InventionMachines.deposit(p,1,561)==0,"Potion machine refuses unrelated secondaries");
        int vials=Native950InventionMachines.machine(p,1).vials;
        p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
        check(Native950InventionMachines.withdrawSecondary(p,1,227,2)==0&&Native950InventionMachines.machine(p,1).vials==vials,"Controller refusal preserves machine secondaries");
        p.getControlerManager().removeControlerWithoutCheck();
        final int vialSlot=f.slot(228);final int vialCount=f.amount(228);
        p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){p.getInventory().items.set(vialSlot,new Item(228,vialCount));return true;}});
        check(Native950InventionMachines.deposit(p,1,228,2)==0&&Native950InventionMachines.machine(p,1).vials==vials,"Controller replacing an equal stack invalidates deposit custody");
        p.getControlerManager().removeControlerWithoutCheck();
        byte[] beforeRemoval=Native950InventionMachines.encode(Native950InventionMachines.state(p));
        p.getBank().bankTabs=new Item[][]{{new Item(554,Integer.MAX_VALUE)}};
        check(!Native950InventionMachines.remove(p,0)&&Arrays.equals(beforeRemoval,Native950InventionMachines.encode(Native950InventionMachines.state(p))),"Bank overflow preserves all machine contents and built type");
        check(p.getBank().bankTabs[0].length==1&&p.getBank().bankTabs[0][0].getAmount()==Integer.MAX_VALUE,"Failed multi-item refund does not partially add earlier inputs");
        int savedFire=Native950InventionMachines.machine(p,0).fire,savedNature=Native950InventionMachines.machine(p,0).nature;
        p.getBank().bankTabs=new Item[][]{new Item[0]};
        check(Native950InventionMachines.remove(p,0)&&Native950InventionMachines.machine(p,0).type==null,"Machine removal commits after complete bank refund");
        check(p.getBank().containsItem(554,savedFire)&&p.getBank().containsItem(561,savedNature)&&p.getBank().containsItem(Native950Invention.baseItem(1320),5),"Removal refunds inputs and both secondaries to bank");
        check(Native950InventionMachines.build(p,2,Type.AUTO_DISASSEMBLER),"Disassembler fixture");
        Machine disassembler=Native950InventionMachines.machine(p,2);
        int[] capStock=new int[Native950Invention.MATERIAL_SLOTS];capStock[0]=99998;capStock[1]=100000;
        Native950Invention.restoreMaterials(p,capStock);disassembler.materials[0]=7;disassembler.materials[1]=9;
        for(int i=0;i<28;i++)p.getInventory().items.set(i,new Item(1511));p.getInventory().refresh();f.run(1);
        check(Native950InventionMachines.withdrawProducts(p,2)==1&&f.amount(Native950InventionMachines.POUCH)==0,"Component pouch opens directly even with a full backpack");
        check(Native950Invention.materials(p)[0]==100000&&Native950Invention.materials(p)[1]==100000&&disassembler.materials[0]==0&&disassembler.materials[1]==0,"Component withdrawal respects per-material caps and clears output");
        byte[] custody=Native950InventionMachines.encode(Native950InventionMachines.state(p));
        check(Native950InventionMachines.validSaved(custody),"Normal machine custody validates");
        for(int i=0;i<custody.length;i++)check(!Native950InventionMachines.validSaved(Arrays.copyOf(custody,i)),"Truncated machine custody refused at "+i);
        check(!Native950InventionMachines.validSaved(Arrays.copyOf(custody,custody.length+1)),"Trailing machine custody refused");
        byte[] negative=custody.clone();negative[2]=(byte)255;
        check(!Native950InventionMachines.validSaved(negative),"Negative generator charge refused");
        Native950InventionMachines.machine(p,1).vials=200000;
        check(Native950InventionMachines.validSaved(Native950InventionMachines.encode(Native950InventionMachines.state(p))),"Legacy secondary balances above new deposit cap remain loadable");
    }
}
