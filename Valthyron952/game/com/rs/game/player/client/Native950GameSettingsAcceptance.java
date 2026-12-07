package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted UI inputs and settings consumers against the selected cache. */
public final class Native950GameSettingsAcceptance {
    private static int checks;
    private static void check(boolean pass,String why){checks++;if(!pass)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950GameSettings.verify();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS Gameplay settings: "+checks+" checks; native checkbox/colour/amount routes, skills, notification filters, atomic state and ownership.");
    }
    private static void open(Native950ProductionThirdPassAcceptance.Fixture f){
        f.nativeButton(1431,0,7,-1);f.nativeButton(1477,715,3,-1);
        check(f.player.getInterfaceManager().getInterfaceParentId(365)==((1448<<16)|3),"native Gameplay mounted");
    }
    private static void count(Native950ProductionThirdPassAcceptance.Fixture f,long value){
        ByteBuf b=Unpooled.buffer(9);b.writeByte((120+f.clientCipher.getAsInt())&255);b.writeLong(value);f.send(b);f.drain();
    }
    private static void run()throws Exception {
        byte[] saved;
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()) {
            Player p=f.player;open(f);
            check(Native950SkillSettings.geodeAllowed(p,44816),"sedimentary default enabled");
            f.nativeButton(365,19,12290,-1);
            check(!Native950SkillSettings.geodeAllowed(p,44816),"native setting stops sedimentary geodes");
            f.level(Skills.MINING,99);
            Native950MiningData.Rock rock=null;for(Native950MiningData.Rock r:Native950MiningData.rocks())if(r.geodeItem()==44816){rock=r;break;}
            check(rock!=null,"sedimentary rock exists");for(int i=0;i<1000;i++)check(Native950Geodes.roll(p,rock)==-1,"disabled drop cannot roll");
            f.nativeButton(365,19,12291,-1);
            check(!Native950SkillSettings.geodeAllowed(p,44817)&&!Native950SkillSettings.geodeAllowed(p,44818),"igneous off also suppresses metamorphic");
            f.nativeButton(365,19,11776,-1);
            check(p.getSkills().virtualLeveling()&&Native950GameSettings.get(p,41752)==1,"virtual levels update engine preference");
            f.nativeButton(365,19,13056,-1);
            check(!Native950FishingTables.has(p,Native950FishingTables.FLAG_BAREHAND_ACTIVE),"setting does not grant barbarian training");
            Native950FishingTables.restoreFlags(p,Native950FishingTables.FLAG_BAREHAND_LEARNED);
            f.nativeButton(365,19,13056,-1);
            check(Native950FishingTables.has(p,Native950FishingTables.FLAG_BAREHAND_ACTIVE),"trained barehand preference changes catch path");
            check(!Native950GameSettings.set(p,41544,1),"setting cannot grant Aquarium unlock");
            Native950FishingTables.restoreFlags(p,Native950FishingTables.flags(p)|Native950FishingTables.FLAG_GWS);
            check(Native950GameSettings.set(p,41544,0)&&!Native950FishingTables.has(p,Native950FishingTables.FLAG_GWS),"unlocked shark preference disables catches");
            check(Native950GameSettings.set(p,41544,1)&&Native950FishingTables.has(p,Native950FishingTables.FLAG_GWS),"shark toggle preserves unlock");
            f.nativeButton(365,19,17411,-1);
            check(!Native950Notifications.accepts(p,null,1,Native950Notifications.Event.XP),"world XP broadcast preference consumed");
            check(Native950Notifications.accepts(p,p,1,Native950Notifications.Event.XP),"own achievement remains visible");
            check(Native950Notifications.accepts(p,null,1,Native950Notifications.Event.SYSTEM),"system notices unaffected");
            f.nativeButton(365,19,17152,-1);
            check(!Native950Notifications.accepts(p,null,0,Native950Notifications.Event.HERO_ITEM),"global hero-item preference consumed");
            check(Native950Notifications.accepts(p,null,0,Native950Notifications.Event.DROP),"hero-item preference does not suppress unrelated pet drops");
            f.nativeButton(365,19,14088,-1);check(!Native950Notifications.demonRaids(p),"Demon Raid notice preference consumed");
            // Palette responses are enum indices and require a preceding owned colour selector.
            f.nativeButton(365,19,13319,-1);f.nativeButton(365,0,0,-1);
            check(Native950GameSettings.has(p,41589)&&Native950GameSettings.get(p,41589)==0,"native colour palette stores index for client RGB lookup");
            byte[] afterColour=Native950GameSettings.raw(p);f.nativeButton(365,0,1,-1);
            check(Arrays.equals(afterColour,Native950GameSettings.raw(p)),"palette response is single-use");
            f.nativeButton(365,29,-1,-1);count(f,250000);
            check(Native950GameSettings.get(p,41749)==250000,"native buy-warning amount");
            check(Integer.valueOf(250000).equals(f.varps.get(4879)),"buy-warning amount reaches actual native VARP packet");
            f.nativeButton(365,35,-1,-1);count(f,65000);
            check(Native950GameSettings.get(p,41750)==65000,"native sell-warning amount");
            check(Integer.valueOf(65000).equals(f.varps.get(4878)),"sell-warning amount reaches actual native VARP packet");
            f.nativeButton(365,41,-1,-1);count(f,50000);
            check(Native950GameSettings.get(p,41696)==50000,"native loot-beam threshold");
            f.nativeButton(365,41,-1,-1);count(f,1000001);
            check(Native950GameSettings.get(p,41696)==50000,"loot threshold upper bound");
            f.nativeButton(365,29,-1,-1);f.nativeButton(1477,715,7,-1);count(f,900000);
            check(Native950GameSettings.get(p,41749)==250000,"leaving Gameplay cancels numeric input");
            f.nativeButton(365,19,12290,-1);check(!Native950SkillSettings.geodeAllowed(p,44816),"unmounted setting cannot change state");
            saved=Native950GameSettings.raw(p);Map<Integer,Integer> state=Native950GameSettings.decode(saved);
            state.put(999999,37);Native950FeatureState.put(p,Native950GameSettings.TAG,Native950GameSettings.encode(state));
            check(Native950GameSettings.set(p,1908,0),"known setting edit with unknown sibling");
            check(Native950GameSettings.decode(Native950GameSettings.raw(p)).get(999999)==37,"unknown sibling preserved");
            byte[] opaque={99,1,2,3};Native950FeatureState.put(p,Native950GameSettings.TAG,opaque);
            check(!Native950GameSettings.set(p,1908,1)&&Arrays.equals(opaque,Native950GameSettings.raw(p)),"unknown version refuses edit and preserves bytes");
        }
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()) {
            Native950FeatureState.put(f.player,Native950GameSettings.TAG,saved);Native950GameSettings.bootstrap(f.player);
            check(f.player.getSkills().virtualLeveling(),"saved virtual-level engine state restored");
            check(Native950GameSettings.get(f.player,41749)==250000,"numeric amount survives character reload");
            check(!Native950SkillSettings.geodeAllowed(f.player,44816),"geode preference survives character reload");
            check(Native950GameSettings.get(f.player,41589)==0,"colour survives reload");
        }
        ritualPreferences();
    }
    private static void ritualPreferences() {
        try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()) {
            Player p=f.player;f.level(Skills.NECROMANCY,99);
            f.give(55594,30);f.give(55595,2);
            check(Native950Rituals.place(p,Native950NecromancyAssets.component("Elemental I")),"ritual component drawn using real ink");
            Native950Rituals.State site=Native950Rituals.state(p);site.glyphDurability[0]=1;
            int ink=f.amount(55594);
            check(!Native950GameSettings.enabled(p,48020),"migrated partial-repair default agrees with menu state");
            check(Native950GameSettings.set(p,48020,0),"depleted-only repair enabled");
            check(Native950Rituals.repairAll(p)==0&&f.amount(55594)==ink,"depleted-only repair preserves partly used glyph and ink");
            check(Native950GameSettings.set(p,48020,1),"partial repair enabled");
            check(Native950Rituals.repairAll(p)==1&&f.amount(55594)==ink-3,"partial repair pays real ink and restores glyph");
            check(Native950GameSettings.set(p,48019,1),"required glyphs only enabled");
            for(int i=0;i<2;i++)check(Native950Rituals.place(p,Native950NecromancyAssets.component("Commune I")),"required communion glyph drawn");
            f.give(55634,4);
            for(int i=0;i<4;i++)check(Native950Rituals.place(p,Native950NecromancyAssets.component("Basic ritual candle")),"required ritual candle placed");
            f.give(526,1);
            check(Native950Rituals.placeFocus(p,Native950NecromancyAcceptance.ritualRow("Lesser communion",526)),"actual ritual focus placed");
            check(Native950Rituals.place(p,Native950NecromancyAssets.component("Change I")),"extra glyph drawn");
            site.glyphDurability[3]=0;ink=f.amount(55594);
            check(Native950Rituals.repairAll(p)==0&&f.amount(55594)==ink,"unused glyph excluded from repair");
            site.chosen=null;
            check(Native950Rituals.repairAll(p)==0&&f.amount(55594)==ink,"focus reconstructs highlighted repair filter after reload");
            Native950NecromancyAssets.Component alteration=Native950NecromancyAssets.component("Speed I");
            for(com.rs.game.item.Item ingredient:alteration.inks)f.give(ingredient.getId(),ingredient.getAmount()*2);
            check(Native950Rituals.place(p,alteration),"alteration glyph drawn");site.glyphDurability[4]=0;
            check(Native950Rituals.repairAll(p)==1&&site.glyphDurability[4]>0&&site.glyphDurability[3]==0,"highlighted-only repair includes alterations but excludes unused foundational glyphs");
            Native950NecromancyStorage.deliver(p,55599,1);
            check(Native950NecromancyStorage.chestAmount(p,55599)==1,"default ritual output reaches chest");
            check(Native950GameSettings.set(p,47643,1),"focus storage output enabled");
            Native950NecromancyStorage.deliver(p,55599,2);
            check(Native950NecromancyStorage.storageAmount(p,55599)==2&&Native950NecromancyStorage.chestAmount(p,55599)==1,"output preference changes actual storage destination");
            check(Native950GameSettings.set(p,48016,0),"clear-site warning enabled");
            int[] before=Native950Rituals.snapshot(p);
            Native950Rituals.pedestal(p,null,5,f.menu());
            check(Arrays.equals(before,Native950Rituals.snapshot(p)),"warning defers site mutation");
            f.choose(1);check(Arrays.equals(before,Native950Rituals.snapshot(p)),"native No preserves site");
            Native950Rituals.pedestal(p,null,5,f.menu());
            site.glyphDurability[0]--;f.choose(0);
            check(site.glyph[0]>=0,"changed-site confirmation cannot clear newer state");
            Native950Rituals.pedestal(p,null,5,f.menu());f.choose(0);
            check(site.glyph[0]==-1&&site.glyph[1]==-1,"native Yes clears unchanged site");
        }
    }
}
