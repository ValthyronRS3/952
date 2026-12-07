package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Real fill/empty, bank and save custody reflected by the actual item-variable slice. */
public final class Native950RunecraftingPouchTooltipAcceptance {
    static int checks;
    static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    static int rendered(Item item){int[] fields=Native950ItemVariables.of(item);VarBitDefinitions bit=VarBitDefinitions.getClientVarpBitDefinitions(16523);check(fields.length==2&&fields[0]==bit.baseVar,"Canonical item variable parent");return(fields[1]>>>bit.startBit)&((1<<(bit.endBit-bit.startBit+1))-1);}
    static Item pouch(Native950QuestTestFixture f){return f.player.getInventory().getItem(f.slot(24205));}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS native massive-pouch tooltip: "+checks+" checks; actual fill/debit, canonical relic fields, bank, save/relog and malformed-state refusal");System.exit(0);
    }
    static void run()throws Exception{
        Native950RunecraftingPouchTooltip.verify();
        check(Native950ItemVariables.of(new Item(24204,5)).length==0,"Fresh stack keeps authored static tooltip");
        check(rendered(new Item(24205,1))==756,"Unmigrated legacy active pouch uses canonical full charge interpretation");
        for(int charge:new int[]{0,1,18,738,756}){Item p=Native950RunecraftingPouchTxn.active(new Item(24204,1),charge);check(rendered(p)==charge,"Exact active charge "+charge);}
        Item bad=new Item(24205,1);bad.setCharges(758);check(Native950ItemVariables.of(bad).length==0,"Unsupported over-cap item has no misleading hover");
        Native950QuestTestFixture f=new Native950QuestTestFixture("pouch-hover",new WorldTile(3217,3258,0));
        try{
            f.level(Skills.RUNECRAFTING,110);f.give(24204,1);f.give(7936,18);Native950RunecraftingPouchAcceptance.fill(f);
            check(rendered(pouch(f))==738,"Encrypted fill publishes eighteen spent essence charges");UUID id=Native950ItemState.capture(pouch(f)).instanceId();
            Native950Containers c=Native950Skilling.containers(f.player);int[] before=c.inventorySnapshot().itemVariables()[f.slot(24205)];
            check(before.length==2&&before[1]>>>6==738,"Full native backpack snapshot publishes own charge counter");
            Native950RunecraftingPouchAcceptance.empty(f);check(rendered(pouch(f))==738,"Empty does not recharge hover");
            check(c.deposit(f.slot(24205),24205,1).moved==1,"Charged pouch deposits intact");int bs=-1;Native950Containers.Snapshot bank=c.bankSnapshot();for(int i=0;i<bank.ids.length;i++)if(bank.ids[i]==24205)bs=i;
            check(bs>=0&&bank.itemVariables()[bs][1]>>>6==738,"Bank snapshot retains per-item lifetime");check(c.withdraw(bs,24205,1).moved==1,"Charged pouch withdraws");
            f=f.relog("pouch-hv-save");check(rendered(pouch(f))==738&&id.equals(Native950ItemState.capture(pouch(f)).instanceId()),"Real character codec preserves hover and identity");
            Native950ArchaeologyState.Relics r=new Native950ArchaeologyState.Relics();r.unlocked=1L<<Native950ArchaeologyRelics.POUCH_PROTECTOR;r.loadouts[0][0]=Native950ArchaeologyRelics.POUCH_PROTECTOR;Native950ArchaeologyState.storeRelics(f.player,r);Native950ArchaeologyRelicsUi.sync(f.player);
            check(f.player.getVarsManager().getBitValue(57205)==0&&f.player.getVarsManager().getBitValue(57207)==Native950ArchaeologyRelicsUi.relicId(Native950ArchaeologyRelics.POUCH_PROTECTOR),"Existing canonical relic fields reach native infinite-label predicate");
            Native950RunecraftingPouchAcceptance.fill(f);check(rendered(pouch(f))==738,"Protector keeps remaining lifetime unchanged");
        }finally{f.close();}
    }
}
