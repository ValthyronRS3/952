package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.item.Item;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Reuses the real bank chest/ISAAC fixture, with actual517 preset widgets and selectors. */
public final class Native950BankPresetsAcceptance {
    private static int checks;
    private static void require(boolean condition,String message){checks++;if(!condition)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        require(args.length==1&&NativeCacheVerification.isEnforced(),"Usage: verified Native950BankPresetsAcceptance <cache>");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.cache.loaders.BodyDefinitions.init();Native950BankUi.verify();Native950BankPresetUi.verify();
        com.rs.cache.loaders.IComponentDefinitions returnButton=com.rs.cache.loaders.IComponentDefinitions.getInterface(517)[86];
        require(!returnButton.decodeIncomplete&&Arrays.equals(new String[]{"Close"},returnButton.ops)
                &&Arrays.equals(new Object[]{6233,-2147483645,-1,28228,"Return to Bank"},returnButton.onLoadHook),"Current Return to Bank component86 binding changed");
        Native950World.getInstance().execute(()->{
            require(World.getPlayers().isEmpty(),"Disposable world required");
            try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
                for(int preset=0;preset<18;preset++){
                    for(int s=0;s<19;s++)f.player.getEquipment().getItems().set(s,null);
                    f.seed(0,new Item(1511,10),new Item(440,5));
                    f.player.getInventory().items.set(0,new Item(995,30+preset));f.player.getInventory().items.set(preset+2,new Item(1511,1));
                    f.player.getEquipment().getItems().set(3,new Item(1277,1));f.nextTick();
                    Map<Integer,Long> before=totals(f);f.control(69);f.button(267,preset+1,-1,1);f.control(303);
                    Native950BankPresets.View v=Native950BankPresets.view(f.player,preset);
                    require(v.saved&&v.inventoryIds[0]==995&&v.inventoryAmounts[0]==30+preset&&v.inventoryIds[preset+2]==1511&&v.equipmentIds[3]==1277,"Wrong selected preset saved "+preset);
                    require(before.equals(totals(f)),"Saving a selector moved an item");
                    require(f.hasPacket(Native950Packets.varbitSmall(22179,preset+1)),"Current selected varbit missing");
                    require(f.hasPacket(Native950Packets.runClientScript(8471,(517<<16)|283,equipmentContainer(preset))),"Current equipment preview layout/container missing");
                    require(f.hasContainer(inventoryContainer(preset))&&f.hasContainer(equipmentContainer(preset)),"Preset preview containers not sent");
                    f.control(39);f.control(42);require(f.amount(995)==0&&f.player.getEquipment().getItems().get(3)==null,"Real bank deposit failed before preset load");
                    f.button(267,preset+1,-1,2);
                    require(f.player.getInventory().getItem(0)!=null&&f.player.getInventory().getItem(0).getId()==995&&f.amount(995)==30+preset,"Preset failed coins exact slot "+preset+" : "+f.emittedMessages());
                    require(f.player.getInventory().getItem(preset+2)!=null&&f.player.getInventory().getItem(preset+2).getId()==1511,"Preset lost an inventory gap "+preset);
                    require(f.player.getEquipment().getItems().get(3)!=null&&f.player.getEquipment().getItems().get(3).getId()==1277,"Preset did not equip bronze sword "+preset);
                    require(before.equals(totals(f)),"Preset moved value outside three containers "+preset);
                    Native950Containers.Snapshot a=f.input.snapshot().inventory,b=f.input.snapshot().bank,e=f.input.snapshot().equipment;
                    f.button(267,preset+1,-1,2);require(a.same(f.input.snapshot().inventory)&&b.same(f.input.snapshot().bank)&&e.same(f.input.snapshot().equipment),"Replayed load changed completed preset");
                }
                f.button(267,18,-1,1);byte[] saved=Native950FeatureState.stored(f.player).get(13);
                f.button(267,0,-1,3);f.button(267,20,-1,3);f.button(303,1,-1,1);f.button(267,18,995,3); // BIG8P2 bankui: row 19 is now the beast of burden preset; 20 is out of bounds
                require(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(13)),"Forged actor bounds or item changed templates");
                f.button(279,0,1511,1);require(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(13)),"Wrong preset item identity removed a selector");
                Map<Integer,Long> before=totals(f);f.button(279,0,995,1);
                require(Native950BankPresets.view(f.player,17).inventoryIds[0]==-1&&before.equals(totals(f)),"Template remove destroyed an actual item");
                f.button(268,18,-1,1);require(!Native950BankPresets.view(f.player,17).inventoryEnabled,"Row inventory toggle did not persist");
                f.button(269,18,-1,1);require(!Native950BankPresets.view(f.player,17).equipmentEnabled,"Row equipment toggle did not persist");
                f.control(84);require(before.equals(totals(f)),"Both-disabled preset changed containers");
                f.control(295);f.control(297);require(Native950BankPresets.view(f.player,17).inventoryEnabled&&Native950BankPresets.view(f.player,17).equipmentEnabled,"Selected toggles did not reenable same preset");
                byte[] checkpoint=Native950SkillProgress.capture(f.player).encode();Native950FeatureState.put(f.player,13,null);
                Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(checkpoint))).restore(f.player);
                require(Native950BankPresets.view(f.player,0).saved&&Native950BankPresets.view(f.player,17).saved&&Native950BankPresets.view(f.player,17).inventoryIds[0]==-1,"Preset selectors failed full skill-save roundtrip");
                saved=Native950FeatureState.stored(f.player).get(13);before=totals(f);
                f.button(86,0,-1,1);require(!f.hasPacket(Native950Packets.varbitSmall(39433,0)),"Forged Return slot closed editor");
                f.button(86,-1,995,1);require(!f.hasPacket(Native950Packets.varbitSmall(39433,0)),"Forged Return item closed editor");
                f.button(86,-1,-1,2);require(!f.hasPacket(Native950Packets.varbitSmall(39433,0)),"Forged Return operation closed editor");
                f.button(86,-1,-1,1);
                require(f.hasPacket(Native950Packets.varbitSmall(39433,0))&&f.input.snapshot().bankOpen
                        &&f.player.getInterfaceManager().getInterfaceParentId(517)==((1477<<16)|694)
                        &&!f.hasFrame(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.IF_CLOSESUB),"Actual Return to Bank86 did not restore transfer view inside same bank");
                require(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(13))&&before.equals(totals(f)),"Return to Bank mutated saved selectors or economic items");
                f.button(86,-1,-1,1);require(!f.hasPacket(Native950Packets.varbitSmall(39433,1))&&f.input.snapshot().bankOpen,"Repeated Return reopened editor or closed bank");
                f.button(119,0,-1,1);require(f.hasPacket(Native950Packets.varbitSmall(39433,1)),"Quick preset control could not reopen editor after Return");
                f.control(310);require(f.hasPacket(Native950Packets.varbitSmall(39433,0))&&f.input.snapshot().bankOpen,"Preset Close closed whole bank or failed to restore transfer view");
                f.control(153);require(f.hasPacket(Native950Packets.varbitSmall(45191,1)),"Presets side-tab failed");
                f.button(119,100,-1,1);require(f.hasPacket(Native950Packets.varbitSmall(49662,1)),"Second preset page failed");
                f.button(119,1,-1,3);require(f.hasPacket(Native950Packets.varbitSmall(22179,10))&&f.hasPacket(Native950Packets.varbitSmall(39433,1)),"Page2 quick Settings did not select preset10");
                f.control(317);saved=Native950FeatureState.stored(f.player).get(13);before=totals(f);
                f.button(86,-1,-1,1);require(!f.input.snapshot().bankOpen&&!f.hasPacket(Native950Packets.varbitSmall(39433,0)),"Closed-bank Return revived retired preset UI");
                f.control(303);f.button(267,10,-1,2);f.button(119,1,-1,2);
                require(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(13))&&before.equals(totals(f)),"Closed-bank inputs reached preset mutations");
                policiesAndMetadata(f);
                editorRefreshAndExactItemDrag(f);
                optimisticRemovalAndFamiliarEditing(f);
                bankDestinationPolicies(f);
                require(f.input.snapshot().handlerFailures==0,"Preset handler failure");
            }
            require(World.getPlayers().isEmpty(),"Fixture leaked player");return null;
        }).get(90,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failure");
        System.out.println("PASS bank presets: "+checks+" assertions across18 exact native slots, real bank deposits/loads, current preview containers, toggles, save restore, actor guards and closed-bank replay.");
    }
    private static void editorRefreshAndExactItemDrag(Native950BankAcceptance.Fixture f){
        for(int slot=0;slot<19;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(1511,10));
        Item whip=new Item(36621,1);com.rs.game.player.actions.invention.InventionData data=new com.rs.game.player.actions.invention.InventionData(123);
        data.setOriginalItemId(4151);whip.setInventionData(data);f.player.getInventory().items.set(0,whip);f.nextTick();f.nextTick();
        f.control(69);f.button(267,1,-1,1);f.control(303);
        Map<Integer,Long> before=totals(f);
        Native950BankUiReviewAcceptance.drag(f,15,0,36621,279,5,36621);
        Native950BankPresets.View view=Native950BankPresets.view(f.player,0);
        require(view.inventoryIds[0]==-1&&view.inventoryIds[5]==36621,"Moving an augmented selector duplicated it or failed");
        require(f.player.getInventory().getItem(0)==whip&&before.equals(totals(f)),"Editing an augmented selector moved the actual item");
        require(f.hasContainer(inventoryContainer(0))&&!f.hasContainer(equipmentContainer(0))
                &&!f.hasContainer(inventoryContainer(17)),"A slot edit resent unchanged preview containers");
        f.control(295);
        require(!f.hasContainer(inventoryContainer(0))&&!f.hasContainer(equipmentContainer(0)),"A preset checkbox resent unchanged previews");
        f.control(295);
    }
    private static void policiesAndMetadata(Native950BankAcceptance.Fixture f){
        for(int slot=0;slot<19;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(1511,10));f.player.getInventory().items.set(7,new Item(1512,200000));f.nextTick();
        f.control(69);f.button(267,1,-1,1);f.control(303);f.control(39);
        require(f.bankAmount(1511)==200010&&f.amount(1512)==0,"Preset fixture note deposit did not normalize");
        f.button(267,1,-1,2);
        require(f.player.getInventory().getItem(7).getId()==1512&&f.amount(1512)==200000&&f.bankAmount(1511)==10,"Preset failed exact noted quantity or normalization: "+f.emittedMessages());
        for(int slot=0;slot<19;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(1511,10));f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.ATTACK,200000000);
        Item whip=new Item(36621,1);com.rs.game.player.actions.invention.InventionData data=new com.rs.game.player.actions.invention.InventionData(123);
        data.setOriginalItemId(4151);whip.setInventionData(data);f.player.getEquipment().getItems().set(3,whip);f.nextTick();
        Native950ItemState original=Native950ItemState.capture(whip);
        f.control(69);f.button(267,1,-1,1);f.control(303);f.control(42);
        Item bankWhip=f.player.getBank().bankTabs[0][f.bankSlot(36621)];bankWhip.getInventionData().setXp(789);
        Native950ItemState latest=Native950ItemState.capture(bankWhip);f.button(267,1,-1,2);
        require(f.player.getEquipment().getItems().get(3)!=null&&latest.equals(Native950ItemState.capture(f.player.getEquipment().getItems().get(3))),"Preset restored old modified metadata instead of selecting latest owned UUID: "+f.emittedMessages());
        require(!original.equals(latest)&&original.instanceId().equals(latest.instanceId()),"Modified test did not advance same UUID");
        f.control(42);int bankSlot=f.bankSlot(36621);Item impostor=new Item(36621,1);
        com.rs.game.player.actions.invention.InventionData other=new com.rs.game.player.actions.invention.InventionData(789);other.setOriginalItemId(4151);impostor.setInventionData(other);
        f.player.getBank().bankTabs[0][bankSlot]=impostor;Native950Containers.Snapshot bank=f.input.snapshot().bank;
        f.button(267,1,-1,2);require(f.player.getEquipment().getItems().get(3)==null&&bank.same(f.input.snapshot().bank),"Preset silently substituted same-ID modified item");
        f.player.getBank().bankTabs[0][bankSlot]=bankWhip;f.nextTick();f.button(267,1,-1,2);
        require(latest.equals(Native950ItemState.capture(f.player.getEquipment().getItems().get(3))),"Restored exact UUID did not load");
        for(int slot=0;slot<19;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(1511,10));f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.MAGIC,200000000);
        f.player.getEquipment().getItems().set(3,new Item(58486,1));f.nextTick();f.control(69);f.button(267,1,-1,1);f.control(303);f.control(42);
        for(int mode=0;mode<3;mode++){
            final int policy=mode;Native950Containers.Snapshot before=f.input.snapshot().bank;
            f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}
                @Override public boolean canEquip(int slot,int id){if(policy==0)return false;if(policy==1)f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.MAGIC,0);else f.player.lock();return true;}});
            f.button(267,1,-1,2);
            require(f.player.getEquipment().getItems().get(3)==null&&before.same(f.input.snapshot().bank),"Preset policy callback bypassed equipment/requirement/activity check "+mode);
            f.player.getControlerManager().removeControlerWithoutCheck();f.player.unlock();f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.MAGIC,200000000);
        }
        f.button(267,1,-1,2);require(f.player.getEquipment().getItems().get(3)!=null&&f.player.getEquipment().getItems().get(3).getId()==58486,"Valid two-handed staff preset refused: "+f.emittedMessages());
    }
    private static void optimisticRemovalAndFamiliarEditing(Native950BankAcceptance.Fixture f){
        for(int slot=0;slot<19;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(1511,10));
        f.player.getInventory().items.set(0,new Item(1511,1));
        f.player.getEquipment().getItems().set(3,new Item(1277,1));f.nextTick();f.nextTick();
        f.control(69);f.button(267,1,-1,1);f.control(303);
        require(!f.hasPacket(Native950Packets.varbitSmall(22189,0)),"Saving a preset reset its client-local name selection");
        Map<Integer,Long> before=totals(f);
        f.button(279,0,-1,1);
        require(Native950BankPresets.view(f.player,0).inventoryIds[0]==-1,"Optimistically cleared backpack preview did not remove selector");
        f.button(289,3,-1,1);
        require(Native950BankPresets.view(f.player,0).equipmentIds[3]==-1&&before.equals(totals(f)),"Optimistically cleared worn preview changed actual equipment or failed");
        f.control(303);
        f.button(279,0,995,1);
        require(Native950BankPresets.view(f.player,0).inventoryIds[0]==1511&&f.hasContainer(inventoryContainer(0)),"Rejected preview removal did not restore authoritative actor");
        Native950BankUiReviewAcceptance.drag(f,15,0,1511,289,4,1511);
        require(f.hasContainer(equipmentContainer(0))&&Native950BankPresets.view(f.player,0).equipmentIds[4]==-1,"Rejected worn-slot drag did not repair the client preview");
        f.button(267,19,-1,1);
        Native950BankUiReviewAcceptance.drag(f,15,0,1511,279,31,1511);
        int[][] familiar=Native950BankFamiliarPreset.view(f.player);
        require(familiar[0][31]==1511&&familiar[0][30]==-1&&f.hasContainer(741),"Familiar preset's 32nd slot cannot be edited");
        require(before.equals(totals(f)),"Editing familiar preset moved an actual item");
        f.button(279,31,-1,1);
        require(Native950BankFamiliarPreset.view(f.player)[0][31]==-1&&f.hasContainer(741),"Familiar preset's optimistically cleared final slot was not removed");
        Native950BankUiReviewAcceptance.drag(f,15,0,1511,279,32,1511);
        require(Native950BankFamiliarPreset.view(f.player)[0][31]==-1&&before.equals(totals(f)),"Out-of-range familiar preset edit moved value");
    }
    private static void bankDestinationPolicies(Native950BankAcceptance.Fixture f){
        for(int slot=0;slot<19;slot++)f.player.getEquipment().getItems().set(slot,null);
        f.seed(0,new Item(58486,1));f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.MAGIC,200000000);
        f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}
            @Override public boolean canEquip(int slot,int id){f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.MAGIC,0);return true;}});
        require(Native950BankExtras.equipFromBank(f.player,0,1)!=null&&f.player.getEquipment().getItems().get(3)==null&&f.bankAmount(58486)==1,
                "Bank-to-worn transaction ignored changed skill requirements");
        f.player.getControlerManager().removeControlerWithoutCheck();
        f.seed(0,new Item(995,10));f.player.setMoneyPouchValue(100);
        f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}
            @Override public boolean processMoneyPouch(){f.player.setMoneyPouchValue(90);return true;}});
        require(Native950BankExtras.depositPouch(f.player)!=null&&f.bankAmount(995)==10&&f.player.getMoneyPouchValue()==90,
                "Pouch deposit overwrote a controller's concurrent debit");
        f.player.getControlerManager().removeControlerWithoutCheck();
        f.seed(0,new Item(1277,1));f.control(60);f.button(0,1277,6);
        require(Native950BankHooks.inputActive(f.player),"Worn Withdraw-X prompt did not open");
        f.player.getBank().bankTabs[0][0]=new Item(1277,1);f.count(1);
        require(f.player.getEquipment().getItems().get(3)==null&&f.bankAmount(1277)==1,"Pending worn Withdraw-X consumed a replaced same-ID item");
        f.control(56);
        f.seed(0,new Item(1511,10));f.player.getInventory().items.set(0,new Item(995,5));f.nextTick();f.nextTick();
        Native950BankExtras.depositUsed(f.player,0,995);
        require(Native950BankHooks.inputActive(f.player),"Use-on-bank quantity prompt did not open");
        f.player.getInventory().items.set(0,new Item(995,5));f.count(4);
        require(f.amount(995)==5&&f.bankAmount(995)==0,"Use-on-bank quantity prompt consumed a replaced same-ID item");
        Item modified=new Item(1277,1);com.rs.game.player.actions.invention.InventionData instance=new com.rs.game.player.actions.invention.InventionData(10);
        instance.setOriginalItemId(1277);modified.setInventionData(instance);
        f.seed(0,modified,new Item(1511,1));Native950BankTabs.placeInTab(f.player,0,1);
        f.player.getSkills().setXpWithoutRefresh(com.rs.game.player.Skills.SUMMONING,com.rs.game.player.Skills.getXPForLevel(com.rs.game.player.Skills.SUMMONING,99));
        f.player.getSkills().setLevelWithoutRefresh(com.rs.game.player.Skills.SUMMONING,99);
        Native950Familiars.Profile yak=Native950Familiars.profile(12093);f.player.getInventory().items.set(0,new Item(yak.pouchId,1));
        require(Native950Familiars.summon(f.player,0,yak)==null,"Familiar exchange regression could not summon yak");
        java.util.List<Item> held=Native950FamiliarStorage.live(f.player);held.clear();held.add(new Item(1277,1));f.nextTick();f.nextTick();
        for(int mode=0;mode<2;mode++){
            final boolean notes=mode==0;
            f.player.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){public void start(){}
                @Override public boolean canAddInventoryItem(int id,int amount){
                    if(notes)f.player.getBank().restoreNativePreferences(true,1,1);else f.player.getBank().restoreNativePlaceholders(true);return true;
                }});
            Native950BankUiReviewAcceptance.drag(f,201,f.bankSlot(1511),1277,35,0,1511);
            require(f.bankAmount(1511)==1&&held.get(0).getId()==1277,"Familiar drag committed after callback changed bank preferences");
            f.player.getControlerManager().removeControlerWithoutCheck();f.player.getBank().restoreNativePreferences(false,1,1);f.player.getBank().restoreNativePlaceholders(false);f.nextTick();f.nextTick();
        }
        Native950BankUiReviewAcceptance.drag(f,201,f.bankSlot(1511),1277,35,0,1511);
        require(Native950BankTabs.tabOf(f.player,modified)==1&&f.bankAmount(1511)==0&&held.get(0).getId()==1511,
                "Familiar exchange moved an existing modified same-ID row into the source tab");
        Item ordinary=null;for(Item row:f.player.getBank().bankTabs[0])if(row.getId()==1277&&Native950ItemState.capture(row).isEmpty())ordinary=row;
        require(ordinary!=null&&Native950BankTabs.tabOf(f.player,ordinary)==0,"Returned ordinary familiar item did not adopt the source tab");
        held.clear();Native950Familiars.dismiss(f.player,Native950Familiars.activeNpc(f.player));
    }
    private static int inventoryContainer(int index){return index<10?706+2*index:index<15?896+2*(index-10):946+2*(index-15);}
    private static int equipmentContainer(int index){return inventoryContainer(index)+1;}
    private static Map<Integer,Long> totals(Native950BankAcceptance.Fixture f){
        Map<Integer,Long> result=new TreeMap<>();for(Item[] items:new Item[][]{f.player.getInventory().items.getItems(),f.player.getEquipment().getItems().getItems(),f.player.getBank().bankTabs[0]})
            for(Item item:items)if(item!=null&&item.getAmount()>0)result.put(item.getId(),result.getOrDefault(item.getId(),0L)+item.getAmount());return result;
    }
}
