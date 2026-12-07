package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.io.*;

/** Paired-cache, actual encrypted input and optional-save envelope; never writes a live profile. */
public final class Native950BeastsAcceptance {
    public static void main(String[] args)throws Exception{
        require(args.length==1,"Usage: Native950BeastsAcceptance <950 cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950Beasts.verifyCacheBindings();Native950BossRecords.verify();
        Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(120,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
    }
    private static void check(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
        java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("skillGuide");field.setAccessible(true);
        Native950Navigation nav=((Native950SkillGuide)field.get(f.input)).navigation();
        java.lang.reflect.Method open=Native950Navigation.class.getDeclaredMethod("open",int.class,int.class);open.setAccessible(true);
        Native950Beasts beasts=new Native950Beasts(f.player,f.channel,task->{Native950AchievementsUi.selectOnOpen(f.player,task);try{open.invoke(nav,0,4);}catch(Exception ex){throw new AssertionError(ex);}});
        nav.setPageListener(new Native950Navigation.PageListener(){
            public void opened(int menu,int page){beasts.opened(menu,page);}
            public void closed(int menu,int page){beasts.closed(menu,page);}
            public boolean handle(InterfaceAction action){return beasts.handle(action);}
        });
        f.nativeButton(1431,0,3,-1);f.nativeButton(1477,715,19,-1);f.drain();
        require(beasts.isOpen()&&nav.isPage(3,5),"Beasts was not activated by Adventures page5");
        require(f.scripts.contains(3371)&&f.scripts.contains(3869),"Native list/details initialization missing");
        require(Integer.valueOf(0).equals(f.varps.get(4517)),"BossInfo category not selected");
        com.rs.game.player.client.ui.Native950CacheReader reader=new com.rs.game.player.client.ui.Native950CacheReader.Flat();
        for(int i=0;i<Native950Beasts.size();i++){
            f.nativeButton(753,5,i,-1);f.drain();
            require(beasts.selectedBoss()==reader.enumInt(9031,i),"Wrong boss row "+i);
            f.nativeButton(753,72,-1,-1);f.drain();
            int expected=Native950BossRecords.ordinal(Native950BossRecords.BOSSES.get(beasts.selectedBoss()).log);
            require(beasts.collectionOpen()&&beasts.collectionOrdinal()==expected,"Boss collection did not open "+i);
            require(Integer.valueOf(2631).equals(f.varps.get(9212))&&Integer.valueOf(expected).equals(f.varps.get(9213)),"Wrong collection category/ordinal "+i);
            f.nativeButton(656,27,-1,-1);f.drain();require(!beasts.collectionOpen()&&beasts.isOpen(),"Collection close collapsed parent");
        }
        f.nativeButton(753,72,-1,-1);
        for(int i=0;i<Native950BossRecords.LOGS.length;i++){f.nativeButton(656,31,i,-1);f.drain();require(beasts.collectionOrdinal()==i,"Collection row failed "+i);}
        int lastLog=beasts.collectionOrdinal();f.nativeButton(656,31,48,-1);f.nativeButton(656,31,0,4151);f.drain();require(beasts.collectionOrdinal()==lastLog,"Malformed collection click changed row");
        f.nativeButton(656,12,-1,-1);f.nativeButton(656,51,-1,-1);f.drain();require(Native950BossRecords.read(f.player).favourite==lastLog&&Native950BossRecords.read(f.player).share==1,"Collection preferences missing");
        require(Native950Beasts.closeOverlay(f.player),"Escape did not close collection");f.drain();require(beasts.isOpen()&&!beasts.collectionOpen(),"Escape removed parent");
        int last=beasts.selectedBoss();f.nativeButton(753,5,Native950Beasts.size(),-1);f.nativeButton(753,5,0,4151);f.drain();require(beasts.selectedBoss()==last,"Invalid boss ordinal/item altered selection");
        for(int category=1;category<=2;category++){f.nativeButton(753,120,-1,-1);f.nativeButton(1477,897,category,-1);f.drain();require(Integer.valueOf(category).equals(f.varps.get(4517)),"Native kill category not selected");}
        f.nativeButton(753,120,-1,-1);f.nativeButton(1477,897,0,-1);f.drain();
        int task=Native950BossRecords.BOSSES.get(last).achievement;
        Native950ActivityTracker tracker=new Native950ActivityTracker(f.player,f.channel,null);
        option(f,122,753,81,-1,-1);f.drain();require(tracker.isAchievementTracked(task),"Selected boss achievement not pinned");
        option(f,89,753,81,-1,-1);f.drain();require(tracker.isAchievementFavourite(task),"Selected boss achievement not favourited");
        option(f,122,753,81,0,-1);option(f,89,753,81,-1,4151);f.drain();require(tracker.isAchievementTracked(task)&&tracker.isAchievementFavourite(task),"Malformed context action altered preferences");
        option(f,122,753,81,-1,-1);option(f,89,753,81,-1,-1);f.drain();require(!tracker.isAchievementTracked(task)&&!tracker.isAchievementFavourite(task),"Achievement context toggles failed");
        f.nativeButton(753,81,-1,-1);f.drain();
        require(nav.isPage(0,4)&&f.player.getInterfaceManager().getInterfaceParentId(1851)==((1850<<16)|29),"Boss achievement did not mount native browser");
        require(Integer.valueOf(task).equals(f.varps.get(9607))&&f.scripts.contains(15362),"Boss achievement did not select cache task");
        f.nativeButton(1850,12,-1,-1);f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1852)==((1850<<16)|29),"Summary missing");
        f.nativeButton(1850,23,-1,-1);f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1329)==((1850<<16)|29)&&f.scripts.contains(19854),"Native Combat Mastery missing");
        f.nativeButton(1850,22,-1,-1);f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1851)==((1850<<16)|29),"Area tasks missing");
        f.nativeButton(1851,37,-1,-1);f.drain();require(f.player.getVarsManager().getBitValue(48340)==0,"Show completed did not change");
        f.nativeButton(1850,24,-1,-1);f.drain();require(f.player.getInterfaceManager().getInterfaceParentId(1851)==-1&&f.scripts.contains(9057)&&f.scripts.contains(13585),"Tracker ownership failed");
        int closed=f.count(ServerPacket.IF_CLOSESUB);f.nativeButton(1477,718,1,-1);f.drain();require(!beasts.isOpen()&&f.count(ServerPacket.IF_CLOSESUB)>closed,"Closing page leaked owner");
        f.nativeButton(753,5,0,-1);f.nativeButton(1477,897,2,-1);f.drain();require(beasts.selectedBoss()==last,"Stale boss/dropdown input altered selection");
        f.nativeButton(1431,0,3,-1);f.drain();require(beasts.isOpen()&&beasts.selectedBoss()==last,"Reopen did not restore boss");
        records(f);
        f.nativeButton(1431,0,0,-1);f.nativeButton(1477,715,3,-1);f.drain();
        require(f.scripts.contains(8488)&&f.scripts.contains(8272)&&f.scripts.contains(8273)&&f.scripts.contains(8274),"Hero Summary native initialization missing");
        f.input.walking();f.drain();require(!beasts.isOpen(),"Walking leaked boss ownership");
        System.out.println("PASS:58 boss rows,48 collection rows, native achievement/Summary/Combat Mastery/AreaTasks/Tracker mounts, close/stale/invalid input, truthful kill/drop credit and bounded save roundtrip; "+f.output.size()+" decoded950 frames.");
    }
    private static void records(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
        require(Native950BossRecords.kills(f.player,28652)==0,"Browsing granted kills");
        Native950BossRecords.recordKill(f.player,-1);Native950BossRecords.recordKill(f.player,50);
        require(Native950BossRecords.kills(f.player,28652)==1,"KBD kill did not record");
        Native950BossRecords.recordDrop(f.player,50,25318,2);Native950BossRecords.recordDrop(f.player,-1,25318,99);Native950BossRecords.recordDrop(f.player,50,995,1000);
        require(Native950BossRecords.collected(f.player,25318)==2&&Native950BossRecords.collected(f.player,995)==0&&f.amount(25318)==0,"Invalid reward source granted collection/inventory credit");
        Native950BossRecords.publish(f.player,f.channel);f.drain();require(f.player.getVarsManager().getBitValue(22948)==1,"Native kill achievement varbit not published");
        require(f.player.getVarsManager().getBitValue(Native950BossRecords.itemBit(25318))==2,"Native collection item counter missing");
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(bytes));
        Native950FeatureState.EMPTY.commit(f.player);require(Native950BossRecords.kills(f.player,28652)==0,"Fixture reset failed");
        Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray()))).restore(f.player);
        require(Native950BossRecords.kills(f.player,28652)==1&&Native950BossRecords.collected(f.player,25318)==2&&Native950BossRecords.read(f.player).share==1,"Optional save envelope lost records/preferences");
        require(Native950BossRecords.decode(new byte[]{1,0}).kills.isEmpty(),"Corrupt record accepted");
        Native950BossRecords.State state=Native950BossRecords.read(f.player);state.kills.put(28652,Integer.MAX_VALUE);Native950FeatureState.put(f.player,26,Native950BossRecords.encode(state));Native950BossRecords.recordKill(f.player,50);require(Native950BossRecords.kills(f.player,28652)==Integer.MAX_VALUE,"Counter overflowed");
        Native950FeatureState original=Native950FeatureState.stored(f.player);
        ByteArrayOutputStream occupied=new ByteArrayOutputStream();original.encode(new DataOutputStream(occupied));
        Native950FeatureState full=original;int remaining=Native950FeatureState.MAX_BYTES-occupied.size();
        for(int tag=500;remaining>0;tag++) {
            int size=Math.min(Native950FeatureState.MAX_FIELD_BYTES,remaining-6);
            require(size>=0,"Fixture envelope cannot be filled exactly");
            full=full.with(tag,new byte[size]);remaining-=6+size;
        }
        ByteArrayOutputStream filled=new ByteArrayOutputStream();full.encode(new DataOutputStream(filled));
        require(filled.size()==Native950FeatureState.MAX_BYTES,"Fixture did not fill the current envelope bound");
        full.commit(f.player);
        try {
            Native950BossRecords.recordDrop(f.player,50,11286,1);
            require(Native950BossRecords.collected(f.player,25318)==2&&Native950BossRecords.collected(f.player,11286)==0,"Envelope guard corrupted old records");
            ByteArrayOutputStream after=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(after));
            require(java.util.Arrays.equals(filled.toByteArray(),after.toByteArray()),"Refused collection growth changed saved feature bytes");
        } finally {original.commit(f.player);}
        int missing=0;for(int log:Native950BossRecords.LOGS)for(int item:Native950BossRecords.items(log))if(Native950BossRecords.itemBit(item)<0)missing++;
        System.out.println("Collection items without scalar native counter: "+missing+" (cache may combine counters/quest state for those display cells)");
    }
    private static void option(Native950ProductionThirdPassAcceptance.Fixture f,int opcode,int face,int component,int slot,int item)throws Exception{
        int hash=(face<<16)|component;io.netty.buffer.ByteBuf payload=io.netty.buffer.Unpooled.buffer(10);
        payload.writeByte((opcode+f.clientCipher.getAsInt())&255);payload.writeMedium(item);
        payload.writeByte(hash>>>16);payload.writeByte(hash>>>24);payload.writeByte(hash);payload.writeByte(hash>>>8);payload.writeShort(slot);f.send(payload);
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
