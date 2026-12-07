package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.hitbar.HitBar;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Actual cache, encrypted station input, ordinary progress action and literal headbar wire. */
public final class Native950TailoringFocusAcceptance {
    private static int checks; private static java.util.List<HitBar> lastBars; private static Native950Hitbars.Result lastResult;
    private static long now=100000;
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
                Native950Tailoring.clock=()->now;
                run(f);
            } finally {Native950Tailoring.clock=System::currentTimeMillis;}
            return null;
        }).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: native Tailoring focus "+checks+" checks; live rendering remains unverified");
    }
    private static void run(Native950ProductionUiAcceptance.Fixture f) {
        Native950TailoringGauge.verifyCacheBindings();
        for(int level:new int[]{100,103,107}) {
            f.clear();f.level(Skills.CRAFTING,level);piece(f);
            WorldObject dummy=f.station(Native950Tailoring.DUMMY);
            f.object(dummy,1);run(f,2);
            Native950Tailoring.Work work=work(f);
            check(work!=null,"Encrypted Craft starts original Tailoring action");
            open(f,work);
            long duration=level==100?5400:level==103?7200:9000;
            check(work.windowLength==duration&&work.windowEnds==now+duration,"Level controls focus duration "+level);
            check(Native950Tailoring.progress(item(f))==1100,"First window opens after ten ordinary cycles");
            gauge(f,255,false);
            check(Arrays.equals(wire(f),hex("40 80 ff 34 00 00 01 00")),"Actual player mask carries authored full bar52");
            byte[] immutable=wire(f);
            now+=duration/2;run(f,1);gauge(f,127,false);
            check(Arrays.equals(wire(f),hex("40 80 ff 34 00 00 81 00")),"Actual player mask carries half countdown");
            check(Arrays.equals(immutable,hex("40 80 ff 34 00 00 01 00")),"Previous mask remains immutable");
            int progress=Native950Tailoring.progress(item(f));
            f.object(dummy,1);run(f,5);
            check(Native950Tailoring.progress(item(f))==progress+20+Native950Tailoring.focusProgress(level),"Focus click awards bonus once on next progress cycle: "+progress+" -> "+Native950Tailoring.progress(item(f)));
            gauge(f,0,true);
            check(Native950Tailoring.miscuts(item(f))==0,"Successful focus avoids miscut");
        }
        f.clear();f.level(Skills.CRAFTING,100);piece(f);
        WorldObject dummy=f.station(Native950Tailoring.DUMMY);f.object(dummy,1);run(f,2);Native950Tailoring.Work work=work(f);open(f,work);
        now=work.windowEnds+1;run(f,1);gauge(f,0,true);
        check(Arrays.equals(wire(f),hex("40 80 ff 34 ff ff")),"Expired focus writes explicit native removal");
        run(f,4);check(Native950Tailoring.miscuts(item(f))==1,"Missed window records one miscut");
        f.clear();piece(f);f.object(dummy,1);run(f,2);open(f,work(f));
        int before=Native950Tailoring.progress(item(f));f.input.walking();gauge(f,0,true);now+=20000;run(f,5);
        check(Native950Tailoring.progress(item(f))==before&&Native950Tailoring.miscuts(item(f))==0,"Walking removes bar and avoids a miscut without bonus");
        f.clear();piece(f);f.object(dummy,1);run(f,2);open(f,work(f));
        World.removeObject(dummy);WorldObject replacement=new WorldObject(dummy);World.spawnObject(replacement);f.stations.add(replacement);
        run(f,1);gauge(f,0,true);check(work(f)==null,"Replacing the actual station retires active focus work");
        before=Native950Tailoring.progress(item(f));f.object(replacement,1);run(f,5);
        check(Native950Tailoring.progress(item(f))==before+20,"Replacement with identical ID and tile cannot inherit old focus bonus");
        f.clear();piece(f);f.object(replacement,1);run(f,2);open(f,work(f));f.input.walking();
        WorldObject other=f.station(Native950Tailoring.DUMMY);before=Native950Tailoring.progress(item(f));f.object(other,1);run(f,5);
        check(Native950Tailoring.progress(item(f))==before+20,"Another same-ID dummy cannot inherit focus opportunity");
        f.clear();f.level(Skills.CRAFTING,99);piece(f);f.object(other,1);run(f,2);work=work(f);open(f,work);
        check(Native950Tailoring.progress(item(f))==1100,"Below-level focus requires twenty half-progress cycles");
        check(work.windowLength==5400,"Below-level focus retains default window length");
        f.input.walking();gauge(f,0,true);
        f.clear();f.level(Skills.CRAFTING,100);f.give(59006,1);f.give(1734,1000);
        Item draft=f.player.getInventory().getItem(f.slot(59006));draft.setCharges(Native950Tailoring.pack(59038,0,0));draft.generateUUID();
        WorldObject table=f.station(Native950Tailoring.DRAFTING_TABLE);f.object(table,1);run(f,2);open(f,work(f));gauge(f,255,false);
        check(Native950Tailoring.progress(f.player.getInventory().getItem(f.slot(59006)))==200,"Drafting table uses the same ten-cycle gauge");
        run(f,35);gauge(f,0,true);
        check(f.amount(59006)==0&&f.amount(59009)==1,"Finishing the drafting stage explicitly removes focus gauge");
        f.clear();piece(f);other=f.station(Native950Tailoring.DUMMY);f.object(other,1);run(f,2);open(f,work(f));before=Native950Tailoring.progress(item(f));
        Native950Tailoring.use(f.player,other,1,null);run(f,4);
        check(Native950Tailoring.progress(item(f))==before+40,"Direct active-station focus also transfers one bonus safely");
        gauge(f,0,true);
    }
    private static void piece(Native950ProductionUiAcceptance.Fixture f) {
        f.give(59011,1);f.give(1734,1000);Item item=item(f);item.setCharges(Native950Tailoring.pack(59062,0,900));item.generateUUID();run(f,2);
    }
    private static Item item(Native950ProductionUiAcceptance.Fixture f){return f.player.getInventory().getItem(f.slot(59011));}
    private static Native950Tailoring.Work work(Native950ProductionUiAcceptance.Fixture f){Object action=f.player.getActionManager().getAction();return action instanceof Native950Tailoring.Work?(Native950Tailoring.Work)action:null;}
    private static void open(Native950ProductionUiAcceptance.Fixture f,Native950Tailoring.Work work){check(work!=null,"Work remains live");for(int i=0;i<85&&work.windowEnds<0;i++)run(f,1);check(work.windowEnds>now,"A timed focus opportunity opens");}
    private static void gauge(Native950ProductionUiAcceptance.Fixture f,int fill,boolean removal){int n=0;capture(f);for(HitBar bar:lastBars)if(bar instanceof Native950TailoringGauge){n++;Native950TailoringGauge gauge=(Native950TailoringGauge)bar;check(gauge.getPercentage()==fill&&gauge.isRemoval()==removal,"Countdown/removal state "+fill+"/"+removal);}check(n==1,"One gauge queued per tick");Native950Hitbars.Result result=lastResult;check(result.refusals()==0&&result.playerBars().size()==1&&result.npcBars().isEmpty(),"Focus gauge is immutable player-only state");}
    private static byte[] wire(Native950ProductionUiAcceptance.Fixture f){capture(f);Native950Hitbars.Result r=lastResult;return Native950PlayerMasks.encode(Native950PlayerMasks.builder().hits(java.util.Collections.<Native950PlayerMasks.Hit>emptyList(),r.playerBars()).build());}
    private static void capture(Native950ProductionUiAcceptance.Fixture f){if(!f.player.getNextHitBars().isEmpty()){lastBars=new java.util.ArrayList<>(f.player.getNextHitBars());lastResult=Native950Hitbars.fromRunningCache(f.player);}}
    private static void run(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){f.input.beginTick();f.player.processEntity();f.player.processEntityUpdate();f.input.afterMovement();capture(f);f.channel.write(com.rs.network.protocol.modern950.Native950Packets.tickEnd());f.drain();f.player.resetMasks();}}
    private static byte[] hex(String s){s=s.replace(" ","");byte[] b=new byte[s.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return b;}
    private static void check(boolean condition,String text){checks++;if(!condition)throw new AssertionError(text);}
}
