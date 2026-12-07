package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.*;

/**
 * SKILLS11P2 Smithing: the Artisans' Workshop, current content only (RS3 wiki "Artisans' Workshop", "Respect (Artisans'
 * Workshop)", "Burst pipe", "Artisans' Workshop Reward Shop", "Luminite injector"). The basement and track rails were removed
 * in the 7 January 2019 rework ("The Artisans' Workshop basement has been removed, along with most of the alternate training
 * methods") and are not built.
 *
 * <ul>
 *   <li><b>Respect</b>: "1% respect for every 10,000 experience gained while smithing in the workshop", awarded "once the item
 *       is completed", capped at 100% (extra lost), +5% with the Falador shield 4; masterwork components give none; smelting
 *       gives none. Stored as XP-equivalents (10,000 = 1%) so fractions survive: FeatureState tag 147.</li>
 *   <li><b>Burst pipes</b>: six per-player multiloc pipes (113228/113233/113238/113243/113248/113253, varbits 43053-43058:
 *       0 pipe, 1 burst, 2 luminite pipe, 3 luminite burst). Mend needs 50 Smithing (boostable) and gives 2 x base Smithing
 *       level XP (+50 with Repair expert, +20% with the Brooch of the Gods); ~21-26 pipes = 1% respect. Pipes do not persist
 *       across logout (temporary attributes).</li>
 *   <li><b>Egil's Rewards</b> (NPC 27348 option "Rewards"): Quick repairs 5%, Repair expert 15%, Solemn Smith I-V 20/40/60/80/100%
 *       (+1% burial-set XP each), luminite injector 100%, a random unowned blacksmith's outfit piece 50%.</li>
 *   <li><b>Luminite injector</b> "Activate" inside the workshop: +5 minutes of a world-wide workshop buff, +1 base progress per
 *       swing while smithing inside the workshop; the timer resets when the server restarts ("reset to 0 minutes after each game
 *       update").</li>
 * </ul>
 */
public final class Native950SmithingWorkshop {
    private Native950SmithingWorkshop() { }

    /** FeatureState tag 147: version 1, respect in XP-equivalents (int, 0-1,000,000), unlocked rewards (int). */
    public static final int TAG = 147;
    static final int RESPECT_MAX = 1_000_000, RESPECT_PER_PERCENT = 10_000;
    /** "Fixing ~21-26 burst pipes awards 1% respect": APPROX (wiki gives a range) 1/23 % per pipe. */
    static final int PIPE_RESPECT = 435;
    static final int EGIL = 27348, FALADOR_SHIELD_4 = 19749, BROOCH_OF_THE_GODS = 50462, LUMINITE_INJECTOR = 44837;
    static final int[] OUTFIT = {25195, 25196, 25197, 25198, 25199, 32276};
    /** Burst pipe multilocs and their varbits (cache: transforms {pipe, burst, luminite pipe, luminite burst}). */
    static final int[] PIPES = {113228, 113233, 113238, 113243, 113248, 113253};
    static final int PIPE_VARBIT = 43053;
    static final int UNLOCK_QUICK = 1, UNLOCK_EXPERT = 2, SOLEMN_SHIFT = 2, ALL_UNLOCKS = (1 << 19) - 1; // SKILLS15 smithing: bits 7-18
    /**
     * SKILLS15 smithing: the rest of the reward shop stock (Template:Artisans' Workshop Reward Shop stock, fetched 4 Oct 2026):
     * Ceremonial Swordsmith I-V (30% each, "Making a ceremonial sword gives an additional 1% xp", bits 7-11), Golden Cannon
     * (50%), Royale Cannon (100%, needs Golden), Restocking Cannon (100%, needs Royale) (bits 12-14), Ceremonial Sword Orders
     * (100%, "10% higher chance to get a ceremonial sword design", bit 15) and the Necturion/Invictum/Aetherium outfits (100%
     * each, bits 16-18). Same tag 147 int; older saves keep their bits 0-6.
     */
    static final int SWORDSMITH_SHIFT = 7, GOLDEN_CANNON = 1 << 12, ROYALE_CANNON = 1 << 13, RESTOCKING_CANNON = 1 << 14, SWORD_ORDERS = 1 << 15,
            NECTURION = 1 << 16, INVICTUM = 1 << 17, AETHERIUM_OUTFIT = 1 << 18, SWORD_POLISHING_KIT = 35023;
    static int swordsmithTiers(Player p) { return Integer.bitCount(saved(p)[1] >>> SWORDSMITH_SHIFT & 0x1F); }
    /** The shop's unlock-hint for a missing prerequisite (stock template "unlock-hint"). */
    static String hint(int previous) {
        if (previous == GOLDEN_CANNON) return "You must unlock the 'Golden Cannon' before you can access the Royale Cannon.";
        if (previous == ROYALE_CANNON) return "You must unlock the 'Royale Cannon' before you can access the Restocking Cannon.";
        if (previous >= 1 << SWORDSMITH_SHIFT && previous < 1 << (SWORDSMITH_SHIFT + 5)) return "You must unlock the previous tier of Ceremonial Swordsmith to purchase this upgrade.";
        return "You must unlock the previous tier of Solemn Smith to purchase this upgrade.";
    }
    /** Burst chance per completed smithing item in the workshop: APPROX (wiki silent) 20%, rolled in [0,1000). */
    static final int BURST_CHANCE = 200;
    /** Mend time: APPROX (wiki silent) 4 ticks, halved by Quick repairs ("Repairing burst pipes becomes 50% faster"). */
    static final int MEND_TICKS = 4;
    static final long INJECTOR_MS = 5 * 60 * 1000L;
    private static long injectorUntil;
    static java.util.function.LongSupplier clock=System::currentTimeMillis;
    static long injectorDeadline(){return injectorUntil;}
    static void extendInjector(){injectorUntil=Math.max(injectorUntil,clock.getAsLong())+INJECTOR_MS;}
    private static final Object PIPES_KEY = new Object();

    /** The workshop building (map square centred on 3049,3340 on the wiki page; anvils 3041-3047, burial anvils 3052-3058). */
    public static boolean inWorkshop(Player p) {
        return p != null && p.getPlane() == 0 && p.getX() >= 3035 && p.getX() <= 3063 && p.getY() >= 3332 && p.getY() <= 3348;
    }

    // ------------------------------------------------------------------ tag 147
    static int[] saved(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || !validSaved(raw)) return new int[]{0, 0};
        return new int[]{readInt(raw, 1), readInt(raw, 5)};
    }
    private static int readInt(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
    static void save(Player p, int respect, int unlocks) {
        respect = Math.max(0, Math.min(RESPECT_MAX, respect)); unlocks &= ALL_UNLOCKS;
        if (respect == 0 && unlocks == 0) { Native950FeatureState.put(p, TAG, null); return; }
        byte[] b = new byte[9]; b[0] = 1;
        for (int i = 0; i < 4; i++) { b[1 + i] = (byte) (respect >>> (24 - 8 * i)); b[5 + i] = (byte) (unlocks >>> (24 - 8 * i)); }
        Native950FeatureState.put(p, TAG, b);
    }
    public static boolean validSaved(byte[] raw) {
        if (raw == null || raw.length != 9 || raw[0] != 1) return false;
        int respect = readInt(raw, 1), unlocks = readInt(raw, 5);
        return respect >= 0 && respect <= RESPECT_MAX && (unlocks & ~ALL_UNLOCKS) == 0 && (respect | unlocks) != 0;
    }
    public static int respectXp(Player p) { return saved(p)[0]; }
    /** Respect as the interface shows it: "rounded down to the nearest 1%". */
    public static int respectPercent(Player p) { return respectXp(p) / RESPECT_PER_PERCENT; }
    static boolean unlocked(Player p, int bit) { return (saved(p)[1] & bit) != 0; }
    static int solemnTiers(Player p) { return Integer.bitCount(saved(p)[1] >>> SOLEMN_SHIFT & 0x1F); }

    /** Adds respect; anything past 100% is lost, with the green 100% message. Returns the respect actually gained. */
    static int addRespect(Player p, double xpEquivalent) {
        int[] s = saved(p);
        if (s[0] >= RESPECT_MAX || xpEquivalent <= 0) return 0;
        if (Native950SmithingBoosts.equipped(p, FALADOR_SHIELD_4, "Falador shield 4")) xpEquivalent *= 1.05; // Respect: "Falador shield 4 provides a 5% increase"
        int next = (int) Math.min(RESPECT_MAX, s[0] + Math.floor(xpEquivalent));
        save(p, next, s[1]);
        // APPROX (wiki: "a green text message ... telling them they need to spend their respect"; exact text unknown).
        if (next >= RESPECT_MAX) { p.sendMessage("<col=00ff00>You have 100% respect. Spend some of it with Egil before you can earn more.</col>"); Native950LeaguesGlobal.workshopRespect(p); }
        return next - s[0];
    }

    // ------------------------------------------------------------------ completion hook (Native950SmithingAction.finish)
    /** Masterwork components give no respect (Respect: "Creating any components required for masterwork armour ..."). */
    static final Set<Integer> NO_RESPECT = new HashSet<>(Arrays.asList(45993, 45995, 45997, 45999));
    static void completed(Player p, Native950SmithingAssets.Row row) {
        if (p == null || row == null || !inWorkshop(p)) return;
        if (!NO_RESPECT.contains(row.id)) addRespect(p, row.set ? row.xp * (1.05 + 0.01 * solemnTiers(p)) : row.xp);
        if (Native950SmithingBoosts.random.nextInt(1000) < BURST_CHANCE) burstOne(p);
    }
    /** Solemn Smith: "Making complete suits of burial armor gives an additional 1% xp" per tier (read by the project). */
    static double burialSetBonus(Player p) { return 0.01 * solemnTiers(p); }

    // ------------------------------------------------------------------ burst pipes
    static int burst(Player p) { Object v = p.getTemporaryAttributtes().get(PIPES_KEY); return v instanceof Integer ? (Integer) v : 0; }
    static void setBurst(Player p, int mask) { p.getTemporaryAttributtes().put(PIPES_KEY, mask & 0x3F); sendPipes(p); }
    static void sendPipes(Player p) {
        Native950SmithingWorkshopEffects.publish(p);
    }
    /** One random intact pipe bursts for this player (at most six at a time). */
    static boolean burstOne(Player p) {
        int mask = burst(p); List<Integer> intact = new ArrayList<>();
        for (int i = 0; i < PIPES.length; i++) if ((mask >> i & 1) == 0) intact.add(i);
        if (intact.isEmpty()) return false;
        setBurst(p, mask | 1 << intact.get(Native950SmithingBoosts.random.nextInt(intact.size())));
        return true;
    }
    static int pipe(WorldObject o) {
        if (o == null || o.getPlane() != 0) return -1;
        for (int i = 0; i < PIPES.length; i++) if (PIPES[i] == o.getId()) return i;
        return -1;
    }
    static boolean verified() {
        try {
            for (int i = 0; i < PIPES.length; i++) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(PIPES[i]);
                if (d.configFileId != PIPE_VARBIT + i || d.transforms == null || d.transforms.length < 4 || d.transforms[1] != PIPES[i] + 2 || d.transforms[3] != PIPES[i] + 4) return false;
                ObjectDefinitions burst = ObjectDefinitions.getObjectDefinitions(PIPES[i] + 2);
                if (!"Burst pipe".equals(burst.name) || burst.options == null || !"Mend".equals(burst.options[0])) return false;
            }
            return "Egil".equals(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(EGIL).getName());
        } catch (RuntimeException unavailable) { return false; }
    }
    /** Called from the Blast Furnace hooks (Native950BlastFurnace.accepts/matches/use delegate here). */
    static boolean accepts(Player p, WorldObject o, int option) {
        int i = pipe(o);
        return i >= 0 && option == 1 && p != null && p.isNative950() && (burst(p) >> i & 1) != 0 && verified();
    }
    /** The client names the form it draws for this player's varbit: the burst forms are parent + 2 / + 4. */
    static boolean matches(WorldObject o, int id, Player p) {
        int i = pipe(o);
        if (i < 0 || p == null) return false;
        boolean b = (burst(p) >> i & 1) != 0, lum = injectorActive();
        return id == o.getId() + 1 + (b ? 1 : 0) + (lum ? 2 : 0);
    }
    static void use(Player p, WorldObject o) {
        int i = pipe(o);
        if (i < 0 || !accepts(p, o, 1) || !Native950BlastFurnace.near(p, o)) return;
        // Burst pipe: "A minimum Smithing level of 50 is required to repair burst pipes. Boosts can be used."
        if (p.getSkills().getLevel(Skills.SMITHING) < 50) { p.sendMessage("You need a Smithing level of 50 to mend this pipe."); return; }
        p.setNextFaceWorldTile(o);
        p.getActionManager().setAction(new Mend(i, new WorldObject(o)));
    }
    static double mendXp(Player p) {
        double xp = 2 * p.getSkills().getLevelForXp(Skills.SMITHING) + (unlocked(p, UNLOCK_EXPERT) ? 50 : 0);
        if (Native950SmithingBoosts.equipped(p, BROOCH_OF_THE_GODS, "Brooch of the Gods")) xp *= 1.2;
        return xp;
    }
    static final class Mend extends Action {
        final int index; final WorldObject pipe;
        Mend(int index, WorldObject pipe) { this.index = index; this.pipe = pipe; }
        int ticks(Player p) { return unlocked(p, UNLOCK_QUICK) ? MEND_TICKS / 2 : MEND_TICKS; }
        @Override public boolean start(Player p) { if (!process(p)) return false; p.setNextAnimation(new Animation(22143)); setActionDelay(p, ticks(p) - 1); return true; }
        @Override public boolean process(Player p) { return Native950BlastFurnace.near(p, pipe) && (burst(p) >> index & 1) != 0; }
        @Override public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            setBurst(p, burst(p) & ~(1 << index));
            double xp = mendXp(p);
            Native950ProductionGloves.award(p,Skills.SMITHING,Native950SmithingBoosts.experience(p,xp));
            addRespect(p, PIPE_RESPECT);
            p.sendMessage("You mend the burst pipe."); // APPROX (wiki silent on the text)
            return -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ luminite injector
    static boolean injectorActive() { return clock.getAsLong() < injectorUntil; }
    static long injectorRemainingMs() { return Math.max(0, injectorUntil - clock.getAsLong()); }
    /** +1 base progress per swing inside the workshop while the buff runs (Luminite injector; Smithing "Heat"). */
    static int injectorBase(Player p) { return injectorActive() && inWorkshop(p) ? 1 : 0; }
    static boolean handlesOption(int itemId, String option) { return itemId == LUMINITE_INJECTOR && "Activate".equalsIgnoreCase(option); }
    static boolean option(Player p, int slot, int itemId, String option) {
        if (!handlesOption(itemId, option)) return false;
        if (!inWorkshop(p)) { p.sendMessage("You can only activate a luminite injector inside the Artisans' Workshop."); return true; } // APPROX text
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != LUMINITE_INJECTOR) return false;
        if (!Native950SmithingWorkshopEffects.activate(p,slot)) return true;
        sendPipes(p);
        Native950AchievementEvents.mark(p, 2868, 0); // SKILLS15 smithing: Come Together ("Use a luminite injector in the Artisans' Workshop on world 70"; one world here)
        p.sendMessage("The workshop is overloaded with luminite: " + (injectorRemainingMs() / 60000) + " minutes remaining."); // APPROX text
        return true;
    }
    /** Test/dev seam: clears the world buff. */
    static void resetInjector() { injectorUntil = 0; }

    // ------------------------------------------------------------------ Egil's rewards
    public static boolean handlesNpc(NPC npc, int option) {
        if (Native950BlastFurnace.handlesNpc(npc, option)) return true; // the Blast Furnace Foreman's fee shares this Smithing NPC hook
        if (npc == null || option < 1 || option > 5) return false;
        String op = npc.getNative950MenuOption(option); boolean talk = op != null && op.toLowerCase(java.util.Locale.ROOT).startsWith("talk");
        if (npc.getId() == Native950SmithingSkills15Swords.LIGE) return talk; // SKILLS15 smithing: Lige Tonweight's plans
        if (npc.getId() != EGIL) return false;
        return talk || "Rewards".equalsIgnoreCase(op); // SKILLS15 smithing: Egil's transcript conversation
    }
    public static void interactNpc(Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (p == null || !handlesNpc(npc, option)) return;
        if (Native950BlastFurnace.handlesNpc(npc, option)) { Native950BlastFurnace.interactNpc(p, npc, menu); return; }
        String op = npc.getNative950MenuOption(option); // SKILLS15 smithing: Talk-to for Lige and Egil
        if (op != null && op.toLowerCase(java.util.Locale.ROOT).startsWith("talk")) { if (npc.getId() == Native950SmithingSkills15Swords.LIGE) Native950SmithingSkills15Swords.talkLige(p, npc); else Native950SmithingSkills15Swords.talkEgil(p, npc); return; }
        if (menu == null) return;
        Native950SmithingWorkshopUi.open(p,npc);
    }
    /** {name, cost %, unlock bit (0 = item)} from Template:Artisans' Workshop Reward Shop stock. */
    static List<Native950ProductionMenu.Choice> rewards(Player p) {
        List<Native950ProductionMenu.Choice> list = new ArrayList<>();
        list.add(unlock(p, "Quick repairs", 5, UNLOCK_QUICK, 0));
        list.add(unlock(p, "Repair expert", 15, UNLOCK_EXPERT, 0));
        String[] roman = {"I", "II", "III", "IV", "V"};
        for (int t = 0; t < 5; t++) list.add(unlock(p, "Solemn Smith " + roman[t], 20 * (t + 1), 1 << (SOLEMN_SHIFT + t), t == 0 ? 0 : 1 << (SOLEMN_SHIFT + t - 1)));
        list.add(new Native950ProductionMenu.Choice("Luminite injector (100%)", () -> buyItem(p, LUMINITE_INJECTOR, 100)));
        list.add(new Native950ProductionMenu.Choice("Blacksmith's outfit piece (50%)", () -> buyOutfit(p)));
        return list;
    }
    private static Native950ProductionMenu.Choice unlock(Player p, String name, int cost, int bit, int previous) {
        return new Native950ProductionMenu.Choice(name + " (" + cost + "%)" + (unlocked(p, bit) ? " - unlocked" : ""), () -> buyUnlock(p, name, cost, bit, previous));
    }
    static boolean spend(Player p, int percent) {
        int[] s = saved(p);
        if (s[0] < percent * RESPECT_PER_PERCENT) { p.sendMessage("You need " + percent + "% respect for that; you have " + respectPercent(p) + "%."); return false; }
        save(p, s[0] - percent * RESPECT_PER_PERCENT, s[1]);
        return true;
    }
    static boolean known(Player p) { byte[] raw=Native950FeatureState.stored(p).get(TAG);return raw==null||validSaved(raw); }
    static long rewardWord(Player p) { int[] s=saved(p);return ((long)s[1]<<32)|(s[0]&0xffffffffL); }
    static boolean buyUnlock(Player p,String name,int cost,int bit,int previous) { return buyUnlock(p,name,cost,bit,previous,()->true); }
    static boolean buyUnlock(Player p,String name,int cost,int bit,int previous,java.util.function.BooleanSupplier current) {
        if(p==null||!known(p)||cost<1||cost>100||bit==0||(bit&~ALL_UNLOCKS)!=0||Integer.bitCount(bit)!=1)return false;
        if(unlocked(p,bit)){p.sendMessage("You have already unlocked "+name+".");return false;}
        if(previous!=0&&!unlocked(p,previous)){p.sendMessage(hint(previous));return false;} // SKILLS15 smithing: per-reward unlock hint
        int[] before=saved(p);if(before[0]<cost*RESPECT_PER_PERCENT){p.sendMessage("You need "+cost+"% respect for that.");return false;}
        boolean done=Native950QuestExchange.exchange(p,new Item[0],new Item[0],(java.util.function.LongSupplier)()->rewardWord(p),
                ()->known(p)&&current.getAsBoolean()&&!unlocked(p,bit)&&(previous==0||unlocked(p,previous)),
                ()->save(p,before[0]-cost*RESPECT_PER_PERCENT,before[1]|bit));
        if(done){p.sendMessage("You unlock "+name+".");if(bit==ROYALE_CANNON)Native950LeaguesGlobal.royaleCannon(p);}return done;
    }
    static boolean buyItem(Player p,int id,int cost) { return buyItem(p,id,cost,()->true); }
    static boolean buyItem(Player p,int id,int cost,java.util.function.BooleanSupplier current) {
        if(p==null||!known(p)||cost<1||cost>100)return false;int[] before=saved(p);
        if(before[0]<cost*RESPECT_PER_PERCENT){p.sendMessage("You need "+cost+"% respect for that.");return false;}
        boolean done=Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(id)},(java.util.function.LongSupplier)()->rewardWord(p),
                ()->known(p)&&current.getAsBoolean(),()->save(p,before[0]-cost*RESPECT_PER_PERCENT,before[1]));
        if(!done)p.sendMessage("You cannot receive that reward right now.");return done;
    }
    static boolean ownsOutfit(Player p,int id) {
        if(Native950SmithingBoosts.ownsNamed(p,id))return true;
        return id==32276?Native950SmithingBoosts.ownsNamed(p,32280):Native950SkillingOutfitHistory.wasOwned(p,id);
    }
    static List<Integer> missingOutfit(Player p) { List<Integer> missing=new ArrayList<>();for(int id:OUTFIT)if(!ownsOutfit(p,id))missing.add(id);return missing; }
    /** The random unowned piece is selected before callbacks and revalidated before its exact delivery. */
    static boolean buyOutfit(Player p) { return buyOutfit(p,()->true); }
    static boolean buyOutfit(Player p,java.util.function.BooleanSupplier current) {
        List<Integer> missing=missingOutfit(p);if(missing.isEmpty()){p.sendMessage("You already own every piece of the blacksmith's outfit.");return false;}
        int id=missing.get(Native950SmithingBoosts.random.nextInt(missing.size()));
        return buyItem(p,id,50,()->current.getAsBoolean()&&!ownsOutfit(p,id));
    }
    static String name(int id) { try { return ItemDefinitions.getItemDefinitions(id).getName(); } catch (RuntimeException e) { return null; } }
}
