package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.IntSupplier;

/** Gem duplication and artisan outfit acceptance using actual recipes and encrypted native inputs. */
public final class Native950CraftingEquipmentAcceptance {
    static int checks;static double rate;
    static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
    static boolean near(double a,double b){return Math.abs(a-b)<0.001;}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Crafting equipment checks:8 gem types/exclusions,2% threshold,charges/save/equip/expiry/banking,encrypted chisel route,all outfit pieces,5% banked leather/cloth,portable additive XP and cape bulk interaction");
    }
    static Native950Production.Recipe gem(int uncut){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Cut gem:")&&r.usesInput(uncut))return r;throw new AssertionError("Gem "+uncut);}
    static Native950Production.Recipe row(int product){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.produced().length>0&&r.produced()[0].getId()==product)return r;throw new AssertionError("Row "+product);}
    static Item active(Native950ProductionUiAcceptance.Fixture f){return Native950CraftingChisel.active(f.player);}
    static int bank(Native950ProductionUiAcceptance.Fixture f,int id){Native950Containers.Snapshot bank=Native950Skilling.containers(f.player).bankSnapshot();int count=0;for(int i=0;i<bank.ids.length;i++)if(bank.ids[i]==id)count+=bank.amounts[i];return count;}
    static void reset(Native950ProductionUiAcceptance.Fixture f){
        f.clear();for(int s=0;s<15;s++)f.player.getEquipment().getItems().set(s,null);f.level(Skills.CRAFTING,110);f.player.getTemporaryAttributtes().remove("native950.portableCrafter");
        Native950CraftingAction.setThreadLeft(f.player,0);Native950CraftingAction.capeRolls=()->9999;Native950CraftingChisel.rolls=()->0;Native950CraftingBoosts.rolls=()->9999;
    }
    static void make(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,int n){check(Native950Crafting.startInventory(f.player,r,n),"action starts "+r.label);for(int t=0;t<250&&f.player.getActionManager().hasSkillWorking();t++)f.run(1);check(!f.player.getActionManager().hasSkillWorking(),"action finishes "+r.label);}
    static void wear(Native950ProductionUiAcceptance.Fixture f,int slot,int id){f.player.getEquipment().getItems().set(slot,new Item(id));}
    static void outfit(Native950ProductionUiAcceptance.Fixture f){for(int[] e:new int[][]{{0,25185},{4,25186},{7,25187},{10,25188},{9,25189}})wear(f,e[0],e[1]);}
    static void run()throws Exception{
        IntSupplier chisel=Native950CraftingChisel.rolls,cape=Native950CraftingAction.capeRolls,outfit=Native950CraftingBoosts.rolls,portable=Native950PortableCrafter.rolls;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950Crafting.verifyCacheBindings();reset(f);double before=f.xp(Skills.CRAFTING);f.player.getSkills().addXp(Skills.CRAFTING,100);rate=(f.xp(Skills.CRAFTING)-before)/100;
            gems(f);full(f);bonuses(f);saving(f);tailoring(f);cape(f);equipping(f);route(f);
        }finally{Native950CraftingChisel.rolls=chisel;Native950CraftingAction.capeRolls=cape;Native950CraftingBoosts.rolls=outfit;Native950PortableCrafter.rolls=portable;}
    }
    static void gems(Native950ProductionUiAcceptance.Fixture f){
        for(int uncut:new int[]{1625,1627,1629,1623,1621,1619,1617,1631}){
            reset(f);f.give(32642,1);f.give(uncut,1);Native950Production.Recipe r=gem(uncut);double xp=f.xp(Skills.CRAFTING);make(f,r,1);
            check(f.amount(r.produced()[0].getId())==2&&active(f).getId()==32643&&active(f).getCharges()==5400,"eligible gem duplicates exactly once "+uncut);
            check(near(f.xp(Skills.CRAFTING)-xp,r.xp*rate),"duplicate gem grants no second XP award "+uncut);
        }
        for(int uncut:new int[]{6571,31853,56398}){reset(f);f.give(32642,1);f.give(uncut,1);Native950Production.Recipe r=gem(uncut);make(f,r,1);check(f.amount(r.produced()[0].getId())==1&&active(f).getId()==32642,"excluded onyx/hydrix/moonstone "+uncut);}
        reset(f);f.give(32642,1);f.give(1623,1);Native950CraftingChisel.rolls=()->200;make(f,gem(1623),1);check(f.amount(1607)==1&&active(f).getId()==32642,"2% exact threshold does not trigger or degrade");
        f.give(1623,1);Native950CraftingChisel.rolls=()->199;make(f,gem(1623),1);check(f.amount(1607)==3&&active(f).getCharges()==5400,"roll199 triggers2%");
        UUID id=Native950ItemState.capture(active(f)).instanceId();Item saved=Native950ItemState.decode(Native950ItemState.capture(active(f)).encode()).materialize(32643,1);
        check(saved.getCharges()==5400&&id.equals(Native950ItemState.capture(saved).instanceId()),"chisel save charge and identity");
        f.player.getInventory().items.set(f.slot(32643),saved);f.give(32642,1);f.give(1623,1);make(f,gem(1623),1);
        check(active(f).getCharges()==5200&&f.amount(32642)==1,"saved first chisel resumes without spending spare");
        int before=active(f).getCharges();Native950CraftingChisel.completed(f.player,gem(1625).withProduced(new Item[]{new Item(1633)}));check(active(f).getCharges()==before,"crushed gem cannot duplicate");
    }
    static void equipping(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32642,1);f.run(2);checkOption(f,false);
        Native950Containers c=Native950Skilling.containers(f.player);check(!Native950EquipmentActions.equip(f.player,c,f.slot(32642),32643,2).accepted&&active(f).getId()==32642,"stale wield leaves chisel new");
        f.button(32642,2);f.run(2);check(f.player.getEquipment().getItem(3).getId()==32643&&active(f).getCharges()==5600,"accepted wield converts new to used full charge");checkOption(f,true);
        f.give(1623,1);make(f,gem(1623),1);UUID id=Native950ItemState.capture(active(f)).instanceId();check(active(f).getCharges()==5400&&f.amount(1607)==2,"equipped bonus spends proper item");
        check(Native950EquipmentActions.remove(f.player,c,3,32643).accepted&&active(f).getCharges()==5400&&id.equals(Native950ItemState.capture(active(f)).instanceId()),"remove retains exact state");
    }
    static void full(Native950ProductionUiAcceptance.Fixture f){
        reset(f);wear(f,3,32642);f.give(1623,28);int before=bank(f,1607);double xp=f.xp(Skills.CRAFTING);make(f,gem(1623),28);
        check(f.amount(1607)==28&&bank(f,1607)==before+28,"full-backpack extra gems sent individually to bank");
        check(f.player.getEquipment().getItem(3)==null&&f.amount(32208)==0&&near(f.xp(Skills.CRAFTING)-xp,28*gem(1623).xp*rate),"exact28 procs consume full chisel with only28 gem XP awards");
        int seeds=0;for(FloorItem item:World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==32208){seeds+=item.getAmount();World.removeGroundItem(item);}
        check(seeds==1,"final equipped chisel seed conserved on ground with full backpack");
    }
    static void bonuses(Native950ProductionUiAcceptance.Fixture f){
        reset(f);int count=0;for(int[] piece:new int[][]{{0,25185},{4,25186},{7,25187},{10,25188},{9,25189}}){wear(f,piece[0],piece[1]);count++;check(Native950CraftingBoosts.outfitPercent(f.player)==count+(count==5?1:0),"outfit increment "+count);}
        wear(f,0,32281);check(Native950CraftingBoosts.outfitPercent(f.player)==6,"modified bandana counts as single head piece");
        f.give(1623,1);double xp=f.xp(Skills.CRAFTING);make(f,gem(1623),1);check(near(f.xp(Skills.CRAFTING)-xp,gem(1623).xp*rate*1.06),"full outfit adds exact6% base XP");
        WorldObject crafter=new WorldObject(106594,10,0,f.player.getX(),f.player.getY(),0);World.spawnObject(crafter);f.stations.add(crafter);Native950PortableCrafter.attune(f.player,crafter);Native950PortableCrafter.rolls=()->99;
        f.give(1623,1);xp=f.xp(Skills.CRAFTING);make(f,gem(1623),1);check(near(f.xp(Skills.CRAFTING)-xp,gem(1623).xp*rate*1.16),"6% outfit and10% portable add from same base");
        reset(f);f.give(25185,1);f.give(1623,1);xp=f.xp(Skills.CRAFTING);make(f,gem(1623),1);check(near(f.xp(Skills.CRAFTING)-xp,gem(1623).xp*rate),"carried outfit grants no XP bonus");
    }
    static void saving(Native950ProductionUiAcceptance.Fixture f){
        for(int product:new int[]{1059,1135,1131,10822}){
            reset(f);wear(f,0,32281);Native950CraftingBoosts.rolls=()->499;Native950Production.Recipe r=row(product);
            for(Item input:r.consumed())f.give(input.getId(),input.getAmount());for(int tool:r.tools())if(tool==1734)f.give(tool,1);
            int saved=Native950CraftingBoosts.savedInput(r,r.consumed());check(saved>0,"known ordinary leather/cloth recipe "+product);int before=bank(f,saved);
            make(f,r,1);check(f.amount(product)==r.produced()[0].getAmount()&&bank(f,saved)==before+1,"one material banked at5% per crafted item "+product);
        }
        reset(f);wear(f,0,32281);Native950CraftingBoosts.rolls=()->500;f.give(1741,1);int before=bank(f,1741);make(f,row(1059),1);check(bank(f,1741)==before,"exact5% threshold saves nothing");
        Native950CraftingBoosts.rolls=()->0;before=bank(f,1741);check(!row(1059).complete(f.player)&&bank(f,1741)==before,"failed recipe cannot refund a material");
        check(Native950CraftingBoosts.savedInput(row(1129).withExtraInput(new Item(3470)),new Item[]{new Item(1741),new Item(3470)})<0,"ambiguous multi-material blend not assigned an invented refund choice");
    }
    static void tailoring(Native950ProductionUiAcceptance.Fixture f){
        reset(f);outfit(f);wear(f,0,32281);Native950CraftingBoosts.rolls=()->0;
        Native950Tailoring.Product product=Native950Tailoring.products().get(59038);f.give(59001,2);f.give(1734,40);
        int banked=bank(f,59001);double xp=f.xp(Skills.CRAFTING);
        WorldObject pattern=f.station(Native950Tailoring.PATTERN_TABLE);
        check(Native950Tailoring.design(f.player,pattern,product,1),"starbloom design starts");f.run(4);
        check(bank(f,59001)==banked,"bandana does not save cloth at incomplete design stage");
        WorldObject table=f.station(Native950Tailoring.DRAFTING_TABLE);
        check(f.player.getActionManager().setAction(new Native950Tailoring.Work(table,"draft",false)),"outfit drafting stage starts");
        for(int t=0;t<150&&f.player.getActionManager().hasSkillWorking();t++)f.run(1);
        check(bank(f,59001)==banked&&f.amount(product.unfinished)==1,"draft stage becomes unfinished armour with no premature cloth refund");
        WorldObject dummy=f.station(Native950Tailoring.DUMMY);check(f.player.getActionManager().setAction(new Native950Tailoring.Work(dummy,"dummy",false)),"outfit dummy stage starts");
        for(int t=0;t<250&&f.player.getActionManager().hasSkillWorking();t++)f.run(1);
        check(f.amount(product.id)==1&&bank(f,59001)==banked+1,"finished starbloom item saves one cloth to bank");
        check(near(f.xp(Skills.CRAFTING)-xp,product.xp*rate*1.06),"all tailoring progress grants exact6% outfit XP");
    }
    static void cape(Native950ProductionUiAcceptance.Fixture f){
        reset(f);outfit(f);wear(f,Equipment.SLOT_CAPE,9780);f.give(32642,1);f.give(1623,10);final int[] calls={0};Native950CraftingChisel.rolls=()->{calls[0]++;return 0;};Native950CraftingAction.capeRolls=()->0;
        double xp=f.xp(Skills.CRAFTING);make(f,gem(1623),10);check(f.amount(1607)==11&&calls[0]==1&&active(f).getCharges()==5400,"cape's first gem can duplicate; nine additional gems cannot roll or degrade chisel");
        check(near(f.xp(Skills.CRAFTING)-xp,gem(1623).xp*10*1.06*rate),"cape bulk gems all retain outfit XP");
    }
    static void route(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(32643,1);f.give(1623,1);f.run(2);f.use(32643,1623);check(f.menu().isNativeOpen(),"used crystal chisel on gem opens native Crafting menu");f.choose(0);f.choose(0);f.run(8);
        check(f.amount(1607)==2&&active(f).getCharges()==5400,"encrypted chisel gem Make-X routes effect and charge");
    }
    static void checkOption(Native950ProductionUiAcceptance.Fixture f,boolean equipped){
        f.drain();Item selected=active(f);int charge=selected.getCharges(),messages=f.count(ServerPacket.MESSAGE_GAME);long rejected=f.input.snapshot().rejectedActions;
        if(equipped){int hash=(1462<<16)|31;io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((122+f.clientCipher.getAsInt())&255);b.writeMedium(selected.getId());b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(3);f.send(b);}else f.button(selected.getId(),3);
        f.drain();check(f.input.snapshot().rejectedActions==rejected&&f.count(ServerPacket.MESSAGE_GAME)==messages+1,"native Check charges "+equipped);check(active(f)==selected&&selected.getCharges()==charge,"inspection keeps chisel unchanged");
    }
}
