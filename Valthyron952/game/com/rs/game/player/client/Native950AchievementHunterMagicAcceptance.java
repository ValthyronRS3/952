package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual owned-sprite catches and all 22 encrypted bolt-enchanting routes. */
public final class Native950AchievementHunterMagicAcceptance {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static boolean done(Player p,int id){Native950Achievements.refresh(p);return Native950Achievements.complete(p,id);}
    private static void sprites()throws Exception{
        try(Native950HunterSkills11Acceptance.Fixture f=new Native950HunterSkills11Acceptance.Fixture()){
            f.moveTo(new WorldTile(2402,3372,0));
            f.player.getSkills().setXpWithoutRefresh(Skills.HUNTER,Skills.getXPForLevel(Skills.HUNTER,72));f.player.getSkills().setLevelWithoutRefresh(Skills.HUNTER,72);
            f.give(19808,1);f.give(19805,1);check(f.items.equip(f.slotOf(19808),19808).moved==1,"Wield actual yaktwee stick");
            Native950FeatureState.put(f.player,126,ByteBuffer.allocate(13).put((byte)1).putInt(499).putInt(300).putInt(200).array());
            check(!done(f.player,2725),"999 aggregate catches are short");
            Native950HunterCharmSprites.rolls=b->b-1;
            WorldObject bush=f.scenery(26808,2403,3372);check(Native950HunterTraps.interact(f.player,bush,1),"Actual lure throw");f.ticks(3);
            NPC sprite=Native950HunterCharmSprites.sprite(f.player,0);check(sprite!=null,"Owned sprite spawns");
            for(int i=0;i<28;i++)if(f.player.getInventory().getItem(i)==null)f.player.getInventory().items.set(i,new Item(1511,1));
            check(!Native950Hunter.start(f.player,sprite,1)&&!done(f.player,2725),"Failed slice delivery cannot award catch");
            f.player.getInventory().items.set(27,null);
            check(Native950Hunter.start(f.player,sprite,1),"Actual thousandth catch succeeds");
            check(Native950HunterCharmSprites.total(f.player)==1000&&done(f.player,2725),"Count awards without Yaktwee interface");
            check(!Native950Hunter.start(f.player,sprite,1)&&Native950HunterCharmSprites.total(f.player)==1000,"Removed sprite cannot be caught twice");
            Native950FeatureState.capture(f.player).commit(f.player);check(done(f.player,2725),"Catch achievement survives feature restore");
            Native950FeatureState.put(f.player,126,ByteBuffer.allocate(13).put((byte)1).putInt(Integer.MAX_VALUE).putInt(1).putInt(1).array());
            check(Native950HunterCharmSprites.total(f.player)==Integer.MAX_VALUE,"Aggregate catch count saturates safely");
        }finally{Native950HunterCharmSprites.rolls=b->java.util.concurrent.ThreadLocalRandom.current().nextInt(b);Native950HunterCharmSprites.forget();}
    }
    private static void bolts()throws Exception{
        Native950Magic.verifyCacheBindings();
        try(Native950MagicFourthPassAcceptance.Fixture f=new Native950MagicFourthPassAcceptance.Fixture()){
            f.level(Skills.MAGIC,99);
            Native950AchievementEvents.produced(f.player,Skills.FLETCHING,new Item[]{new Item(879,1)},new Item[]{new Item(9236,1)});
            Native950AchievementEvents.produced(f.player,Skills.MAGIC,new Item[0],new Item[]{new Item(9236,1)});
            check(f.player.getVarsManager().getBitValue(42453)==0,"Wrong skill and missing base cannot check an enchanted bolt");
            int mask=0;
            for(int step=0;step<Native950AchievementMagic.PRODUCTS.length;step++){
                int product=Native950AchievementMagic.PRODUCTS[step];Native950MagicUtility.BoltRow row=null;
                for(Native950MagicUtility.BoltRow candidate:Native950MagicUtility.bolts().values())if(candidate.product==product)row=candidate;
                check(row!=null,"Every achievement bolt has actual native recipe");
                f.clear();f.give(row.base,1);for(int i=0;i<row.runes.length;i++)if(row.runes[i]>0)f.give(Native950Magic.RUNE_IDS[i],row.runes[i]);
                f.cast(564,row.base,"Enchant Crossbow Bolt");
                check(!done(f.player,2693),"Selecting cast cannot finish checklist early");
                f.run(12);check(f.amount(product)==1&&f.amount(row.base)==0,"Native enchant delivers exact partial stack");
                mask|=1<<step;Native950Achievements.refresh(f.player);
                check(f.player.getVarsManager().getBitValue(42453)==mask,"Exact cache checklist bit for "+product);
                check(done(f.player,2693)==(step==21),"All 22 different enchantments required");
                Native950FeatureState.capture(f.player).commit(f.player);check(f.player.getVarsManager().getBitValue(42453)==mask,"Checklist persists");
            }
        }
    }
    public static void main(String[] args)throws Exception{
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{sprites();bolts();return null;}).get(240,TimeUnit.SECONDS);
        System.out.println("PASS: hunter/magic achievements, "+checks+" delivery, encrypted production and saved-state checks");System.exit(0);
    }
}
