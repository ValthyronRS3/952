package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Custom bank tabs (RS3 wiki "Bank", section Organising items / Tabs, fetched 27 Sep 2026): items are organised
 * into up to 14 tabs after the universal (All items) tab by dragging them onto the tab bar's "+" (Add tab) slot or
 * onto a tab; clicking a tab shows only it; "Delete tab" (or removing a tab's last item, placeholders included)
 * returns its items to the universal tab; tabs are reordered by dragging them; the universal tab's "Toggle tab
 * position" switches to a vertical tab bar and "Reset tab order" sorts the tabs by the order they were created;
 * "Customise tab" picks an icon; depositing switches to the item's tab unless automatic tab switching is off.
 *
 * <p>Model: the native bank keeps its single flat array ({@code bankTabs[0]}), which is exactly the client's
 * container 95 order - custom tabs 1..N first, then the main tab. Ordinary stacks/placeholders use item IDs;
 * modified rows use their persistent item UUIDs, so separate copies can occupy separate tabs. Tag {@link #TAG}
 * reads the original ID-only format and migrates it when the bank is first normalised. Tab
 * metadata (icon, creation order) and the bank-UI flags (vertical tab bar, automatic switching off) live in the
 * bankui tag {@link #META_TAG}; saves without it get sensible defaults (creation order = current order).
 *
 * <p>Client binding (decoded 950 scripts 9511/9587/8906/14372/5792/5799/5869/5870, BIG8 bankui review): the client
 * numbers tabs 1 (universal) and 2..15 (custom tab k = client tab k+1); tab-bar 517:169 child c IS client tab c,
 * so custom tab k is child k+1 and the Add tab child is count+2 (5792: the first custom tab id whose size is 0).
 * Varbits: 45141 viewed tab (1 = All), 45143+k-1 size of custom tab k, 45161.. positions (kept 0 = identity),
 * 45193+k-1 icon, 45207+k-1 name (client-local dropdown, not sent), 45192/45225 vertical tab bar, 45911 automatic
 * switching (0 = on, 1 = off, script 6521). Children of 517:225 are the icon choices of "Customise tab" (8907/8908:
 * the icon varbit value is the enum 15585 key whose value is enum 15584[child]); 517:227 is "Default".
 */
public final class Native950BankTabs {
    public static final int TAG = 50, VERSION = 2, MAX_TABS = 14, VIEW_VARBIT = 45141, SIZE_VARBIT = 45143;
    /** bankui: tab icons, creation order and bank-UI flags (BIG8 save-tag range 100-104). */
    public static final int META_TAG = 100, META_VERSION = 1;
    public static final int ICON_VARBIT = 45193, VERTICAL_VARBIT = 45192, VERTICAL_MIRROR_VARBIT = 45225, AUTO_SWITCH_VARBIT = 45911;
    public static final int POSITION_VARBIT = 45161, SAVED_POSITION_VARBIT = 45175;
    public static final int INTERFACE = 517, ITEMS = 201, GAPS = 217, BACKPACK = 15, ALL_TAB = 165, TAB_BAR = 169, TAB_ICONS = 170, TAB_GAPS = 171,
            SECTION_HEADERS = 205, SECTION_TITLES = 206, ICON_CHOICES = 225, ICON_DEFAULT = 227;
    public static final int ICON_CHOICE_ENUM = 15584, ICON_ENUM = 15585;
    /** BIG8P2 bankui: the preset editor's backpack (279) and worn (289) previews, drop targets for backpack items. */
    static final int PRESET_CARRIED = 279, PRESET_WORN = 289;
    private static final Object KEY = new Object();
    private Native950BankTabs() { }

    static final class State {
        final Map<Integer, Integer> tabOf = new HashMap<>();
        final Map<UUID, InstanceTab> instances = new LinkedHashMap<>();
        Map<Object, RowMemory> previousRows;
        int viewing; // 0 = All items, k = custom tab k
        Set<Object> known; // row keys present at the last normalize; null until first
        Map<Object, Long> amounts; // per-row totals at the last normalize (automatic tab switching)
        int[] sentSizes, sentIcons; int sentViewing = -1, sentVertical = -1, sentAuto = -1;
        boolean resetPositions = true;
        // bankui metadata (tag 100)
        final int[] icon = new int[MAX_TABS + 1], created = new int[MAX_TABS + 1];
        int nextCreated = MAX_TABS + 1;
        boolean vertical, autoSwitchOff;
        int customising; // transient: custom tab whose Customise panel is open
    }
    static final class InstanceTab {
        final int id; int tab;
        InstanceTab(int id,int tab){this.id=id;this.tab=tab;}
    }
    private static final class RowMemory {
        final int id, amount, tab;
        RowMemory(Item item,int tab){id=item.getId();amount=item.getAmount();this.tab=tab;}
    }
    static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s = restore(Native950FeatureState.stored(p).get(TAG));
        restoreMeta(s, Native950FeatureState.stored(p).get(META_TAG));
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    static State restore(byte[] raw) {
        State s = new State();
        for (int k = 1; k <= MAX_TABS; k++) s.created[k] = k;
        if (raw == null || raw.length < 4 || raw[0] < 1 || raw[0] > VERSION) return s;
        ByteBuffer b = ByteBuffer.wrap(raw);
        b.get(); s.viewing = b.get() & 0xff; int n = b.getShort() & 0xffff;
        if(raw[0]==1){
            if (raw.length != 4 + n * 4 || s.viewing > MAX_TABS) { s.viewing = 0; return s; }
            for (int i = 0; i < n; i++) { int id = b.getShort() & 0xffff | (b.get() & 0xff) << 16; int tab = b.get() & 0xff; if (tab >= 1 && tab <= MAX_TABS) s.tabOf.put(id, tab); }
            return s;
        }
        if(raw.length<6||n>Bank.MAX_BANK_SIZE||s.viewing>MAX_TABS){s.viewing=0;return s;}
        int instances=b.getShort()&0xffff;
        if(instances>Bank.MAX_BANK_SIZE||raw.length!=6+n*4+instances*20){s.viewing=0;return s;}
        for(int i=0;i<n;i++){
            int id=b.getShort()&0xffff|(b.get()&0xff)<<16,tab=b.get()&0xff;
            if(tab<1||tab>MAX_TABS||s.tabOf.put(id,tab)!=null)return restore(null);
        }
        for(int i=0;i<instances;i++){
            int id=b.getShort()&0xffff|(b.get()&0xff)<<16,tab=b.get()&0xff;
            UUID key=new UUID(b.getLong(),b.getLong());
            if(tab>MAX_TABS||s.instances.put(key,new InstanceTab(id,tab))!=null)return restore(null);
        }
        return s;
    }
    /** Tag 100: version, flags (bit0 vertical, bit1 automatic switching off), next creation number, 14 x (icon, created). */
    static void restoreMeta(State s, byte[] raw) {
        if (raw == null || raw.length != 2 + 4 + MAX_TABS * 6 || raw[0] != META_VERSION) return;
        ByteBuffer b = ByteBuffer.wrap(raw);
        b.get(); int flags = b.get() & 0xff; int next = b.getInt();
        int[] icon = new int[MAX_TABS + 1], created = new int[MAX_TABS + 1];
        for (int k = 1; k <= MAX_TABS; k++) { icon[k] = b.getShort() & 0xffff; created[k] = b.getInt(); if (created[k] < 0) return; }
        if (next < 0) return;
        s.vertical = (flags & 1) != 0; s.autoSwitchOff = (flags & 2) != 0; s.nextCreated = Math.max(next, MAX_TABS + 1);
        for (int k = 1; k <= MAX_TABS; k++) { s.icon[k] = icon[k]; s.created[k] = created[k]; }
    }
    static byte[] encode(State s) {
        if (s.tabOf.isEmpty() && s.instances.isEmpty() && s.viewing == 0) return null;
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(bytes);
        try {
            out.writeByte(VERSION); out.writeByte(s.viewing); out.writeShort(s.tabOf.size());out.writeShort(s.instances.size());
            for (Map.Entry<Integer, Integer> e : new java.util.TreeMap<>(s.tabOf).entrySet()) {
                out.writeShort(e.getKey() & 0xffff); out.writeByte(e.getKey() >>> 16 & 0xff); out.writeByte(e.getValue());
            }
            for(Map.Entry<UUID,InstanceTab> entry:new java.util.TreeMap<>(s.instances).entrySet()){
                InstanceTab value=entry.getValue();out.writeShort(value.id&0xffff);out.writeByte(value.id>>>16&0xff);out.writeByte(value.tab);
                out.writeLong(entry.getKey().getMostSignificantBits());out.writeLong(entry.getKey().getLeastSignificantBits());
            }
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return bytes.toByteArray();
    }
    static byte[] encodeMeta(State s) {
        boolean defaults = !s.vertical && !s.autoSwitchOff;
        for (int k = 1; k <= MAX_TABS; k++) if (s.icon[k] != 0 || s.created[k] != 0 && s.created[k] != k) defaults = false;
        if (defaults) return null;
        ByteBuffer b = ByteBuffer.allocate(2 + 4 + MAX_TABS * 6);
        b.put((byte) META_VERSION).put((byte) ((s.vertical ? 1 : 0) | (s.autoSwitchOff ? 2 : 0))).putInt(s.nextCreated);
        for (int k = 1; k <= MAX_TABS; k++) b.putShort((short) s.icon[k]).putInt(s.created[k]);
        return b.array();
    }
    private static void save(Player p, State s) {
        Native950FeatureState.put(p, TAG, encode(s));
        Native950FeatureState.put(p, META_TAG, encodeMeta(s));
    }

    public static int tabOf(Player p, int itemId) { Integer t = state(p).tabOf.get(itemId); return t == null ? 0 : t; }
    public static int tabOf(Player p, Item item) { return tabOf(state(p),item); }
    private static Object rowKey(Item item){UUID uuid=Native950ItemState.capture(item).instanceId();return uuid==null?Integer.valueOf(item.getId()):uuid;}
    static boolean sameRow(Item a,Item b){return a!=null&&b!=null&&rowKey(a).equals(rowKey(b));}
    private static int tabOf(State s,Item item){
        Object key=rowKey(item);InstanceTab instance=key instanceof UUID?s.instances.get(key):null;
        if(instance!=null)return instance.tab;
        Integer tab=s.tabOf.get(item.getId());return tab==null?0:tab;
    }
    /** Records an explicit row placement, including the main tab, before automatic deposit placement runs. */
    static void assign(Player p,Item item,int tab){State s=state(p);assign(s,item,tab);if(s.known!=null)s.known.add(rowKey(item));}
    private static boolean assign(State s,Item item,int tab){
        Object key=rowKey(item);
        if(key instanceof UUID){InstanceTab old=s.instances.put((UUID)key,new InstanceTab(item.getId(),tab));return old==null||old.tab!=tab||old.id!=item.getId();}
        Integer old=tab==0?s.tabOf.remove(item.getId()):s.tabOf.put(item.getId(),tab);return old==null?tab!=0:old!=tab;
    }
    public static int viewing(Player p) { return state(p).viewing; }
    public static int icon(Player p, int tab) { return tab < 1 || tab > MAX_TABS ? 0 : state(p).icon[tab]; }
    public static boolean vertical(Player p) { return state(p).vertical; }
    public static boolean autoSwitch(Player p) { return !state(p).autoSwitchOff; }
    /** Number of non-empty custom tabs (after {@link #normalize}). */
    public static int tabs(Player p) { int[] sizes = sizes(p); int n = 0; for (int k = 1; k <= MAX_TABS; k++) if (sizes[k] > 0) n++; return n; }
    public static int[] sizes(Player p) {
        int[] sizes = new int[MAX_TABS + 1];
        for (Item i : p.getBank().bankTabs[0]) if (i != null) sizes[tabOf(p, i)]++;
        return sizes;
    }
    /** Client tab-bar child for custom tab k, and back. */
    public static int childOf(int tab) { return tab + 1; }
    public static int tabAt(int child) { return child - 1; }

    /**
     * Re-sort the flat bank into client order (tabs 1..N, then main), close gaps between tab numbers (moving each
     * tab's icon and creation order with it), assign new deposits to the viewed tab, switch the view to the tab of
     * a deposited item when automatic switching is on, and drop memberships of items no longer banked.
     */
    public static void normalize(Player p) {
        Bank bank = p.getBank();
        if (bank == null || bank.bankTabs == null || bank.bankTabs.length != 1) return;
        State s = state(p);
        Item[] items = bank.bankTabs[0];
        Map<Object, Long> amounts = new LinkedHashMap<>();
        Set<Integer> ordinary=new HashSet<>();Set<UUID> modified=new HashSet<>();
        for (Item i : items) if (i != null) {
            Object key=rowKey(i);amounts.merge(key,(long)Math.max(0,i.getAmount()),Long::sum);
            if(key instanceof UUID)modified.add((UUID)key);else ordinary.add(i.getId());
        }
        Set<Object> present = amounts.keySet();
        boolean changed = false;
        // A depleted modified item becomes an ordinary zero placeholder. Follow the removed UUID's tab,
        // not another same-ID instance that is still banked. Pool loads choose the first depleted row.
        if(s.previousRows!=null)for(Item item:items)if(item!=null&&item.getAmount()==0&&!s.previousRows.containsKey(item.getId())){
            for(Map.Entry<Object,RowMemory> previous:s.previousRows.entrySet()){
                RowMemory row=previous.getValue();
                if(previous.getKey() instanceof UUID&&row.id==item.getId()&&!present.contains(previous.getKey())){
                    changed|=assign(s,item,row.tab);break;
                }
            }
        }
        // Freeze every UUID's membership before changing an ID mapping. On first open, this migrates v1
        // memberships; afterwards only a consumed placeholder transfers its tab to a newly deposited UUID.
        Set<Integer> consumedPlaceholders=new HashSet<>();Set<Object> refilledRows=new HashSet<>();
        for(Item item:items)if(item!=null){
            Object key=rowKey(item);
            if(key instanceof UUID&&!s.instances.containsKey(key)){
                int tab=s.previousRows==null?tabOf(s,item):s.known!=null&&!s.known.contains(key)?s.viewing:0;
                RowMemory empty=s.previousRows==null?null:s.previousRows.get(item.getId());
                if(empty!=null&&empty.amount==0&&!present.contains(item.getId())&&consumedPlaceholders.add(item.getId())){
                    tab=empty.tab;refilledRows.add(key);
                }
                changed|=assign(s,item,tab);
            }else if(key instanceof UUID&&s.instances.get(key).id!=item.getId()){
                changed|=assign(s,item,s.instances.get(key).tab);
            }else if(key instanceof Integer&&s.known!=null&&!s.known.contains(key)&&!s.tabOf.containsKey(item.getId())&&s.viewing>0){
                // A placeholder deliberately assigned to All above must not inherit the selected tab.
                boolean replacement=false;
                if(item.getAmount()==0&&s.previousRows!=null)for(Map.Entry<Object,RowMemory> previous:s.previousRows.entrySet())
                    if(previous.getKey() instanceof UUID&&previous.getValue().id==item.getId()&&!present.contains(previous.getKey())){replacement=true;break;}
                if(!replacement)changed|=assign(s,item,s.viewing);
            }
        }
        // Automatic tab switching (wiki: "Depositing an item will automatically cause the bank to switch to the
        // tab that it is stored in"): an existing stack that grew while another custom tab is viewed.
        if (!s.autoSwitchOff && s.amounts != null && s.viewing > 0)
            for (Map.Entry<Object, Long> e : amounts.entrySet()) {
                Long before = s.amounts.get(e.getKey());
                if(before==null&&refilledRows.contains(e.getKey()))before=0L;
                if (before == null || e.getValue() <= before) continue;
                InstanceTab instance=e.getKey() instanceof UUID?s.instances.get(e.getKey()):null;
                Integer tab=e.getKey() instanceof Integer?s.tabOf.get(e.getKey()):null;
                int target=instance!=null?instance.tab:tab==null?0:tab;
                if (target != s.viewing) { s.viewing = target; changed = true; break; }
            }
        s.known = new HashSet<>(present);
        s.amounts = amounts;
        changed |= s.tabOf.keySet().retainAll(ordinary);
        changed |= s.instances.keySet().retainAll(modified);
        // Close gaps: renumber the used tabs 1..N in order.
        int[] used = new int[MAX_TABS + 1];
        for (Item item:items) if(item!=null) used[tabOf(s,item)]++;
        int[] remap = new int[MAX_TABS + 1]; int next = 0;
        for (int t = 1; t <= MAX_TABS; t++) if (used[t] > 0) remap[t] = ++next;
        changed |= apply(s, remap);
        // Stable sort by tab rank (custom tabs first, main last).
        List<Item> sorted = new ArrayList<>(items.length);
        for (int rank = 1; rank <= MAX_TABS + 1; rank++)
            for (Item i : items) if (i != null && (rank == MAX_TABS + 1 ? tabOf(s,i) == 0 : tabOf(s,i) == rank)) sorted.add(i);
        Item[] out = sorted.toArray(new Item[0]);
        boolean reordered = out.length != items.length;
        for (int i = 0; !reordered && i < items.length; i++) if (out[i] != items[i]) { reordered = true; break; }
        if (reordered) bank.bankTabs = new Item[][]{out};
        s.previousRows=new LinkedHashMap<>();
        for(Item item:out)if(item!=null)s.previousRows.put(rowKey(item),new RowMemory(item,tabOf(s,item)));
        if (changed) save(p, s);
    }
    /** Renumber tabs by {@code remap[old] = new} (0 = gone), carrying icon/creation metadata and the view. */
    private static boolean apply(State s, int[] remap) {
        boolean changed = false;
        for (Map.Entry<Integer, Integer> e : s.tabOf.entrySet()) if (remap[e.getValue()] != e.getValue()) { e.setValue(remap[e.getValue()]); changed = true; }
        for(InstanceTab instance:s.instances.values())if(remap[instance.tab]!=instance.tab){instance.tab=remap[instance.tab];changed=true;}
        int[] icon = new int[MAX_TABS + 1], created = new int[MAX_TABS + 1];
        for (int t = 1; t <= MAX_TABS; t++) if (remap[t] > 0) { icon[remap[t]] = s.icon[t]; created[remap[t]] = s.created[t]; }
        // A slot with no tab keeps creation number 0 until a tab is next created there.
        if (!java.util.Arrays.equals(icon, s.icon) || !java.util.Arrays.equals(created, s.created)) changed = true;
        System.arraycopy(icon, 0, s.icon, 0, icon.length); System.arraycopy(created, 0, s.created, 0, created.length);
        if (s.viewing > 0 && (s.viewing > MAX_TABS || remap[s.viewing] == 0)) { s.viewing = 0; changed = true; }
        else if (s.viewing > 0 && remap[s.viewing] != s.viewing) { s.viewing = remap[s.viewing]; changed = true; }
        if (s.customising > 0) s.customising = s.customising > MAX_TABS ? 0 : remap[s.customising];
        return changed;
    }
    private static void created(State s, int tab) { if (tab >= 1 && tab <= MAX_TABS && s.created[tab] == 0) { s.created[tab] = s.nextCreated++; s.icon[tab] = 0; } }

    /** Varbits for the client: changed tab sizes, icons, flags and the viewed tab. */
    public static List<Native950Packets.Packet> varbits(Player p) {
        State s = state(p);
        int[] sizes = sizes(p);
        List<Native950Packets.Packet> out = new ArrayList<>();
        // 6789/6790 optimistically reorder the client position map, whereas this model
        // reorders the actual container and tab metadata. Restore identity before the
        // size/icon refresh; 14375 also copies the saved map back over the working map.
        if (s.resetPositions) {
            for (int k = 0; k < MAX_TABS; k++) {
                out.add(Native950Packets.varbitLarge(SAVED_POSITION_VARBIT + k, 0));
                out.add(Native950Packets.varbitLarge(POSITION_VARBIT + k, 0));
            }
            s.resetPositions = false;
        }
        for (int k = 1; k <= MAX_TABS; k++)
            if (s.sentSizes == null || s.sentSizes[k] != sizes[k]) out.add(Native950Packets.varbitLarge(SIZE_VARBIT + k - 1, sizes[k]));
        s.sentSizes = sizes;
        for (int k = 1; k <= MAX_TABS; k++)
            if (s.sentIcons == null || s.sentIcons[k] != s.icon[k]) out.add(Native950Packets.varbitLarge(ICON_VARBIT + k - 1, s.icon[k]));
        s.sentIcons = s.icon.clone();
        int vertical = s.vertical ? 1 : 0, auto = s.autoSwitchOff ? 1 : 0;
        if (s.sentVertical != vertical) { out.add(Native950Packets.varbitLarge(VERTICAL_VARBIT, vertical)); out.add(Native950Packets.varbitLarge(VERTICAL_MIRROR_VARBIT, vertical)); s.sentVertical = vertical; }
        if (s.sentAuto != auto) { out.add(Native950Packets.varbitLarge(AUTO_SWITCH_VARBIT, auto)); s.sentAuto = auto; }
        if (s.sentViewing != s.viewing) { out.add(Native950Packets.varbitLarge(VIEW_VARBIT, s.viewing + 1)); s.sentViewing = s.viewing; }
        return out;
    }
    /** A reconnect or reopen must resend everything. */
    public static void forgetSent(Player p) { State s = state(p); s.sentSizes = null; s.sentIcons = null; s.sentViewing = -1; s.sentVertical = -1; s.sentAuto = -1; s.amounts = null; s.resetPositions = true; }

    /** Client drag scripts change tab sizes/view/order before the server accepts the packet. */
    public static void invalidatePrediction(Player p) {
        State s = state(p);
        s.resetPositions = true;
        s.sentSizes = s.sentIcons = null;
        s.sentViewing = -1;
    }

    /**
     * Bank items: ops 1-10 (8 Withdraw-Placeholder / Remove-Placeholder, 9 Wear) + drag source + drop target;
     * the insertion gaps 517:217 are drop targets; the backpack column is a drag source; the tab bar ops 1-3,
     * drag (reorder) and drop; the universal tab ops 1-3 and drop; the icon choices op 1.
     */
    public static List<Native950Packets.Packet> openEvents() {
        List<Native950Packets.Packet> out = new ArrayList<>();
        out.add(Native950Packets.interfaceEvents(INTERFACE, ITEMS, 0, Bank.MAX_BANK_SIZE - 1, 0x7fe
                | Native950ActionBarEvents.DRAG_SOURCE | Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, GAPS, 0, Bank.MAX_BANK_SIZE, Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, BACKPACK, 0, 27, 0x7fe | Native950ActionBarEvents.DRAG_SOURCE
                | Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, TAB_BAR, 0, MAX_TABS + 2, 2 | 4 | 8
                | Native950ActionBarEvents.DROP_TARGET));
        // 9587 puts the drag hook on icon 170, but 3714/3969/6788 accept only
        // header 169 as a drop. Making the icon a drop target shadows that header
        // and skips the client's item prediction. The two masks have distinct roles.
        out.add(Native950Packets.interfaceEvents(INTERFACE, TAB_ICONS, 0, MAX_TABS + 2, Native950ActionBarEvents.DRAG_SOURCE));
        out.add(Native950Packets.interfaceEvents(INTERFACE, TAB_GAPS, 0, MAX_TABS + 2, Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, SECTION_HEADERS, 0, MAX_TABS + 1, Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, SECTION_TITLES, 0, MAX_TABS + 1, Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, ALL_TAB, -1, -1, 2 | 4 | 8 | Native950ActionBarEvents.DROP_TARGET));
        out.add(Native950Packets.interfaceEvents(INTERFACE, ICON_CHOICES, 0, 255, 2));
        out.add(Native950Packets.interfaceEvents(INTERFACE, ICON_DEFAULT, -1, -1, 2));
        return out;
    }
    public static boolean handlesButton(Native950Actions.InterfaceAction a) {
        return a.interfaceId() == INTERFACE && (a.componentId() == ALL_TAB || a.componentId() == TAB_BAR
                || a.componentId() == ICON_CHOICES || a.componentId() == ICON_DEFAULT);
    }
    /** Tab bar, universal tab and Customise-tab clicks. Returns the message to show, or null. */
    public static String button(Player p, Native950Actions.InterfaceAction a) {
        State s = state(p);
        if (a.componentId() == ALL_TAB) {
            switch (a.option()) {
                case 1: s.viewing = 0; save(p, s); return null;
                case 2: s.vertical = !s.vertical; save(p, s); return null; // client 13352 flips 45192 locally too
                case 3: return resetOrder(p, s);
                default: return null;
            }
        }
        if (a.componentId() == ICON_CHOICES || a.componentId() == ICON_DEFAULT) {
            int tab = s.customising;
            if (tab < 1 || tab > tabs(p)) return null;
            int value = a.componentId() == ICON_DEFAULT ? 0 : iconValue(a.slot());
            if (value < 0) return null;
            s.icon[tab] = value; save(p, s); return null;
        }
        int count = tabs(p), tab = tabAt(a.slot());
        if (tab < 1 || tab > MAX_TABS) return null;
        if (tab > count) return a.option() == 1 ? "Drag an item onto the + tab to create a new bank tab." : null;
        switch (a.option()) {
            case 1: s.viewing = tab; save(p, s); return null;
            case 2: {
                for (Map.Entry<Integer, Integer> e : new ArrayList<>(s.tabOf.entrySet())) if (e.getValue() == tab) s.tabOf.remove(e.getKey());
                for(InstanceTab instance:s.instances.values())if(instance.tab==tab)instance.tab=0;
                if (s.viewing == tab) s.viewing = 0;
                save(p, s); normalize(p);
                return "The tab's items have been moved to your main tab.";
            }
            case 3: s.customising = tab; return null; // client 8907 opens the icon panel 517:218 locally
            default: return null;
        }
    }
    /** Script 8908: the icon varbit holds the enum-15585 key whose value is enum 15584[choice]; -1 if unknown. */
    static int iconValue(int choice) {
        try {
            com.rs.cache.loaders.ClientScriptMap choices = com.rs.cache.loaders.ClientScriptMap.getMap(ICON_CHOICE_ENUM),
                    icons = com.rs.cache.loaders.ClientScriptMap.getMap(ICON_ENUM);
            if (choices == null || icons == null || choice < 0) return -1;
            Object sprite = choices.getValue(choice);
            if (!(sprite instanceof Integer)) return -1;
            long key = icons.getKeyForValue(sprite);
            return key < 1 || key > 0xffff ? -1 : (int) key;
        } catch (RuntimeException unavailable) { return -1; }
    }
    private static String resetOrder(Player p, State s) {
        int count = tabs(p);
        Integer[] order = new Integer[count];
        for (int i = 0; i < count; i++) order[i] = i + 1;
        java.util.Arrays.sort(order, (a, b) -> Integer.compare(s.created[a], s.created[b]));
        int[] remap = new int[MAX_TABS + 1];
        for (int i = 0; i < count; i++) remap[order[i]] = i + 1;
        for (int t = count + 1; t <= MAX_TABS; t++) remap[t] = t;
        apply(s, remap); save(p, s); normalize(p);
        return null;
    }

    public static boolean handlesDrag(Native950Actions.DragAction d) {
        if (d.sourceInterfaceId() != INTERFACE || d.targetInterfaceId() != INTERFACE) return false;
        int from = d.sourceComponentId(), to = d.targetComponentId();
        if (from == ITEMS) return to == ITEMS || to == GAPS || isTabDropTarget(to)
                || to == BACKPACK || to == Native950BankExtras.BOB_GRID || to == Native950BankExtras.WORN_VIEW
                || to == Native950BankExtras.DEST_WORN;
        if (from == TAB_BAR || from == TAB_ICONS) return to == TAB_BAR || to == TAB_GAPS || to == ALL_TAB;
        if (from == BACKPACK) return to == ITEMS || to == GAPS || isTabDropTarget(to)
                || to == BACKPACK || to == PRESET_CARRIED || to == PRESET_WORN;
        return false;
    }
    /**
     * A bank item dragged onto the All items tab (main tab), a custom tab or the Add tab slot (new tab), onto
     * another bank item (swap) or into a gap between items (insert); a tab dragged onto another tab (reorder); a
     * backpack item dragged into the bank (deposit at that spot) or onto another backpack slot (swap). Validates
     * the claimed source (and target) item before moving anything.
     */
    public static String drag(Player p, Native950Actions.DragAction d) {
        if (d.sourceComponentId() == ITEMS && (d.targetComponentId() == BACKPACK
                || d.targetComponentId() == Native950BankExtras.BOB_GRID || d.targetComponentId() == Native950BankExtras.WORN_VIEW
                || d.targetComponentId() == Native950BankExtras.DEST_WORN)) return Native950BankDrag.drag(p, d);
        if (d.sourceComponentId() == TAB_BAR || d.sourceComponentId() == TAB_ICONS) return reorder(p, d);
        if (d.sourceComponentId() == BACKPACK && (d.targetComponentId() == PRESET_CARRIED || d.targetComponentId() == PRESET_WORN))
            return Native950BankPresets.slotFromBackpack(p, d.sourceSlot(), d.sourceItemId(), d.targetComponentId() == PRESET_WORN, d.targetSlot()); // BIG8P2 bankui
        if (d.sourceComponentId() == BACKPACK) return Native950BankExtras.backpackDrag(p, d);
        Item[] items = p.getBank().bankTabs[0];
        int from = d.sourceSlot();
        if (from < 0 || from >= items.length || items[from] == null)
            return "The item in that slot has changed.";
        State s = state(p);
        int id = items[from].getId();
        if (isTabDropTarget(d.targetComponentId())) {
            int tab = dropTab(p, d.targetComponentId(), d.targetSlot());
            if (tab < 0) return "You cannot place an item there.";
            if (!insertClaim(items, from, tabEnd(p, tab), d.sourceItemId())) return "The item in that slot has changed.";
            return placeInTab(p, from, tab);
        }
        if (d.targetComponentId() == GAPS) {
            int at = d.targetSlot();
            if (!insertClaim(items, from, at, d.sourceItemId())) return "The item in that slot has changed.";
            return insert(p, s, from, at, insertionTab(p, at));
        }
        int to = d.targetSlot();
        if (to < 0 || to >= items.length || items[to] == null || to == from) return null;
        // 8917 -> 3714 -> 14366 swaps the client actors before the native sender reads them.
        // Only the predicted pair is accepted; a repeated packet must not undo the committed swap.
        if (items[to].getId() != d.sourceItemId() || items[from].getId() != d.targetItemId())
            return "The item in that slot has changed.";
        int fromTab = tabOf(p, items[from]), toTab = tabOf(p, items[to]);
        Item[] swapped = items.clone(); Item held = swapped[from]; swapped[from] = swapped[to]; swapped[to] = held;
        p.getBank().bankTabs = new Item[][]{swapped};
        assign(s,items[from],toTab);assign(s,items[to],fromTab);
        save(p, s); normalize(p);
        return null;
    }
    /** Predicted source actor after 5780 -> 14364 has rotated the client rows for an insertion. */
    private static boolean insertClaim(Item[] items, int from, int at, int claimed) {
        if (at < 0 || at > items.length) return false;
        int actor = at < from ? from - 1 : at > from + 1 ? from + 1 : from;
        return actor >= 0 && actor < items.length && items[actor] != null && items[actor].getId() == claimed;
    }
    /** Resolve only actual existing tabs or the single visible Add tab child. */
    static boolean isTabDropTarget(int component) {
        return component == ALL_TAB || component == TAB_BAR || component == SECTION_HEADERS || component == SECTION_TITLES;
    }
    static int dropTab(Player p, int component, int child) {
        if (component == ALL_TAB) return 0;
        int tab = tabAt(child), count = tabs(p);
        if (component == SECTION_HEADERS || component == SECTION_TITLES)
            return tab >= 0 && tab <= count ? tab : -1;
        if (component != TAB_BAR) return -1;
        return tab >= 1 && tab <= MAX_TABS && tab <= count + 1 ? tab : -1;
    }
    private static int tabEnd(Player p, int tab) {
        Item[] items = p.getBank().bankTabs[0];
        if (tab == 0) return items.length;
        int end = 0;
        for (int k = 0; k < items.length; k++) if (items[k] != null) {
            int current = tabOf(p, items[k]);
            if (current > 0 && current <= tab) end = k + 1;
        }
        return end;
    }
    /** Drop onto a tab header appends to that tab, including a move within the same tab (client 5785). */
    static String placeInTab(Player p, int row, int tab) {
        Item[] items = p.getBank().bankTabs[0];
        if (row < 0 || row >= items.length || items[row] == null || tab < 0 || tab > MAX_TABS || tab > tabs(p) + 1)
            return "You cannot place an item there.";
        State s = state(p);
        if (tab > tabs(p)) created(s, tab);
        return insert(p, s, row, tabEnd(p, tab), tab);
    }
    /** The final gap of a viewed tab still belongs to that tab, even when another follows in container 95. */
    static int insertionTab(Player p, int at) {
        Item[] items = p.getBank().bankTabs[0];
        if (at < 0 || at > items.length) return -1;
        int viewed = viewing(p);
        if (viewed > 0) {
            int start = -1, end = -1;
            for (int i = 0; i < items.length; i++) if (items[i] != null && tabOf(p, items[i]) == viewed) {
                if (start < 0) start = i;
                end = i + 1;
            }
            if (start >= 0 && at >= start && at <= end) return viewed;
        }
        for (int i = at; i < items.length; i++) if (items[i] != null) return tabOf(p, items[i]);
        for (int i = Math.min(at, items.length) - 1; i >= 0; i--) if (items[i] != null) return tabOf(p, items[i]);
        return 0;
    }
    /** Insert before row {@code at}, transferring tab membership even at an adjacent tab boundary. */
    private static String insert(Player p, State s, int from, int at, int tab) {
        Item[] items = p.getBank().bankTabs[0];
        if (from < 0 || from >= items.length || items[from] == null || at < 0 || at > items.length || tab < 0 || tab > MAX_TABS) return null;
        Item moving = items[from];
        if (at != from && at != from + 1) {
            List<Item> list = new ArrayList<>(java.util.Arrays.asList(items));
            list.remove(from);
            list.add(at > from ? at - 1 : at, moving);
            p.getBank().bankTabs = new Item[][]{list.toArray(new Item[0])};
        }
        assign(s,moving,tab);
        // A just-deposited row explicitly placed in All must not be inferred as a new deposit into the view.
        if (s.known != null) s.known.add(rowKey(moving));
        save(p, s); normalize(p);
        return null;
    }
    /** Place a freshly deposited bank row (the last slot) before {@code at}, adopting that position's tab. */
    static void place(Player p, int row, int at) {
        Item[] items = p.getBank().bankTabs[0];
        if (row < 0 || row >= items.length) return;
        place(p, row, at, insertionTab(p, at));
    }
    static void place(Player p, int row, int at, int tab) { insert(p, state(p), row, at, tab); }
    /** Wiki: "The player may reorder the tabs around by dragging them in the same way they would move items." */
    private static String reorder(Player p, Native950Actions.DragAction d) {
        State s = state(p);
        invalidatePrediction(p);
        int count = tabs(p), from = tabAt(d.sourceSlot());
        int to = d.targetComponentId() == ALL_TAB ? 1 : tabAt(d.targetSlot());
        boolean insert = d.targetComponentId() == TAB_GAPS || d.targetComponentId() == ALL_TAB;
        if (from < 1 || from > count || to < 1 || to > count + (insert ? 1 : 0)) return null;
        List<Integer> order = new ArrayList<>();
        for (int t = 1; t <= count; t++) order.add(t);
        // 6788 dispatches headers to 6789 (swap) and separators/All to 6790
        // (insert before the gap). A forward insertion consumes the old position.
        if (insert) {
            order.remove(Integer.valueOf(from));
            if (to > from) to--;
            order.add(to - 1, from);
        } else java.util.Collections.swap(order, from - 1, to - 1);
        int[] remap = new int[MAX_TABS + 1];
        for (int i = 0; i < order.size(); i++) remap[order.get(i)] = i + 1;
        for (int t = count + 1; t <= MAX_TABS; t++) remap[t] = t;
        apply(s, remap); save(p, s); normalize(p);
        return null;
    }
    /** Automatic tab switching toggle (517:51, client 6298 flips 45911 locally). */
    public static void toggleAutoSwitch(Player p) { State s = state(p); s.autoSwitchOff = !s.autoSwitchOff; save(p, s); }
}
