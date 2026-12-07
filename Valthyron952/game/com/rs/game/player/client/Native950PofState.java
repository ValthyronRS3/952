package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PofData.Breed;
import com.rs.game.player.client.Native950PofData.Food;
import com.rs.game.player.client.Native950PofData.Muck;
import com.rs.game.player.client.Native950PofData.Species;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Saved player-owned farm state (feature tag {@link #TAG}, BIG8 range 70-74): pens, their animals, troughs and muck, the
 * bean pouch, Farmers' Market unlocks, buyers and the tutorial. A missing tag is a fresh farm; saved animal custody that cannot be decoded
 * refuses login without resetting the original profile.
 */
public final class Native950PofState {
    public static final int TAG = 70, VERSION = 5, MAX_BYTES = 12_000, BARN_MAX = 60;
    private static final Object KEY = new Object();

    // unlock bits (Farmers' Market farm upgrades)
    public static final int U_BREED_SMALL = 1, U_BREED_MEDIUM = 1 << 1, U_BREED_LARGE = 1 << 2, U_NOTED = 1 << 3, U_BANK_CHEST = 1 << 4,
            U_SEASONALISER = 1 << 5, U_MULTI_SMALL = 1 << 6, U_MULTI_MEDIUM = 1 << 7, U_MULTI_LARGE = 1 << 8, U_ICONS = 1 << 9,
            U_BARN = 1 << 10, U_BARN_1 = 1 << 11, U_BARN_2 = 1 << 12, U_ICONS_ON = 1 << 13, U_WARNING_OFF = 1 << 14,
            U_ROOT_BREED_SMALL = 1 << 16, U_ROOT_BREED_MEDIUM = 1 << 17, U_ROOT_BREED_LARGE = 1 << 18,
            /** Anachronia storm barn deeds (7,500 beans) and the built access ([[Storm barn]]: shared storage, not a second barn). */
            U_ROOT_BARN = 1 << 19, U_ROOT_BARN_BUILT = 1 << 20,
            /** [[Ever So Clever]]: a magical zygomite called Trevor with the Loyal trait handed to Granny (unlocks the Trevor pet). */
            U_EVER_SO_CLEVER = 1 << 21,
            /** Farmers Market: purchased permission to discover master farmer outfit pieces (blueprint139). */
            U_MASTER_FARMER = 1 << 22,
            /** Earned Old Mc claim; ownership still requires the current complete breeding log. */
            U_OLD_MC = 1 << 23;

    /** One animal. In a pen it lives here; in a backpack or bank it is packed into its item (see {@link Native950PofItems}). */
    public static final class Animal {
        public int breed, stage, claimed, health = 100, happiness = 100, name, seed;
        /** 0 healthy, else 1-6: the disease row in resources/native950/pof/pof-diseases-950.tsv. */
        public int disease;
        /** Breeding honeycombs fed and not yet used by a birth: 1 fertile, 2 candied, 4 nutritious, 8 moreish, 16 shimmering. */
        public int boost;
        public boolean female, shiny, favourite;
        public final int[] traits = new int[3];
        /** Progress through the current stage, in ms of growth. */
        public long age;
        /** Next hourly meal (epoch ms) while in a pen. */
        public long nextFeed;
        public Breed breedDef() { return Native950PofData.breed(breed); }
        public Species speciesDef() { Breed b = breedDef(); return b == null ? null : b.def(); }
        public boolean has(int trait) { for (int t : traits) if (t == trait) return true; return false; }
        public int count(int trait) { int n = 0; for (int t : traits) if (t == trait) n++; return n; }
        public int traitCount() { int n = 0; for (int t : traits) if (t != 0) n++; return n; }
        public boolean mature() { return stage >= Native950PofData.ADULT; }
        public int code() { Breed b = breedDef(); return b == null ? 0 : b.code(stage, shiny); }
        public Animal copy() {
            Animal a = new Animal(); a.breed = breed; a.stage = stage; a.claimed = claimed; a.health = health; a.happiness = happiness; a.name = name;
            a.seed = seed; a.female = female; a.shiny = shiny; a.favourite = favourite; System.arraycopy(traits, 0, a.traits, 0, 3); a.age = age;
            a.nextFeed = nextFeed; a.disease = disease; a.boost = boost; return a;
        }
        void write(DataOutputStream out) throws IOException {
            out.writeByte(breed); out.writeByte(stage | claimed << 3); out.writeByte((female ? 1 : 0) | (shiny ? 2 : 0) | (favourite ? 4 : 0));
            for (int t : traits) out.writeByte(t);
            out.writeByte(health); out.writeByte(happiness); out.writeByte(name); out.writeShort(seed); out.writeLong(age); out.writeLong(nextFeed);
            out.writeByte(disease); out.writeByte(boost);
        }
        static Animal read(DataInputStream in) throws IOException {
            Animal a = new Animal(); a.breed = in.readUnsignedByte(); int s = in.readUnsignedByte(); a.stage = s & 7; a.claimed = s >> 3 & 7;
            int f = in.readUnsignedByte(); a.female = (f & 1) != 0; a.shiny = (f & 2) != 0; a.favourite = (f & 4) != 0;
            for (int i = 0; i < 3; i++) a.traits[i] = in.readUnsignedByte();
            a.health = in.readUnsignedByte(); a.happiness = in.readUnsignedByte(); a.name = in.readUnsignedByte(); a.seed = in.readUnsignedShort();
            a.age = in.readLong(); a.nextFeed = in.readLong(); a.disease = in.readUnsignedByte(); a.boost = in.readUnsignedByte();
            if (!valid(a) || (f & ~7) != 0) throw new IOException("Invalid saved farm animal");
            return a;
        }
        public static boolean valid(Animal a) {
            Breed b = Native950PofData.breed(a.breed);
            if (b == null || a.stage < b.def().firstStage() || a.stage > Native950PofData.ELDER || a.claimed > a.stage || a.health < 0 || a.health > 100
                    || a.happiness < 0 || a.happiness > 100 || a.name < 0 || a.name >= Native950PofData.NAMES || a.age < 0 || a.disease < 0 || a.disease > 6 || (a.boost & ~31) != 0) return false;
            if (b.gender >= 0 && (b.gender == 1) != a.female) return false;
            for (int i = 0; i < 3; i++) { int t = a.traits[i]; if (t != 0 && Native950PofData.trait(t) == null) return false; }
            return true;
        }
    }

    public static final class Pen {
        public final List<Animal> animals = new ArrayList<>();
        public int food, fails;
        public Food foodType;
        /** Muck kind on each of this pen's spots. */
        public Muck[] muck;
        /** Pile origin survives removing or replacing its animal. */
        public boolean[] cowMuck;
        public boolean totem;
    }

    public int tutorial, unlocks, beans, season, totemsOwned, builtMask;
    /** The owner's Farming Guild rank (Native950PofGuild, save tag 71), set by Native950Pof.farm; not saved here. */
    public transient int guildRank;
    public final int[] deeds = new int[4], kitsBought = new int[4];
    public long updated;
    public final Pen[] pens = new Pen[Native950PofData.PENS];
    public final int[] buyerSpecies = new int[6], buyerLeft = new int[6], buyerBreed = new int[6], buyerTrait = new int[6], advertised = new int[6];
    public final long[] buyerPeriod = new long[6];
    /** Bit per breed index ever bred here (the animal breeding log). */
    /** Bit per breed index ever bred (the animal breeding log); 103 breeds over both farms. */
    public final long[] bredLog = new long[2];
    /** Version3: only actual shiny births; old farms do not invent missing history. */
    public int shinyLog;
    public int logFavourite = -1;
    public static final int SHINY_MASK = 0x1fffbfe;
    public boolean shinyBred(int species) { return (shinyLog & (1 << species)) != 0; }
    public void markShiny(int species) { if (species > 0 && species < 25 && (SHINY_MASK & (1 << species)) != 0) shinyLog |= 1 << species; }
    public boolean bred(int breed) { return (bredLog[breed >> 6] & 1L << (breed & 63)) != 0; }
    public void markBred(int breed) { bredLog[breed >> 6] |= 1L << (breed & 63); }
    public int bredCount() { return Long.bitCount(bredLog[0]) + Long.bitCount(bredLog[1]); }
    public int cured, mucked;
    public int cowsCleaned, ravenswornBorn, achievementFlags;
    /** Farmhands hired ([[Farmhand]]): bit per {@link Native950PofFarmhands} index. */
    public int farmhands;
    /** Farmhands assigned to each pen's three farmhand slots ([[Farmhand]]: "Each pen can have up to 3 farmhands"): the
     *  farmhand key (index + 1, the client's enum 1667 key: 1 Thing .. 8 Susan, 9 Callia), 0 empty. Version 1 saves held one
     *  babysitter per pen (slot 0) and let a hired Callia work unassigned; decode migrates both. */
    public final int[][] hands = new int[Native950PofData.PENS][3];
    /** Callia's store: up to three unchecked item ids with up to ten of each. */
    public final int[] calliaItem = new int[3], calliaCount = new int[3];
    /** Adam Antite: when he was sent off (0 = at the farm). */
    public long trapperSent;
    public final Native950PofBees.Hive[] hives = new Native950PofBees.Hive[Native950PofBees.HIVES];
    public final List<Animal> barn = new ArrayList<>();

    public Native950PofState() {
        for (int h = 0; h < hives.length; h++) hives[h] = new Native950PofBees.Hive();
        for (int p = 0; p < pens.length; p++) { pens[p] = new Pen(); pens[p].muck = new Muck[Native950PofData.MANURE_COUNT[p]]; pens[p].cowMuck = new boolean[pens[p].muck.length]; java.util.Arrays.fill(pens[p].muck, Muck.NONE); }
    }

    public boolean built(int pen) { return pen == Native950PofData.BREEDING_PEN || (builtMask & 1 << pen) != 0; }
    /** Anachronia pen deeds bought (bit per pen 7-11). */
    public int rootDeeds;
    /** Anachronia base camp materials sent from compacted resources: wood, vines, leaves, hides, stone, clay. */
    public final int[] camp = new int[6];
    public boolean has(int unlock) { return (unlocks & unlock) != 0; }
    public int barnCapacity() { return !has(U_BARN) ? 0 : has(U_BARN_2) ? 60 : has(U_BARN_1) ? 30 : 15; }
    /** The single species a pen holds (0 when empty). */
    public int species(int pen) { for (Animal a : pens[pen].animals) { Species s = a.speciesDef(); if (s != null) return s.id; } return 0; }
    public int builtCount(int size) { int n = 0; for (int p = 0; p < Native950PofData.BREEDING_PEN; p++) if (Native950PofData.PEN_SIZE[p] == size && built(p)) n++; return n; }

    // ------------------------------------------------------------------ player binding

    public static Native950PofState of(Player p) {
        Object cached = p.getTemporaryAttributtes().get(KEY);
        if (cached instanceof Native950PofState) return (Native950PofState) cached;
        Native950PofState s = decodeOrFresh(Native950FeatureState.stored(p).get(TAG));
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    /** Writes the state into the character's feature envelope (the atomic save picks it up). */
    public static void save(Player p, Native950PofState s) {
        int previousBeans=decodeOrFresh(Native950FeatureState.stored(p).get(TAG)).beans;
        p.getTemporaryAttributtes().put(KEY, s);
        Native950FeatureState.put(p, TAG, s.encode());
        // Count committed currency gains once. Spending and repeated saves never erase lifetime earnings.
        Native950AchievementEvents.atLeast(p,2604,0,previousBeans);
        if(s.beans>previousBeans)Native950AchievementEvents.add(p,2604,0,s.beans-previousBeans);
    }
    /** Forgets the cached copy so the next read re-decodes the envelope (tests, restores). */
    public static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    public static Native950PofState decodeOrFresh(byte[] bytes) {
        if (bytes == null) return new Native950PofState();
        try { return decode(bytes); } catch (IOException | RuntimeException corrupt) { return new Native950PofState(); }
    }

    public byte[] encode() {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(buffer);
            out.writeByte(VERSION); out.writeByte(tutorial); out.writeInt(unlocks); out.writeInt(beans); out.writeByte(season); out.writeByte(totemsOwned);
            out.writeShort(builtMask); out.writeByte(rootDeeds); for (int c : camp) out.writeInt(c); for (int i = 1; i < 4; i++) { out.writeByte(deeds[i]); out.writeByte(kitsBought[i]); }
            out.writeLong(updated); out.writeLong(bredLog[0]); out.writeLong(bredLog[1]); out.writeInt(cured); out.writeInt(mucked);
            for (int z = 0; z < buyerSpecies.length; z++) {
                out.writeByte(buyerSpecies[z]); out.writeByte(buyerLeft[z]); out.writeByte(buyerBreed[z]); out.writeByte(buyerTrait[z]);
                out.writeByte(advertised[z]); out.writeLong(buyerPeriod[z]);
            }
            for (Pen pen : pens) {
                out.writeShort(pen.food); out.writeByte(pen.foodType == null ? 255 : pen.foodType.ordinal()); out.writeByte(pen.fails);
                out.writeBoolean(pen.totem);
                for (Muck m : pen.muck) out.writeByte(m.ordinal());
                out.writeByte(pen.animals.size()); for (Animal a : pen.animals) a.write(out);
            }
            out.writeByte(barn.size()); for (Animal a : barn) a.write(out);
            out.writeShort(farmhands); for (int[] h : hands) out.writeByte(h[0]);
            for (int i = 0; i < 3; i++) { out.writeInt(calliaItem[i]); out.writeByte(calliaCount[i]); }
            out.writeLong(trapperSent);
            for (Native950PofBees.Hive h : hives) h.write(out);
            for (int[] h : hands) { out.writeByte(h[1]); out.writeByte(h[2]); } // version 2
            out.writeInt(shinyLog); out.writeByte(logFavourite + 1); // version3,23-category favourite
            out.writeInt(cowsCleaned); out.writeInt(ravenswornBorn); out.writeInt(achievementFlags);
            for(Pen pen:pens)for(boolean cow:pen.cowMuck)out.writeByte(cow?1:0); // version4
            out.writeShort(rootDeeds); // version5: pens 7-11 do not fit in the original header byte.
            out.close();
            byte[] bytes = buffer.toByteArray();
            if (bytes.length > MAX_BYTES) throw new IllegalStateException("Farm state too large");
            return bytes;
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    public static Native950PofState decode(byte[] bytes) throws IOException {
        if (bytes.length > MAX_BYTES) throw new IOException("Farm state too large");
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        int version = in.readUnsignedByte();
        if (version < 1 || version > VERSION) throw new IOException("Unknown farm state version");
        Native950PofState s = new Native950PofState();
        s.tutorial = in.readUnsignedByte(); s.unlocks = in.readInt(); s.beans = in.readInt(); s.season = in.readUnsignedByte(); s.totemsOwned = in.readUnsignedByte();
        s.builtMask = in.readUnsignedShort(); s.rootDeeds = in.readUnsignedByte(); for (int c = 0; c < s.camp.length; c++) { s.camp[c] = in.readInt(); if (s.camp[c] < 0) throw new IOException("Invalid camp store"); } for (int i = 1; i < 4; i++) { s.deeds[i] = in.readUnsignedByte(); s.kitsBought[i] = in.readUnsignedByte(); }
        s.updated = in.readLong(); s.bredLog[0] = in.readLong(); s.bredLog[1] = in.readLong(); s.cured = in.readInt(); s.mucked = in.readInt();
        if (s.beans < 0 || s.beans > Native950PofData.BEANS_MAX || s.season > 4 || s.totemsOwned > 10 || (s.builtMask & ~0xFBF) != 0 || (s.rootDeeds & ~0xF80) != 0 || s.updated < 0)
            throw new IOException("Invalid farm header");
        for (int i = 1; i < 4; i++) if (s.deeds[i] > 2 || s.kitsBought[i] > 3) throw new IOException("Invalid farm deeds");
        for (int z = 0; z < s.buyerSpecies.length; z++) {
            s.buyerSpecies[z] = in.readUnsignedByte(); s.buyerLeft[z] = in.readUnsignedByte(); s.buyerBreed[z] = in.readUnsignedByte();
            s.buyerTrait[z] = in.readUnsignedByte(); s.advertised[z] = in.readUnsignedByte(); s.buyerPeriod[z] = in.readLong();
            if (s.buyerSpecies[z] >= Native950PofData.SPECIES.length || s.advertised[z] >= Native950PofData.SPECIES.length || s.buyerLeft[z] > 24) throw new IOException("Invalid farm buyer");
        }
        for (int p = 0; p < s.pens.length; p++) {
            Pen pen = s.pens[p];
            pen.food = in.readUnsignedShort(); int type = in.readUnsignedByte(); pen.fails = in.readUnsignedByte(); pen.totem = in.readBoolean();
            if (pen.food > 1000 || (type != 255 && type >= Food.values().length)) throw new IOException("Invalid trough");
            pen.foodType = type == 255 ? null : Food.values()[type];
            for (int m = 0; m < pen.muck.length; m++) { int v = in.readUnsignedByte(); if (v >= Muck.values().length) throw new IOException("Invalid muck"); pen.muck[m] = Muck.values()[v]; }
            int count = in.readUnsignedByte();
            if (count > Native950PofData.PEN_CAPACITY[p]) throw new IOException("Overfull pen");
            for (int i = 0; i < count; i++) pen.animals.add(Animal.read(in));
        }
        int barn = in.readUnsignedByte(); if (barn > BARN_MAX) throw new IOException("Overfull barn");
        for (int i = 0; i < barn; i++) s.barn.add(Animal.read(in));
        s.farmhands = in.readUnsignedShort(); for (int p = 0; p < s.hands.length; p++) { s.hands[p][0] = in.readUnsignedByte(); if (s.hands[p][0] > (version == 1 ? 8 : 9)) throw new IOException("Invalid babysitter"); }
        for (int i = 0; i < 3; i++) { s.calliaItem[i] = in.readInt(); s.calliaCount[i] = in.readUnsignedByte(); if (s.calliaCount[i] > 10 || s.calliaItem[i] < 0) throw new IOException("Invalid collector store"); }
        s.trapperSent = in.readLong();
        for (int h = 0; h < s.hives.length; h++) s.hives[h] = Native950PofBees.Hive.read(in);
        if (version >= 2) for (int[] h : s.hands) { h[1] = in.readUnsignedByte(); h[2] = in.readUnsignedByte(); if (h[1] > 9 || h[2] > 9) throw new IOException("Invalid farmhand"); }
        else Native950PofFarmhands.migrate(s);
        if (version >= 3) { s.shinyLog = in.readInt(); s.logFavourite = in.readUnsignedByte() - 1; if ((s.shinyLog & ~SHINY_MASK) != 0 || s.logFavourite >= 23) throw new IOException("Invalid breeding log extension"); }
        if(version>=4){
            s.cowsCleaned=in.readInt();s.ravenswornBorn=in.readInt();s.achievementFlags=in.readInt();
            if(s.cowsCleaned<0||(s.ravenswornBorn&~1022)!=0||(s.achievementFlags&~7)!=0)throw new IOException("Invalid farm achievements");
            for(Pen pen:s.pens)for(int i=0;i<pen.cowMuck.length;i++){
                int cow=in.readUnsignedByte();if(cow>1||cow==1&&pen.muck[i]!=Muck.MANURE&&pen.muck[i]!=Muck.GREEN)throw new IOException("Invalid cow pile");pen.cowMuck[i]=cow==1;
            }
        }
        if(version>=5){
            int deeds=in.readUnsignedShort();
            if((deeds&~0xF80)!=0||(deeds&255)!=s.rootDeeds)throw new IOException("Invalid ranch deed extension");
            s.rootDeeds=deeds;
        }else{
            // A built pen proves its deed was bought. Unbuilt deeds lost by old writers cannot be inferred.
            s.rootDeeds|=s.builtMask&0xF80;
        }
        if (in.available() != 0) throw new IOException("Trailing farm data");
        return s;
    }

    /** Feature-envelope validation hook: true when the bytes decode. */
    public static boolean validSaved(byte[] bytes) {
        try { decode(bytes); return true; } catch (IOException | RuntimeException corrupt) { return false; }
    }
}
