package com.rs.game.player.client;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;

/**
 * The saved player-owned port (feature tag {@link #TAG}, BIG8 ports range 60-64). One versioned block holds the whole
 * port; an old save without the tag starts a fresh port the first time the player enters it. A corrupt block is
 * rejected as a whole (the player gets a fresh port rather than a half-read one) - {@link #decode} never throws.
 *
 * <p>Layout mirrors the client's own model so the interfaces need no translation: the crew roster is the 30 slots of
 * inventory 677 (ship k owns slots 6(k-1)..6(k-1)+5, slot 6(k-1) is its captain seat; slots 24..29 are the shore
 * berth), per-slot data is the client's packed word (13 bits experience, 4x3 bits personal bonus, 6 bits captain
 * index or crew trait), captains 1..5 have an identity (look, gender, names, four traits).
 */
public final class Native950PortState {
    /** Version 2 (BIG8 pass 2) = the version-1 layout plus a length-prefixed extension block ({@link #writeExt}) whose
     *  fields are read in order while bytes remain, so fields appended later still load older version-2 blocks. */
    public static final int TAG = 60, VERSION = 2;
    public static final int SHIPS = 4, ROSTER = 30, HIRE = 4, STANDARD = 3, SPECIAL = 6, CAPTAINS = 6;
    public static final int RESOURCES = 10, GOODS = 8, BUILDINGS = 20, HOTSPOTS = 6, SCROLLS = 35, ADVENTURERS = 13;

    /** Building slots (wiki "Player-owned port/Buildings"). */
    public static final int B_BAR = 0, B_OFFICE = 1, B_WORKSHOP = 2, B_LODGINGS = 3, B_SHIPWRIGHT = 4, B_WAREHOUSE = 5,
            B_TOTEM1 = 6, B_TOTEM4 = 9, B_ICON1 = 10, B_ICON3 = 12, B_PORTAL = 13;

    public static final class Ship {
        /** Equipped part index per hotspot (1 hull, 2 deck 1, 3 deck 2, 4 rudder, 5 ram); index 0 unused. */
        public final int[] parts = new int[6];
        public int namePrefix, name1, name2;
        /** Voyage under way (0 = docked), its slot kind, departure/return epoch millis. */
        public int voyage; public long departed, returns;
        /** Success chances (morale, combat, seafaring) and the outcome seed fixed at departure. */
        public int[] chance = new int[3]; public long seed;
        /** Length in distance units recorded when the voyage left; effects applied (bitmask of {@link #E_SPEED}...). */
        public int distance, effects;
        /** Scroll selected at departure: 0 means none, -1 only a legacy/unstarted voyage. */
        public int scrollFocus = -1;
        public boolean returned, lifeboat;
        /** Voyage effects applied in port for the next voyage: +10% steps (max 3) for speed, morale, combat, seafaring
         *  (bag of winds, ration pack, powder keg, bottled cry), and the spectacles / fortune flags. */
        public final int[] boost = new int[4]; public int pending;
        /** Effect bits active for the next voyage (E_ constants). */
        public int effectMask() {
            int m = pending;
            if (boost[0] > 0) m |= E_SPEED; if (boost[1] > 0) m |= E_MORALE; if (boost[2] > 0) m |= E_COMBAT; if (boost[3] > 0) m |= E_SEAFARING;
            return m;
        }
        /** Dry dock: repair voyage id (32722..32724) and the time repairs finish. */
        public int drydock; public long drydockUntil;
        void write(DataOutputStream o) throws IOException {
            for (int i = 1; i < 6; i++) o.writeByte(parts[i]);
            o.writeByte(namePrefix); o.writeShort(name1); o.writeShort(name2);
            o.writeShort(voyage); o.writeLong(departed); o.writeLong(returns);
            for (int c : chance) o.writeByte(c);
            o.writeLong(seed); o.writeInt(distance); o.writeByte(effects);
            o.writeByte((returned ? 1 : 0) | (lifeboat ? 2 : 0));
            o.writeShort(drydock); o.writeLong(drydockUntil);
            for (int b : boost) o.writeByte(b);
            o.writeByte(pending);
        }
        void read(DataInputStream in) throws IOException {
            for (int i = 1; i < 6; i++) parts[i] = in.readUnsignedByte();
            namePrefix = in.readUnsignedByte(); name1 = in.readUnsignedShort(); name2 = in.readUnsignedShort();
            voyage = in.readUnsignedShort(); departed = in.readLong(); returns = in.readLong();
            for (int i = 0; i < 3; i++) chance[i] = in.readUnsignedByte();
            seed = in.readLong(); distance = in.readInt(); effects = in.readUnsignedByte();
            int flags = in.readUnsignedByte(); returned = (flags & 1) != 0; lifeboat = (flags & 2) != 0;
            drydock = in.readUnsignedShort(); drydockUntil = in.readLong();
            for (int i = 0; i < 4; i++) boost[i] = in.readUnsignedByte();
            pending = in.readUnsignedByte();
        }
        public boolean atSea() { return voyage != 0; }
    }

    /** A recruited captain or crew member (one roster slot). */
    public static final class Member {
        /** Crew object id, 0 = empty slot. */
        public int item;
        /** Client packed word: bits 0-12 xp, 13-15 speed, 16-18 morale, 19-21 combat, 22-24 seafaring bonus, 25-30 captain index / trait. */
        public int word;
        public boolean assigned;
        public int xp() { return word & 0x1fff; }
        public void setXp(int xp) { word = (word & ~0x1fff) | Math.max(0, Math.min(0x1fff, xp)); }
        public int bonus(int stat) { int shift = stat == 3 ? 13 : 16 + stat * 3; return word >>> shift & 7; }
        public int tag() { return word >>> 25 & 0x3f; }
        public void setTag(int tag) { word = (word & ~(0x3f << 25)) | (tag & 0x3f) << 25; }
    }

    /** A captain's identity (varps 3427..3432): looks, gender, first and last name, four traits. */
    public static final class Captain {
        public int lookA, lookB, lookC, headA, headB; public boolean female; public int first, last;
        public final int[] traits = new int[4];
        public boolean used() { return first != 0 || last != 0; }
        void write(DataOutputStream o) throws IOException {
            o.writeByte(lookA); o.writeByte(lookB); o.writeByte(lookC); o.writeByte(headA); o.writeByte(headB);
            o.writeByte(female ? 1 : 0); o.writeByte(first); o.writeByte(last);
            for (int t : traits) o.writeByte(t);
        }
        void read(DataInputStream in) throws IOException {
            lookA = in.readUnsignedByte(); lookB = in.readUnsignedByte(); lookC = in.readUnsignedByte(); headA = in.readUnsignedByte();
            headB = in.readUnsignedByte(); female = in.readUnsignedByte() == 1; first = in.readUnsignedByte(); last = in.readUnsignedByte();
            for (int i = 0; i < 4; i++) traits[i] = in.readUnsignedByte();
        }
        void copy(Captain c) { lookA = c.lookA; lookB = c.lookB; lookC = c.lookC; headA = c.headA; headB = c.headB; female = c.female; first = c.first; last = c.last; System.arraycopy(c.traits, 0, traits, 0, 4); }
        void clear() { copy(new Captain()); }
    }

    // Effect bits (one-use voyage effects and their stores).
    public static final int E_SPEED = 1, E_MORALE = 2, E_COMBAT = 4, E_SEAFARING = 8, E_LIFEBOAT = 16, E_SPECTACLES = 32, E_FORTUNE = 64;

    public int tutorial = 63;
    public final long[] resources = new long[RESOURCES];
    public final int[] goods = new int[GOODS];
    public long distance;
    public final int[] buildings = new int[BUILDINGS];
    /** Unlocked part bitmask per hotspot (1 hull, 2 deck items (both deck hotspots), 4 rudders, 5 rams). */
    public final int[] unlocked = new int[HOTSPOTS];
    public final Ship[] ships = new Ship[SHIPS];
    public final Member[] roster = new Member[ROSTER];
    public final Captain[] captains = new Captain[CAPTAINS + 1]; // 1..5 owned seats, 6 = captain for hire
    /** Crew for hire: inventory 678 slots 0..2 crew, 3 the visiting captain (0 = empty). */
    public final int[] hire = new int[HIRE];
    /** Personal bonus / trait word of each hire slot (applied on recruitment). */
    public final int[] hireWord = new int[HIRE];
    public final int[] standard = new int[STANDARD];
    public final int[] special = new int[SPECIAL];
    public int voyageRerolls, crewRerolls;
    /** Reroll and effect stores (random-event rewards): voyage, crew, captain, adventurer rerolls; effects by E_ bit order. */
    public int voyageRerollItems, crewRerollItems, captainRerollItems, adventurerRerollItems;
    public final int[] effectStore = new int[7];
    public int focusRegion, focusScroll;
    public final int[] scrollPieces = new int[SCROLLS];
    /** Visiting adventurers (up to two), adventurers met (bit per adventurer), story progress per adventurer. */
    public final int[] visitors = new int[2];
    public int metAdventurers;
    public final int[] story = new int[ADVENTURERS];
    public final int[] clues = new int[ADVENTURERS];
    public int islandsFound;
    public long lastResetDay = -1;
    public int partsUnlockedCount, storiesDone, cluesFound, scrollsFound;
    public boolean barmaidTipTaken;
    /** The Trader's offer for the day (trade good 1..7 for resource 2..9, units left) and the Black Marketeer's
     *  current offer (resource 1..9, units left, offers used this week, the week). */
    public int traderGood, traderResource, traderStock, blackResource, blackStock, blackOffers; public long blackWeek = -1;
    /** Where the player entered the port from (0 Port Sarim, 1 Menaphos, 2 Prifddinas). */
    public int entry;
    /** Clue voyages: islands already tried for the current clue (bit per island 1..5) and the right one, per adventurer. */
    public final int[] clueTried = new int[ADVENTURERS], clueAnswer = new int[ADVENTURERS];
    /** The four final (trio) story chains: missions done 0..3. */
    public final int[] finalStory = new int[4];
    /** Random event waiting to be played (0 none, 1 Felix, 2 Surula, 3 Seasinger Umi) and the day the last one was given. */
    public int eventPending; public long eventDay = -1;
    /** Stat of the last completed voyage for the results panel (not saved). */
    public transient String lastResult;

    // ---- version-2 extension (BIG8 pass 2)
    /** Ports Reward Shop scrolls bought from Boni (bit = production code - 149: seasinger boots, seasinger gloves, tetsu
     *  boots, tetsu gloves, Death Lotus boots, Death Lotus gloves, memory-crushing, energy-gathering). */
    public int boniScrolls;
    /** Daemonheim Rewards scrolls for the superior scrimshaws of sacrifice/aggression/corruption (bit = code - 175). */
    public int dgScrolls;
    /** Shipyard "Hide obsolete ship parts" (varbit 23248). */
    public boolean hideObsolete;
    /** Clue destination the player directed each adventurer to (island 1..n of the clue's region, 0 = none). */
    public final int[] clueChosen = new int[ADVENTURERS];
    /** Chimes donated to the Gu for the Tengu's next "Charity Begins at Home", and the donation behind the last Gift of
     *  Gu received; Gu outfit pieces received (bit 0 hakama, 1 uwagi, 2 the Way of Gu, 3 mask). */
    public int guPledge, giftDonation, guOutfit;
    /** Meg: the D&D week her last adventure started (-1 none), the advice score 0..12 for it, whether its chest is still
     *  to be collected, and how many adventures she has been advised on. */
    public long megWeek = -1; public int megScore, megAdvised; public boolean megPending;
    /** Not saved: Meg's "away" state for the per-viewer visibility hot path, refreshed each tick in the port. */
    public transient boolean megAway;
    /** Not saved: the random event being played (1 A Simple Favour, 2 Last Orders, 3 Helping Hand; varbit 17436 - the
     *  bar counter serves beer at 2; wiki: logging out loses it). */
    public transient int activeEvent;
    /** "Never show tutorial again" for the three random-event help panels (bits 0..2 = varbits 26779..26781). */
    public int eventHelpHidden;
    /** Player-owned ports enhancer charges not yet claimed (every reward was capped). */
    public int enhancerCharges;
    /** Accepted post-tutorial dispatch days for Portnight; fourteen is permanently complete. */
    public long lastDispatchDay = -1; public int dispatchStreak;

    public Native950PortState() {
        for (int i = 0; i < SHIPS; i++) ships[i] = new Ship();
        for (int i = 0; i < ROSTER; i++) roster[i] = new Member();
        for (int i = 0; i <= CAPTAINS; i++) captains[i] = new Captain();
    }

    public int officeShips() { return Math.max(1, Math.min(SHIPS, 1 + buildings[B_OFFICE])); }

    public byte[] encode() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(bytes);
        try {
            o.writeByte(VERSION); o.writeByte(tutorial);
            for (int i = 1; i < RESOURCES; i++) o.writeLong(resources[i]);
            for (int i = 1; i < GOODS; i++) o.writeShort(goods[i]);
            o.writeLong(distance);
            for (int b : buildings) o.writeByte(b);
            for (int i = 1; i < HOTSPOTS; i++) o.writeInt(unlocked[i]);
            for (Ship s : ships) s.write(o);
            for (Member m : roster) { o.writeShort(m.item); o.writeInt(m.word); o.writeBoolean(m.assigned); }
            for (int i = 1; i <= CAPTAINS; i++) captains[i].write(o);
            for (int i = 0; i < HIRE; i++) { o.writeShort(hire[i]); o.writeInt(hireWord[i]); }
            for (int v : standard) o.writeShort(v);
            for (int v : special) o.writeShort(v);
            o.writeByte(voyageRerolls); o.writeByte(crewRerolls);
            o.writeByte(voyageRerollItems); o.writeByte(crewRerollItems); o.writeByte(captainRerollItems); o.writeByte(adventurerRerollItems);
            for (int e : effectStore) o.writeByte(e);
            o.writeByte(focusRegion); o.writeByte(focusScroll);
            for (int v : scrollPieces) o.writeByte(v);
            for (int v : visitors) o.writeByte(v);
            o.writeShort(metAdventurers);
            for (int v : story) o.writeByte(v);
            for (int v : clues) o.writeByte(v);
            o.writeInt(islandsFound);
            o.writeLong(lastResetDay);
            o.writeShort(partsUnlockedCount); o.writeShort(storiesDone); o.writeShort(cluesFound); o.writeShort(scrollsFound);
            o.writeBoolean(barmaidTipTaken);
            o.writeByte(traderGood); o.writeByte(traderResource); o.writeShort(traderStock);
            o.writeByte(blackResource); o.writeShort(blackStock); o.writeByte(blackOffers); o.writeLong(blackWeek);
            o.writeByte(entry);
            for (int v : clueTried) o.writeByte(v);
            for (int v : clueAnswer) o.writeByte(v);
            for (int v : finalStory) o.writeByte(v);
            o.writeByte(eventPending); o.writeLong(eventDay);
            ByteArrayOutputStream ext = new ByteArrayOutputStream(); writeExt(new DataOutputStream(ext));
            o.writeShort(ext.size()); ext.writeTo(o);
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return bytes.toByteArray();
    }

    /** The version-2 fields, in append order. */
    void writeExt(DataOutputStream o) throws IOException {
        o.writeInt(boniScrolls); o.writeInt(dgScrolls);
        o.writeBoolean(hideObsolete);
        for (int v : clueChosen) o.writeByte(v);
        o.writeInt(guPledge); o.writeInt(giftDonation); o.writeByte(guOutfit);
        o.writeLong(megWeek); o.writeByte(megScore); o.writeShort(megAdvised); o.writeBoolean(megPending);
        o.writeByte(eventHelpHidden); o.writeByte(enhancerCharges);
        for (Ship ship : ships) o.writeByte(ship.scrollFocus + 1);
        o.writeLong(lastDispatchDay); o.writeByte(dispatchStreak);
    }
    /** Reads the version-2 fields present in {@code in} (older version-2 blocks simply end earlier). */
    void readExt(DataInputStream in) throws IOException {
        if (in.available() >= 4) boniScrolls = in.readInt();
        if (in.available() >= 4) dgScrolls = in.readInt();
        if (in.available() >= 1) hideObsolete = in.readBoolean();
        if (in.available() >= ADVENTURERS) for (int i = 0; i < ADVENTURERS; i++) clueChosen[i] = in.readUnsignedByte();
        if (in.available() >= 9) { guPledge = in.readInt(); giftDonation = in.readInt(); guOutfit = in.readUnsignedByte(); }
        if (in.available() >= 12) { megWeek = in.readLong(); megScore = in.readUnsignedByte(); megAdvised = in.readUnsignedShort(); megPending = in.readBoolean(); }
        if (in.available() >= 1) eventHelpHidden = in.readUnsignedByte();
        if (in.available() >= 1) enhancerCharges = in.readUnsignedByte();
        // Existing version-2 saves stop here. New voyages persist all four departure selections together.
        if (in.available() > 0) {
            if (in.available() != SHIPS && in.available() != SHIPS + 9) throw new IOException("Incomplete or unknown port voyage snapshot");
            for (Ship ship : ships) ship.scrollFocus = in.readUnsignedByte() - 1;
            if (in.available() == 9) { lastDispatchDay = in.readLong(); dispatchStreak = in.readUnsignedByte(); }
        }
    }

    /** Returns the saved port, or null for no/unknown/corrupt data (the caller starts a fresh port). Reads version 1
     *  (pass 1) and version 2 blocks. */
    public static Native950PortState decode(byte[] raw) {
        if (raw == null || raw.length < 2 || raw[0] < 1 || raw[0] > VERSION) return null;
        Native950PortState s = new Native950PortState();
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            in.readUnsignedByte(); s.tutorial = in.readUnsignedByte();
            for (int i = 1; i < RESOURCES; i++) s.resources[i] = in.readLong();
            for (int i = 1; i < GOODS; i++) s.goods[i] = in.readUnsignedShort();
            s.distance = in.readLong();
            for (int i = 0; i < BUILDINGS; i++) s.buildings[i] = in.readUnsignedByte();
            for (int i = 1; i < HOTSPOTS; i++) s.unlocked[i] = in.readInt();
            for (Ship sh : s.ships) sh.read(in);
            for (Member m : s.roster) { m.item = in.readUnsignedShort(); m.word = in.readInt(); m.assigned = in.readBoolean(); }
            for (int i = 1; i <= CAPTAINS; i++) s.captains[i].read(in);
            for (int i = 0; i < HIRE; i++) { s.hire[i] = in.readUnsignedShort(); s.hireWord[i] = in.readInt(); }
            for (int i = 0; i < STANDARD; i++) s.standard[i] = in.readUnsignedShort();
            for (int i = 0; i < SPECIAL; i++) s.special[i] = in.readUnsignedShort();
            s.voyageRerolls = in.readUnsignedByte(); s.crewRerolls = in.readUnsignedByte();
            s.voyageRerollItems = in.readUnsignedByte(); s.crewRerollItems = in.readUnsignedByte();
            s.captainRerollItems = in.readUnsignedByte(); s.adventurerRerollItems = in.readUnsignedByte();
            for (int i = 0; i < s.effectStore.length; i++) s.effectStore[i] = in.readUnsignedByte();
            s.focusRegion = in.readUnsignedByte(); s.focusScroll = in.readUnsignedByte();
            for (int i = 0; i < SCROLLS; i++) s.scrollPieces[i] = in.readUnsignedByte();
            for (int i = 0; i < 2; i++) s.visitors[i] = in.readUnsignedByte();
            s.metAdventurers = in.readUnsignedShort();
            for (int i = 0; i < ADVENTURERS; i++) s.story[i] = in.readUnsignedByte();
            for (int i = 0; i < ADVENTURERS; i++) s.clues[i] = in.readUnsignedByte();
            s.islandsFound = in.readInt();
            s.lastResetDay = in.readLong();
            s.partsUnlockedCount = in.readUnsignedShort(); s.storiesDone = in.readUnsignedShort();
            s.cluesFound = in.readUnsignedShort(); s.scrollsFound = in.readUnsignedShort();
            s.barmaidTipTaken = in.readBoolean();
            s.traderGood = in.readUnsignedByte(); s.traderResource = in.readUnsignedByte(); s.traderStock = in.readUnsignedShort();
            s.blackResource = in.readUnsignedByte(); s.blackStock = in.readUnsignedShort(); s.blackOffers = in.readUnsignedByte(); s.blackWeek = in.readLong();
            s.entry = in.readUnsignedByte();
            for (int i = 0; i < ADVENTURERS; i++) s.clueTried[i] = in.readUnsignedByte();
            for (int i = 0; i < ADVENTURERS; i++) s.clueAnswer[i] = in.readUnsignedByte();
            for (int i = 0; i < 4; i++) s.finalStory[i] = in.readUnsignedByte();
            s.eventPending = in.readUnsignedByte(); s.eventDay = in.readLong();
            if (raw[0] >= 2) {
                int length = in.readUnsignedShort();
                if (length > in.available()) return null;
                byte[] ext = new byte[length]; in.readFully(ext);
                s.readExt(new DataInputStream(new ByteArrayInputStream(ext)));
            }
            if (in.available() != 0) return null;
        } catch (IOException | RuntimeException corrupt) { return null; }
        return s.valid() ? s : null;
    }

    /** Bounds every field the client or the rules index with, so a hand-edited or damaged block cannot desync them. */
    boolean valid() {
        if (tutorial > 63 || distance < 0 || voyageRerolls > 127 || crewRerolls > 15) return false;
        if (dispatchStreak < 0 || dispatchStreak > 14 || lastDispatchDay < -1 || lastDispatchDay > Long.MAX_VALUE / Native950Port.DAY
                || (dispatchStreak == 0) != (lastDispatchDay == -1) || dispatchStreak > 0 && tutorial != 63) return false;
        for (int i = 1; i < RESOURCES; i++) if (resources[i] < 0) return false;
        for (int i = 1; i < GOODS; i++) if (goods[i] > 250) return false;
        for (Ship ship : ships) if (ship.scrollFocus < -1 || ship.scrollFocus >= SCROLLS) return false;
        for (Ship s : ships) for (int h = 1; h < 6; h++) if (s.parts[h] >= Native950PortData.parts(h).length && s.parts[h] != 0) return false;
        for (int i = 0; i < ROSTER; i++) if (roster[i].item != 0 && Native950PortData.crew(roster[i].item) == null) return false;
        return true;
    }

    @Override public String toString() {
        return "Port[res=" + Arrays.toString(resources) + " goods=" + Arrays.toString(goods) + " distance=" + distance + "]";
    }
}
