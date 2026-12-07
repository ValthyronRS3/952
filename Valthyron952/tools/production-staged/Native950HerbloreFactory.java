package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntSupplier;

/** Earned Factory outfit's outside-minigame benefits, RS3 Wiki revision 36714168. */
public final class Native950HerbloreFactory {
    private Native950HerbloreFactory() { }
    static final int[] ITEMS={22959,22958,22960,22961,22962};
    static final int[] SLOTS={Equipment.SLOT_HAT,Equipment.SLOT_CHEST,Equipment.SLOT_LEGS,Equipment.SLOT_HANDS,Equipment.SLOT_FEET};
    static final int[] JUJU_FOUR={20003,20007,20011,20015,20019,20023};
    static IntSupplier rolls=()->com.rs.utils.Utils.random(10000);
    private static Object store;
    private static Map<Integer,Double> cleaning;

    static int pieces(Player p) {
        int count=0;
        for(int i=0;i<ITEMS.length;i++) {
            Item worn=p.getEquipment().getItem(SLOTS[i]);
            if(worn!=null&&worn.getId()==ITEMS[i]&&worn.getAmount()==1&&Native950ItemState.supported(worn))count++;
        }
        return count;
    }
    public static void verify() {
        Native950QuestPinFile.verify("/native950/herblore-factory-950.properties");
        String[] names={"Factory mask","Factory top","Factory trousers","Factory gloves","Factory boots"};
        for(int i=0;i<ITEMS.length;i++) {
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(ITEMS[i]);
            if(!names[i].equals(d.name)||d.getEquipSlot()!=SLOTS[i])throw new IllegalStateException("Changed factory outfit item "+ITEMS[i]);
        }
        for(int four:JUJU_FOUR) {
            String name=Native950Production.name(four);
            if(!name.startsWith("Juju ")||!name.endsWith(" (4)")||!Native950Production.name(four+1).equals(name.substring(0,name.length()-3)+"(3)"))throw new IllegalStateException("Changed juju dose pair "+four);
        }
    }
    static boolean extraDose(Player p) {
        if(pieces(p)<3)return false;
        verify();return rolls.getAsInt()<1250;
    }
    static int jujuFour(int three) {
        for(int four:JUJU_FOUR)if(three==four+1){verify();return four;}
        return -1;
    }
    static boolean unfinished(Native950Production.Recipe recipe) {
        if(recipe==null||recipe.skill!=Skills.HERBLORE||!Native950HerbloreBoosts.potion(recipe)||recipe.produced().length<1)return false;
        String name=Native950Production.name(recipe.produced()[0].getId()).toLowerCase(Locale.ROOT);
        return name.contains("(unfinished)")||name.contains("(unf)");
    }
    private static synchronized Map<Integer,Double> cleaningExperience() {
        if(store==Cache.STORE&&cleaning!=null)return cleaning;
        Map<Integer,Double> next=new HashMap<>();
        for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE&&r.label.startsWith("Clean ")&&r.produced().length==1)
            next.put(r.produced()[0].getId(),r.xp);
        store=Cache.STORE;cleaning=next;return next;
    }
    /** The five-piece reward adds the actual herb's cleaning XP to an unfinished potion's existing XP. */
    static double extraExperience(Player p,Native950Production.Recipe recipe,Item[] inputs) {
        if(pieces(p)!=5||!unfinished(recipe)||inputs==null)return 0;
        verify();int product=recipe.produced()[0].getId();
        // Wiki gives total XP for these non-herb exceptions; ++ is explicitly marked approximate there.
        if(product==5936)return Math.max(0,8.0-recipe.xp);
        if(product==5939)return Math.max(0,8.7-recipe.xp);
        Map<Integer,Double> values=cleaningExperience();
        for(Item input:inputs) {
            Double value=values.get(input.getId());
            if(value!=null)return value*input.getAmount();
        }
        return 0;
    }
}
