package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.dialogue.Dialogue;
import java.io.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/** Elite Treasure Trails. Published compass and scan spots this world can finish, chosen with the
 * published 482/1059 and 577/1059 weights, on a trail of 5 to 7 steps. Puzzle boxes, celtic knots,
 * the Guthix wizard, meerkats, the totem, wilderness spots and quest-gated scans are not part of
 * this trail. Saved trails store a step index, so the order of STEPS stays fixed. */
public final class Native950EliteClues {
    public static final int FEATURE_TAG=334, SEALED=42009, CASKET=42004, BOX=19041;
    static final int COMPASS_SCROLL=19064, SCAN_SCROLL=19043;
    static final int DIG=1;
    static final int COMPASS=0, SCAN=1;
    static final int[] TYPE_WEIGHT={482, 577};
    static final String[] WIND={"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
    static final class Step {
        final int item, kind, type, x, y, plane, reach, range;
        final String place, text;
        Step(int item, int type, int x, int y, int reach, int range, String place, String text) {
            this.item=item; this.kind=DIG; this.type=type; this.x=x; this.y=y; this.plane=0;
            this.reach=reach; this.range=range; this.place=place; this.text=text;
        }
        WorldTile tile() { return new WorldTile(x, y, plane); }
    }
    static final Step[] STEPS={
        compass(3027, 3365),
        compass(2972, 3342),
        compass(3055, 3396),
        compass(3033, 3286),
        compass(3091, 3258),
        compass(3122, 3227),
        compass(3135, 3257),
        compass(3358, 3353),
        scan(3015, 3339, 22, "Falador", "This scroll will work within the walls of Falador."),
        scan(2972, 3342, 22, "Falador", "This scroll will work within the walls of Falador."),
        scan(3005, 3326, 22, "Falador", "This scroll will work within the walls of Falador."),
        scan(2945, 3339, 22, "Falador", "This scroll will work within the walls of Falador."),
        scan(3213, 3462, 16, "Varrock", "This scroll will work within the walls of Varrock."),
        scan(3231, 3439, 16, "Varrock", "This scroll will work within the walls of Varrock."),
        scan(3241, 3480, 16, "Varrock", "This scroll will work within the walls of Varrock."),
        scan(3185, 3472, 16, "Varrock", "This scroll will work within the walls of Varrock."),
        scan(3529, 3501, 11, "Haunted Woods", "This scroll will work within the Haunted Woods."),
        scan(3544, 3465, 11, "Haunted Woods", "This scroll will work within the Haunted Woods."),
        scan(3562, 3509, 11, "Haunted Woods", "This scroll will work within the Haunted Woods."),
        scan(3573, 3484, 11, "Haunted Woods", "This scroll will work within the Haunted Woods.")
    };
    private Native950EliteClues() {}
    static Step compass(int x, int y) {
        return new Step(COMPASS_SCROLL, COMPASS, x, y, 0, 0, "", "The compass points toward a buried spot. Dig where it shows an X.");
    }
    static Step scan(int x, int y, int range, String place, String text) {
        return new Step(SCAN_SCROLL, SCAN, x, y, 1, range, place, text);
    }
    public static void verifyCacheBindings() { Native950EliteAssets.verify(); }
    static void verifyRules() {
        int weight=0; int[] counts=new int[TYPE_WEIGHT.length];
        for (int w : TYPE_WEIGHT) weight+=w;
        if (weight!=1059) throw new IllegalStateException("Elite step weights changed");
        for (Step s : STEPS) {
            if (s.type<0 || s.type>=TYPE_WEIGHT.length || s.kind!=DIG) throw new IllegalStateException("Elite step type changed");
            counts[s.type]++;
            if (s.type==COMPASS && (s.reach!=0 || s.range!=0 || s.item!=COMPASS_SCROLL)) throw new IllegalStateException("Elite compass step changed");
            if (s.type==SCAN && (s.reach!=1 || (s.range!=22 && s.range!=16 && s.range!=11) || s.item!=SCAN_SCROLL)) throw new IllegalStateException("Elite scan step changed");
            if (!Native950EliteAssets.PINS.containsKey("item."+s.item)) throw new IllegalStateException("Unpinned elite item "+s.item);
        }
        if (counts[COMPASS]!=8 || counts[SCAN]!=12) throw new IllegalStateException("Elite trail step counts changed");
        for (int id : new int[]{SEALED, CASKET, BOX}) if (!Native950EliteAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned elite item "+id);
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
                int n=in.readUnsignedByte(); if (n<4 || n>12) return null;
                Item[] items=new Item[n];
                for (int i=0; i<n; i++) { items[i]=new Item(in.readInt(), in.readInt()); if (!Native950EliteRewards.valid(items[i])) return null; }
                s.caskets.add(items);
            }
            return in.available()==0?s:null;
        } catch (IOException | RuntimeException invalid) { return null; }
    }
    static byte[] encode(State s) {
        if (s==null || s.phase<0 || s.phase>2 || s.index<-1 || s.index>=STEPS.length || s.total<0 || s.total>7 || s.done<0 || s.done>6 || s.completed<0 || s.caskets.size()>128)
            throw new IllegalArgumentException("Invalid elite trail");
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream(); DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(1); out.writeByte(s.phase); out.writeByte(s.index); out.writeByte(s.total); out.writeByte(s.done); out.writeInt(s.completed); out.writeShort(s.caskets.size());
            for (Item[] items : s.caskets) {
                if (items==null || items.length<4 || items.length>12) throw new IllegalArgumentException("Invalid elite casket");
                out.writeByte(items.length);
                for (Item i : items) { if (!Native950EliteRewards.valid(i)) throw new IllegalArgumentException("Invalid elite reward"); out.writeInt(i.getId()); out.writeInt(i.getAmount()); }
            }
            byte[] result=bytes.toByteArray();
            if (decode(result)==null) throw new IllegalArgumentException("Noncanonical elite trail");
            return s.phase==0 && s.completed==0 && s.caskets.isEmpty()?null:result;
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }
    public static void validateSaved(byte[] data) throws IOException { if (decode(data)==null) throw new IOException("Invalid native elite-clue economic state"); }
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
    private static boolean activeDig(Player p) { State s=p==null?null:read(p); return s!=null && s.phase==1 && STEPS[s.index].kind==DIG && source(p, s)>=0; }
    public static boolean diggingHere(Player p) { return activeDig(p) && digPlace(p); }
    public static boolean handlesItem(Player p, int id, int option) {
        return (id==SEALED || id==BOX || id==CASKET) && option==1
                || id==COMPASS_SCROLL && (option==1 || option==3)
                || id==SCAN_SCROLL && (option>=1 && option<=3)
                || id==952 && option==1 && activeDig(p);
    }
    public static void item(Player p, int slot, int id, int option) {
        if (!handlesItem(p, id, option) || !ready(p) || !selected(p, slot, id)) return;
        verifyCacheBindings();
        State s=read(p); if (s==null) { p.sendMessage("Your saved elite trail is unavailable."); return; }
        if (id==SEALED) { start(p, slot, ThreadLocalRandom.current()::nextInt); return; }
        if (id==CASKET) { openCasket(p, slot); return; }
        if (id==952 || option==3 && s.phase==1 && s.item()==id) { dig(p); return; }
        if (s.phase==0 || s.item()!=id || source(p, s)!=slot) { p.sendMessage("That clue does not belong to your active elite trail."); return; }
        if (id==BOX) {
            State next=s.copy(); next.phase=1;
            Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
            if (tx.remove(slot, 1) && tx.add(STEPS[next.index].item, 1) && tx.commit(FEATURE_TAG, encode(next), true))
                p.sendMessage("Inside the scroll box you find another elite clue.");
            return;
        }
        if (id==SCAN_SCROLL && option==1) { scan(p); return; }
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
        throw new IllegalStateException("Elite step weights have a hole");
    }
    static boolean start(Player p, int slot, IntUnaryOperator random) {
        if (!ready(p) || !selected(p, slot, SEALED)) return false;
        State old=read(p); if (old==null) return false;
        if (old.phase!=0) { p.sendMessage("You already have an active elite trail. Check your backpack and bank."); return false; }
        for (Step step : STEPS) if (countOwned(p, step.item)>0) { p.sendMessage("Finish or destroy your existing elite clue first."); return false; }
        if (countOwned(p, BOX)>0) { p.sendMessage("Open or destroy your existing elite scroll box first."); return false; }
        State next=old.copy(); next.phase=1; next.total=Native950LeagueRelics.clueTrailSteps(p,5,8,5+random.applyAsInt(3)); next.index=pick(random, -1);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
        if (!tx.remove(slot, 1) || !tx.add(next.item(), 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        p.sendMessage("You open the sealed scroll. Read the clue to begin your elite Treasure Trail.");
        return true;
    }
    static boolean complete(Player p, BooleanSupplier place, IntUnaryOperator random) {
        if (!ready(p) || !place.getAsBoolean()) return false;
        State old=read(p); int slot=source(p, old); if (old==null || old.phase!=1 || slot<0) return false;
        State next=old.copy(); next.done++; boolean last=next.done==next.total; int output;
        if (last) {
            if (next.caskets.size()>=128&&!Native950LeagueRelics.clueConnoisseur(p)) { p.sendMessage("Open some of your saved reward caskets before finishing another trail."); return false; }
            Item[] loot=Native950EliteRewards.roll(p, random);
            if (loot.length<4 || loot.length>12) return false;
            next.caskets.add(loot);
            if (Native950LeagueRelics.clueExtraCasket(p)) {
                Item[] extra=Native950EliteRewards.roll(p, random);
                if (extra.length>=4 && extra.length<=12) next.caskets.add(extra);
            }
            next.completed=Math.min(Integer.MAX_VALUE-1, next.completed)+1; next.clear(); output=CASKET;
        } else {
            next.index=pick(random, old.index); next.phase=2; output=BOX;
        }
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && place.getAsBoolean());
        if (!tx.remove(slot, 1) || !tx.add(output, 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        if (last) Native950LeaguesGlobal.eliteClue(p);
        p.sendMessage(last?"Well done! You have completed an elite Treasure Trail. Open your reward casket to claim its treasure."
                :"You have completed a clue step and found a scroll box.");
        return true;
    }
    static String compassText(Player p, Step step) {
        if (p.getPlane()!=step.plane) return "The compass spins.";
        int dx=step.x-p.getX(), dy=step.y-p.getY();
        if (dx==0 && dy==0) return "The compass shows an X. Dig here.";
        int oct=(int) Math.round(Math.atan2(dx, dy)/(Math.PI/4.0));
        oct=(oct%8+8)%8;
        return "The compass points "+WIND[oct]+".";
    }
    private static int paces(Player p, Step step) { return Math.max(Math.abs(step.x-p.getX()), Math.abs(step.y-p.getY())); }
    private static void scan(Player p) {
        State s=read(p); if (s==null || s.phase!=1 || STEPS[s.index].type!=SCAN || source(p, s)<0) return;
        Step step=STEPS[s.index];
        int away=paces(p, step); boolean inRange=away<=step.range; boolean level=p.getPlane()==step.plane;
        String where=step.place+" ";
        if (!level && !inRange) p.sendMessage(where+"Try scanning a different level.");
        else if (!level) p.sendMessage(where+"The orb glows then flickers as you scan. Try scanning a different level.");
        else if (!inRange) p.sendMessage(where+"You are too far away and nothing scans. Reminder: The scan range of this orb is "+step.range+" paces.");
        else if (away<=1) p.sendMessage(where+"The orb glows very brightly. You are standing at the right coordinate!");
        else p.sendMessage(where+"The orb glows as you scan. You are in range of the coordinate! The coordinate is "+away+" paces away.");
    }
    private static boolean digPlace(Player p) {
        State s=read(p); if (s==null || s.phase!=1 || STEPS[s.index].kind!=DIG) return false;
        Step step=STEPS[s.index];
        if (!World.isFloorFree(p.getPlane(), p.getX(), p.getY())) return false;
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
        if (p.getInventory().getFreeSlots()<12) { p.sendMessage("Free at least twelve backpack spaces before opening this reward casket."); return false; }
        final long ownedBiscuits=countOwned(p, 19467), ownedCaskets=countOwned(p, CASKET);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && p.getInventory().getFreeSlots()>=12 && countOwned(p, 19467)==ownedBiscuits && countOwned(p, CASKET)==ownedCaskets);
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
        for (Item i : granted) Native950LeaguesGlobal.clueItem(p, i.getId(), 1);
        p.sendMessage("Your elite Treasure Trail rewards:");
        for (Item i : granted) p.sendMessage(i.getAmount()+" x "+Native950Production.name(i.getId()));
        return true;
    }
    public static boolean tracksDestroy(int id) { return id==SEALED || id==BOX || id==CASKET || id==COMPASS_SCROLL || id==SCAN_SCROLL; }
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
        String shown() {
            State s=read(player); if (s==null || s.phase!=1) return "";
            Step step=STEPS[s.index];
            return step.type==COMPASS?compassText(player, step):step.text;
        }
        @Override public void start() {
            item=player.getInventory().getItem(slot); state=Native950FeatureState.stored(player); origin=new WorldTile(player); controller=player.getControlerManager().getControler();
            State s=read(player); if (s==null || s.phase!=1) { end(); return; }
            sendDialogue(shown());
        }
        @Override public void run(int face, int component) {
            if (!ready(player) || !origin.matches(player) || controller!=player.getControlerManager().getControler() || state!=Native950FeatureState.stored(player) || player.getInventory().getItem(slot)!=item || !selected(player, slot, id)) { end(); return; }
            if (!menu) { if (face==1186 && component==8) { menu=true; sendOptionsDialogue("Elite Treasure Trail", "Read the clue again", "Check progress", "Close"); } return; }
            if (face!=1188) return;
            if (component==8) { menu=false; sendDialogue(shown()); }
            else if (component==13) { State s=read(player); player.sendMessage("Elite trail: "+s.done+" steps completed. Elite trails contain 5 to 7 steps. Completed trails: "+s.completed+"."); end(); }
            else if (component==18) end();
        }
        @Override public void finish() {}
    }
}
