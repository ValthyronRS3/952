package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Real grouped-child packets, native635, persistence and actual resource/spawn effects. */
public final class Native950UndeadArmyAcceptance {
    private static int checks;
    private static void check(boolean good,String why){checks++;if(!good)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native Undead Army: "+checks+" checks; real Customise/Select/Remove packets, ordered persistent choices, empty selection, capacity/unlock/stale controls, selected-only casts and exact ectoplasm.");System.exit(0);
    }
    private static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;f.level(Skills.NECROMANCY,120);f.level(Skills.HITPOINTS,99);p.setHitpoints(990);
        p.setLocation(new com.rs.game.WorldTile(3259,3235,0));p.setNextWorldTile(null);p.resetWalkSteps();com.rs.game.World.updateEntityRegion(p);
        Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread());combat.attach(p);
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));f.give(55336,100);
        for(String talent:new String[]{"skeleton","zombie","ghost","phantom","army"})Native950AbilityUnlocks.grant(p,"necro_talent_"+talent);
        Native950Abilities.attach(p);Native950Abilities.bootstrap(p);Native950PowersUi.bootstrap(p);Native950NecromancyAbilityExpansion.refresh(p);
        p.getInterfaceManager().registerNativeOpen(1430,1477,71);Native950ActionBar.command(p,new String[]{"1","Conjure Undead Army"});
        check(!Native950UndeadArmy.configured(p)&&Arrays.equals(Native950UndeadArmy.selection(p),new int[]{1,2,3,4}),"Existing character retains compatibility defaults until an actual edit");
        f.output.clear();click(f,1219,1,15,-1,2);
        check(Native950InventionScreens.isOpen(p,635)&&f.output.contains(ServerPacket.IF_OPENSUB),"Real Powers option2 opens native Army635");
        for(int i=0;i<4;i++)check(p.getVarsManager().getValue(11499+i)==i+1,"Native selection-reader varp "+i);
        for(int component:new int[]{20,23,26,29})click(f,635,component,-1,-1,1);
        check(Native950UndeadArmy.configured(p)&&Arrays.equals(Native950UndeadArmy.selection(p),new int[4]),"Removing all four creates a durable explicit empty selection");
        byte[] empty=Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG);
        for(int bad:new int[]{1,2,3,4,4096,4098,4352,4608,4864,5121})click(f,635,13,bad,-1,1);
        click(f,635,13,4097,55336,1);click(f,635,13,4097,-1,2);click(f,635,31,-1,-1,1);
        check(Arrays.equals(empty,Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG)),"Raw indices, wrong child/item/option and sprite overlay cannot alter selection");
        click(f,635,13,4609,-1,1);check(Arrays.equals(Native950UndeadArmy.selection(p),new int[]{3,0,0,0}),"Exact grouped child selects Vengeful Ghost");
        click(f,635,13,4609,-1,1);check(Arrays.equals(Native950UndeadArmy.selection(p),new int[]{3,0,0,0}),"Repeated Select cannot duplicate a spirit");
        click(f,635,6,-1,-1,1);check(!Native950InventionScreens.isOpen(p,635),"Authored close button closes owned Army screen");
        byte[] one=Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG);click(f,635,13,4097,-1,1);
        check(Arrays.equals(one,Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG)),"Stale Army control is ignored after close");
        int ecto=f.amount(55336);cast(f);
        check(Native950Conjures.activeCount(p)==1&&Native950Conjures.active(p,2)&&!Native950Conjures.active(p,0)&&f.amount(55336)==ecto-2,"Army casts only selected Ghost and pays exactly2ectoplasm");
        cast(f);check(Native950Conjures.activeCount(p)==1&&f.amount(55336)==ecto-2,"Already active selected spirit is refused without ectoplasm");
        click(f,1430,66,-1,-1,2);check(Native950InventionScreens.isOpen(p,635),"Authoritative action-bar option2 opens Army customisation");
        click(f,635,13,4097,-1,1);click(f,635,6,-1,-1,1);ecto=f.amount(55336);cast(f);
        check(Native950Conjures.activeCount(p)==2&&Native950Conjures.active(p,0)&&Native950Conjures.active(p,2)&&f.amount(55336)==ecto-2,"Army skips the active Ghost and charges only the newly selected Skeleton");
        Native950Conjures.dismissAll(p);Native950Abilities.reset(p);Native950FeatureState.put(p,Native950AbilityUnlocks.TAG,empty);Native950NecromancyAbilityExpansion.refresh(p);ecto=f.amount(55336);cast(f);
        check(Native950Conjures.activeCount(p)==0&&f.amount(55336)==ecto&&Arrays.equals(Native950UndeadArmy.selection(p),new int[4]),"Saved explicit empty survives reset/restore and does not summon or consume");
        click(f,1430,66,-1,-1,2);f.level(Skills.NECROMANCY,99);
        for(int slot:new int[]{4865,4609,4097,4353})click(f,635,13,slot,-1,1);
        check(Arrays.equals(Native950UndeadArmy.selection(p),new int[]{4,3,1,0}),"Level99 has three selected slots and retains player order");
        click(f,635,23,-1,-1,1);click(f,635,13,4353,-1,1);check(Arrays.equals(Native950UndeadArmy.selection(p),new int[]{4,2,1,0}),"Remove plus Select fills the chosen empty slot without reordering other spirits");
        f.level(Skills.NECROMANCY,106);click(f,635,13,4609,-1,1);check(Arrays.equals(Native950UndeadArmy.selection(p),new int[]{4,2,1,3}),"Level106 admits the fourth selection");
        byte[] configured=Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG);
        p.lock();click(f,635,20,-1,-1,1);p.unlock();check(Arrays.equals(configured,Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG)),"Locked actor cannot mutate Army selection");
        click(f,1430,66,-1,-1,2);f.input.walking();check(!Native950InventionScreens.isOpen(p,635),"Walking retires the owned central Army interface");
        click(f,635,20,-1,-1,1);check(Arrays.equals(configured,Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG)),"Delayed click after walking cannot change saved choices");
        click(f,1430,66,-1,-1,2);Native950Abilities.reset(p);check(!Native950InventionScreens.isOpen(p,635)&&Arrays.equals(configured,Native950FeatureState.stored(p).get(Native950AbilityUnlocks.TAG)),"Combat reset closes Army UI while retaining saved selection");
        Native950UndeadArmy.close(p);Native950Conjures.dismissAll(p);combat.detach(p);combat.clear();
    }}
    private static void cast(Native950ProductionUiAcceptance.Fixture f){while(Native950Abilities.globalBlocked(f.player))Native950Abilities.tick(f.player);click(f,1430,66,-1,-1,1);}
    private static void click(Native950ProductionUiAcceptance.Fixture f,int face,int component,int slot,int item,int option){int hash=(face<<16)|component;ByteBuf bytes=Unpooled.buffer(10);bytes.writeByte(((option==1?18:122)+f.clientCipher.getAsInt())&255);bytes.writeMedium(item);bytes.writeByte(hash>>>16);bytes.writeByte(hash>>>24);bytes.writeByte(hash);bytes.writeByte(hash>>>8);bytes.writeShort(slot);f.send(bytes);f.drain();}
}
