package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.*;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Disposable paired-cache proof of shared nexus storage, native actions and real payments. */
public final class Native950NexusAcceptance {
    private static int checks;
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);checks++;}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        try{Native950World.getInstance().execute(()->{run();bank();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
        System.out.println("PASS Native950NexusAcceptance: "+checks+" native nexus custody, crafting, combat and save checks");System.exit(0);
    }
    private static void run()throws Exception {try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
        Player p=f.player;f.level(Skills.NECROMANCY,120);f.level(Skills.CRAFTING,99);f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);Native950Nexus.verify();
        for(int id:new int[]{56142,56143,59360}) {
            f.clear();f.give(id,1);for(int resource:Native950Nexus.IDS)f.give(resource,1000);f.run(2);f.button(id,2);f.drain();
            for(int resource:Native950Nexus.IDS)check(f.amount(resource)==0&&Native950Nexus.stored(p,resource)==1000,"Native Fill stores resource "+resource+" through "+id);
            f.run(2);f.button(id,3);f.drain();check(Native950Nexus.stored(p,55336)==1000,"Check contents preserves shared contents");
            f.run(2);retrieve(f,id);f.drain();for(int resource:Native950Nexus.IDS)check(f.amount(resource)==1000&&Native950Nexus.stored(p,resource)==0,"Native Retrieve restores "+resource);
        }
        f.clear();f.give(56142,1);f.give(55336,Integer.MAX_VALUE);f.give(55337,1000);f.give(55338,1000);f.give(55339,1000);f.give(55340,1000);f.run(2);f.button(56142,2);f.drain();
        check(Native950Nexus.stored(p,55336)==Integer.MAX_VALUE,"Nexus accepts current maximum ectoplasm stack");
        int slot=f.slot(56142);p.getInventory().items.set(slot,new Item(56143));f.run(2);f.button(56143,1);f.drain();Item worn=p.getEquipment().getItem(13);
        check(worn!=null&&worn.getId()==56143&&Native950Nexus.stored(p,55337)==1000,"Different equipped nexus accesses the same shared store");
        p.getEquipment().getItems().set(3,new Item(55540));p.getEquipment().getItems().set(5,new Item(55542));Native950Abilities.attach(p);p.getInterfaceManager().registerNativeOpen(1430,1477,71);
        for(Native950NecromancyAbilityExpansion.Talent t:Native950NecromancyAbilityExpansion.TALENTS)Native950AbilityUnlocks.grant(p,"necro_talent_"+t.key);
        Native950ActionBar.command(p,new String[]{"1","Greater Bone Shield"});f.nativeButton(1430,66,-1,-1);f.drain();
        check(Native950NecromancyAbilityExpansion.boneShieldTier(p)==60,"Encrypted Greater Bone Shield casts from nexus alone");
        check(Native950Nexus.stored(p,55337)==990&&Native950Nexus.stored(p,55338)==990&&Native950Nexus.stored(p,55339)==995,"Greater Bone Shield debits exact shared rune bill");
        check(p.getEquipment().getItem(13)==worn,"Resource payment retains worn identity for passive warmup");
        check(Native950Conjures.conjure(p,Native950Conjures.SPIRITS.get(0)),"Skeleton conjure consumes stored ectoplasm");
        check(Native950Nexus.stored(p,55336)==Integer.MAX_VALUE-1L,"One conjure debits one ectoplasm");Native950Conjures.dismissAll(p);
        Native950Containers c=Native950Skilling.containers(p);check(c.unequip(13,56143).moved==1,"Unequip nexus");check(c.deposit(f.slot(56143),56143,1).moved==1,"Bank nexus");
        check(Native950Nexus.stored(p,55336)==0&&Native950Nexus.contents(p)[0]==Integer.MAX_VALUE-1,"Banking removes access without emptying shared storage");
        Native950Save save=c.saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()).withSkillProgress(Native950SkillProgress.capture(p));
        Path dir=Files.createTempDirectory(Paths.get("build"),"nexus-save-");Native950SaveStore store=new Native950SaveStore(dir);store.save(save);Native950Save loaded=store.load(p.getUsername());
        check(Arrays.equals(save.skillProgress().features().get(Native950Nexus.TAG),loaded.skillProgress().features().get(Native950Nexus.TAG)),"Real profile disk reload retains all five shared stacks without carried access");
        Native950FeatureState.put(p,Native950Nexus.TAG,null);loaded.skillProgress().features().restore(p);check(Native950Nexus.contents(p)[0]==Integer.MAX_VALUE-1,"Login feature restoration preserves stored ectoplasm");
        check(c.withdraw(0,56143,1).moved==1&&Native950Nexus.stored(p,55337)==990,"Reacquiring nexus restores access");
        Native950FeatureState.put(p,Native950Nexus.TAG,null);p.getEquipment().getItems().clear();craft(f);
        f.drain();check(f.transport.terminalFailure()==null,"Native transport remains healthy");
    }}
    private static void craft(Native950ProductionUiAcceptance.Fixture f) {
        Player p=f.player;f.clear();f.give(55610,1);f.give(2355,1);f.give(1607,1);WorldObject forge=f.station(Native950Necromancy.SOUL_FORGE);
        f.object(forge,1);f.run(3);check(f.menu().isOpen(),"Real soul-forge route opens production");f.menu().close();
        List<Native950ProductionMenu.Choice> choices=Native950Necromancy.forgeChoices(p,forge);check(choices.size()==Native950NecromancyAssets.forgeUpgrades().size()+1,"Soul forge includes the new nexus recipe");
        f.menu().openChoices("Deathwarden nexus",Collections.singletonList(choices.get(0)));check(f.menu().isNativeOpen(),"Nexus recipe uses native Make interface");
        f.nativeButton(1371,20,0,-1);double xp=f.xp(Skills.CRAFTING);f.response(1370,30);f.run(9);
        check(f.amount(56141)==1&&f.amount(55610)==0&&f.amount(2355)==0&&f.amount(1607)==0,"Soul forge uses ensouled bar, silver and sapphire");check(f.xp(Skills.CRAFTING)==xp+115,"Nexus crafting awards 115 Crafting XP");
        f.run(2);f.button(56141,1);f.drain();check(f.amount(56141)==1&&f.amount(56142)==0,"Attune away from dark portal keeps unattuned nexus");
        p.setLocation(Native950RunecraftingNecrotic.OUTSIDE);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.resetMasks();f.run(2);
        check(Native950NexusCrafting.atPortal(p),"Actual dark portal is adjacent at verified Um location");f.button(56141,1);f.drain();check(f.amount(56142)==1&&f.amount(56141)==0,"Native Attune converts nexus at dark portal without extra materials");
        f.give(59358,1);f.run(2);f.button(59358,1);f.drain();check(f.amount(59358)==1&&f.amount(59360)==0,"Devourer activation awaits untradeable warning confirmation");
        f.response(1188,8);f.drain();check(f.amount(59358)==0&&f.amount(59360)==1,"Confirming attunes Devourer nexus at portal");
    }
    private static void bank(){try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
        Player p=f.player;f.seed(28,new Item(55336,100));p.getInventory().items.set(0,new Item(56142));Native950FeatureState.put(p,Native950Nexus.TAG,Native950Nexus.encode(new int[]{1000,2000,0,0,0}));f.nextTick();f.nextTick();f.button(15,0,56142,9);f.nextTick();
        check(p.getBank().bankTabs[0][f.bankSlot(55336)].getAmount()==1100&&p.getBank().bankTabs[0][f.bankSlot(55337)].getAmount()==2000,"Native bank Retrieve contents bypasses a full backpack");
        check(Arrays.equals(new int[5],Native950Nexus.contents(p))&&p.getInventory().getItem(0).getId()==56142,"Bank retrieval leaves nexus active and empties shared store");
        check(f.transport.terminalFailure()==null,"Bank transport remains healthy");
    }}
    private static void retrieve(Native950ProductionUiAcceptance.Fixture f,int id) {
        int hash=(1473<<16)|5,slot=f.slot(id);ByteBuf b=Unpooled.buffer(10);b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(id);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);
    }
}

