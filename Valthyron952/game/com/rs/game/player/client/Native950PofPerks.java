package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofData.Breed;

import java.util.Random;

/**
 * Farm totem perks ([[Farm totem]], [[Perks (player-owned farm)]], Template:Manor Farm totem perks, Template:Anachronia
 * Dinosaur Farm totem perks): an elder of the species in one totem pen gives tier 1, in two totem pens tier 2; a completed
 * breeding log for the species gives tier 1 permanently (tier 2 still needs the two pens); male/female perks follow the
 * elder's gender.
 *
 * <p>Applied here (their effects live in farm-owned code): Like Rabbits (breeding, pass 1), Rep-tile (Farming Guild
 * reputation +5% / +10%), Nigel's Gift (1/50 / 1/40 clue scroll when checking health or harvesting the last crop), Uncapped Potential (7% / 10%
 * extra mushroom from a patch pick), Dragon Ultra Combo (1/1,000 / 1/750 ancient effigy checking a fully grown
 * ultracomposted patch), and through one-line hooks: Have Ewe (sheep shearing) and Living Mountain (geodes). The others' effects
 * belong to other skills' native code and are not wired (listed in the report).
 */
public final class Native950PofPerks {
    private Native950PofPerks() { }

    public enum Perk {
        LIKE_RABBITS(Native950PofData.RABBIT, -1), HEADLESS_CHICKEN(Native950PofData.CHICKEN, 1), ROOSTER_CROWS(Native950PofData.CHICKEN, 0),
        CHINS_COULD_SKILL(Native950PofData.CHINCHOMPA, -1), HAVE_EWE(Native950PofData.SHEEP, 1), RANDOMLY_ACCESSED_MEMORIES(Native950PofData.SHEEP, 0),
        NOPE(Native950PofData.SPIDER, -1), UNCAPPED_POTENTIAL(Native950PofData.ZYGOMITE, -1), MILKY(Native950PofData.COW, 1), BULLY(Native950PofData.COW, 0),
        NIGELS_GIFT(Native950PofData.YAK, -1), DRAGON_ULTRA_COMBO(Native950PofData.DRAGON, -1),
        FLYCATCHER(Native950PofData.FROG, -1), LA_LA_LA(Native950PofData.SALAMANDER, -1), OLD_BLACK_MAGIC(Native950PofData.JADINKO, -1),
        ENVENOMED(Native950PofData.VARANUSAUR, -1), ARCANE_ELEMENTS(Native950PofData.ARCANE, -1), STUBBORN(Native950PofData.BRUTISH, -1),
        LIVING_MOUNTAIN(Native950PofData.SCIMITOPS, -1), KING_OF_BEASTS(Native950PofData.BAGRADA, -1), BUTTERFLY_EFFECT(Native950PofData.SPICATI, -1),
        POWERFUL_BEAST(Native950PofData.ASCIATOPS, -1), NO_FEAR(Native950PofData.CORBICULA, -1), STEAK_OUT(Native950PofData.OCULI, -1),
        ARMOURED_HIDE(Native950PofData.MALLETOPS, -1), REP_TILE(Native950PofData.PAVOSAURUS, -1);
        public final int species, gender;
        Perk(int species, int gender) { this.species = species; this.gender = gender; }
    }

    static Random random = new Random();
    private static final java.util.Set<Player> DELIVERING = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Player,Boolean>());

    /** The perk's tier (0-2) for this farm. */
    public static int tier(Native950PofState s, Perk perk) {
        int pens = Native950PofFarm.perkTier(s, perk.species, perk.gender);
        return Math.max(pens, logComplete(s, perk.species) ? 1 : 0);
    }
    public static int tier(Player p, Perk perk) { return p == null ? 0 : tier(Native950PofState.of(p), perk); }

    /** Exactly the native species cards, including the shiny entry and shared gender variants. */
    static boolean logComplete(Native950PofState s,int species){return Native950PofBreedingRewards.complete(s,species);}

    /** Arcane Elements adds one/two runes per essence, without additional experience. */
    public static int arcaneElements(Player p) {
        if (p == null) return 0;
        byte[] saved = Native950FeatureState.stored(p).get(Native950PofState.TAG);
        return saved != null && !Native950PofState.validSaved(saved) ? 0 : tier(p, Perk.ARCANE_ELEMENTS);
    }

    // ------------------------------------------------------------------ farm-owned effects

    /** Rep-tile: "All Farming Guild reputation gains are increased by 5% / 10%". */
    public static double reputationFactor(Player p) { int t = tier(p, Perk.REP_TILE); return t == 2 ? 1.10 : t == 1 ? 1.05 : 1.0; }

    /** Nigel's Gift and Dragon Ultra Combo when checking a patch's health; Uncapped Potential on a mushroom pick. */
    static void patch(Player p, boolean check, int family, Native950Farming.Crop crop, int compost) {
        if (check) {
            nigel(p,"checking the patch");
            int ultra = tier(p, Perk.DRAGON_ULTRA_COMBO);
            if (ultra > 0 && compost >= 3 && random.nextInt(ultra == 2 ? 750 : 1000) == 0)
                givePerk(p, new Item(18778, 1), "Dragon Ultra Combo: you find an ancient effigy in the ultracomposted soil.",Perk.DRAGON_ULTRA_COMBO,ultra);
        } else if (family == Native950FarmingPatches.MUSHROOM && crop != null && crop.produce > 0) {
            int t = tier(p, Perk.UNCAPPED_POTENTIAL);
            if (t > 0 && random.nextInt(100) < (t == 2 ? 10 : 7)) givePerk(p, new Item(crop.produce, 1), "Uncapped Potential: you gather an extra mushroom.",Perk.UNCAPPED_POTENTIAL,t);
        }
    }
    /** Called once after the successful transaction that takes a patch's last available crop. */
    static void lastHarvest(Player p){nigel(p,"harvesting the last crop");}
    private static void nigel(Player p,String action){
        int t=tier(p,Perk.NIGELS_GIFT);
        if(t>0&&random.nextInt(t==2?40:50)==0){
            // The Wiki specifies a clue scroll, not its tier; retain the established sealed-clue selection.
            int[] sealed={42006,42007,42008,42009};
            givePerk(p,new Item(sealed[random.nextInt(sealed.length)],1),"Nigel's Gift: you find a clue scroll while "+action+".",Perk.NIGELS_GIFT,t);
        }
    }

    /** A full backpack may drop an earned bonus; a refused or changed delivery never does. */
    private static void givePerk(Player p,Item item,String message,Perk perk,int earnedTier){
        Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p)||!DELIVERING.add(p))return;
        try{
            byte[] saved=Native950FeatureState.stored(p).get(Native950PofState.TAG);
            if(saved!=null&&!Native950PofState.validSaved(saved))return;
            Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler(),action=p.getActionManager().getAction(),dialogue=p.getDialogueManager().getDialogue();
            com.rs.game.WorldTile origin=new com.rs.game.WorldTile(p);
            Native950Containers.EquipmentChange delivery=c.prepareItemExchange(new int[0],new int[0],new int[0],new Item[]{item});
            Native950Containers.EquipmentChange unchanged=c.prepareStateCheck();
            if(!p.getControlerManager().canAddInventoryItem(item.getId(),1)||!Native950QuestExchange.ready(p)||!origin.matches(p)
                    ||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||Native950Skilling.containers(p)!=c
                    ||p.getActionManager().getAction()!=action||p.getDialogueManager().getDialogue()!=dialogue
                    ||!java.util.Arrays.equals(saved,Native950FeatureState.stored(p).get(Native950PofState.TAG))||tier(p,perk)!=earnedTier)return;
            if(delivery.result.moved>0){if(delivery.commit().moved==0)return;}
            else{if(unchanged.commit().moved==0)return;com.rs.game.World.addGroundItem(item,origin,p,true,180);}
            p.sendMessage("<col=00a000>"+message+"</col>");
        }finally{DELIVERING.remove(p);}
    }

    /** Have Ewe (Many Wool): "Gain 2 / 3 pieces of wool on successful shearing" - the extra wool, as room allows (the wiki: one
     *  empty slot is enough to shear with the perk). Called after the one wool of a successful shear. */
    public static void haveEwe(Player p) {
        int extra = tier(p, Perk.HAVE_EWE);
        for (int i = 0; i < extra; i++) if (!Native950Skilling.giveItems(p, new Item[]{new Item(1737, 1)})) break;
    }
    /** Living Mountain: "Increases the chance of finding a geode while Mining by 1% / 2%". */
    public static int livingMountain(Player p) { return tier(p, Perk.LIVING_MOUNTAIN); }

}
