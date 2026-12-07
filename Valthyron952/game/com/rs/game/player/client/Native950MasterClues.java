package com.rs.game.player.client;

import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.io.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;

/** Master Treasure Trails. A trail is 6 to 8 steps. Compass, scan and emote weights drop out:
 * those published steps are in areas this world does not open. Lockboxes, towers, puzzle boxes,
 * puzzle caskets, the totem and tier 4 luck are not part of this trail. Talking to the named
 * person finishes an anagram; the lockbox or tower that would follow is not required. */
public final class Native950MasterClues {
    public static final int FEATURE_TAG=339, SEALED=42010, CASKET=42005, BOX=41795, SCROLL=41794;
    static final int NPC_STEP=0, SKILL=1;
    static final int ANAGRAM=0, COMPASS=1, EMOTE=2, SCAN=3, SKILL_TYPE=4;
    static final int COOK=1, BURN_MAGIC=2, BURN_ELDER=3, SMITH_HELM=4;
    static final int[] TYPE_WEIGHT={25, 10, 25, 20, 20};
    static final class Step {
        final int kind, type, target, x, y, plane, reach, action; final String text;
        Step(int kind, int type, int target, int x, int y, int plane, int reach, int action, String text) {
            this.kind=kind; this.type=type; this.target=target; this.x=x; this.y=y; this.plane=plane; this.reach=reach; this.action=action; this.text=text;
        }
        WorldTile tile() { return new WorldTile(x, y, plane); }
    }
    static final Step[] STEPS={
        npc(2253, 3088, 3255, "This anagram reveals who to speak to next: In his youth, this adventurer was a WINSOME LAD. He is in his house north of the Draynor bank."),
        npc(2713, 3001, 3267, "This anagram reveals who to speak to next: Master of the elements, he may REIGN US IF IMMORTAL. He is north of the White Knight Camp, west of Port Sarim."),
        npc(7447, 3420, 2938, "This anagram reveals who to speak to next: He claimed to be a human scholar but, I SAW THE LIE. He is in the northernmost house in Nardah."),
        skill(COOK, "I have all the ingredients for soup but sometimes a simple meal tastes the best. Cook a raw shark, a raw rocktail, or a raw sailfish."),
        skill(BURN_MAGIC, "Stare into the flames for long enough and you may see something you didn't realise was there. Burn magic logs, or corrupted magic logs."),
        skill(BURN_ELDER, "I once met an ancient warrior who told me tales of his adventures. His eyes lit up as he spoke. Burn some elder logs."),
        skill(SMITH_HELM, "Head protection is never a bad thing. Make it from rune for the best chance of survival. Smith a rune med helm or a rune full helm.")
    };
    private Native950MasterClues() {}
    static Step npc(int target, int x, int y, String text) { return new Step(NPC_STEP, ANAGRAM, target, x, y, 0, 6, -1, text); }
    static Step skill(int action, String text) { return new Step(SKILL, SKILL_TYPE, -1, 0, 0, 0, 0, action, text); }
    public static void verifyCacheBindings() { Native950MasterAssets.verify(); }
    static void verifyRules() {
        int weight=0; int[] counts=new int[TYPE_WEIGHT.length];
        for (int w : TYPE_WEIGHT) weight+=w;
        if (weight!=100 || STEPS.length!=7) throw new IllegalStateException("Master step weights changed");
        for (Step s : STEPS) {
            counts[s.type]++;
            if (!Native950MasterAssets.PINS.containsKey("item."+SCROLL)) throw new IllegalStateException("Unpinned master scroll");
            if (s.kind==NPC_STEP && !Native950MasterAssets.PINS.containsKey("npc."+s.target)) throw new IllegalStateException("Unpinned master NPC "+s.target);
        }
        if (counts[ANAGRAM]!=3 || counts[SKILL_TYPE]!=4 || counts[COMPASS]!=0 || counts[EMOTE]!=0 || counts[SCAN]!=0)
            throw new IllegalStateException("Master step mix changed");
        for (int id : new int[]{SEALED, CASKET, BOX, SCROLL}) if (!Native950MasterAssets.PINS.containsKey("item."+id)) throw new IllegalStateException("Unpinned master item "+id);
    }
    static final class State {
        int phase, index=-1, total, done, completed, blm; final List<Item[]> caskets=new ArrayList<>();
        State copy() { State s=new State(); s.phase=phase; s.index=index; s.total=total; s.done=done; s.completed=completed; s.blm=blm; s.caskets.addAll(caskets); return s; }
        int item() { return phase==0?-1:phase==2?BOX:SCROLL; }
        void clear() { phase=total=done=0; index=-1; }
    }
    static State decode(byte[] bytes) {
        State s=new State(); if (bytes==null) return s;
        try (DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (in.readUnsignedByte()!=1) return null;
            s.phase=in.readUnsignedByte(); s.index=in.readByte(); s.total=in.readUnsignedByte(); s.done=in.readUnsignedByte(); s.completed=in.readInt(); s.blm=in.readUnsignedByte();
            int count=in.readUnsignedShort();
            if (s.phase<0 || s.phase>2 || s.completed<0 || s.blm<0 || s.blm>3 || count>128) return null;
            if (s.phase==0) { if (s.index!=-1 || s.total!=0 || s.done!=0) return null; }
            else if (s.index<0 || s.index>=STEPS.length || s.total<6 || s.total>8 || s.done>=s.total || s.phase==2 && s.done==0) return null;
            for (int c=0; c<count; c++) {
                int n=in.readUnsignedByte(); if (n!=6) return null;
                Item[] items=new Item[n];
                for (int i=0; i<n; i++) { items[i]=new Item(in.readInt(), in.readInt()); if (!Native950MasterRewards.valid(items[i])) return null; }
                s.caskets.add(items);
            }
            return in.available()==0?s:null;
        } catch (IOException | RuntimeException invalid) { return null; }
    }
    static byte[] encode(State s) {
        if (s==null || s.phase<0 || s.phase>2 || s.index<-1 || s.index>=STEPS.length || s.total<0 || s.total>8 || s.done<0 || s.done>7 || s.completed<0 || s.blm<0 || s.blm>3 || s.caskets.size()>128)
            throw new IllegalArgumentException("Invalid master trail");
        try {
            ByteArrayOutputStream bytes=new ByteArrayOutputStream(); DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(1); out.writeByte(s.phase); out.writeByte(s.index); out.writeByte(s.total); out.writeByte(s.done); out.writeInt(s.completed); out.writeByte(s.blm); out.writeShort(s.caskets.size());
            for (Item[] items : s.caskets) {
                if (items==null || items.length!=6) throw new IllegalArgumentException("Invalid master casket");
                out.writeByte(items.length);
                for (Item i : items) { if (!Native950MasterRewards.valid(i)) throw new IllegalArgumentException("Invalid master reward"); out.writeInt(i.getId()); out.writeInt(i.getAmount()); }
            }
            byte[] result=bytes.toByteArray();
            if (decode(result)==null) throw new IllegalArgumentException("Noncanonical master trail");
            return s.phase==0 && s.completed==0 && s.blm==0 && s.caskets.isEmpty()?null:result;
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
    }
    public static void validateSaved(byte[] data) throws IOException { if (decode(data)==null) throw new IOException("Invalid native master-clue economic state"); }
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
    public static boolean handlesItem(Player p, int id, int option) {
        return (id==SEALED || id==BOX || id==CASKET || id==SCROLL) && option==1;
    }
    public static void item(Player p, int slot, int id, int option) {
        if (!handlesItem(p, id, option) || !ready(p) || !selected(p, slot, id)) return;
        verifyCacheBindings();
        State s=read(p); if (s==null) { p.sendMessage("Your saved master trail is unavailable."); return; }
        if (id==SEALED) { start(p, slot, ThreadLocalRandom.current()::nextInt); return; }
        if (id==CASKET) { openCasket(p, slot); return; }
        if (s.phase==0 || s.item()!=id || source(p, s)!=slot) { p.sendMessage("That clue does not belong to your active master trail."); return; }
        if (id==BOX) {
            State next=s.copy(); next.phase=1;
            Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
            if (tx.remove(slot, 1) && tx.add(SCROLL, 1) && tx.commit(FEATURE_TAG, encode(next), true))
                p.sendMessage("Inside the scroll box you find another master clue.");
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
        throw new IllegalStateException("Master step weights have a hole");
    }
    static boolean start(Player p, int slot, IntUnaryOperator random) {
        if (!ready(p) || !selected(p, slot, SEALED)) return false;
        State old=read(p); if (old==null) return false;
        if (old.phase!=0) { p.sendMessage("You already have an active master trail. Check your backpack and bank."); return false; }
        if (countOwned(p, SCROLL)>0) { p.sendMessage("Finish or destroy your existing master clue first."); return false; }
        if (countOwned(p, BOX)>0) { p.sendMessage("Open or destroy your existing master scroll box first."); return false; }
        State next=old.copy(); next.phase=1; next.total=Native950LeagueRelics.clueTrailSteps(p,6,9,6+random.applyAsInt(3)); next.index=pick(random, -1);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p));
        if (!tx.remove(slot, 1) || !tx.add(SCROLL, 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        p.sendMessage("You open the sealed scroll. Read the clue to begin your master Treasure Trail.");
        return true;
    }
    static boolean complete(Player p, BooleanSupplier place, IntUnaryOperator random) {
        if (!ready(p) || !place.getAsBoolean()) return false;
        State old=read(p); int slot=source(p, old); if (old==null || old.phase!=1 || slot<0) return false;
        State next=old.copy(); next.done++; boolean last=next.done==next.total; int output;
        if (last) {
            if (next.caskets.size()>=128&&!Native950LeagueRelics.clueConnoisseur(p)) { p.sendMessage("Open some of your saved reward caskets before finishing another trail."); return false; }
            Native950MasterRewards.Roll loot=Native950MasterRewards.roll(p, old.blm, random);
            if (loot.items.length!=6) return false;
            next.caskets.add(loot.items); next.blm=loot.missed;
            if (Native950LeagueRelics.clueExtraCasket(p)) {
                Native950MasterRewards.Roll extra=Native950MasterRewards.roll(p, next.blm, random);
                if (extra.items.length==6) { next.caskets.add(extra.items); next.blm=extra.missed; }
            }
            next.completed=Math.min(Integer.MAX_VALUE-1, next.completed)+1; next.clear(); output=CASKET;
        } else {
            next.index=pick(random, old.index); next.phase=2; output=BOX;
        }
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && place.getAsBoolean());
        if (!tx.remove(slot, 1) || !tx.add(output, 1) || !tx.commit(FEATURE_TAG, encode(next), true)) return false;
        if (last) Native950LeaguesGlobal.masterClue(p);
        p.sendMessage(last?"Well done! You have completed a master Treasure Trail. Open your reward casket to claim its treasure."
                :"You have completed a clue step and found a scroll box.");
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
    /** A published skill riddle, finished by doing the action while that step is the active clue. */
    public static void skill(Player p, int action) {
        if (p == null || !ready(p)) return;
        State s=read(p);
        if (s==null || s.phase!=1 || STEPS[s.index].kind!=SKILL || STEPS[s.index].action!=action || source(p, s)<0) return;
        verifyCacheBindings();
        complete(p, () -> {
            State now=read(p);
            return ready(p) && now!=null && now.phase==1 && STEPS[now.index].kind==SKILL && STEPS[now.index].action==action && source(p, now)>=0;
        }, ThreadLocalRandom.current()::nextInt);
    }
    static boolean openCasket(Player p, int slot) {
        if (!ready(p) || !selected(p, slot, CASKET)) return false;
        State old=read(p);
        if (old==null || old.caskets.isEmpty() || countOwned(p, CASKET)>old.caskets.size()) { p.sendMessage("No saved reward belongs to that casket."); return false; }
        if (p.getInventory().getFreeSlots()<6) { p.sendMessage("Free at least six backpack spaces before opening this reward casket."); return false; }
        final long ownedCaskets=countOwned(p, CASKET);
        Native950Leprechaun.Tx tx=transaction(p, () -> ready(p) && p.getInventory().getFreeSlots()>=6 && countOwned(p, CASKET)==ownedCaskets);
        if (!tx.remove(slot, 1)) return false;
        Item[] loot=old.caskets.get(0);
        for (Item i : loot) if (!tx.add(i.getId(), i.getAmount())) { p.sendMessage("There is not enough room for all of this casket's rewards."); return false; }
        State next=old.copy(); next.caskets.remove(0);
        if (!tx.commit(FEATURE_TAG, encode(next), true)) return false;
        for (Item i : loot) Native950LeaguesGlobal.clueItem(p, i.getId(), 2);
        p.sendMessage("Your master Treasure Trail rewards:");
        for (Item i : loot) p.sendMessage(i.getAmount()+" x "+Native950Production.name(i.getId()));
        return true;
    }
    public static boolean tracksDestroy(int id) { return id==SEALED || id==BOX || id==CASKET || id==SCROLL; }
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
        String shown() { State s=read(player); return s==null || s.phase!=1 ? "" : STEPS[s.index].text; }
        @Override public void start() {
            item=player.getInventory().getItem(slot); state=Native950FeatureState.stored(player); origin=new WorldTile(player); controller=player.getControlerManager().getControler();
            State s=read(player); if (s==null || s.phase!=1) { end(); return; }
            sendDialogue(shown());
        }
        @Override public void run(int face, int component) {
            if (!ready(player) || !origin.matches(player) || controller!=player.getControlerManager().getControler() || state!=Native950FeatureState.stored(player) || player.getInventory().getItem(slot)!=item || !selected(player, slot, id)) { end(); return; }
            if (!menu) { if (face==1186 && component==8) { menu=true; sendOptionsDialogue("Master Treasure Trail", "Read the clue again", "Check progress", "Close"); } return; }
            if (face!=1188) return;
            if (component==8) { menu=false; sendDialogue(shown()); }
            else if (component==13) { State s=read(player); player.sendMessage("Master trail: "+s.done+" steps completed. Master trails contain 6 to 8 steps. Completed trails: "+s.completed+"."); end(); }
            else if (component==18) end();
        }
        @Override public void finish() {}
    }
}
