package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Every generic urn family uses the same bounded bank/backpack lifecycle. */
public final class Native950UrnsLifecycleAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" generic urn lifecycle checks across Mining, Fishing, Woodcutting, Smithing, Hunter, Runecrafting, Divination and Prayer");
    }
    private static void reset(Native950ProductionUiAcceptance.Fixture f){
        f.player.getControlerManager().removeControlerWithoutCheck();f.clear();f.player.getBank().bankTabs=new Item[][]{new Item[0]};
        for(int i=0;i<f.player.getEquipment().getItems().getSize();i++)f.player.getEquipment().getItems().set(i,null);
        Native950GameSettings.set(f.player,41748,0);
    }
    private static Item partial(int id,int charges){Item item=new Item(id,1,charges);item.generateUUID();return item;}
    private static void run()throws Exception{
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            for(int skill:new int[]{Skills.MINING,Skills.FISHING,Skills.WOODCUTTING,Skills.SMITHING,Skills.HUNTER,Skills.RUNECRAFTING,Skills.DIVINATION}){
                int[] first=null,last=null,exquisite=null;for(int[] row:Native950Urns.URNS)if(row[0]==skill){if(first==null)first=row;if(row[7]==0)last=row;else exquisite=row;}
                final int[] base=first;reset(f);Item bank=partial(base[2],123);java.util.UUID uuid=Native950ItemState.capture(bank).instanceId();f.player.getBank().bankTabs=new Item[][]{{bank}};f.give(base[1],2);
                check(Native950Urns.fill(f.player,skill,1,10)==100,"Banked partial receives base XP "+skill);
                Item held=f.player.getInventory().getItem(f.slot(base[2]));check(held.getCharges()==223&&uuid.equals(Native950ItemState.capture(held).instanceId())&&f.amount(base[1])==2&&f.player.getBank().getItem(base[2])==null,"Bank retrieval retains UUID/progress/empties "+skill);
                f.give(last[1],1);check(Native950Urns.fill(f.player,skill,base[4]+1,10)==0&&f.amount(last[2])==0,"Unsuitable started tier blocks a second tier "+skill);
                reset(f);f.player.getBank().bankTabs=new Item[][]{{new Item(base[3],10)}};f.give(base[1],1);check(Native950Urns.started(f.player,skill)==10&&Native950Urns.fill(f.player,skill,1,10)==0,"Ten ordinary urn cap "+skill);
                f.give(exquisite[1],1);check(Native950Urns.fill(f.player,skill,1,10)==100&&f.amount(exquisite[2])==1&&Native950Urns.started(f.player,skill)==10,"Exquisite ignores ordinary cap "+skill);
                reset(f);bank=partial(base[2],123);f.player.getBank().bankTabs=new Item[][]{{bank}};f.give(base[1],1);f.give(229,27);
                check(Native950Urns.fill(f.player,skill,1,10)==0&&f.player.getBank().bankTabs[0][0]==bank&&f.amount(base[1])==1,"Full backpack cannot replace empty or lose banked partial "+skill);
                reset(f);f.give(base[2],1);Item invalid=f.player.getInventory().getItem(f.slot(base[2]));invalid.setCharges(base[5]+1);
                check(Native950Urns.fill(f.player,skill,1,10)==0&&invalid.getCharges()==base[5]+1,"Overfilled partial is preserved "+skill);
                invalid.setCharges(0);check(Native950Urns.fill(f.player,skill,1,Double.NaN)==0&&Native950Urns.fill(f.player,skill,1,Double.POSITIVE_INFINITY)==0&&invalid.getCharges()==0,"Nonfinite input is a no-op "+skill);
                f.player.getBank().bankTabs=new Item[][]{{new Item(base[3],Integer.MAX_VALUE),new Item(last[3],Integer.MAX_VALUE)}};check(Native950Urns.started(f.player,skill)==Integer.MAX_VALUE,"Large totals saturate "+skill);
            }
            reset(f);Item prayer=partial(20413,200);f.player.getBank().bankTabs=new Item[][]{{prayer}};f.give(20412,1);
            check(Native950Urns.collectAshes(f.player,20264,1)&&f.amount(20413)==1&&f.amount(20412)==1&&f.player.getInventory().getItem(f.slot(20413)).getCharges()>200,"Prayer ash pickup restores the same banked partial");
            check(!Native950Urns.collectAshes(f.player,20268,1),"Unsuitable active Prayer tier rejects higher ashes");
            callbacks(f);malformed(f);reset(f);f.run(2);
        }
    }
    private static void callbacks(Native950ProductionUiAcceptance.Fixture f){
        reset(f);Item bank=partial(20383,500);f.player.getBank().bankTabs=new Item[][]{{bank}};f.give(20382,1);
        f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
        check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.player.getBank().bankTabs[0][0]==bank&&f.amount(20382)==1,"Controller veto keeps bank partial and empty");
        f.player.getControlerManager().removeControlerWithoutCheck();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){f.player.getBank().bankTabs[0][0]=partial(20383,500);return true;}});
        check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.amount(20383)==0&&f.amount(20382)==1,"Replaced bank instance invalidates retrieval");
        f.player.getControlerManager().removeControlerWithoutCheck();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){f.player.getBank().bankTabs=null;return true;}});
        check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.amount(20383)==0&&f.amount(20382)==1,"Detached bank callback does not publish retrieval");
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};
        reset(f);f.player.getBank().bankTabs=new Item[][]{{partial(20383,500)}};f.give(20322,1);
        check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.amount(20383)==0,"Another skill's empty urn cannot trigger retrieval");
    }
    private static void malformed(Native950ProductionUiAcceptance.Fixture f){
        reset(f);f.give(20382,1);Item bank=new Item(20383,1,-1);f.player.getBank().bankTabs=new Item[][]{{bank}};
        check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.player.getBank().bankTabs[0][0]==bank,"Negative bank charge is not retrieved or repaired");
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};f.player.getInventory().items.set(1,new Item(20383,1,-1));
        check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.player.getInventory().getItem(1).getCharges()==-1,"Negative carried charge cannot grant free progress");
        f.player.getInventory().items.set(1,new Item(20383,2,0));check(Native950Urns.fill(f.player,Skills.MINING,1,10)==0&&f.player.getInventory().getItem(1).getAmount()==2,"Malformed stacked partial is preserved");
    }
}
