package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.ArrayList;
import java.util.List;

/**
 * Fishing ferret (RuneScape Wiki, <i>Dungeoneering/Puzzles#Fishing ferret</i>): "A ferret is on an island surrounded by water
 * with a fishing spot in it. Players must catch and cook vile fish on the provided fire. Players then must throw the cooked
 * fish onto tiles in the island, leading the ferret to the pressure plate and avoiding holes. ... It requires Fishing, Cooking,
 * and Ranged." Solution notes: feathers are the bait; a failed catch may be "a 'hilarious' accident" with damage; a failed cook
 * loses the raw fish; the May 2026 patch limits Fishing XP to the first catch and makes fishing repeat; "no Ranged experience"; "Ferrets can, and will
 * move diagonally ... diagonally to its direction before heading straight"; the ferret follows the fish "in the order in
 * which you are throwing" them.
 *
 * <p>Template column 32: the 7 x 7 island of tiles and holes at (5..11, 5..11), the fishing spot (10,3) and the fire (5,1).
 * The original engine puts the ferret on one island corner and a pressure plate on the opposite one; a ferret that walks
 * onto a hole falls through, returns to its corner and the thrown fish are lost. Cooking succeeds as other Daemonheim
 * cooking does (always from 20 levels above the room's requirement, else 55% - the shortfall); a catch has a one-in-eight
 * accident (30% of the catcher's life points).</p>
 */
final class Native950DgPuzzleFishingFerret extends Native950DgPuzzle {
    static final int FERRET = 11007, RAW = 17374, VILE = 17375, FEATHER = 17796, FIRE = 49940;
    static final int[] SPOT = {49561, 49562, 49563, 54298, 35347}, TILE = {49546, 49547, 49548, 54293, 35293}, PLATE = {49555, 49557, 49559, 54296, 54297};
    static final int[][] CORNERS = {{5, 5, 11, 11}, {11, 5, 5, 11}};
    static { Native950DgPuzzles.ITEMS.add(RAW); Native950DgPuzzles.ITEMS.add(VILE); }
    static int[] objectIds() { int[] out = new int[16]; int n = 0; for (int[] a : new int[][]{SPOT, TILE, PLATE}) for (int id : a) out[n++] = id; out[n] = FIRE; return out; }

    NPC ferret;
    WorldTile start, plate;
    final List<FloorItem> fish = new ArrayList<FloorItem>();
    int falling, catches;
    final java.util.Map<Player,Boolean> rewarded=new java.util.IdentityHashMap<Player,Boolean>();

    Native950DgPuzzleFishingFerret(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    /** The original engine puts no ordinary monsters in this room. */
    @Override boolean monsters() { return false; }
    @Override void open() {
        int[] c = CORNERS[random().nextInt(2)];
        boolean invert = random().nextBoolean();
        int sx = invert ? c[2] : c[0], sy = invert ? c[3] : c[1], px = invert ? c[0] : c[2], py = invert ? c[1] : c[3];
        spawn(PLATE[theme], 22, 0, px, py);
        spawn(TILE[theme], 22, 0, sx, sy);
        plate = tile(px, py); start = tile(sx, sy);
        ferret = spawnNpc(FERRET, sx, sy);
    }

    /** A tile of the island the ferret may stand on, or false for holes and water. */
    boolean safe(WorldTile t) {
        WorldObject o = World.getObjectWithType(t, 22);
        return o != null && (o.getId() == TILE[theme] || o.getId() == PLATE[theme]);
    }
    boolean hole(WorldTile t) { WorldObject o = World.getObjectWithType(t, 22); return o != null && "Hole".equals(o.getDefinitions().name); }

    // ------------------------------------------------------------------ fishing and cooking
    @Override boolean claimsObject(WorldObject o, int option) { return option == 1 && (o.getId() == SPOT[theme] || o.getId() == FIRE); }
    final class Source {
        final Player player;final WorldObject object;final WorldTile origin;final Object channel,controller;final Native950Containers containers;
        Source(Player p,WorldObject o){player=p;object=o;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();containers=Native950Skilling.containers(p);}
        boolean current(){Player p=player;return Native950QuestExchange.ready(p)&&!f.ended&&Native950DgFloor.of(p)==f&&inRoom(p)
                &&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
                &&containers!=null&&containers==Native950Skilling.containers(p)&&containers.ownsInventory(p)
                &&World.getObjectWithType(object,object.getType())==object&&Native950Mining.inReach(p,object)
                &&!p.getDialogueManager().hasDialogue()&&!p.getInterfaceManager().containsInterfaceAtParent(1477,736);}
    }
    @Override void object(Player p,WorldObject o,int option){
        if(o.getId()==FIRE){cook(p,o,p.getInventory().getItems().getThisItemSlot(RAW));return;}
        Source source=new Source(p,o);if(!source.current())return;
        p.getActionManager().setAction(new Fishing(source));
    }
    final class Fishing extends Action {
        final Source source;
        Fishing(Source source){this.source=source;}
        boolean eligible(Player p,boolean feedback){
            if(p!=source.player||!source.current())return false;
            String refusal=need(p,Skills.FISHING,"catch a raw vile fish");
            if(refusal==null&&!Native950QuestExchange.ordinaryHeld(p,FEATHER,1))refusal="You need some feathers to fish here.";
            if(refusal==null&&!p.getInventory().hasFreeSlots())refusal="You need a free backpack slot for the fish.";
            if(refusal!=null&&feedback)p.sendMessage(refusal);
            return refusal==null;
        }
        @Override public boolean start(Player p){if(!eligible(p,true))return false;p.setNextAnimation(new Animation(622));setActionDelay(p,1);return true;}
        @Override public boolean process(Player p){return eligible(p,false);}
        @Override public int processWithDelay(Player p){
            if(!process(p))return -1;
            p.setNextAnimation(new Animation(622));
            if(random().nextInt(8)==0){p.sendMessage("You have a hilarious fishing accident that one day you'll tell your grandchildren about.");hurt(p,0.3);return 1;}
            boolean success=Native950QuestExchange.exchange(p,new Item[]{new Item(FEATHER,1)},new Item[]{new Item(RAW,1)},
                    (java.util.function.IntSupplier)()->catches,()->p.getActionManager().getAction()==this&&process(p),()->{
                        catches++;
                        if(rewarded.put(p,Boolean.TRUE)==null){double experience=requirement(Skills.FISHING)*5+10;p.getSkills().addXp(Skills.FISHING,experience);p.getSkills().addXp(Skills.DUNGEONEERING,experience*0.1);}
                    });
            if(!success)return p.getActionManager().getAction()==this?-1:0;
            p.sendMessage("You catch a fish. By Jove, it smells bad!");return 1;
        }
        @Override public void stop(Player p){p.setNextAnimation(new Animation(-1));}
    }
    @Override boolean claimsItemOnObject(WorldObject o, int itemId) {
        return itemId == RAW && o.getId() == FIRE || itemId == VILE && (o.getId() == TILE[theme] || o.getId() == PLATE[theme] || hole(o));
    }
    @Override void itemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (itemId == RAW) cook(p, o, slot);
        else throwAt(p, o, slot, itemId);
    }
    void cook(Player p,WorldObject fire,int slot){
        Item raw=slot<0?null:p.getInventory().getItem(slot);
        if(raw==null||raw.getId()!=RAW){p.sendMessage("You have no raw vile fish to cook.");return;}
        Source source=new Source(p,fire);Object action=p.getActionManager().getAction();if(!source.current())return;
        String refusal=need(p,Skills.COOKING,"cook a raw vile fish");if(refusal!=null){p.sendMessage(refusal);return;}
        int shortfall=Math.max(0,requirement(Skills.COOKING)+20-p.getSkills().getLevel(Skills.COOKING));
        boolean burned=shortfall>0&&random().nextInt(100)>=55-shortfall;
        if(!Native950QuestExchange.exchangeSlot(p,slot,RAW,burned?new Item[0]:new Item[]{new Item(VILE,1)},
                (java.util.function.IntSupplier)()->0,()->source.current()&&p.getActionManager().getAction()==action&&has(p,Skills.COOKING),()->{
                    if(!burned){p.getSkills().addXp(Skills.COOKING,1);p.getSkills().addXp(Skills.DUNGEONEERING,0.1);}
                }))return;
        p.setNextAnimation(new Animation(897));p.lock(2);
        p.sendMessage(burned?"You burn the fish so spectacularly there is nothing left of it.":"You successfully cook the vile fish.");
    }

    // ------------------------------------------------------------------ throwing
    @Override boolean throwsAt(Player p, WorldObject o, int itemId) { return claimsItemOnObject(o, itemId) && itemId == VILE; }
    @Override void throwAt(Player p, WorldObject o, int slot, int itemId) {
        if (solved) { p.sendMessage("I know it smells, but littering is wrong!"); return; }
        if (!inRoom(p)) { p.sendMessage("You are too far away to throw the fish there."); return; }
        if (hole(o)) { p.sendMessage("The ferret would never go there."); return; }
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != VILE) return;
        String need = need(p, Skills.RANGE, "throw a vile fish");
        if (need != null) { p.sendMessage(need); return; }
        p.getInventory().items.set(slot, null); p.getInventory().refresh();
        p.lock(2);
        p.faceObject(o);
        p.setNextAnimation(new Animation(13325));
        p.setNextGraphics(new Graphics(2521));
        for (Player m : inRoom()) Native950Projectiles.sendTo(m, p, new WorldTile(o.getX(), o.getY(), o.getPlane()), 2522);
        p.sendMessage("You throw the fish.");
        FloorItem item = World.addGroundItem(new Item(VILE), new WorldTile(o.getX(), o.getY(), o.getPlane()), null, false, -1, 2, -1, false);
        if (item != null) { item.markNative950(); fish.add(item); }
    }

    private static boolean present(FloorItem item) {
        return item != null && World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().stream().anyMatch(x -> x == item);
    }
    private void clearFish() {
        for (FloorItem item : fish) if (present(item)) World.getRegion(item.getTile().getRegionId()).getGroundItemsSafe().removeIf(x -> x == item);
        fish.clear();
    }

    @Override void tick() {
        if (ferret == null || solved) return;
        if (falling > 0) {
            if (--falling == 0) {
                ferret.resetWalkSteps();
                ferret.setNextWorldTile(start);
                ferret.setNextAnimation(new Animation(-1));
                clearFish();
            }
            return;
        }
        if (hole(ferret)) {
            ferret.resetWalkSteps();
            ferret.setNextAnimation(new Animation(13797));
            message("The ferret falls down a hole!");
            falling = 1;
            return;
        }
        if (ferret.hasWalkSteps()) return;
        if (ferret.matches(plate)) { clearFish(); solve(); return; }
        fish.removeIf(x -> !present(x));
        if (fish.isEmpty()) return;
        FloorItem next = fish.get(0);
        if (ferret.matches(next.getTile())) {
            World.getRegion(next.getTile().getRegionId()).getGroundItemsSafe().removeIf(x -> x == next);
            fish.remove(0);
            return;
        }
        ferret.addWalkSteps(next.getTile().getX(), next.getTile().getY(), 16, false);
    }
    @Override String completeMessage() { return "You hear a click as the ferret steps on the pressure plate. All the doors in the room are now unlocked."; }
    @Override void end() { super.end(); clearFish(); }

    /** The tiles a ferret walks from one tile to another: diagonally until in line, then straight (the NPC walk). */
    static List<WorldTile> walk(WorldTile from, WorldTile to) {
        List<WorldTile> out = new ArrayList<WorldTile>();
        int x = from.getX(), y = from.getY();
        while (x != to.getX() || y != to.getY()) {
            x += Integer.signum(to.getX() - x); y += Integer.signum(to.getY() - y);
            out.add(new WorldTile(x, y, from.getPlane()));
        }
        return out;
    }
}
