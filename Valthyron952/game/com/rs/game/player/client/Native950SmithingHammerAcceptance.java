package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/** Actual-cache hammer charges, anvil/folding strikes, passive roll and encrypted options. */
public final class Native950SmithingHammerAcceptance {
    static int checks;
    static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Smithing hammer checks: exact 3,000 strikes, independent persistence, wield/remove/refusal, full-backpack seed, actual anvil/fold, augmented passive, cape, encrypted charge/resume routes");
    }
    static Item active(Native950ProductionUiAcceptance.Fixture f){return Native950SmithingHammer.active(f.player);}
    static Item worn(Native950ProductionUiAcceptance.Fixture f){return f.player.getEquipment().getItem(Equipment.SLOT_WEAPON);}
    static void reset(Native950ProductionUiAcceptance.Fixture f){
        f.clear();for(int slot=0;slot<15;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.level(Skills.SMITHING,110);f.level(Skills.FIREMAKING,110);
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,null);
    }
    static void run()throws Exception{
        Random saved=Native950SmithingBoosts.random;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950Smithing.verifyCacheBindings();Native950SmithingBoosts.random=new Fixed(999);
            lifecycle(f);equipped(f);specialists(f);augmentation(f);anvil(f);fold(f);full(f);
        }finally{Native950SmithingBoosts.random=saved;}
    }
    static void lifecycle(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32640,2);check(Native950SmithingHammer.description(active(f)).contains("hasn't been used"),"new charge description");checkOption(f,false);
        Native950SmithingHammer.strike(f.player);check(f.amount(32640)==1&&f.amount(32641)==1&&active(f).getCharges()==299900,"one strike spends100 of300000 even with no double roll");
        Item used=active(f);UUID id=Native950ItemState.capture(used).instanceId();
        Item restored=Native950ItemState.decode(Native950ItemState.capture(used).encode()).materialize(32641,1);
        check(restored.getCharges()==299900&&id.equals(Native950ItemState.capture(restored).instanceId()),"save codec keeps item identity and precise charges");
        int slot=f.slot(32641);f.player.getInventory().items.set(slot,null);Native950SmithingHammer.strike(f.player);
        check(active(f).getCharges()==299900&&!id.equals(Native950ItemState.capture(active(f)).instanceId()),"second hammer independent full charge");
        f.player.getInventory().items.set(slot,restored);Native950SmithingHammer.strike(f.player);
        check(active(f).getCharges()==299800&&id.equals(Native950ItemState.capture(active(f)).instanceId()),"restored first hammer resumes independently");
        checkOption(f,false);reset(f);f.give(32640,1);
        for(int i=0;i<2999;i++){Native950SmithingHammer.strike(f.player);if(i%100==0)f.drain();}
        check(active(f).getCharges()==100&&f.amount(32208)==0,"hammer survives2999 strikes with final100 units");
        check(Native950SmithingHammer.description(active(f)).contains("1%"),"positive remainder rounds upward");
        Native950SmithingHammer.strike(f.player);check(active(f)==null&&f.amount(32208)==1,"exactly3000th strike reverts to one seed");
    }
    static void equipped(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32640,1);f.run(2);Native950Containers c=Native950Skilling.containers(f.player);
        check(!Native950EquipmentActions.equip(f.player,c,f.slot(32640),32641,2).accepted&&f.amount(32640)==1&&worn(f)==null,"rejected stale wield does not convert");
        f.button(32640,2);f.run(2);check(worn(f)!=null&&worn(f).getId()==32641&&worn(f).getCharges()==300000,"native successful wield converts new to full used hammer");
        checkOption(f,true);Native950SmithingHammer.strike(f.player);UUID id=Native950ItemState.capture(worn(f)).instanceId();
        check(worn(f).getCharges()==299900,"wielded strike exact debit");
        check(Native950EquipmentActions.remove(f.player,c,Equipment.SLOT_WEAPON,32641).accepted,"used hammer removes");
        check(active(f).getCharges()==299900&&id.equals(Native950ItemState.capture(active(f)).instanceId()),"removal preserves charge and identity");
        f.run(2);f.button(32641,2);f.run(2);check(worn(f).getCharges()==299900,"rewielding used tool never resets charge");
        worn(f).setCharges(100);Native950SmithingHammer.strike(f.player);check(worn(f)==null&&f.amount(32208)==1,"wielded final strike returns seed to backpack");
    }
    static void specialists(Native950ProductionUiAcceptance.Fixture f){
        reset(f);
        for(int tool:new int[]{32640,32641,39652,39653,39654,39655,39656,50158,50159,50160}){
            f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(tool));
            check(Native950SmithingHammer.substitutes(f.player,Skills.SMITHING,2347),"wielded hammer substitute "+tool);
            check(!Native950SmithingHammer.substitutes(f.player,Skills.CRAFTING,2347)&&!Native950SmithingHammer.substitutes(f.player,Skills.SMITHING,946),"smithing hammer substitution scoped "+tool);
        }
        reset(f);f.give(32640,1);check(Native950SmithingBoosts.doubleProgressChance(f.player,2363)==10,"carried crystal hammer +1%");
        check(Native950SmithingBoosts.doubleProgressChance(f.player,2355)==0&&Native950SmithingBoosts.doubleProgressChance(f.player,57435)==10,"Crafting silver is excluded; primal is core (Wiki Bars and Smithing)");
        Native950SmithingBoosts.random=new Fixed(9);check(Native950SmithingBoosts.doubleProgress(f.player,2363,22)==44,"roll9 below1% threshold doubles");
        Native950SmithingBoosts.random=new Fixed(10);check(Native950SmithingBoosts.doubleProgress(f.player,2363,22)==22,"roll10 at1% threshold does not double");
        Item augmented=new Item(39655);InventionData data=new InventionData(0);data.setOriginalItemId(Native950InventionItems.expectedOriginal(39655));augmented.setInventionData(data);augmented.generateUUID();
        f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,augmented);
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        check(Native950SmithingHammer.active(f.player)==null&&Native950SmithingBoosts.doubleProgressChance(f.player,2363)==10,"powered augmented hammer retains1%, takes precedence over carried crystal: chance="+Native950SmithingBoosts.doubleProgressChance(f.player,2363)+", supported="+Native950ItemState.supported(augmented)+", kind="+Native950InventionItems.kind(39655)+", original="+data.getOriginalItemId()+", universal="+Native950ChargePack.universal(augmented)+", installed="+Native950ChargePack.installed(f.player));
        Native950SmithingHammer.strike(f.player);check(f.amount(32640)==1&&f.amount(32641)==0&&worn(f)==augmented,"augmented does not spend ordinary carried hammer charges");
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,0).encode());
        check(Native950SmithingBoosts.doubleProgressChance(f.player,2363)==0&&Native950SmithingHammer.substitutes(f.player,Skills.SMITHING,2347),"uncharged augmented tool keeps ordinary hammer function but not powered effect");
        reset(f);f.player.getEquipment().getItems().set(Equipment.SLOT_CAPE,new Item(34281));
        check(Native950SmithingBoosts.capePerk(f.player),"hooded trimmed cape grants reheat perk");Native950SmithingBoosts.random=new Fixed(999);
    }
    static void augmentation(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.level(Skills.CRAFTING,99);f.level(Skills.DIVINATION,99);f.level(Skills.INVENTION,120);
        Native950InventionDiscovery.discoverAll(f.player);f.give(32640,1);f.give(Native950InventionItems.AUGMENTOR,2);f.run(2);
        check(Native950InventionItems.augmentedId(32640)==39655&&Native950InventionItems.kind(39655)==3,"cache reciprocal tool pair admitted despite category3336->0");
        check(Native950InventionItems.augmentedId(2347)==-1&&Native950InventionItems.augmentedId(1277)==-1,"ordinary hammer/sword still rejected");
        f.use(Native950InventionItems.AUGMENTOR,32640);check(f.player.getDialogueManager().hasDialogue(),"native hammer augmentation chooser opens");
        Item selected=f.player.getInventory().getItem(f.slot(32640));f.player.getInventory().items.set(f.slot(32640),new Item(32640));f.response(1188,8);f.run(1);
        check(f.amount(32640)==1&&f.amount(39655)==0&&f.amount(Native950InventionItems.AUGMENTOR)==2,"stale augmentation chooser consumes nothing");
        f.use(Native950InventionItems.AUGMENTOR,32640);f.response(1188,8);f.run(1);
        check(f.amount(39655)==1&&f.amount(32640)==0&&f.amount(Native950InventionItems.AUGMENTOR)==1,"native augmentation consumes exactly one hammer and augmentor");
        Item tool=f.player.getInventory().getItem(f.slot(39655));check(tool.getInventionData()!=null&&tool.getInventionData().getOriginalItemId()==32640,"augmented output carries correct persistent original");
        Native950FeatureState.put(f.player,Native950ChargePack.TAG,new Native950ChargePack.Balance(true,Native950ChargePack.START).encode());
        f.run(2);f.button(39655,2);f.run(2);check(worn(f)!=null&&worn(f).getId()==39655&&Native950SmithingHammer.bonus(f.player),"real augmented hammer wields with its retained passive");
        double before=Native950ChargePack.charges(f.player);Native950InventionSkillDevices.strike(f.player,22);
        check(Native950ChargePack.charges(f.player)<before&&worn(f).getId()==39655&&worn(f).getCharges()==0,"augmented strike uses existing universal charge pack, never ordinary charge field");
    }
    static void anvil(Native950ProductionUiAcceptance.Fixture f){
        reset(f);WorldObject anvil=f.station(113262);f.give(32640,1);f.give(2363,5);
        Native950Production.Recipe plate=Native950Smithing.recipeFor(45543);
        check(Native950Smithing.beginProjects(f.player,plate,1,false)==1&&active(f).getId()==32640,"starting project does not spend hammer charge");
        f.object(anvil,1);for(int tick=0;tick<8&&Native950SmithingProject.of(f.player).progress==0;tick++)f.run(1);Native950SmithingProject project=Native950SmithingProject.of(f.player);
        check(project!=null&&project.progress==22&&active(f).getCharges()==299900,"encrypted anvil resume produces one22-progress strike and one charge debit: progress="+(project==null?-1:project.progress)+", hammer="+(active(f)==null?-1:active(f).getCharges())+", working="+f.player.getActionManager().hasSkillWorking());
        f.player.getActionManager().forceStop();int left=active(f).getCharges();f.run(5);
        check(active(f).getCharges()==left,"cancelled action does not degrade");
        f.player.getInventory().items.set(f.slot(32641),Native950SmithingHammer.charged(active(f),100));
        check(Native950Smithing.resumeProject(f.player,anvil),"resume final-charge hammer");f.run(2);
        check(f.amount(32208)==1&&Native950SmithingProject.of(f.player).progress>project.progress,"final charge still makes its smithing progress");
        f.player.getActionManager().forceStop();
    }
    static void fold(Native950ProductionUiAcceptance.Fixture f){
        reset(f);WorldObject anvil=f.station(113262);f.give(32640,1);f.give(Native950SmithingMasterwork.IMMACULATE,1);
        check(Native950SmithingMasterwork.fold(f.player,anvil),"masterwork alloy folding starts");f.run(2);f.player.getActionManager().forceStop();
        check(f.amount(Native950SmithingMasterwork.PARTIALLY_FOLDED)==1&&active(f).getCharges()==299900,"one actual alloy fold spends one strike");
    }
    static void full(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,Native950SmithingHammer.charged(new Item(32640),100));f.give(1511,28);
        int before=0;for(FloorItem item:World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==32208)before+=item.getAmount();
        Native950SmithingHammer.strike(f.player);check(worn(f)==null&&f.amount(1511)==28&&f.amount(32208)==0,"expiry preserves full backpack");
        int after=0;for(FloorItem item:World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==32208)after+=item.getAmount();
        check(after==before+1,"full backpack expiry conserves one owned ground seed");
        for(FloorItem item:new ArrayList<FloorItem>(World.getRegion(f.player.getRegionId()).getGroundItemsSafe()))if(item.getId()==32208)World.removeGroundItem(item);
    }
    static void checkOption(Native950ProductionUiAcceptance.Fixture f,boolean equipment){
        f.drain();Item selected=active(f);int charge=selected.getCharges(),messages=f.count(ServerPacket.MESSAGE_GAME);long rejected=f.input.snapshot().rejectedActions;
        if(equipment){int hash=(1462<<16)|31;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((122+f.clientCipher.getAsInt())&255);b.writeMedium(selected.getId());b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(Equipment.SLOT_WEAPON);f.send(b);}
        else f.button(selected.getId(),3);
        f.drain();check(f.input.snapshot().rejectedActions==rejected&&f.count(ServerPacket.MESSAGE_GAME)==messages+1,"native "+(equipment?"worn":"backpack")+" check emits exactly one message");
        check(active(f)==selected&&selected.getCharges()==charge,"charge check leaves selected item unchanged");
    }
    static final class Fixed extends Random {final int value;Fixed(int value){this.value=value;}@Override public int nextInt(int bound){return Math.min(value,bound-1);}}
}
