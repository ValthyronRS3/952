package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Encrypted original517 Fill/Remove plus bounded bank/storage custody checks. */
public final class Native950ConstructionPlankBoxBankAcceptance {
    private static int checks;
    private static void check(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);
        System.out.println("PASS native plank-box bank: "+checks+" checks; original517 controls, all eleven families, capacities, placeholders, overflow, save and callback custody.");System.exit(0);
    }
    private static void seed(Native950BankAcceptance.Fixture f,int tier,int filled,Item... bank){
        f.player.getControlerManager().forceStop();f.player.getBank().restoreNativePlaceholders(false);
        Native950FeatureState.put(f.player,137,null);Native950ConstructionPlankBox.forget(f.player);
        Native950ConstructionPlankBox.State s=Native950ConstructionPlankBox.state(f.player);s.upgrades=tier;Native950ConstructionPlankBox.save(f.player,s);
        f.seed(filled,bank);f.player.getInventory().items.set(0,new Item(51022));f.nextTick();f.nextTick();
    }
    private static int held(Native950BankAcceptance.Fixture f,int id){return Native950ConstructionPlankBox.held(f.player,id);}
    private static int transfer(Native950BankAcceptance.Fixture f,boolean fill){return Native950ConstructionPlankBoxBank.transfer(f.player,0,fill,()->f.input.snapshot().bankOpen);}
    private static void run()throws Exception {
        Native950ConstructionPlankBoxBank.verify();
        try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){
            for(int tier=0;tier<3;tier++){
                Item[] bank=new Item[11];for(int i=0;i<bank.length;i++)bank[i]=new Item(Native950ConstructionPlankBox.PLANKS[i],130);
                seed(f,tier,28,bank);int cap=Native950ConstructionPlankBox.CAPACITY[tier];long rejected=f.input.snapshot().rejectedActions;
                f.button(15,0,51022,8);f.nextTick();
                check(f.input.snapshot().rejectedActions==rejected&&f.player.getInventory().getItem(0).getId()==51022,"Native Fill accepted and retains selected box with full backpack");
                for(int id:Native950ConstructionPlankBox.PLANKS)check(held(f,id)==cap&&f.bankAmount(id)==130-cap,"Fill exact family and earned capacity "+id+" tier"+tier);
                check(f.amount(960)==0,"Bank Fill never withdraws to backpack");
                int[] display={960,8778,8780,8782,54860,54862,54864,54866,54868,54870,63190},counts=new int[11];Arrays.fill(counts,cap);
                check(f.hasPacket(Native950Packets.inventoryFull(895,false,display,counts)),"Original Make-X storage container895 refreshes after native Fill");
                byte[] saved=Native950FeatureState.stored(f.player).get(137);Native950ConstructionPlankBox.forget(f.player);
                check(Arrays.equals(saved,Native950ConstructionPlankBox.state(f.player).encode()),"Canonical saved box reconstructs without physical projection");
                f.button(15,0,51022,9);f.nextTick();
                for(int id:Native950ConstructionPlankBox.PLANKS)check(held(f,id)==0&&f.bankAmount(id)==130,"Native Remove returns exact bank family "+id);
                check(f.player.getInventory().getItem(0).getId()==51022&&f.input.snapshot().bankOpen,"Remove retains box and native bank");
                f.button(15,0,51022,9);f.nextTick();check(f.bankAmount(960)==130,"Repeated empty Remove cannot duplicate");
            }
            seed(f,0,1,new Item(960,5),new Item(8778,7));f.player.getBank().restoreNativePlaceholders(true);
            f.button(15,0,51022,8);f.nextTick();check(f.player.getBank().bankTabs[0].length==2&&f.bankAmount(960)==0&&held(f,960)==5,"Fill retains selected zero placeholders");
            f.button(15,0,51022,9);f.nextTick();check(f.player.getBank().bankTabs[0].length==2&&f.bankAmount(960)==5&&f.bankAmount(8778)==7,"Remove refills same placeholder rows");
            seed(f,0,1,new Item(960,4));check(transfer(f,true)==4&&f.player.getBank().bankTabs[0].length==0,"Exhausted bank row compacts without placeholder preference");
            f.player.getBank().bankTabs=new Item[][]{{new Item(960,Integer.MAX_VALUE-2)}};
            check(transfer(f,false)==2&&held(f,960)==2&&f.bankAmount(960)==Integer.MAX_VALUE,"Integer capacity retains undeliverable planks");
            check(transfer(f,false)==0&&held(f,960)==2,"Full integer stack refuses further debit");
            seed(f,0,1,new Item(961,8));f.player.getInventory().items.set(1,new Item(960));f.nextTick();f.nextTick();
            check(transfer(f,true)==0&&held(f,960)==0&&f.bankAmount(961)==8&&f.amount(960)==1,"Bank Fill ignores noted stock and carried planks");
            seed(f,0,1,new Item(960,5));f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
            check(transfer(f,true)==0&&held(f,960)==0&&f.bankAmount(960)==5,"Controller refusal preserves whole bank fill");
            seed(f,0,1,new Item(960,5));f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getBank().bankTabs=new Item[][]{{new Item(960,9)}};return true;}});
            check(transfer(f,true)==0&&held(f,960)==0&&f.bankAmount(960)==9,"Replaced bank survives without box credit");
            seed(f,0,1,new Item(960,5));f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getInventory().items.set(0,new Item(51022));return true;}});
            check(transfer(f,true)==0&&held(f,960)==0&&f.bankAmount(960)==5,"Equal-ID replacement box refuses stale source");
            seed(f,0,1,new Item(960,5));f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){Native950FeatureState.put(f.player,239,new byte[]{7});return true;}});
            check(transfer(f,true)==0&&held(f,960)==0&&Native950FeatureState.stored(f.player).get(239)[0]==7,"Unrelated callback feature mutation retained");
            Native950FeatureState.put(f.player,239,null);
            seed(f,0,1,new Item(960,5));f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){Native950ConstructionPlankBox.state(f.player).held[0]=1;return true;}});
            check(transfer(f,true)==0&&held(f,960)==1&&f.bankAmount(960)==5,"Changed canonical box custody refuses overwrite");
            seed(f,0,1,new Item(960,5));final int[] nested={-1};f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){nested[0]=transfer(f,true);return true;}});
            check(transfer(f,true)==5&&nested[0]==0&&held(f,960)==5&&f.bankAmount(960)==0,"Nested transfer cannot spend same bank twice");
            seed(f,0,1,new Item(960,5));check(transfer(f,true)==5,"Prepare real removal custody");
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
            check(transfer(f,false)==0&&held(f,960)==5&&f.bankAmount(960)==0,"Remove veto retains stored planks");
            seed(f,0,1,new Item(960,5));final WorldTile origin=new WorldTile(f.player);
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.setLocation(origin.getX()+1,origin.getY(),origin.getPlane());return true;}});
            check(transfer(f,true)==0&&held(f,960)==0&&f.bankAmount(960)==5,"Policy movement invalidates bank transfer");
            f.player.setLocation(origin);
            seed(f,0,1,new Item(960,5));final boolean[] source={true};
            f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){source[0]=false;return true;}});
            check(Native950ConstructionPlankBoxBank.transfer(f.player,0,true,()->source[0])==0&&held(f,960)==0&&f.bankAmount(960)==5,"Bank ownership predicate checked after callback");
            seed(f,0,1,new Item(960,5));Native950FeatureState.put(f.player,137,new byte[]{99});
            check(transfer(f,true)==0&&Native950FeatureState.stored(f.player).get(137)[0]==99&&f.bankAmount(960)==5,"Unknown saved version remains untouched");
            seed(f,0,1,new Item(960,5));f.closeModal();check(transfer(f,true)==0&&held(f,960)==0&&f.bankAmount(960)==5,"Closed native bank cannot transfer");
        }
    }
}
