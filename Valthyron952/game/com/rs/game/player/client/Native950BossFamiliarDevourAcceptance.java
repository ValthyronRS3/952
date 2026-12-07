package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/** Actual-cache persistence proof for the Corporeal Beast familiar-consumption primitive. */
public final class Native950BossFamiliarDevourAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception{
        try{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);System.out.println("PASS Corp familiar custody: "+checks+" actual-cache checks, live entity removal and encoded save restoration");System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}
    }
    private static void run()throws Exception{
        Native950Familiars.verifyCacheBindings();EmbeddedChannel channel=new EmbeddedChannel();Player p=Player.createNative950("corp-custody",new WorldTile(3217,3258,0),channel);p.setActive(true);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.resetMasks();Native950World.installVarpSink(p);Native950Skilling.attach(p,new Native950Containers(p,new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops()));
        try{
            p.getSkills().setXpWithoutRefresh(Skills.SUMMONING,Skills.getXPForLevel(Skills.SUMMONING,99));p.getSkills().setLevelWithoutRefresh(Skills.SUMMONING,99);
            Native950Familiars.Profile carrier=null;for(Native950Familiars.Profile profile:Native950Familiars.profiles())if(profile.storage>=5){carrier=profile;break;}check(carrier!=null,"verified beast of burden exists");
            p.getInventory().items.set(0,new Item(carrier.pouchId));check(Native950Familiars.summon(p,0,carrier)==null,"real summon consumes pouch");NPC familiar=Native950Familiars.current(p);int remaining=familiar.getHitpoints()*10;
            p.getInventory().items.set(0,new Item(995,4));check(Native950FamiliarStorage.storeBackpack(p)==1,"real transfer stores a cargo stack");
            check(Native950Familiars.devour(p)==remaining,"devour returns remaining life points for healing");check(!World.containsNPC(familiar)&&!Native950Familiars.isFamiliar(familiar)&&Native950Familiars.activeNpc(p)==null,"consumed entity and ownership removed");
            check(Native950FamiliarStorage.used(p)==1&&Native950Familiars.active(p)==null,"cargo custody retained without active familiar");
            Native950SkillProgress saved=Native950SkillProgress.decode(new java.io.DataInputStream(new java.io.ByteArrayInputStream(Native950SkillProgress.capture(p).encode())));Native950Familiars.onLogout(p);Native950Familiars.clear(p);check(Native950FamiliarStorage.used(p)==0,"logout fixture cleared transient state");saved.restore(p);for(int i=0;i<100;i++)Native950Familiars.tick(p);
            check(Native950Familiars.activeNpc(p)==null&&Native950Familiars.active(p)==null,"save restoration never resurrects consumed familiar");check(Native950FamiliarStorage.contents(p).size()==1&&Native950FamiliarStorage.contents(p).get(0).getId()==995&&Native950FamiliarStorage.contents(p).get(0).getAmount()==4,"encoded save preserves cargo id and amount");
            p.getInventory().items.set(0,new Item(carrier.pouchId));p.getSkills().restoreSummoning();Native950Familiars.item(p,0,carrier.pouchId,"Summon");check(Native950Familiars.activeNpc(p)!=null&&p.getInventory().getItem(0)==null&&Native950FamiliarStorage.used(p)==1,"ordinary inventory Summon replaces consumed BoB and keeps cargo");check(Native950FamiliarStorage.withdrawAll(p)==1&&p.getInventory().items.getNumberOf(995)==4,"new familiar returns cargo exactly once");check(Native950FamiliarStorage.withdrawAll(p)==0,"cargo cannot be duplicated");
        }finally{Native950Familiars.clear(p);Native950Skilling.detach(p);World.removeNative950Player(p);channel.finishAndReleaseAll();}
    }
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);checks++;System.out.println("ok "+checks+" "+text);}
}

