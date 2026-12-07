package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import java.io.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/** Medium Treasure Trails. Several published steps of each wiki type, chosen with the published
 * 19/20/20/20/20 type weights, on a trail of 4 to 6 steps. The easy trail is a separate feature
 * field, so both tiers can be active. Challenge scrolls, anagram questions, puzzle boxes, the
 * totem length reduction, unpublished luck multipliers and the skilling tier table are not part
 * of this trail. Uri is not spawned: the emote named for the place completes that step. */
public final class Native950MediumClues {
    public static final int FEATURE_TAG=327, SEALED=42007, CASKET=42002, BOX=19065;
    static final int NPC_STEP=0, DIG=1, EMOTE=2;
    static final int ANAGRAM=0, COORD=1, CRYPTIC=2, EMOTE_TYPE=3, MAP=4;
    static final int[] TYPE_WEIGHT={19, 20, 20, 20, 20};
    static final int[] NONE={};
    static final int[] DUELLING={2552, 2554, 2556, 2558, 2560, 2562, 2564, 2566};
    static final int[] DROPS={125, 20, 2256, 9, 3228, 3229, 3230, 3231, 3232, 3233, 3241, 5919, 5920, 9234};
    static final class Step {
        final int item, kind, type, target, x, y, plane, reach, emote;
        final int[] gear, any, reading; final String text;
        Step(int item, int kind, int type, int target, int x, int y, int plane, int reach, int emote, int[] gear, int[] any, int[] reading, String text) {
            this.item=item; this.kind=kind; this.type=type; this.target=target; this.x=x; this.y=y; this.plane=plane;
            this.reach=reach; this.emote=emote; this.gear=gear==null?NONE:gear; this.any=any==null?NONE:any; this.reading=reading; this.text=text;
        }
        WorldTile tile() { return new WorldTile(x, y, plane); }
    }
    /** The first five steps stay in this order so a trail saved before the extra steps still points at the same clue. */
    static final Step[] STEPS={
        npc(ANAGRAM, 2831, 550, 3232, 3423, 0, "This anagram reveals who to speak to next: EL OW."),
        coordinate(0, 20, true, 23, 15, false),
        npc(CRYPTIC, 2835, 783, 3221, 3435, 0, "My name is like a tree, yet it is spelt with a 'g', come see the fur which is right near me."),
        emote(3106, 3421, 0, 2, 14, new int[]{1349, 45465, 45485}, null, "Twirl on the bridge by Gunnarsgrunn. Salute before you talk to me. Equip an iron hatchet, a steel kiteshield and a mithril full helm."),
        dig(MAP, 2827, 3087, 3230, 0, 1, "The map marks a spot south of Draynor Village bank, by the fishing spot and slightly north of the small obelisk."),
        npc(ANAGRAM, 2831, 379, 2938, 3154, 0, "This anagram reveals who to speak to next: HALT US."),
        npc(ANAGRAM, 2831, 171, 2410, 9819, 0, "This anagram reveals who to speak to next: BAIL TRIMS."),
        coordinate(0, 50, false, 24, 16, false),
        coordinate(2, 50, false, 21, 46, false),
        coordinate(5, 43, false, 23, 5, false),
        coordinate(7, 33, false, 15, 0, false),
        coordinate(7, 22, false, 14, 15, false),
        coordinate(9, 48, false, 17, 39, false),
        coordinate(2, 50, false, 6, 20, false),
        coordinate(7, 41, false, 6, 0, false),
        coordinate(3, 3, true, 5, 3, false),
        coordinate(0, 31, true, 17, 43, false),
        coordinate(17, 50, false, 8, 30, false),
        dig(CRYPTIC, 2835, 2656, 3161, 0, 2, "After trawling for bars, go to the nearest place to smith them and dig by the door. Dig with a spade."),
        dig(CRYPTIC, 2835, 3175, 2915, 0, 2, "Brush off the sand and dig in the quarry. There is a wheely handy barrow to the east. Don't worry, permission has been granite to dig there. Dig with a spade."),
        dig(CRYPTIC, 2835, 3644, 3494, 0, 2, "By the town of the dead, walk south down a rickety bridge, then dig near the spotted fungus. Dig with a spade."),
        dig(CRYPTIC, 2835, 3359, 2971, 0, 2, "Dig here if you are not feeling too well after travelling through the desert. Ali heartily recommends it. Dig with a spade."),
        dig(CRYPTIC, 2835, 3000, 3110, 0, 2, "Don't skip here, it's too muddy. You'll feel like a star if you dig here, though. Dig with a spade."),
        dig(CRYPTIC, 2835, 3356, 3507, 0, 2, "The treasure is buried in a small building full of bones. Here is a hint: it's not near a graveyard. Dig with a spade."),
        dig(CRYPTIC, 2835, 2993, 3178, 0, 2, "While a sea view is nice, it seems this church has not seen visitors in a while. Dig outside the westmost wall by the broken fence for a reward. Dig with a spade."),
        emote(2610, 3092, 0, 5, 10, new int[]{9177, 45513, 6324}, null, "Jump for joy in Yanille bank. Dance a jig before you talk to me. Equip an iron crossbow, an adamant med helm and snakeskin chaps."),
        emote(2440, 3092, 0, 5, 11, new int[]{1698, 45474, 1175}, null, "Yawn in the Castle Wars lobby. Shrug before you talk to me. Equip a ruby amulet, a mithril scimitar and an iron square shield."),
        emote(2439, 3161, 0, 6, 4, new int[]{45490, 1099, 1698}, null, "Think under the lens in the Observatory. Twirl before you talk to me. Equip a mithril chainbody, green dragonhide chaps and a ruby amulet."),
        emote(3492, 3488, 0, 4, 12, new int[]{4551, 45487, 1309}, null, "Dance in the centre of Canifis. Bow or curtsy before you talk to me. Equip a spiny helmet, mithril platelegs and an iron two-handed sword."),
        emote(3370, 3425, 0, 4, 8, new int[]{3339, 6328, 1267}, null, "Beckon at the Varrock Dig Site, near the eastern winch. Bow or curtsy before you talk to me. Equip a pointed red and black snelm, snakeskin boots and an iron pickaxe."),
        emote(2823, 3443, 0, 3, 16, new int[]{3329, 1131, 2961}, null, "Cry in the Catherby archery shop. Bow or curtsy before you talk to me. Equip a round red and black snelm, a hard leather body and an unblessed silver sickle."),
        emote(3304, 3124, 0, 4, 13, new int[]{3343, 1381}, null, "Dance a jig under Shantay's awning. Bow or curtsy before you talk to me. Equip a pointed blue snail helmet and an air staff."),
        emote(2803, 3073, 0, 6, 8, new int[]{1099, 45486}, DUELLING, "Beckon in Tai Bwo Wannai. Clap before you talk to me. Equip green dragonhide chaps, a ring of duelling and a mithril med helm."),
        dig(MAP, 2827, 2907, 3295, 0, 1, "The map marks the hobgoblin peninsula, west of the Crafting Guild, beside the snape grass."),
        dig(MAP, 2827, 2924, 3210, 0, 1, "The map marks a spot just west of the chemist's house in Rimmington. The marked square is blocked; dig on a tile beside it."),
        dig(MAP, 2827, 3434, 3265, 0, 1, "The map marks a spot north of the Abandoned Mine, by the path to Mort'ton."),
        dig(MAP, 2827, 2454, 3230, 0, 1, "The map marks the Chaos altar north of the Observatory, by the flags at the Ourania altar entrance."),
        dig(MAP, 2827, 2666, 3562, 0, 1, "The map marks the road between Seers' Village and Rellekka, on the fern by the oak trees south of the musician."),
        dig(MAP, 2827, 2578, 3597, 0, 1, "The map marks the road between Rellekka and the Lighthouse.")
    };
    private static final Map<NPC,Boolean> DEATHS=new IdentityHashMap<>();
    private static final List<FloorItem> DROPPED=new ArrayList<>();
    private Native950MediumClues() {}
    static Step npc(int type, int item, int target, int x, int y, int plane, String text) {
        return new Step(item, NPC_STEP, type, target, x, y, plane, 6, -1, null, null, null, text);
    }
    static Step dig(int type, int item, int x, int y, int plane, int reach, String text) {
        return new Step(item, DIG, type, -1, x, y, plane, reach, -1, null, null, null, text);
    }
    static Step emote(int x, int y, int plane, int reach, int row, int[] gear, int[] any, String text) {
        return new Step(2833, EMOTE, EMOTE_TYPE, -1, x, y, plane, reach, row, gear, any, null, text);
    }
    /** Smallest tile offset whose sextant truncates to these minutes. Observatory origin 2440, 3162; 1.875 minutes a tile. */
    static int sextantOffset(int degrees, int minutes) {
        int total=degrees*60+minutes, found=-1;
        for (int d=0; d<4000; d++) if ((int) (d*1.875)==total) { found=d; break; }
        if (found<0) throw new IllegalStateException("No sextant tile for "+degrees+" degrees "+minutes+" minutes");
        return found;
    }
    static String clock(int degrees, int minutes, boolean south, int lonDegrees, int lonMinutes, boolean west) {
        return pad(degrees)+" degrees "+pad(minutes)+" minutes "+(south?"south":"north")+", "+pad(lonDegrees)+" degrees "+pad(lonMinutes)+" minutes "+(west?"west":"east")+".";
    }
    static String pad(int n) { return n<10?"0"+n:Integer.toString(n); }
    static Step coordinate(int degrees, int minutes, boolean south, int lonDegrees, int lonMinutes, boolean west) {
        int y=south?3162-sextantOffset(degrees, minutes):3162+sextantOffset(degrees, minutes);
        int x=west?2440-sextantOffset(lonDegrees, lonMinutes):2440+sextantOffset(lonDegrees, lonMinutes);
        return new Step(2801, DIG, COORD, -1, x, y, 0, 0, -1, null, null, new int[]{degrees, minutes, south?1:0, lonDegrees, lonMinutes, west?1:0}, clock(degrees, minutes, south, lonDegrees, lonMinutes, west));
    }
    public static void verifyCacheBindings() { Native950MediumAssets.verify(); }
    static void verifyRules() {
        int weight=0; int[] counts=new int[TYPE_WEIGHT.length];
        for (int w : TYPE_WEIGHT) weight+=w;
        if (weight!=99) throw new IllegalStateException("Medium step weights changed");
        for (Step s : STEPS) {
            if (s.type<0 || s.type>=TYPE_WEIGHT.length) throw new IllegalStateException("Medium step type changed");
            counts[s.type]++;
            if (s.reading!=null) {
                int[] got=reading(s.tile());
                for (int i=0; i<s.reading.length; i++) if (got[i]!=s.reading[i]) throw new IllegalStateException("Medium coordinate no longer reads "+s.text);
            }
            if (!Native950MediumAssets.PINS.containsKey("item."+s.item)) throw new IllegalStateException("Unpinned medium item "+s.item);
            if (s.kind==NPC_STEP && !Native950MediumAssets.PINS.containsKey("npc."+s.target)) throw new IllegalStateException("Unpinned medium NPC "+s.target);
            for (int id : s.gear) if (!Native950MediumAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned medium item "+id);
            for (int id : s.any) if (!Native950MediumAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned medium item "+id);
        }
        for (int count : counts) if (count<2) throw new IllegalStateException("Medium trail has only one step of a type");
        if (STEPS[1].x!=3184 || STEPS[1].y!=3151) throw new IllegalStateException("Medium swamp coordinate moved");
        for (int id : new int[]{SEALED, CASKET, BOX}) if (!Native950MediumAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned medium item "+id);
        for (int id : DROPS) if (!Native950MediumAssets.PINS.containsKey("npc."+id)) throw new IllegalStateException("Unpinned medium drop "+id);
    }
    static final class State {
        int phase, index=-1, total, done, completed; final List<Item[]> caskets=new ArrayList<>();
        State copy() { State s=new State(); s.phase=phase; s.index=index; s.total=total; s.done=done; s.completed=completed; s.caskets.addAll(caskets); return s; }
        int item() { return phase==0?-1:phase==2?BOX:STEPS[index].item; }
        void clear() { phase=total=done=0; index=-1; }
    }
    static State decode(byte[] bytes) {
        State s=new State(); if (bytes==null) return s;
        try (DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (in.readUnsignedByte()!=1) return null;
            s.phase=in.readUnsignedByte(); s.index=in.readByte(); s.total=in.readUnsignedByte(); s.done=in.readUnsignedByte(); s.completed=in.readInt();
            int count=in.readUnsignedShort();
            if (s.phase<0 || s.phase>2 || s.completed<0 || count>128) return null;
            if (s.phase==0) { if (s.index!=-1 || s.total!=0 || s.done!=0) return null; }
            else if (s.index<0 || s.index>=STEPS.length || s.total<4 || s.total>6 || s.done>=s.total || s.phase==2 && s.done==0) return null;
            for (int c=0; c<count; c++) {
                int n=in.readUnsignedByte(); if (n<3 || n>12) return null;
                Item[] items=new Item[n];
                for (int i=0; i<n; i++) { items[i]=new Item(in.readInt(), in.readInt()); if (!Native950MediumRewards.valid(items[i])) return null; }
                s.caskets.add(items);
            }
            return in.available()==0?s:null;
        } catch (IOException | RuntimeException invalid) { return null; }
    }
    static byte[] encode(State s) {
        if (s==null || s.phase<0 || s.phase>2 || s.index<-1 || s.index>=STEPS.length || s.total<0 || s.total>6 || s.done<0 || s.done>5 || s.completed<0 || s.caskets.size()>128)
            throw new IllegalArgumentException("Invalid medium trail");
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream(); DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(1); out.writeByte(s.phase); out.writeByte(s.index); out.writeByte(s.total); out.writeByte(s.done); out.writeInt(s.completed); out.writeShort(s.caskets.size());
            for (Item[] items : s.caskets) {
                if (items==null || items.length<3 || items.length>12) throw new IllegalArgumentException("Invalid medium casket");
                out.writeByte(items.length);
                for (Item i : items) { if (!Native950MediumRewards.valid(i)) throw new IllegalArgumentException("Invalid medium reward"); out.writeInt(i.getId()); out.writeInt(i.getAmount()); }
            }
            byte[] result=bytes.toByteArray();
            if (decode(result)==null) throw new IllegalArgumentException("Noncanonical medium trail");
            return s.phase==0 && s.completed==0 && s.caskets.isEmpty()?null:result;
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }
    public static void validateSaved(byte[] data) throws IOException { if (decode(data)==null) throw new IOException("Invalid native medium-clue economic state"); }
    static State read(Player p) { return decode(Native950FeatureState.stored(p).get(FEATURE_TAG)); }
    static boolean ready(Player p) { return Native950Production.Recipe.ready(p); }
    private static Native950Leprechaun.Tx transaction(Player p, BooleanSupplier context) {
        Object controller=p.getControlerManager().getControler();
        return new Native950Leprechaun.Tx(p, () -> controller==p.getControlerManager().getControler() && context.getAsBoolean());
    }
    static long countOwned(Player p, int id) {
        long n=0;
        for (Item i : p.getInventory().items.getItems()) if (i!=null && i.getId()==id) n+=i.getAmount();
        for (Item i : p.getBank().generateContainer()) if (i!=null && i.getId()==id) n+=i.getAmount();
        return n;
    }
    private static int source(Player p, State s) {
        if (s==null || s.phase==0) return -1;
        int slot=-1;
        for (int i=0; i<28; i++) {
            Item item=p.getInventory().getItem(i);
            if (item!=null && item.getId()==s.item()) { if (slot>=0 || item.getAmount()!=1 || !Native950Leprechaun.ordinary(item)) return -1; slot=i; }
        }
        return slot;
    }
    private static boolean selected(Player p, int slot, int id) { Item i=slot<0||slot>=28?null:p.getInventory().getItem(slot); return i!=null && i.getId()==id && Native950Leprechaun.ordinary(i); }
    private static int stepFor(int id) { for (int i=0; i<STEPS.length; i++) if (STEPS[i].item==id) return i; return -1; }
    private static boolean activeDig(Player p) { State s=p==null?null:read(p); return s!=null && s.phase==1 && STEPS[s.index].kind==DIG && source(p, s)>=0; }
    public static boolean handlesItem(Player p, int id, int option) {
        return (id==SEALED || id==BOX || id==CASKET) && option==1
                || stepFor(id)>=0 && (option==1 || (digScroll(id) && option==2) || id==2801 && option==3)
                || id==952 && option==1 && activeDig(p);
    }
    private static boolean digScroll(int id) { for (Step s : STEPS) if (s.item==id && s.kind==DIG) return true; return false; }
    public static void item(Player p, int slot, int id, int option) {
        if (!handlesItem(p, id, option) || !ready(p) || !selected(p, slot, id)) return;
        verifyCacheBindings();
        State s=read(p); if (s==null) { p.sendMessage("Your saved medium trail is unavailable."); return; }
        if (id==SEALED) { start(p, slot, ThreadLocalRandom.current()::nextInt); return; }
        if (id==CASKET) { openCasket(p, slot); return; }
        if (id==952 || option==2) { dig(p); return; }
        if (s.phase==0 || s.item()!=id || source(p, s)!=slot) { p.sendMessage("That clue does not belong to your active medium trail."); return; }
        if (id==2801 && option==3) { sextant(p); return; }
        if (id==BOX) {
            State next=s.copy(); next.phase=1;
            Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
            if (tx.remove(slot, 1) && tx.add(STEPS[next.index].item, 1) && tx.commit(FEATURE_TAG, encode(next), true))
                p.sendMessage("Inside the scroll box you find another medium clue.");
            return;
        }
        p.getDialogueManager().startDialogue(new ItemDialogue(slot, id));
    }
    static int pick(IntUnaryOperator random, int except) {
        boolean[] open=new boolean[TYPE_WEIGHT.length]; int total=0;
        for (int i=0; i<STEPS.length; i++) {
            if (i==except || open[STEPS[i].type]) continue;
            open[STEPS[i].type]=true; total+=TYPE_WEIGHT[STEPS[i].type];
        }
        int roll=random.applyAsInt(total), type=-1;
        for (int t=0; t<TYPE_WEIGHT.length; t++) {
            if (!open[t]) continue;
            if (roll<TYPE_WEIGHT[t]) { type=t; break; }
            roll-=TYPE_WEIGHT[t];
        }
        int count=0;
        for (int i=0; i<STEPS.length; i++) if (i!=except && STEPS[i].type==type) count++;
        int which=random.applyAsInt(count);
        for (int i=0; i<STEPS.length; i++) {
            if (i==except || STEPS[i].type!=type) continue;
            if (which--==0) return i;
        }
        throw new IllegalStateException("Medium step weights have a hole");
    }
    static boolean start(Player p, int slot, IntUnaryOperator random) {
        if (!ready(p) || !selected(p, slot, SEALED)) return false;
        State old=read(p); if (old==null) return false;
        if (old.phase!=0) { p.sendMessage("You already have an active medium trail. Check your backpack and bank."); return false; }
        for (Step step : STEPS) if (countOwned(p, step.item)>0) { p.sendMessage("Finish or destroy your existing medium clue first."); return false; }
        if (countOwned(p, BOX)>0) { p.sendMessage("Open or destroy your existing medium scroll box first."); return false; }
        State next=old.copy(); next.phase=1; next.total=Native950LeagueRelics.clueTrailSteps(p,4,7,4+random.applyAsInt(3)); next.index=pick(random, -1);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
        if (!tx.remove(slot, 1) || !tx.add(next.item(), 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        p.sendMessage("You open the sealed scroll. Read the clue to begin your medium Treasure Trail.");
        return true;
    }
    static boolean complete(Player p, BooleanSupplier place, IntUnaryOperator random) {
        if (!ready(p) || !place.getAsBoolean()) return false;
        State old=read(p); int slot=source(p, old); if (old==null || old.phase!=1 || slot<0) return false;
        State next=old.copy(); next.done++; boolean last=next.done==next.total; int output;
        if (last) {
            if (next.caskets.size()>=128&&!Native950LeagueRelics.clueConnoisseur(p)) { p.sendMessage("Open some of your saved reward caskets before finishing another trail."); return false; }
            next.caskets.add(Native950MediumRewards.roll(p, random));
            if (Native950LeagueRelics.clueExtraCasket(p)) next.caskets.add(Native950MediumRewards.roll(p, random));
            next.completed=Math.min(Integer.MAX_VALUE-1, next.completed)+1; next.clear(); output=CASKET;
        } else {
            next.index=pick(random, old.index); next.phase=STEPS[old.index].kind==DIG?2:1; output=next.item();
        }
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && place.getAsBoolean());
        if (!tx.remove(slot, 1) || !tx.add(output, 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        if (last) Native950LeaguesGlobal.mediumClue(p);
        p.sendMessage(last?"Well done! You have completed a medium Treasure Trail. Open your reward casket to claim its treasure."
                :"You have completed a clue step and found "+(output==BOX?"a scroll box.":"another clue."));
        return true;
    }
    private static boolean target(NPC n, Step s) { return n!=null && n.isNative950() && n.getId()==s.target && n.getPlane()==s.plane && n.withinDistance(s.tile(), s.reach); }
    public static boolean handlesNpc(Player p, NPC n, int option) {
        State s=p==null?null:read(p);
        return s!=null && s.phase==1 && source(p, s)>=0 && STEPS[s.index].kind==NPC_STEP && target(n, STEPS[s.index]) && option==1 && "Talk to".equals(n.getNative950MenuOption(option));
    }
    private static boolean npcReady(Player p, NPC n) {
        return ready(p) && handlesNpc(p, n, 1) && World.containsNPC(n) && !n.hasFinished() && !n.isDead() && !n.isCantInteract() && p.getPlane()==n.getPlane() && p.withinDistance(n, 3) && Native950NpcReach.canInteract(p, n);
    }
    public static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !npcReady(p, n)) return;
        verifyCacheBindings();
        complete(p, () -> npcReady(p, n), ThreadLocalRandom.current()::nextInt);
    }
    private static boolean worn(Player p, int id) { for (Item i : p.getEquipment().getItems().getItems()) if (i!=null && i.getId()==id) return true; return false; }
    private static boolean geared(Player p, Step step) {
        for (int id : step.gear) if (!worn(p, id)) return false;
        if (step.any.length==0) return true;
        for (int id : step.any) if (worn(p, id)) return true;
        return false;
    }
    public static void emote(Player p, int row) {
        if (!ready(p)) return;
        State s=read(p); if (s==null || s.phase!=1 || STEPS[s.index].kind!=EMOTE || source(p, s)<0) return;
        Step step=STEPS[s.index];
        if (row!=step.emote || !p.withinDistance(step.tile(), step.reach) || !geared(p, step)) return;
        verifyCacheBindings();
        complete(p, () -> ready(p) && p.withinDistance(step.tile(), step.reach) && geared(p, step), ThreadLocalRandom.current()::nextInt);
    }
    static int[] reading(WorldTile tile) {
        boolean east=tile.getX()>=2440, north=tile.getY()>=3162;
        int mx=(int) (Math.abs(tile.getX()-2440)*1.875), my=(int) (Math.abs(tile.getY()-3162)*1.875);
        return new int[]{my/60, my%60, north?0:1, mx/60, mx%60, east?0:1};
    }
    private static String degrees(int degree, int minute, int dir, boolean latitude) {
        return (degree<10?"0":"")+degree+" degrees, "+(minute<10?"0":"")+minute+" minutes "+(latitude?(dir==0?"north":"south"):(dir==0?"east":"west"));
    }
    private static void sextant(Player p) {
        int[] r=reading(new WorldTile(p));
        p.sendMessage("The sextant reads:");
        p.sendMessage(degrees(r[0], r[1], r[2], true));
        p.sendMessage(degrees(r[3], r[4], r[5], false));
    }
    private static boolean digPlace(Player p) {
        State s=read(p); if (s==null || s.phase!=1 || STEPS[s.index].kind!=DIG) return false;
        Step step=STEPS[s.index];
        if (!World.isFloorFree(p.getPlane(), p.getX(), p.getY())) return false;
        if (step.reading!=null) {
            int[] got=reading(new WorldTile(p));
            for (int i=0; i<step.reading.length; i++) if (got[i]!=step.reading[i]) return false;
            return true;
        }
        return p.withinDistance(step.tile(), step.reach);
    }
    public static void dig(Player p) {
        if (!ready(p) || !activeDig(p)) return;
        if (!Native950Toolbelt.has(p, 952) && !p.getInventory().containsItem(952, 1)) { p.sendMessage("You need a spade in your backpack or tool belt."); return; }
        if (!digPlace(p)) { p.sendMessage("You find nothing of interest here."); return; }
        p.getActionManager().setAction(new Action() {
            WorldTile origin; Native950FeatureState state; Object controller; boolean finished;
            @Override public boolean start(Player player) { origin=new WorldTile(player); state=Native950FeatureState.stored(player); controller=player.getControlerManager().getControler(); player.setNextAnimation(new Animation(830)); setActionDelay(player, 1); return true; }
            @Override public boolean process(Player player) { return !finished && ready(player) && origin.matches(player) && state==Native950FeatureState.stored(player) && controller==player.getControlerManager().getControler() && activeDig(player) && digPlace(player) && (Native950Toolbelt.has(player, 952) || player.getInventory().containsItem(952, 1)); }
            @Override public int processWithDelay(Player player) { if (!process(player)) return -1; complete(player, () -> process(player), ThreadLocalRandom.current()::nextInt); finished=true; return -1; }
            @Override public void stop(Player player) { player.setNextAnimation(new Animation(-1)); setActionDelay(player, 1); }
        });
    }
    static boolean openCasket(Player p, int slot) {
        if (!ready(p) || !selected(p, slot, CASKET)) return false;
        State old=read(p);
        if (old==null || old.caskets.isEmpty() || countOwned(p, CASKET)>old.caskets.size()) { p.sendMessage("No saved reward belongs to that casket."); return false; }
        if (p.getInventory().getFreeSlots()<10) { p.sendMessage("Free at least ten backpack spaces before opening this reward casket."); return false; }
        final long ownedBiscuits=countOwned(p, 19467), ownedCaskets=countOwned(p, CASKET);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && p.getInventory().getFreeSlots()>=10 && countOwned(p, 19467)==ownedBiscuits && countOwned(p, CASKET)==ownedCaskets);
        if (!tx.remove(slot, 1)) return false;
        Item[] loot=old.caskets.get(0); List<Item> granted=new ArrayList<>(); long biscuits=ownedBiscuits;
        for (Item i : loot) {
            if (i.getId()==19467) {
                int keep=(int) Math.min(i.getAmount(), Math.max(0, 200-biscuits));
                if (keep>0) granted.add(new Item(19467, keep));
                if (keep<i.getAmount()) granted.add(new Item(10476, i.getAmount()-keep));
                biscuits+=keep;
            } else granted.add(i);
        }
        for (Item i : granted) if (!tx.add(i.getId(), i.getAmount())) { p.sendMessage("There is not enough room for all of this casket's rewards."); return false; }
        State next=old.copy(); next.caskets.remove(0);
        if (!tx.commit(FEATURE_TAG, encode(next), true)) return false;
        for (Item i : granted) Native950LeaguesGlobal.clueItem(p, i.getId());
        p.sendMessage("Your medium Treasure Trail rewards:");
        for (Item i : granted) p.sendMessage(i.getAmount()+" x "+Native950Production.name(i.getId()));
        return true;
    }
    public static boolean tracksDestroy(int id) { return id==SEALED || id==BOX || id==CASKET || stepFor(id)>=0; }
    static boolean destroyReadable(Player p) { return read(p)!=null; }
    static boolean afterDestroyed(Player p, int id, int count) {
        State old=read(p); if (old==null || count<1) return false;
        State next=old.copy();
        if (id==next.item()) next.clear();
        if (id==CASKET) for (int i=0; i<count && !next.caskets.isEmpty(); i++) next.caskets.remove(0);
        try { Native950FeatureState.put(p, FEATURE_TAG, encode(next)); } catch (IllegalArgumentException full) { return false; }
        return true;
    }
    private static final class ItemDialogue extends Dialogue {
        final int slot, id; Item item; Native950FeatureState state; WorldTile origin; Object controller; boolean menu;
        ItemDialogue(int slot, int id) { this.slot=slot; this.id=id; }
        @Override public void start() {
            item=player.getInventory().getItem(slot); state=Native950FeatureState.stored(player); origin=new WorldTile(player); controller=player.getControlerManager().getControler();
            State s=read(player); if (s==null || s.phase!=1) { end(); return; }
            sendDialogue(STEPS[s.index].text);
        }
        @Override public void run(int face, int component) {
            if (!ready(player) || !origin.matches(player) || controller!=player.getControlerManager().getControler() || state!=Native950FeatureState.stored(player) || player.getInventory().getItem(slot)!=item || !selected(player, slot, id)) { end(); return; }
            if (!menu) { if (face==1186 && component==8) { menu=true; sendOptionsDialogue("Medium Treasure Trail", "Read the clue again", "Check progress", "Close"); } return; }
            if (face!=1188) return;
            if (component==8) { menu=false; sendDialogue(STEPS[read(player).index].text); }
            else if (component==13) { State s=read(player); player.sendMessage("Medium trail: "+s.done+" steps completed. Medium trails contain 4 to 6 steps. Completed trails: "+s.completed+"."); end(); }
            else if (component==18) end();
        }
        @Override public void finish() {}
    }
    static boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        for (Step s : STEPS) if (s.kind==NPC_STEP && s.target==npcId && s.x==x && s.y==y && s.plane==plane) return true;
        return false;
    }
    public static int populateRegion(int region) {
        int added=0;
        for (Step s : STEPS) {
            if (s.kind!=NPC_STEP || s.tile().getRegionId()!=region) continue;
            verifyCacheBindings();
            boolean found=false;
            for (NPC n : World.getNPCs()) if (n!=null && !n.hasFinished() && target(n, s)) { found=true; break; }
            if (found) continue;
            if (!World.isFloorFree(s.plane, s.x, s.y)) throw new IllegalStateException("Medium clue NPC anchor blocked "+s.target);
            if (Native950AuthoredSources.placeAuthored(NPC.createNative950Diagnostic(s.target, s.tile()), null, 0, "mediumClues")) added++;
        }
        return added;
    }
    public static void worldTick() {
        DEATHS.keySet().removeIf(n -> n==null || n.hasFinished() || !World.containsNPC(n) || !n.isDead());
        DROPPED.removeIf(f -> !World.getRegion(f.getTile().getRegionId(), true).getGroundItemsSafe().contains(f));
    }
    private static boolean dropSource(int id) { for (int npc : DROPS) if (npc==id) return true; return false; }
    public static void onDeath(Player p, NPC n) { onDeath(p, n, ThreadLocalRandom.current()::nextInt); }
    static FloorItem onDeath(Player p, NPC n, IntUnaryOperator random) {
        if (p==null || !p.isNative950() || n==null || !n.isNative950() || !n.isDead() || !World.containsNPC(n) || !dropSource(n.getId()) || DEATHS.containsKey(n)) return null;
        if (!Native950DropSocialSettings.receivesClue(p, SEALED)) return null;
        verifyCacheBindings(); worldTick(); DEATHS.put(n, Boolean.TRUE);
        long owned=countOwned(p, SEALED);
        for (FloorItem f : DROPPED) if (p.getUsername().equals(f.getOwner())) owned+=f.getAmount();
        if (owned>=25 || random.applyAsInt(128)!=0) return null;
        FloorItem floor=World.addGroundItem(new Item(SEALED), new WorldTile(n.getCoordFaceX(n.getSize()), n.getCoordFaceY(n.getSize()), n.getPlane()), p, true, Native950Loot.PRIVATE_SECONDS, 2, Native950Loot.PUBLIC_SECONDS, false);
        if (floor!=null) { floor.setPublicTransferAllowed(false); DROPPED.add(floor); }
        return floor;
    }
}
