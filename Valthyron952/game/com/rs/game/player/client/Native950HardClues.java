package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import java.io.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/** Hard Treasure Trails. Published steps of each type this world can finish, chosen with the
 * published 10/25/24/25/25 weights, on a trail of 5 to 7 steps. Every published hard anagram is a
 * puzzle box or a challenge question, so that weight drops out. Puzzle boxes, challenge scrolls,
 * key and crate searches, wilderness steps, the totem, luck and the skilling table are not part
 * of this trail. A Saradomin wizard is not spawned on a coordinate or map dig, and a double agent
 * is not spawned: the emote named for the place completes that step. */
public final class Native950HardClues {
    public static final int FEATURE_TAG=329, SEALED=42008, CASKET=42003, BOX=18937;
    static final int CRYPTIC_SCROLL=2722, COORD_SCROLL=2723, EMOTE_SCROLL=2773, MAP_SCROLL=2774;
    static final int NPC_STEP=0, DIG=1, EMOTE=2;
    static final int ANAGRAM=0, COORD=1, CRYPTIC=2, EMOTE_TYPE=3, MAP=4;
    static final int[] TYPE_WEIGHT={10, 25, 24, 25, 25};
    static final int[] NONE={};
    static final int[] NAKED={-1};
    static final int[] CHEST_LEGS={4, 7};
    static final class Step {
        final int item, kind, type, target, x, y, plane, reach, emote;
        final int[] gear, empty, reading; final String text;
        Step(int item, int kind, int type, int target, int x, int y, int plane, int reach, int emote, int[] gear, int[] empty, int[] reading, String text) {
            this.item=item; this.kind=kind; this.type=type; this.target=target; this.x=x; this.y=y; this.plane=plane;
            this.reach=reach; this.emote=emote; this.gear=gear==null?NONE:gear; this.empty=empty==null?NONE:empty; this.reading=reading; this.text=text;
        }
        WorldTile tile() { return new WorldTile(x, y, plane); }
    }
    static final Step[] STEPS={
        coordinate(2, 33, false, 28, 45, false),
        coordinate(3, 39, true, 13, 58, false),
        coordinate(3, 45, true, 22, 45, false),
        coordinate(5, 35, true, 26, 30, false),
        coordinate(6, 0, true, 21, 48, false),
        coordinate(6, 11, true, 15, 7, false),
        coordinate(8, 5, true, 15, 56, false),
        coordinate(9, 22, false, 2, 24, true),
        dig(CRYPTIC, CRYPTIC_SCROLL, 3083, 3257, 0, 2, "Aggie I see. Lonely and southern I feel. I am neither inside nor outside the house, yet no home would be complete without me. The treasure lies beneath me! Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 3396, 2918, 0, 2, "As you desert this town, keep an eye out for a set of spines that could ruin nearby rugs: dig carefully around the greenery. Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 3089, 3468, 0, 2, "Come to the evil ledge, Yew know yew want to. Try not to get stung. Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 3488, 3287, 0, 2, "Covered in shadows, the centre of the circle is where you will find the answer. Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 3191, 9825, 0, 2, "I am a token of the greatest love. I have no beginning or end. My eye is red, I can fit like a glove. Go to the place where it's money they lend, and dig by the gate to be my friend. Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 2598, 3267, 0, 2, "The beasts to my east snap claws and tails, the rest to my west can slide and eat fish. The force to my north will jump and they'll wail, come dig by my fire and make a wish. Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 2969, 2975, 0, 2, "You can cook food on me, but don't cook any foodles - that would just be wrong. Dig with a spade."),
        dig(CRYPTIC, CRYPTIC_SCROLL, 2519, 3594, 0, 2, "You don't need to go hopping mad - or take steps - to get to this treasure: just be totally shellfish. Dig with a spade."),
        npc(CRYPTIC, CRYPTIC_SCROLL, 801, 3059, 3484, 0, "I am head of the abbey with a cold breeze from the west."),
        emote(2849, 3494, 0, 4, 18, new int[]{45487, 2570, 1359}, null, "Panic by the pilot on White Wolf Mountain. Equip mithril platelegs, a ring of life and a rune hatchet. Perform that emote here to finish the step."),
        emote(3617, 3489, 0, 6, 18, null, NAKED, "Panic in the heart of the Haunted Woods. Have no items equipped when you do. Perform that emote here to finish the step."),
        emote(2922, 3165, 0, 6, 21, new int[]{1643, 1731}, CHEST_LEGS, "Salute in the banana plantation. Equip a diamond ring, an amulet of power, and nothing on your chest and legs. Perform that emote here to finish the step."),
        dig(MAP, MAP_SCROLL, 2616, 3077, 0, 1, "The map marks a spot south of Yanille bank, behind the house with an anvil, by the dead tree."),
        dig(MAP, MAP_SCROLL, 2722, 3338, 0, 1, "The map marks a spot south of the Legends' Guild, next to the benches by the south-west mine.")
    };
    private Native950HardClues() {}
    static Step npc(int type, int item, int target, int x, int y, int plane, String text) {
        return new Step(item, NPC_STEP, type, target, x, y, plane, 6, -1, null, null, null, text);
    }
    static Step dig(int type, int item, int x, int y, int plane, int reach, String text) {
        return new Step(item, DIG, type, -1, x, y, plane, reach, -1, null, null, null, text);
    }
    static Step emote(int x, int y, int plane, int reach, int row, int[] gear, int[] empty, String text) {
        return new Step(EMOTE_SCROLL, EMOTE, EMOTE_TYPE, -1, x, y, plane, reach, row, gear, empty, null, text);
    }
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
        return new Step(COORD_SCROLL, DIG, COORD, -1, x, y, 0, 0, -1, null, null, new int[]{degrees, minutes, south?1:0, lonDegrees, lonMinutes, west?1:0}, clock(degrees, minutes, south, lonDegrees, lonMinutes, west));
    }
    public static void verifyCacheBindings() { Native950HardAssets.verify(); }
    static void verifyRules() {
        int weight=0; int[] counts=new int[TYPE_WEIGHT.length];
        for (int w : TYPE_WEIGHT) weight+=w;
        if (weight!=109) throw new IllegalStateException("Hard step weights changed");
        for (Step s : STEPS) {
            if (s.type<0 || s.type>=TYPE_WEIGHT.length) throw new IllegalStateException("Hard step type changed");
            counts[s.type]++;
            if (s.reading!=null) {
                int[] got=reading(s.tile());
                for (int i=0; i<s.reading.length; i++) if (got[i]!=s.reading[i]) throw new IllegalStateException("Hard coordinate no longer reads "+s.text);
            }
            if (!Native950HardAssets.PINS.containsKey("item."+s.item)) throw new IllegalStateException("Unpinned hard item "+s.item);
            if (s.kind==NPC_STEP && !Native950HardAssets.PINS.containsKey("npc."+s.target)) throw new IllegalStateException("Unpinned hard NPC "+s.target);
            for (int id : s.gear) if (!Native950HardAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned hard item "+id);
        }
        if (counts[ANAGRAM]!=0) throw new IllegalStateException("Hard anagrams are puzzle or challenge steps");
        for (int type=1; type<counts.length; type++) if (counts[type]<2) throw new IllegalStateException("Hard trail has only one step of a type");
        for (int id : new int[]{SEALED, CASKET, BOX}) if (!Native950HardAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned hard item "+id);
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
            else if (s.index<0 || s.index>=STEPS.length || s.total<5 || s.total>7 || s.done>=s.total || s.phase==2 && s.done==0) return null;
            for (int c=0; c<count; c++) {
                int n=in.readUnsignedByte(); if (n<4 || n>24) return null;
                Item[] items=new Item[n];
                for (int i=0; i<n; i++) { items[i]=new Item(in.readInt(), in.readInt()); if (!Native950HardRewards.valid(items[i])) return null; }
                s.caskets.add(items);
            }
            return in.available()==0?s:null;
        } catch (IOException | RuntimeException invalid) { return null; }
    }
    static byte[] encode(State s) {
        if (s==null || s.phase<0 || s.phase>2 || s.index<-1 || s.index>=STEPS.length || s.total<0 || s.total>7 || s.done<0 || s.done>6 || s.completed<0 || s.caskets.size()>128)
            throw new IllegalArgumentException("Invalid hard trail");
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream(); DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(1); out.writeByte(s.phase); out.writeByte(s.index); out.writeByte(s.total); out.writeByte(s.done); out.writeInt(s.completed); out.writeShort(s.caskets.size());
            for (Item[] items : s.caskets) {
                if (items==null || items.length<4 || items.length>24) throw new IllegalArgumentException("Invalid hard casket");
                out.writeByte(items.length);
                for (Item i : items) { if (!Native950HardRewards.valid(i)) throw new IllegalArgumentException("Invalid hard reward"); out.writeInt(i.getId()); out.writeInt(i.getAmount()); }
            }
            byte[] result=bytes.toByteArray();
            if (decode(result)==null) throw new IllegalArgumentException("Noncanonical hard trail");
            return s.phase==0 && s.completed==0 && s.caskets.isEmpty()?null:result;
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }
    public static void validateSaved(byte[] data) throws IOException { if (decode(data)==null) throw new IOException("Invalid native hard-clue economic state"); }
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
    public static boolean diggingHere(Player p) { return activeDig(p) && digPlace(p); }
    public static boolean handlesItem(Player p, int id, int option) {
        return (id==SEALED || id==BOX || id==CASKET) && option==1
                || stepFor(id)>=0 && (option==1 || (digScroll(id) && option==2) || id==COORD_SCROLL && option==3)
                || id==952 && option==1 && activeDig(p);
    }
    private static boolean digScroll(int id) { for (Step s : STEPS) if (s.item==id && s.kind==DIG) return true; return false; }
    public static void item(Player p, int slot, int id, int option) {
        if (!handlesItem(p, id, option) || !ready(p) || !selected(p, slot, id)) return;
        verifyCacheBindings();
        State s=read(p); if (s==null) { p.sendMessage("Your saved hard trail is unavailable."); return; }
        if (id==SEALED) { start(p, slot, ThreadLocalRandom.current()::nextInt); return; }
        if (id==CASKET) { openCasket(p, slot); return; }
        if (id==952 || option==2) { dig(p); return; }
        if (s.phase==0 || s.item()!=id || source(p, s)!=slot) { p.sendMessage("That clue does not belong to your active hard trail."); return; }
        if (id==COORD_SCROLL && option==3) { sextant(p); return; }
        if (id==BOX) {
            State next=s.copy(); next.phase=1;
            Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
            if (tx.remove(slot, 1) && tx.add(STEPS[next.index].item, 1) && tx.commit(FEATURE_TAG, encode(next), true))
                p.sendMessage("Inside the scroll box you find another hard clue.");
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
        throw new IllegalStateException("Hard step weights have a hole");
    }
    static boolean start(Player p, int slot, IntUnaryOperator random) {
        if (!ready(p) || !selected(p, slot, SEALED)) return false;
        State old=read(p); if (old==null) return false;
        if (old.phase!=0) { p.sendMessage("You already have an active hard trail. Check your backpack and bank."); return false; }
        for (Step step : STEPS) if (countOwned(p, step.item)>0) { p.sendMessage("Finish or destroy your existing hard clue first."); return false; }
        if (countOwned(p, BOX)>0) { p.sendMessage("Open or destroy your existing hard scroll box first."); return false; }
        State next=old.copy(); next.phase=1; next.total=Native950LeagueRelics.clueTrailSteps(p,5,8,5+random.applyAsInt(3)); next.index=pick(random, -1);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
        if (!tx.remove(slot, 1) || !tx.add(next.item(), 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        p.sendMessage("You open the sealed scroll. Read the clue to begin your hard Treasure Trail.");
        return true;
    }
    static boolean complete(Player p, BooleanSupplier place, IntUnaryOperator random) {
        if (!ready(p) || !place.getAsBoolean()) return false;
        State old=read(p); int slot=source(p, old); if (old==null || old.phase!=1 || slot<0) return false;
        State next=old.copy(); next.done++; boolean last=next.done==next.total; int output;
        if (last) {
            if (next.caskets.size()>=128&&!Native950LeagueRelics.clueConnoisseur(p)) { p.sendMessage("Open some of your saved reward caskets before finishing another trail."); return false; }
            Item[] loot=Native950HardRewards.roll(p, random);
            if (loot.length<4 || loot.length>24) return false;
            next.caskets.add(loot);
            if (Native950LeagueRelics.clueExtraCasket(p)) {
                Item[] extra=Native950HardRewards.roll(p, random);
                if (extra.length>=4 && extra.length<=24) next.caskets.add(extra);
            }
            next.completed=Math.min(Integer.MAX_VALUE-1, next.completed)+1; next.clear(); output=CASKET;
        } else {
            next.index=pick(random, old.index); next.phase=STEPS[old.index].kind==DIG?2:1; output=next.item();
        }
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && place.getAsBoolean());
        if (!tx.remove(slot, 1) || !tx.add(output, 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        if (last) Native950LeaguesGlobal.hardClue(p);
        p.sendMessage(last?"Well done! You have completed a hard Treasure Trail. Open your reward casket to claim its treasure."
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
        if (step.empty.length==1 && step.empty[0]==-1) {
            for (Item i : p.getEquipment().getItems().getItems()) if (i!=null) return false;
            return true;
        }
        for (int slot : step.empty) if (p.getEquipment().getItem(slot)!=null) return false;
        return true;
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
        if (p.getInventory().getFreeSlots()<20) { p.sendMessage("Free at least twenty backpack spaces before opening this reward casket."); return false; }
        final long ownedBiscuits=countOwned(p, 19467), ownedCaskets=countOwned(p, CASKET);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && p.getInventory().getFreeSlots()>=20 && countOwned(p, 19467)==ownedBiscuits && countOwned(p, CASKET)==ownedCaskets);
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
        p.sendMessage("Your hard Treasure Trail rewards:");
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
            if (!menu) { if (face==1186 && component==8) { menu=true; sendOptionsDialogue("Hard Treasure Trail", "Read the clue again", "Check progress", "Close"); } return; }
            if (face!=1188) return;
            if (component==8) { menu=false; sendDialogue(STEPS[read(player).index].text); }
            else if (component==13) { State s=read(player); player.sendMessage("Hard trail: "+s.done+" steps completed. Hard trails contain 5 to 7 steps. Completed trails: "+s.completed+"."); end(); }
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
            if (!World.isFloorFree(s.plane, s.x, s.y)) throw new IllegalStateException("Hard clue NPC anchor blocked "+s.target);
            if (Native950AuthoredSources.placeAuthored(NPC.createNative950Diagnostic(s.target, s.tile()), null, 0, "hardClues")) added++;
        }
        return added;
    }
}
