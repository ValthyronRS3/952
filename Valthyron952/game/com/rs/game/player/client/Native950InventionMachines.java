package com.rs.game.player.client;

import com.rs.cache.loaders.ClientScriptMap;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.data.parsers.items.pojos.ItemDisassembleData;
import java.io.*;
import java.util.*;
import java.util.function.LongSupplier;

/**
 * BIG8P2 invention: the Invention Guild machines (RS3 wiki "Machines", each machine's page, "Simple/Large/Jumbo
 * generator").
 *
 * <p>The guild's back room is in the 950 map (region 96,16): the generator hotspot 109779 (varbit 37593: 0 incomplete,
 * 1 simple, 2 large, 3 jumbo) and six machine hotspots 109780..109785 whose multiloc varbits (37589, 37597..37601) pick
 * the built machine (6/7 hide tanners, 9/10 potion producers, 12/13 plank makers, 15/16 alchemisers, 18/19 auto
 * disassemblers, 0 empty). The server keeps those varbits in step, so each player sees their own machines.
 *
 * <p>Rules: the generator's power allotment (100/125/160) bounds the machines built; it converts divine charges into
 * machine charge (3,000 each, capacity 175,000/350,000/500,000; withdrawable). Machines need their blueprint, the
 * (boostable) level and the materials; tier-2 versions are upgrades that keep the contents; downgrading pays the
 * lower tier's materials and experience again; at most two alchemiser-type machines. Three input slots up to the
 * machine's capacity (no augmented items, nothing worth over 500,000), three output slots. Every hour, on the hour,
 * even offline, each machine processes up to its hourly amount while it has inputs, secondary ingredients (vials of
 * water; fire and nature runes), machine charge (hourly charge / hourly items per item) and output room. Recipes are the
 * cache's own machine enums: 13177 hides -> leather, 13178 clean herbs -> unfinished potions, 13179 logs -> planks;
 * the alchemisers pay the High Level Alchemy value (no Magic XP); the auto disassemblers disassemble with the player's
 * junk reduction (not the master cape) into a pouch of components whose materials go to storage on withdrawal.
 *
 * <p>Build and Manage use the native1901/1902 interfaces. Fort workshop power is included.
 * Machine state is saved in feature tag78; interface quantities never own economic state.
 */
public final class Native950InventionMachines {
    public static final int TAG = 78, VERSION = 1;
    public static final int GENERATOR_OBJECT = 109779, GENERATOR_VARBIT = 37593;
    public static final int[] HOTSPOT_OBJECTS = {109780, 109781, 109782, 109783, 109784, 109785};
    public static final int[] HOTSPOT_VARBITS = {37589, 37597, 37598, 37599, 37600, 37601};
    static final int DIVINE_CHARGE = 36390, CHARGE_PER_DIVINE = 3000, VIAL = 227, FIRE = 554, NATURE = 561, COINS = 995,
            POUCH = 41094, VALUE_LIMIT = 500000, MAX_CATCH_UP_HOURS = 24 * 60;
    static LongSupplier clockHour = () -> System.currentTimeMillis() / 3_600_000L;

    enum Family { GENERATOR, TANNER, POTION, PLANK, ALCH, DISASSEMBLER }

    /** One buildable machine or generator tier. {@code mats} = material name/amount pairs, {@code items} = item id/amount. */
    enum Type {
        SIMPLE_GENERATOR(Family.GENERATOR, 1, 121, 60, 4250, 100, 175000, 0, 0, 1, null,
                new Object[]{"Connector parts", 30, "Smooth parts", 100, "Simple parts", 100, "Metallic parts", 30}, new int[0]),
        LARGE_GENERATOR(Family.GENERATOR, 2, 122, 80, 5250, 125, 350000, 0, 0, 2, "SIMPLE_GENERATOR",
                new Object[]{"Precious components", 30, "Delicate parts", 100, "Clear parts", 100, "Base parts", 100}, new int[0]),
        JUMBO_GENERATOR(Family.GENERATOR, 3, 123, 102, 6350, 160, 500000, 0, 0, 3, "LARGE_GENERATOR",
                new Object[]{"Powerful components", 15, "Precious components", 50, "Metallic parts", 50, "Magic parts", 80}, new int[0]),
        HIDE_TANNER(Family.TANNER, 1, 124, 93, 2950, 25, 10000, 225, 45, 6, null,
                new Object[]{"Protective components", 3, "Padded parts", 100, "Deflecting parts", 100}, new int[]{1733, 50}),
        OPTIMISED_HIDE_TANNER(Family.TANNER, 2, 125, 111, 6800, 50, 30000, 840, 140, 7, "HIDE_TANNER",
                new Object[]{"Protective components", 10, "Evasive components", 10, "Cover parts", 100}, new int[]{1734, 100}),
        POTION_PRODUCER(Family.POTION, 1, 126, 90, 2875, 20, 3750, 75, 13, 9, null,
                new Object[]{"Living components", 15, "Smooth parts", 125, "Clear parts", 250, "Organic parts", 250}, new int[0]),
        POTION_PRODUCER_DX(Family.POTION, 2, 127, 114, 6950, 50, 13000, 210, 40, 10, "POTION_PRODUCER",
                new Object[]{"Healthy components", 30, "Living components", 30, "Base parts", 100, "Clear parts", 250}, new int[0]),
        PLANK_MAKER(Family.PLANK, 1, 128, 99, 3100, 30, 2500, 225, 13, 12, null,
                new Object[]{"Direct components", 10, "Crafted parts", 150, "Simple parts", 150}, new int[]{8794, 10}),
        HIGH_CAPACITY_PLANK_MAKER(Family.PLANK, 2, 129, 117, 7100, 65, 7500, 600, 40, 13, "PLANK_MAKER",
                new Object[]{"Precise components", 20, "Sharp components", 20, "Living components", 30, "Crafted parts", 300}, new int[0]),
        ALCHEMISER(Family.ALCH, 1, 130, 72, 2425, 20, 1500, 45, 8, 15, null,
                new Object[]{"Imbued components", 5, "Clear parts", 250, "Magic parts", 250, "Delicate parts", 125}, new int[0]),
        ALCHEMISER_MK2(Family.ALCH, 2, 131, 108, 6650, 55, 5000, 150, 25, 16, "ALCHEMISER",
                new Object[]{"Pious components", 10, "Imbued components", 10, "Spiritual parts", 100}, new int[]{1393, 10}),
        AUTO_DISASSEMBLER(Family.DISASSEMBLER, 1, 132, 60, 4250, 30, 7500, 180, 35, 18, null,
                new Object[]{"Direct components", 5, "Simple parts", 200, "Base parts", 100, "Head parts", 100}, new int[0]),
        AUTO_DISASSEMBLER_MK2(Family.DISASSEMBLER, 2, 133, 81, 5300, 40, 13000, 230, 60, 19, "AUTO_DISASSEMBLER",
                new Object[]{"Sharp components", 10, "Head parts", 100, "Tensile parts", 200, "Flexible parts", 200}, new int[0]);

        final Family family; final int tier, blueprint, level, power, capacity, chargePerHour, itemsPerHour, varbitValue;
        final double xp; final String from; final Object[] mats; final int[] items;
        Type(Family family, int tier, int blueprint, int level, double xp, int power, int capacity, int chargePerHour, int itemsPerHour,
             int varbitValue, String from, Object[] mats, int[] items) {
            this.family = family; this.tier = tier; this.blueprint = blueprint; this.level = level; this.xp = xp; this.power = power;
            this.capacity = capacity; this.chargePerHour = chargePerHour; this.itemsPerHour = itemsPerHour; this.varbitValue = varbitValue;
            this.from = from; this.mats = mats; this.items = items;
        }
        Type previous() { return from == null ? null : Type.valueOf(from); }
        Type next() { for (Type t : values()) if (t.previous() == this) return t; return null; }
        String label() { String n = name().toLowerCase(Locale.ROOT).replace('_', ' '); return Character.toUpperCase(n.charAt(0)) + n.substring(1).replace("mk2", "mk. II").replace("dx", "DX"); }
        /** Wiki names. */
        String display() {
            switch (this) {
                case SIMPLE_GENERATOR: return "Simple generator"; case LARGE_GENERATOR: return "Large generator"; case JUMBO_GENERATOR: return "Jumbo generator";
                case HIDE_TANNER: return "Automatic hide tanner"; case OPTIMISED_HIDE_TANNER: return "Optimised hide tanner";
                case POTION_PRODUCER: return "Partial potion producer"; case POTION_PRODUCER_DX: return "Partial potion producer DX";
                case PLANK_MAKER: return "Plank maker"; case HIGH_CAPACITY_PLANK_MAKER: return "High capacity plank maker";
                case ALCHEMISER: return "Alchemiser"; case ALCHEMISER_MK2: return "Alchemiser mk. II";
                case AUTO_DISASSEMBLER: return "Auto disassembler"; default: return "Auto disassembler mk. II";
            }
        }
        static Type ofVarbit(int value) { for (Type t : values()) if (t.family != Family.GENERATOR && t.varbitValue == value) return t; return null; }
    }

    // ------------------------------------------------------------------ state

    static final class Machine {
        Type type;
        final int[] inId = {-1, -1, -1}, inAmount = new int[3], outId = {-1, -1, -1}, outAmount = new int[3];
        int vials, fire, nature;
        final int[] materials = new int[Native950Invention.MATERIAL_SLOTS];
        boolean finishedNotified;
        int inputTotal() { return inAmount[0] + inAmount[1] + inAmount[2]; }
        boolean empty() {
            if (inputTotal() > 0 || vials > 0 || fire > 0 || nature > 0) return false;
            for (int a : outAmount) if (a > 0) return false;
            for (int m : materials) if (m > 0) return false;
            return true;
        }
    }

    static final class State {
        int generator; long charge; long lastHour = -1;
        final Machine[] hotspots = new Machine[6];
        State() { for (int i = 0; i < 6; i++) hotspots[i] = new Machine(); }
        Type generatorType() { return generator == 1 ? Type.SIMPLE_GENERATOR : generator == 2 ? Type.LARGE_GENERATOR : generator == 3 ? Type.JUMBO_GENERATOR : null; }
        int allotment() { Type g = generatorType(); return g == null ? 0 : g.power; }
        long chargeCap() { Type g = generatorType(); return g == null ? 0 : g.capacity; }
        int powerUsed() { int used = 0; for (Machine m : hotspots) if (m.type != null) used += m.type.power; return used; }
        int alchemisers() { int n = 0; for (Machine m : hotspots) if (m.type != null && m.type.family == Family.ALCH) n++; return n; }
    }

    private static final String KEY = "native950.invention.machines", SENT = "native950.invention.machineVarbits";

    static State state(Player p) {
        Object v = p.getTemporaryAttributtes().get(KEY);
        if (v instanceof State) return (State) v;
        State s = decode(Native950FeatureState.stored(p).get(TAG));
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }

    static void save(Player p, State s) { Native950FeatureState.put(p, TAG, encode(s)); }

    static byte[] encode(State s) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION); out.writeByte(s.generator); out.writeInt((int) s.charge); out.writeLong(s.lastHour);
            for (Machine m : s.hotspots) {
                out.writeByte(m.type == null ? 0 : m.type.ordinal() + 1);
                if (m.type == null) continue;
                for (int i = 0; i < 3; i++) { out.writeInt(m.inId[i]); out.writeInt(m.inAmount[i]); }
                for (int i = 0; i < 3; i++) { out.writeInt(m.outId[i]); out.writeInt(m.outAmount[i]); }
                out.writeInt(m.vials); out.writeInt(m.fire); out.writeInt(m.nature); out.writeBoolean(m.finishedNotified);
                int count = 0; for (int a : m.materials) if (a > 0) count++;
                out.writeByte(count);
                for (int i = 0; i < m.materials.length; i++) if (m.materials[i] > 0) { out.writeByte(i); out.writeInt(m.materials[i]); }
            }
            out.close(); return bytes.toByteArray();
        } catch (IOException impossible) { throw new AssertionError(impossible); }
    }

    /** Full character loads validate economic custody before this optional-state decoder is reached. */
    static State decode(byte[] raw) {
        State s = new State();
        if (raw == null) return s;
        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            if (in.readUnsignedByte() != VERSION) return new State();
            s.generator = in.readUnsignedByte(); s.charge = in.readInt(); s.lastHour = in.readLong();
            if (s.generator > 3 || s.charge < 0) return new State();
            for (int h = 0; h < 6; h++) {
                int t = in.readUnsignedByte();
                if (t == 0) continue;
                if (t > Type.values().length || Type.values()[t - 1].family == Family.GENERATOR) return new State();
                Machine m = s.hotspots[h]; m.type = Type.values()[t - 1];
                for (int i = 0; i < 3; i++) { m.inId[i] = in.readInt(); m.inAmount[i] = in.readInt(); }
                for (int i = 0; i < 3; i++) { m.outId[i] = in.readInt(); m.outAmount[i] = in.readInt(); }
                m.vials = in.readInt(); m.fire = in.readInt(); m.nature = in.readInt(); m.finishedNotified = in.readBoolean();
                int count = in.readUnsignedByte();
                for (int i = 0; i < count; i++) { int idx = in.readUnsignedByte(), amount = in.readInt(); if (idx < m.materials.length) m.materials[idx] = amount; }
            }
            return s;
        } catch (IOException | RuntimeException corrupt) { return new State(); }
    }

    /** Structural checks deliberately allow legacy over-cap secondary balances and downgraded inputs. */
    static boolean validSaved(byte[] raw) {
        if(raw==null)return true;
        try {
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));
            if(in.readUnsignedByte()!=VERSION)return false;
            int generator=in.readUnsignedByte(),charge=in.readInt();long hour=in.readLong();
            if(generator>3||charge<0||hour< -1)return false;
            for(int h=0;h<6;h++) {
                int type=in.readUnsignedByte();if(type==0)continue;
                if(type>Type.values().length||Type.values()[type-1].family==Family.GENERATOR)return false;
                long inputs=0;
                for(int i=0;i<6;i++) {
                    int id=in.readInt(),amount=in.readInt();
                    if(amount<0||id< -1||amount>0&&id<0)return false;
                    if(i<3)inputs+=amount;
                }
                if(inputs>Integer.MAX_VALUE||in.readInt()<0||in.readInt()<0||in.readInt()<0)return false;
                if(in.readUnsignedByte()>1)return false;
                int count=in.readUnsignedByte();boolean[] seen=new boolean[Native950Invention.MATERIAL_SLOTS];
                if(count>seen.length)return false;
                for(int i=0;i<count;i++) {
                    int id=in.readUnsignedByte(),amount=in.readInt();
                    if(id>=seen.length||seen[id]||amount<=0)return false;seen[id]=true;
                }
            }
            return in.available()==0;
        }catch(IOException|RuntimeException invalid){return false;}
    }

    // ------------------------------------------------------------------ recipes

    static int enumOutput(int enumId, int input) {
        ClientScriptMap map = ClientScriptMap.getMap(enumId);
        Object v = map == null ? null : map.getValues().get((long) input);
        return v instanceof Integer ? (Integer) v : -1;
    }

    /** The product of one input for this family (-1 when the machine does not take it). Alchemisers: coins per item. */
    static int product(Type type, int input) {
        switch (type.family) {
            case TANNER: return enumOutput(13177, input);
            case POTION: return enumOutput(13178, input);
            case PLANK: return enumOutput(13179, input);
            case ALCH: return Native950MagicUtility.alchemisable(input, true) ? COINS : -1;
            case DISASSEMBLER: return Native950Invention.disassembly(input) != null ? POUCH : -1;
            default: return -1;
        }
    }

    static String inputRefusal(Type type, Item item) {
        if (item == null) return "Nothing to deposit.";
        if (item.getInventionData() != null || !Native950ItemState.supported(item) || !Native950ItemState.capture(item).isEmpty())
            return "Augmented or modified items cannot be placed in machines.";
        int base = Native950Invention.baseItem(item.getId());
        if (base < 0 || product(type, base) < 0) return "The " + type.display().toLowerCase(Locale.ROOT) + " cannot process that.";
        if (Native950DeathRules.unitValueOf(base) > VALUE_LIMIT) return "Items worth over 500,000 coins cannot be placed in machines.";
        return null;
    }

    // ------------------------------------------------------------------ hourly machine tick

    /** Once per tick (from the Invention screens tick): process every full hour elapsed since the last machine tick. */
    public static void tick(Player p) {
        if (p == null || !p.isNative950()) return;
        State s = state(p);
        long now = clockHour.getAsLong();
        if (s.lastHour < 0) { s.lastHour = now; if (s.generator > 0) save(p, s); publish(p, s); return; }
        if (now > s.lastHour) {
            long hours = Math.min(now - s.lastHour, MAX_CATCH_UP_HOURS);
            for (long h = 0; h < hours; h++) processHour(p, s);
            s.lastHour = now;
            save(p, s);
        }
        publish(p, s);
    }

    /** One machine tick for every machine, hotspot order. */
    static void processHour(Player p, State s) {
        for (Machine m : s.hotspots) if (m.type != null) process(p, s, m);
    }

    static int effectiveCapacity(Player p, Type t) {
        return t == null ? 0 : t.capacity * Native950LeagueRelics.machineCapacityMultiplier(p);
    }

    static void process(Player p, State s, Machine m) {
        Type t = m.type;
        int done = 0;
        long chargeUsed = 0;
        int perHour = t.itemsPerHour * Native950LeagueRelics.machineSpeedMultiplier(p);
        for (int slot = 0; slot < 3 && done < perHour; slot++) {
            while (m.inAmount[slot] > 0 && done < perHour) {
                // Charge for the (done+1)-th item this hour, rounded up so an hour never exceeds the published hourly cost.
                long need = (long) Math.ceil((double) t.chargePerHour * (done + 1) / perHour) - chargeUsed;
                if (s.charge < need) break;
                int input = m.inId[slot];
                if (t.family == Family.POTION && m.vials < 1) break;
                if (t.family == Family.ALCH && (m.nature < 1 || t.tier == 1 && m.fire < 5)) break;
                int batch = 1;
                ItemDisassembleData dis = null;
                if (t.family == Family.DISASSEMBLER) {
                    dis = Native950Invention.disassembly(input);
                    if (dis == null) break;
                    batch = dis.getRequiredQuantity();
                    if (m.inAmount[slot] < batch) break;
                }
                int product = product(t, input);
                int amount = t.family == Family.ALCH ? Native950MagicUtility.alchemyCoins(input, true) : 1;
                if (t.family != Family.DISASSEMBLER && !addOutput(m, product, amount)) return; // no output room
                if (t.family == Family.DISASSEMBLER) {
                    int[] add = Native950Invention.roll(dis, new Random(), Native950InventionResearch.tier(p));
                    Native950InventionDisassembly.rollSpecials(input, new Random(), add);
                    for (int i = 0; i < add.length; i++) m.materials[i] = (int) Math.min(Integer.MAX_VALUE, (long) m.materials[i] + add[i]);
                }
                m.inAmount[slot] -= batch;
                if (m.inAmount[slot] == 0) m.inId[slot] = -1;
                if (t.family == Family.POTION) m.vials--;
                if (t.family == Family.ALCH) { m.nature--; if (t.tier == 1) m.fire -= 5; }
                s.charge -= need; chargeUsed += need; done++;
            }
        }
        if (m.inputTotal() == 0 && done > 0 && !m.finishedNotified) {
            m.finishedNotified = true;
            p.sendMessage("<col=00ff00>Your " + t.display() + " has finished converting all input items.</col>");
        }
    }

    static boolean addOutput(Machine m, int id, int amount) {
        for (int i = 0; i < 3; i++) if (m.outId[i] == id) {
            if ((long) m.outAmount[i] + amount > Integer.MAX_VALUE) return false;
            m.outAmount[i] += amount; return true;
        }
        for (int i = 0; i < 3; i++) if (m.outAmount[i] == 0) { m.outId[i] = id; m.outAmount[i] = amount; return true; }
        return false;
    }

    // ------------------------------------------------------------------ object varbits

    /** Generator and hotspot varbits, sent only when they change (the multilocs render each player's own basement). */
    static void publish(Player p, State s) {
        if (p.getRealChannel() == null || !p.getRealChannel().isActive()) return;
        Object v = p.getTemporaryAttributtes().get(SENT);
        int[] sent = v instanceof int[] ? (int[]) v : null;
        int[] want = new int[7];
        want[0] = s.generator;
        for (int i = 0; i < 6; i++) want[i + 1] = s.hotspots[i].type == null ? 0 : s.hotspots[i].type.varbitValue;
        if (sent != null && Arrays.equals(sent, want)) return;
        p.getRealChannel().write(Native950Packets.varbitSmall(GENERATOR_VARBIT, want[0]));
        for (int i = 0; i < 6; i++) p.getRealChannel().write(Native950Packets.varbitSmall(HOTSPOT_VARBITS[i], want[i + 1]));
        p.getTemporaryAttributtes().put(SENT, want);
    }

    // ------------------------------------------------------------------ building

    static int material(String name) {
        for (Native950InventionPerkData.MaterialDef d : Native950InventionPerkData.materials()) if (d.name.equals(name)) return d.index;
        throw new IllegalStateException("Unknown material " + name);
    }

    static String costText(Type t) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < t.items.length; i += 2) s.append(t.items[i + 1]).append(" x ").append(Native950Production.name(t.items[i])).append(", ");
        for (int i = 0; i < t.mats.length; i += 2) s.append(t.mats[i + 1]).append(" ").append(t.mats[i]).append(", ");
        return s.length() > 2 ? s.substring(0, s.length() - 2) : "";
    }

    /** Why this player cannot build {@code t} now (with {@code replacing} the machine it upgrades/downgrades from), or null. */
    static String buildRefusal(Player p, State s, Type t, Type replacing) {
        String why = Native950Invention.requirement(p);
        if (why != null) return why;
        if (!Native950InventionDiscovery.discoveredId(p, t.blueprint)) return "You must discover the " + t.display() + " blueprint first.";
        int needLevel = Native950LeagueRelics.machineInventionOne(p) ? 1 : t.level;
        if (p.getSkills().getLevel(Skills.INVENTION) < needLevel) return "You need level " + needLevel + " Invention to build the " + t.display() + ".";
        if (t.family != Family.GENERATOR) {
            if (s.generator == 0) return "You need to build a generator first.";
            int power = s.powerUsed() - (replacing == null ? 0 : replacing.power) + t.power; // SKILLS11P2 construction: Workshop tier 3 +25% power (next line)
            if (power > Native950ConstructionFortBenefits.machinePower(p, s.allotment())) return "Your generator does not have enough power: the " + t.display() + " needs " + t.power + ".";
            if (t.family == Family.ALCH && (replacing == null || replacing.family != Family.ALCH) && s.alchemisers() >= 2)
                return "You can only have two alchemiser-type machines built at once.";
        }
        int[] stock = Native950Invention.materials(p);
        for (int i = 0; i < t.mats.length; i += 2) {
            int idx = material((String) t.mats[i]), need = (Integer) t.mats[i + 1];
            if (stock[idx] < need) return "You need " + need + " " + t.mats[i] + " (stored: " + stock[idx] + ").";
        }
        for (int i = 0; i < t.items.length; i += 2)
            if (p.getInventory().getAmountOf(t.items[i]) < t.items[i + 1])
                return "You need " + t.items[i + 1] + " x " + Native950Production.name(t.items[i]) + " in your backpack.";
        return null;
    }

    /** Spend the build cost and pay the experience. */
    static boolean pay(Player p, Type t,State current,State next) {
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < t.items.length; i += 2) items.add(new Item(t.items[i], t.items[i + 1]));
        int[] stock = Native950Invention.materials(p);
        if(!transfer(p,current,next,items.toArray(new Item[0]),new Item[0],()->Arrays.equals(stock,Native950Invention.materials(p))))return false;
        for (int i = 0; i < t.mats.length; i += 2) stock[material((String) t.mats[i])] -= (Integer) t.mats[i + 1];
        Native950Invention.restoreMaterials(p, stock);
        p.getSkills().addXp(Skills.INVENTION, t.xp);
        if(Native950InventionMachineUi.view(p)==null)p.setNextAnimation(new com.rs.game.Animation(27997));
        return true;
    }

    public static boolean buildGenerator(Player p) {
        State s = state(p);
        Type t = s.generator == 0 ? Type.SIMPLE_GENERATOR : s.generatorType().next();
        if (t == null) { p.sendMessage("Your generator cannot be upgraded any further."); return false; }
        String why = buildRefusal(p, s, t, null);
        if (why != null) { p.sendMessage(why); return false; }
        State next=decode(encode(s));next.generator=t.tier;
        if (!pay(p, t,s,next)) return false;
        publish(p, s);
        p.sendMessage("You " + (t.tier == 1 ? "build a " : "upgrade your generator to a ") + t.display().toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    public static boolean build(Player p, int hotspot, Type t) {
        State s = state(p);
        if (hotspot < 0 || hotspot >= 6 || t == null || t.family == Family.GENERATOR || t.tier != 1) return false;
        Machine m = s.hotspots[hotspot];
        if (m.type != null) { p.sendMessage("There is already a machine on this hotspot."); return false; }
        String why = buildRefusal(p, s, t, null);
        if (why != null) { p.sendMessage(why); return false; }
        State next=decode(encode(s));next.hotspots[hotspot].type=t;
        if (!pay(p, t,s,next)) return false;
        publish(p, s);
        p.sendMessage("You build the " + t.display().toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    /** Modify: to the next tier (contents kept) or back to the previous tier (its materials and XP again). */
    public static boolean modify(Player p, int hotspot, boolean upgrade) {
        State s = state(p);
        Machine m = hotspot < 0 || hotspot >= 6 ? null : s.hotspots[hotspot];
        if (m == null || m.type == null) return false;
        Type to = upgrade ? m.type.next() : m.type.previous();
        if (to == null) { p.sendMessage(upgrade ? "That machine cannot be upgraded any further." : "That machine cannot be downgraded."); return false; }
        if (!upgrade && m.inputTotal() > to.capacity) { p.sendMessage("Withdraw some items first: the " + to.display() + " holds " + to.capacity + "."); return false; }
        String why = buildRefusal(p, s, to, m.type);
        if (why != null) { p.sendMessage(why); return false; }
        State next=decode(encode(s));next.hotspots[hotspot].type=to;
        if (!pay(p, to,s,next)) return false;
        publish(p, s);
        p.sendMessage("Your machine is now a" + (to.display().startsWith("A") ? "n " : " ") + to.display().toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    /** Remove: everything it holds goes to the bank first (wiki: contents "sent to the player's bank"). */
    public static boolean remove(Player p, int hotspot) {
        State s = state(p);
        Machine m = hotspot < 0 || hotspot >= 6 ? null : s.hotspots[hotspot];
        if (m == null || m.type == null) return false;
        List<Item> back = contents(m);
        State next=decode(encode(s));next.hotspots[hotspot]=new Machine();
        Native950FeatureState saved;
        try{saved=Native950FeatureState.stored(p).with(TAG,encode(next));}
        catch(IllegalArgumentException full){p.sendMessage("Your machine contents could not be saved.");return false;}
        if (!bankAll(p, back)) { p.sendMessage("Your bank cannot hold the machine's contents."); return false; }
        addMaterials(p, m.materials);
        Type was = m.type;
        s.hotspots[hotspot] = new Machine(); saved.commit(p); publish(p, s);
        p.sendMessage("You remove the " + was.display().toLowerCase(Locale.ROOT) + (back.isEmpty() ? "." : "; its contents were sent to your bank."));
        return true;
    }

    static List<Item> contents(Machine m) {
        List<Item> out = new ArrayList<>();
        for (int i = 0; i < 3; i++) if (m.inAmount[i] > 0) out.add(new Item(m.inId[i], m.inAmount[i]));
        for (int i = 0; i < 3; i++) if (m.outAmount[i] > 0 && m.outId[i] != POUCH) out.add(new Item(m.outId[i], m.outAmount[i]));
        if (m.vials > 0) out.add(new Item(VIAL, m.vials));
        if (m.fire > 0) out.add(new Item(FIRE, m.fire));
        if (m.nature > 0) out.add(new Item(NATURE, m.nature));
        return out;
    }

    static boolean bankAll(Player p, List<Item> items) {
        if (items.isEmpty()) return true;
        Native950Containers containers=Native950Skilling.containers(p);
        return containers!=null&&containers.ownsInventory(p)&&containers.receiveBankItems(items.toArray(new Item[0])).moved>0;
    }

    static void addMaterials(Player p, int[] add) {
        int[] stock = Native950Invention.materials(p);
        for(int i=0;i<stock.length;i++)if(add[i]>0){
            int gain=(int)Math.min(Math.max(0L,(long)Native950Invention.materialCap(i)-stock[i]),add[i]);
            int lost=add[i]-gain;stock[i]+=gain;
            String name=Native950Invention.materialName(i).toLowerCase(Locale.ROOT);
            if(gain>0)p.sendMessage("You receive "+gain+" "+name+".");
            if(lost>0)p.sendMessage(lost+" "+name+" were lost because your material storage is full.");
        }
        Native950Invention.restoreMaterials(p, stock);
        Arrays.fill(add, 0);
    }

    // ------------------------------------------------------------------ deposits and withdrawals

    /** Deposit every copy of backpack item {@code id} the machine can take (up to its capacity). */
    public static int deposit(Player p, int hotspot, int id) { return deposit(p,hotspot,id,Integer.MAX_VALUE); }

    public static int deposit(Player p, int hotspot, int id, int wanted) {
        if(wanted<=0)return 0;
        State s = state(p);
        Machine m = hotspot < 0 || hotspot >= 6 ? null : s.hotspots[hotspot];
        if (m == null || m.type == null) return 0;
        Type t = m.type;
        int held = Math.min(wanted,p.getInventory().getAmountOf(id));
        if (held <= 0) return 0;
        // A secondary has the machine's input capacity multiplied by its per-item requirement.
        int secondary=Native950Invention.baseItem(id),cap=secondaryCap(t,secondary);
        if(cap>0){
            int amount=Math.min(held,Math.max(0,cap-secondaryAmount(m,secondary)));
            if(amount<=0){p.sendMessage("The machine cannot hold any more of that ingredient.");return 0;}
            State next=decode(encode(s));setSecondary(next.hotspots[hotspot],secondary,secondaryAmount(m,secondary)+amount);
            return transfer(p,s,next,new Item[]{new Item(id,amount)},new Item[0])?amount:0;
        }
        Item sample = null;
        for (int i = 0; i < 28; i++) { Item it = p.getInventory().getItem(i); if (it != null && it.getId() == id) { sample = it; break; } }
        String why = inputRefusal(t, sample);
        if (why != null) { p.sendMessage(why); return 0; }
        int base = Native950Invention.baseItem(id);
        int slot = -1;
        for (int i = 0; i < 3; i++) if (m.inId[i] == base) slot = i;
        if (slot < 0) for (int i = 0; i < 3; i++) if (m.inAmount[i] == 0) { slot = i; break; }
        if (slot < 0) { p.sendMessage("The machine's three input slots are full."); return 0; }
        int room = effectiveCapacity(p, t) - m.inputTotal(), amount = Math.min(room, held);
        if (amount <= 0) { p.sendMessage("The " + t.display() + " is full."); return 0; }
        State next=decode(encode(s));Machine target=next.hotspots[hotspot];
        target.inId[slot]=base;target.inAmount[slot]+=amount;target.finishedNotified=false;
        return transfer(p,s,next,new Item[]{new Item(id,amount)},new Item[0])?amount:0;
    }

    /** Withdraw products: items to the backpack (noted when possible), the pouch of components into material storage. */
    public static int withdrawProducts(Player p, int hotspot) {
        State s = state(p);
        Machine m = hotspot < 0 || hotspot >= 6 ? null : s.hotspots[hotspot];
        if (m == null || m.type == null) return 0;
        long moved=0;int[] materials=m.materials.clone();
        boolean anyMaterials=false;for(int a:materials)if(a>0)anyMaterials=true;
        State next=decode(encode(s));Machine target=next.hotspots[hotspot];List<Item> products=new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            if (m.outAmount[i] <= 0 || m.outId[i] == POUCH) continue;
            products.add(new Item(noted(m.outId[i]),m.outAmount[i]));moved+=m.outAmount[i];target.outId[i]=-1;target.outAmount[i]=0;
        }
        if(moved==0&&!anyMaterials){p.sendMessage("The machine has no products to withdraw.");return 0;}
        Arrays.fill(target.materials,0);
        if(!transfer(p,s,next,new Item[0],products.toArray(new Item[0]))){p.sendMessage("You need more backpack space to withdraw the products.");return 0;}
        if(anyMaterials){addMaterials(p,materials);moved++;}
        return (int)Math.min(Integer.MAX_VALUE,moved);
    }

    /** Native input grid quantities, returned as notes when possible. */
    public static int withdrawInput(Player p,int hotspot,int slot){return withdrawInput(p,hotspot,slot,Integer.MAX_VALUE);}
    static int withdrawInput(Player p,int hotspot,int slot,int wanted){
        State s=state(p);if(hotspot<0||hotspot>=6||slot<0||slot>=3||wanted<=0)return 0;
        Machine m=s.hotspots[hotspot];if(m.type==null||m.inAmount[slot]<=0)return 0;
        int amount=Math.min(wanted,m.inAmount[slot]),id=noted(m.inId[slot]);
        State next=decode(encode(s));Machine target=next.hotspots[hotspot];target.inAmount[slot]-=amount;
        if(target.inAmount[slot]==0)target.inId[slot]=-1;
        return transfer(p,s,next,new Item[0],new Item[]{new Item(id,amount)})?amount:0;
    }
    static int secondaryCap(Type t,int id){
        if(t==null)return 0;
        if(t.family==Family.POTION&&id==VIAL||t.family==Family.ALCH&&id==NATURE)return t.capacity;
        return t.family==Family.ALCH&&t.tier==1&&id==FIRE?t.capacity*5:0;
    }
    static int secondaryAmount(Machine m,int id){return id==VIAL?m.vials:id==NATURE?m.nature:id==FIRE?m.fire:0;}
    static void setSecondary(Machine m,int id,int n){if(id==VIAL)m.vials=n;else if(id==NATURE)m.nature=n;else if(id==FIRE)m.fire=n;}
    static int withdrawSecondary(Player p,int hotspot,int id,int wanted){
        State s=state(p);if(hotspot<0||hotspot>=6||wanted<=0)return 0;Machine m=s.hotspots[hotspot];
        if(m.type==null||secondaryCap(m.type,id)==0)return 0;
        int amount=Math.min(wanted,secondaryAmount(m,id));if(amount<=0)return 0;
        State next=decode(encode(s));setSecondary(next.hotspots[hotspot],id,secondaryAmount(m,id)-amount);
        return transfer(p,s,next,new Item[0],new Item[]{new Item(noted(id),amount)})?amount:0;
    }
    static int withdrawOutput(Player p,int hotspot,int slot,int wanted){
        State s=state(p);if(hotspot<0||hotspot>=6||slot<0||slot>=3||wanted<=0)return 0;
        Machine m=s.hotspots[hotspot];if(m.type==null)return 0;
        if(m.type.family==Family.DISASSEMBLER&&slot==0)return withdrawProducts(p,hotspot);
        int amount=Math.min(wanted,m.outAmount[slot]);if(amount<=0)return 0;
        int id=noted(m.outId[slot]);State next=decode(encode(s));Machine target=next.hotspots[hotspot];
        target.outAmount[slot]-=amount;if(target.outAmount[slot]==0)target.outId[slot]=-1;
        return transfer(p,s,next,new Item[0],new Item[]{new Item(id,amount)})?amount:0;
    }
    /** Preflight saved custody before moving physical items; preserve live state references after success. */
    static boolean transfer(Player p,State current,State next,Item[] take,Item[] give){
        return transfer(p,current,next,take,give,()->true);
    }
    static boolean transfer(Player p,State current,State next,Item[] take,Item[] give,java.util.function.BooleanSupplier unchanged){
        Native950Containers containers=Native950Skilling.containers(p);
        if(containers==null||!containers.ownsInventory(p))return false;
        if(take.length>0?!containers.canExchangeItems(take,give):give.length>0&&!containers.canReceiveItems(give))return false;
        Native950Containers.Snapshot inventory=containers.inventorySnapshot().detachedCopy();
        Item[] identities=inventoryIdentities(p);
        byte[] before=encode(current),beforeTag=Native950FeatureState.stored(p).get(TAG);
        Native950FeatureState saved;
        try{saved=Native950FeatureState.stored(p).with(TAG,encode(next));}
        catch(IllegalArgumentException full){p.sendMessage("Your machine contents could not be saved.");return false;}
        for(Item item:take)if(!p.getControlerManager().canDeleteInventoryItem(item.getId(),item.getAmount()))return false;
        for(Item item:give)if(!p.getControlerManager().canAddInventoryItem(item.getId(),item.getAmount()))return false;
        if(Native950Skilling.containers(p)!=containers||!sameInventoryIdentities(p,identities)||!inventory.same(containers.inventorySnapshot())
                ||!Arrays.equals(before,encode(state(p)))||!Arrays.equals(beforeTag,Native950FeatureState.stored(p).get(TAG))||!unchanged.getAsBoolean())return false;
        try{saved=Native950FeatureState.stored(p).with(TAG,encode(next));}catch(IllegalArgumentException full){return false;}
        if(take.length>0?!containers.exchangeItems(take,give):give.length>0&&!containers.receiveItems(give))return false;
        current.generator=next.generator;current.charge=next.charge;current.lastHour=next.lastHour;
        for(int h=0;h<6;h++){
            Machine m=current.hotspots[h],n=next.hotspots[h];m.type=n.type;m.vials=n.vials;m.fire=n.fire;m.nature=n.nature;
            m.finishedNotified=n.finishedNotified;
            System.arraycopy(n.inId,0,m.inId,0,3);System.arraycopy(n.inAmount,0,m.inAmount,0,3);
            System.arraycopy(n.outId,0,m.outId,0,3);System.arraycopy(n.outAmount,0,m.outAmount,0,3);
            System.arraycopy(n.materials,0,m.materials,0,m.materials.length);
        }
        saved.commit(p);return true;
    }

    static Item[] inventoryIdentities(Player p){Item[] items=new Item[28];for(int i=0;i<28;i++)items[i]=p.getInventory().getItem(i);return items;}
    static boolean sameInventoryIdentities(Player p,Item[] items){for(int i=0;i<28;i++)if(items[i]!=p.getInventory().getItem(i))return false;return true;}

    static int noted(int id) {
        com.rs.cache.loaders.ItemDefinitions d = Native950CacheItems.definition(id);
        if (d != null && d.certId > 0 && d.certTemplateId == -1) {
            com.rs.cache.loaders.ItemDefinitions n = Native950CacheItems.definition(d.certId);
            if (n != null && n.certTemplateId != -1 && n.certId == id) return d.certId;
        }
        return id;
    }

    // ------------------------------------------------------------------ generator charge

    /** Add charges: every divine charge in the backpack, up to the generator's capacity. */
    public static int addCharges(Player p) {
        State s = state(p);
        if (s.generator == 0) { p.sendMessage("You need to build a generator first."); return 0; }
        int held = p.getInventory().getAmountOf(DIVINE_CHARGE);
        int room = (int) ((s.chargeCap() - s.charge) / CHARGE_PER_DIVINE), amount = Math.min(held, room);
        if (amount <= 0) { p.sendMessage(held <= 0 ? "You have no divine charges to add." : "Your generator is full."); return 0; }
        State next=decode(encode(s));next.charge+=(long)amount*CHARGE_PER_DIVINE;
        if(!transfer(p,s,next,new Item[]{new Item(DIVINE_CHARGE,amount)},new Item[0]))return 0;
        Native950AchievementInvention.generator(p);
        p.sendMessage("You add " + amount + " divine charge" + (amount == 1 ? "" : "s") + " to the generator. It holds " + s.charge + " machine charge.");
        return amount;
    }

    /** Remove charges: whole divine charges back out of the generator. */
    public static int removeCharges(Player p) {
        State s = state(p);
        int amount = (int) (s.charge / CHARGE_PER_DIVINE);
        if (amount <= 0) { p.sendMessage("The generator does not hold a whole divine charge."); return 0; }
        State next=decode(encode(s));next.charge-=(long)amount*CHARGE_PER_DIVINE;
        if(!transfer(p,s,next,new Item[0],new Item[]{new Item(DIVINE_CHARGE,amount)})){p.sendMessage("You need more backpack space.");return 0;}
        p.sendMessage("You remove " + amount + " divine charge" + (amount == 1 ? "" : "s") + " from the generator.");
        return amount;
    }

    public static String status(Player p) {
        State s = state(p);
        if (s.generator == 0) return "You have not built a generator.";
        return "Your " + s.generatorType().display().toLowerCase(Locale.ROOT) + " holds " + s.charge + " / " + s.chargeCap()
                + " machine charge; power in use " + s.powerUsed() + " / " + Native950ConstructionFortBenefits.machinePower(p,s.allotment()) + ".";
    }

    // ------------------------------------------------------------------ guild objects (chatbox menus)

    static int hotspotOf(WorldObject o) { for (int i = 0; i < 6; i++) if (HOTSPOT_OBJECTS[i] == o.getId()) return i; return -1; }
    public static boolean isMachineObject(WorldObject o) { return o != null && (o.getId() == GENERATOR_OBJECT || hotspotOf(o) >= 0); }

    static Native950ProductionMenu menu(Player p) { return p.getInterfaceManager().getNative950ProductionMenu(); }

    public static void useObject(Player p, WorldObject o, int option) {
        State s = state(p);
        tick(p);
        if (o.getId() == GENERATOR_OBJECT) {
            if (s.generator == 0) { Native950InventionMachineUi.openBuild(p,o,-1); return; }
            switch (option) {
                case 1: addCharges(p); return;
                case 2: p.sendMessage(status(p)); return;
                case 3: removeCharges(p); return;
                case 4: Native950InventionMachineUi.openBuild(p,o,-1); return;
                default: return;
            }
        }
        int h = hotspotOf(o);
        if (h < 0) return;
        Machine m = s.hotspots[h];
        if (m.type == null) { Native950InventionMachineUi.openBuild(p,o,h); return; }
        switch (option) {
            case 1: Native950InventionMachineUi.openManage(p,o,h); return;
            case 2: withdrawProducts(p, h); return;
            case 4: Native950InventionMachineUi.openBuild(p,o,h); return;
            case 5: openRemove(p, h); return;
            default: return;
        }
    }

    static void openBuild(Player p, int h) {
        State s = state(p);
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        for (Type t : Type.values()) {
            if (t.family == Family.GENERATOR || t.tier != 1) continue;
            String why = buildRefusal(p, s, t, null);
            rows.add(new Native950ProductionMenu.Choice(t.display() + " (level " + t.level + ", power " + t.power + (why == null ? "" : " - unavailable") + ")",
                    () -> build(p, h, t)));
        }
        Native950ProductionMenu menu = menu(p);
        if (menu == null) return;
        p.sendMessage(status(p));
        menu.openChoices("Machine hotspot", rows);
    }

    static void openManage(Player p, int h) {
        State s = state(p);
        Machine m = s.hotspots[h];
        Type t = m.type;
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        StringBuilder inputs = new StringBuilder();
        for (int i = 0; i < 3; i++) if (m.inAmount[i] > 0) inputs.append(m.inAmount[i]).append(" x ").append(Native950Production.name(m.inId[i])).append("; ");
        p.sendMessage(t.display() + ": " + (inputs.length() == 0 ? "no inputs" : inputs) + " " + m.inputTotal() + "/" + t.capacity
                + " stored; processes " + t.itemsPerHour + " per hour for " + t.chargePerHour + " charge. " + status(p));
        if (t.family == Family.POTION) p.sendMessage("Vials of water: " + m.vials + ".");
        if (t.family == Family.ALCH) p.sendMessage("Nature runes: " + m.nature + (t.tier == 1 ? ", fire runes: " + m.fire : "") + ".");
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 28; i++) {
            Item it = p.getInventory().getItem(i);
            if (it == null || !seen.add(it.getId())) continue;
            final int id = it.getId();
            boolean secondary = id == VIAL && t.family == Family.POTION || id == NATURE && t.family == Family.ALCH || id == FIRE && t.family == Family.ALCH && t.tier == 1;
            if (!secondary && inputRefusal(t, it) != null) continue;
            rows.add(new Native950ProductionMenu.Choice("Deposit " + Native950Production.name(id) + " (" + p.getInventory().getAmountOf(id) + ")",
                    () -> { int n = deposit(p, h, id); if (n > 0) p.sendMessage("You deposit " + n + " x " + Native950Production.name(id) + "."); }));
        }
        rows.add(new Native950ProductionMenu.Choice("Withdraw products", () -> withdrawProducts(p, h)));
        for (int i = 0; i < 3; i++) if (m.inAmount[i] > 0) {
            final int slot = i;
            rows.add(new Native950ProductionMenu.Choice("Withdraw " + Native950Production.name(m.inId[i]) + " (" + m.inAmount[i] + ")", () -> withdrawInput(p, h, slot)));
        }
        Native950ProductionMenu menu = menu(p);
        if (menu != null) menu.openChoices(t.display(), rows);
    }

    static void openModify(Player p, int h) {
        Machine m = state(p).hotspots[h];
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        if (m.type.next() != null) rows.add(new Native950ProductionMenu.Choice("Upgrade to " + m.type.next().display() + " (" + costText(m.type.next()) + ")", () -> modify(p, h, true)));
        if (m.type.previous() != null) rows.add(new Native950ProductionMenu.Choice("Downgrade to " + m.type.previous().display() + " (" + costText(m.type.previous()) + ")", () -> modify(p, h, false)));
        if (rows.isEmpty()) { p.sendMessage("That machine has no other versions."); return; }
        Native950ProductionMenu menu = menu(p);
        if (menu != null) menu.openChoices("Modify " + m.type.display(), rows);
    }

    static void openRemove(Player p, int h) {
        Machine m = state(p).hotspots[h];
        List<Native950ProductionMenu.Choice> rows = new ArrayList<>();
        rows.add(new Native950ProductionMenu.Choice("Remove the " + m.type.display() + " (contents go to your bank)", () -> remove(p, h)));
        rows.add(new Native950ProductionMenu.Choice("Keep it", () -> { }));
        Native950ProductionMenu menu = menu(p);
        if (menu != null) menu.openChoices("Remove machine?", rows);
    }

    /** Acceptance/diagnostic view. */
    static Machine machine(Player p, int hotspot) { return state(p).hotspots[hotspot]; }
    public static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); p.getTemporaryAttributtes().remove(SENT); }
}
