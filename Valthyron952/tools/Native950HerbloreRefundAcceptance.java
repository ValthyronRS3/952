package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.DoubleSupplier;

/** Actual registered recipes and native player inventory, with deterministic scroll rolls. No saves or listener. */
public final class Native950HerbloreRefundAcceptance {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{run();return null;}).get(120,TimeUnit.SECONDS);
        System.out.println("PASS: "+checks+" Herblore ingredient conservation checks (all unfinished vials, all interchangeable secondaries, Sanfew chain, multi-quantity saves, vulnerability bomb rune exclusions, failure/no-unlock boundaries, encrypted caviar route)");
    }
    private static void run()throws Exception{
        DoubleSupplier original=Native950HerbloreBoosts.rolls;
        try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
            Native950HerbloreBoosts.setFlags(f.player,Native950HerbloreBoosts.WASTELESS);
            Native950HerbloreBoosts.rolls=()->0.0;
            unfinished(f);alternatives(f);sanfew(f);bombs(f);quantity(f);boundaries(f);routing(f);bonusDelivery(f);
        }finally{Native950HerbloreBoosts.rolls=original;}
    }
    private static void prepare(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r,Item[] inputs){
        f.clear();f.level(Skills.HERBLORE,120);
        for(Item input:inputs)f.give(input.getId(),input.getAmount());
        f.run(2);
    }
    private static void make(Native950ProductionUiAcceptance.Fixture f,Native950Production.Recipe r){
        double before=f.xp(Skills.HERBLORE);
        check(r.refusal(f.player)==null,"Recipe refusal "+r.label+": "+r.refusal(f.player));
        check(r.complete(f.player),"Completion "+r.label);
        check(Math.abs(f.xp(Skills.HERBLORE)-before-r.xp)<1e-6,"One base XP award "+r.label);
        check(f.amount(r.produced()[0].getId())==r.produced()[0].getAmount(),"One output "+r.label);
    }
    private static void unfinished(Native950ProductionUiAcceptance.Fixture f){
        int rows=0;
        for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE&&r.usesInput(227)&&Native950HerbloreBoosts.potion(r)){
            Item[] inputs=r.consumed();check(inputs.length==2,"Two unfinished inputs "+r.label);
            int herb=inputs[0].getId()==227?inputs[1].getId():inputs[0].getId();
            for(int vial:new int[]{227,30363}){
                prepare(f,r,new Item[]{new Item(herb),new Item(vial)});make(f,r);
                check(f.amount(herb)==1&&f.amount(227)==0&&f.amount(30363)==0,"Save herb, never vial "+r.label+" vial="+vial);
            }
            rows++;
        }
        check(rows>=20,"Coverage of all unfinished water families: "+rows);
        System.out.println("PASS: "+rows+" unfinished recipes, both vial variants");
    }
    private static void alternatives(Native950ProductionUiAcceptance.Fixture f){
        int cases=0;
        for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE&&!r.usesInput(227)&&Native950HerbloreBoosts.potion(r)&&r.alternativeIds().length>0){
            Item[] canonical=r.consumed();int[] choices=r.alternativeIds();
            check(canonical.length==2&&canonical[1].getId()==choices[0],"Secondary family order "+r.label);
            for(int choice:choices){
                Item secondary=new Item(choice,canonical[1].getAmount());
                prepare(f,r,new Item[]{canonical[0],secondary});make(f,r);
                check(f.amount(choice)==secondary.getAmount(),"Actual consumed alternative returned "+r.label+" choice="+choice);
                for(int other:choices)if(other!=choice)check(f.amount(other)==0,"No invented alternative "+other+" for "+choice);
                check(f.amount(canonical[0].getId())==0,"Primary not refunded "+r.label);cases++;
            }
        }
        check(cases>30,"Alternative coverage "+cases);
        System.out.println("PASS: "+cases+" actual interchangeable secondary choices");
    }
    private static void sanfew(Native950ProductionUiAcceptance.Fixture f){
        for(int product:new int[]{10919,10927}){
            Native950Production.Recipe r=Native950Herblore.recipe(product,65);Item[] used=r.consumed();
            prepare(f,r,used);make(f,r);
            check(f.amount(used[0].getId())==used[0].getAmount()&&f.amount(used[1].getId())==0,"Sanfew saves secondary before cache-appended base "+product);
        }
    }
    private static void bombs(Native950ProductionUiAcceptance.Fixture f){
        for(int level:new int[]{103,105,107}){
            Native950Production.Recipe r=Native950Herblore.recipe(48951,level);Item[] used=r.consumed();
            for(int selected=1;selected<used.length;selected++){
                final double selection=(selected-1+0.5)/(used.length-1);final int[] rolls={0};
                Native950HerbloreBoosts.rolls=()->rolls[0]++==0?0:selection;
                prepare(f,r,used);make(f,r);
                for(int i=0;i<used.length;i++){
                    int expected=i==selected&&used[i].getId()!=562&&used[i].getId()!=566?used[i].getAmount():0;
                    check(f.amount(used[i].getId())==expected,"Bomb selection conservation level="+level+" selected="+used[selected].getId()+" input="+used[i].getId());
                }
            }
        }
        Native950HerbloreBoosts.rolls=()->0.0;
    }
    private static void quantity(Native950ProductionUiAcceptance.Fixture f){
        Native950Production.Recipe r=Native950Herblore.recipe(35739,92);prepare(f,r,r.consumed());make(f,r);
        check(f.amount(35727)==10,"All ten harmony dust saved");
    }
    private static void boundaries(Native950ProductionUiAcceptance.Fixture f){
        Native950Production.Recipe r=Native950Herblore.recipe(27514,5);
        prepare(f,r,new Item[]{new Item(95)});check(!r.complete(f.player),"Missing secondary refuses");
        check(f.amount(95)==1&&f.amount(1474)==0&&f.amount(27514)==0,"Refusal does not invoke refund");
        Native950HerbloreBoosts.setFlags(f.player,0);prepare(f,r,new Item[]{new Item(95),new Item(1470)});make(f,r);
        check(f.amount(1470)==0&&f.amount(1474)==0,"No unlocked scroll means no refund");
        Native950HerbloreBoosts.setFlags(f.player,Native950HerbloreBoosts.WASTELESS);
        Native950HerbloreBoosts.rolls=()->0.1;prepare(f,r,new Item[]{new Item(95),new Item(1470)});make(f,r);
        check(f.amount(1470)==0&&f.amount(1474)==0,"Save roll is strictly below ten percent");Native950HerbloreBoosts.rolls=()->0.0;
    }
    private static void routing(Native950ProductionUiAcceptance.Fixture f){
        f.clear();f.level(Skills.HERBLORE,99);f.give(123,1);f.give(11326,1);f.run(2);
        double before=f.xp(Skills.HERBLORE);f.use(123,11326);f.choose(0);f.choose(0);f.run(7);
        check(f.amount(11429)==1&&f.amount(123)==0&&f.amount(11326)==1&&f.amount(11324)==0,"Encrypted native caviar mix refunds caviar");
        check(Math.abs(f.xp(Skills.HERBLORE)-before-8)<1e-6,"Encrypted caviar mix exact XP");
    }
    private static void bonusDelivery(Native950ProductionUiAcceptance.Fixture f){
        f.clear();f.level(Skills.HERBLORE,120);Native950HerbloreBoosts.setFlags(f.player,0);Native950HerbloreBoosts.rolls=()->0;
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HAT,new Item(34923));
        Native950Production.Recipe recipe=Native950Herblore.recipe(27514,5);int product=recipe.produced()[0].getId();
        f.player.getBank().bankTabs=new Item[][]{{new Item(product,Integer.MAX_VALUE)}};f.give(95,1);f.give(1470,1);
        double xp=f.xp(Skills.HERBLORE);check(recipe.complete(f.player),"Actual modified-mask completion with overflowing bank succeeds");
        int dropped=0;java.util.List<com.rs.game.item.floor.FloorItem> cleanup=new java.util.ArrayList<>();
        for(com.rs.game.item.floor.FloorItem item:com.rs.game.World.getRegion(f.player.getRegionId()).getGroundItemsSafe())if(item.getId()==product){dropped+=item.getAmount();cleanup.add(item);}
        check(f.amount(product)==1&&f.player.getBank().bankTabs[0][0].getAmount()==Integer.MAX_VALUE&&dropped==1,"Overflowing bank preserves exactly one normal potion and one recoverable duplicate");
        check(Math.abs(f.xp(Skills.HERBLORE)-xp-recipe.xp*1.01)<0.000001,"Mask duplicate grants no additional potion XP");
        for(com.rs.game.item.floor.FloorItem item:cleanup)com.rs.game.World.removeGroundItem(item);
        f.player.getBank().bankTabs=new Item[][]{new Item[0]};
        check(Native950HerbloreBoosts.bankOrDrop(f.player,product)&&f.player.getBank().getNumberOf(product)==1,"Successful native bank receipt stores exactly one bonus");
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_HAT,null);
    }
}