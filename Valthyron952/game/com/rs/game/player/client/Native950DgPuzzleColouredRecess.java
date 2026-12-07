package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.ForceMovement;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

/**
 * Coloured recess (RuneScape Wiki, <i>Dungeoneering/Puzzles#Coloured recess</i>): "These rooms contains 4 coloured recesses; a
 * green, purple, blue and yellow one. One of the walls contains vials. There are 4 blocks around the room ... It requires
 * Strength and Herblore ... Push or pull all 4 blocks onto the nearest coloured recess. Then take all 4 coloured vials from
 * the wall. Use the coloured vials on the block placed on the corresponding recess, and the doors will unlock. If you put
 * the wrong vial into a block, you will have to recolour it ... a random effect will happen to you." Template column 68:
 * recesses blue (5,10), green (10,10), yellow (10,5), violet (5,5); the shelves ("Mix Blue/Green/Yellow/Violet") on the east
 * wall; the four "Block" NPCs (13024/13029/13034/13039/13044, coloured + 1..4) start on their recess (25%) or a cardinally adjacent free tile (May 2026 remaster).
 * Moving a block needs the room's Strength level, mixing a vial its Herblore level; a mix fails one time in five
 * ("The vial reacts explosively", the original rate).
 */
final class Native950DgPuzzleColouredRecess extends Native950DgPuzzle {
    static final int[] SHELVES = {35243, 35242, 35241, 35245, 35246}, BLOCK = {13024, 13029, 13034, 13039, 13044};
    static final int[][] RECESS = {{5, 10}, {10, 10}, {10, 5}, {5, 5}};
    static final int[] VIALS = {19869, 19871, 19873, 19875};
    static final String[] COLOURS = {"blue", "green", "yellow", "violet"};
    static { for (int v : VIALS) Native950DgPuzzles.ITEMS.add(v); }
    static int[] npcIds() { int[] out = new int[25]; int n = 0; for (int b : BLOCK) for (int c = 0; c <= 4; c++) out[n++] = b + c; return out; }

    final NPC[] blocks = new NPC[4];

    Native950DgPuzzleColouredRecess(Native950DgFloor f, Native950DgFloor.RoomState rs, int type, int order) { super(f, rs, type, order); }

    @Override void open() {
        final int[][] directions={{-1,0},{0,1},{1,0},{0,-1}};
        for (int i=0;i<4;i++) {
            int tx=RECESS[i][0],ty=RECESS[i][1];
            if (random().nextInt(4)!=0) {
                int first=random().nextInt(4);boolean found=false;
                for(int n=0;n<4;n++) {
                    int[] d=directions[(first+n)%4];WorldTile t=tile(tx+d[0],ty+d[1]);
                    if(!World.isFloorFree(0,t.getX(),t.getY())||occupied(t))continue;
                    tx+=d[0];ty+=d[1];found=true;break;
                }
                if(!found)throw new IllegalStateException("No adjacent recess tile in the verified room");
            }
            blocks[i]=spawnNpc(BLOCK[theme],tx,ty);
        }
    }
    boolean occupied(WorldTile t) { for (NPC b : blocks) if (b != null && b.matches(t)) return true; return false; }
    int colour(NPC b) { return b.getId() - BLOCK[theme] - 1; }

    @Override boolean claimsObject(WorldObject o, int option) { return o.getId()==SHELVES[theme]&&option>=1&&option<=5; }
    final class Source {
        final Player player;final WorldObject shelves;final WorldTile origin;final Object channel,controller,action;
        Source(Player p,WorldObject o){player=p;shelves=o;origin=new WorldTile(p);channel=p.getRealChannel();controller=p.getControlerManager().getControler();action=p.getActionManager().getAction();}
        boolean current(){Player p=player;return Native950QuestExchange.ready(p)&&!f.ended&&Native950DgFloor.of(p)==f&&inRoom(p)
                &&origin.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()
                &&action==p.getActionManager().getAction()&&World.getObjectWithType(shelves,shelves.getType())==shelves
                &&Native950Mining.inReach(p,shelves)&&!p.getInterfaceManager().containsInterfaceAtParent(1477,736);}
    }
    @Override void object(Player p,WorldObject o,int option) {
        final Source source=new Source(p,o);if(!source.current())return;
        if(option>=2&&option<=5){mix(source,option-2);return;}
        p.getDialogueManager().startDialogue(new Dialogue(){
            @Override public void start(){sendOptionsDialogue("Mix which liquid?","Blue.","Green.","Yellow.","Violet.","All.");}
            @Override public void run(int face,int button){
                if(p.getDialogueManager().getDialogue()!=this)return;
                end();if(face!=1188||!source.current())return;
                int row=button==OPTION_1?0:button==OPTION_2?1:button==OPTION_3?2:button==OPTION_4?3:button==OPTION_5?4:-1;
                if(row==4){for(int c=0;c<VIALS.length&&source.current();c++)if(!p.getInventory().containsItem(VIALS[c],1))mix(source,c);}
                else if(row>=0)mix(source,row);
            }
            @Override public void finish(){}
        });
    }
    void mix(Source source,int colour){
        if(colour<0||colour>=VIALS.length||!source.current())return;Player p=source.player;
        String need=need(p,Skills.HERBLORE,"mix this liquid");
        if(need!=null){p.sendMessage(need);return;}
        if(!p.getInventory().hasFreeSlots()){p.sendMessage("You need a free backpack slot for the vial.");return;}
        p.setNextAnimation(new Animation(832));
        if(random().nextInt(5)==0){p.sendMessage("The vial reacts explosively as you pick it up.");Native950DgSkillerEffects.hurt(p,0.25);return;}
        Native950QuestExchange.exchange(p,new Item[0],new Item[]{new Item(VIALS[colour],1)},
                (java.util.function.IntSupplier)()->0,()->source.current()&&has(p,Skills.HERBLORE),()->xp(p,Skills.HERBLORE));
    }

    @Override boolean claimsNpc(NPC n, int option) { return (option == 1 || option == 3) && super.claimsNpc(n, option); }
    @Override void npc(Player p, NPC n, int option) {
        String need = need(p, Skills.STRENGTH, "move the block");
        if (need != null) { p.sendMessage(need); return; }
        boolean push = option == 1;
        int dx = push ? n.getX() - p.getX() : p.getX() - n.getX(), dy = push ? n.getY() - p.getY() : p.getY() - n.getY();
        if (Math.abs(dx) + Math.abs(dy) != 1) { p.sendMessage("You need to stand next to the block to move it."); return; }
        WorldTile nTarget = n.transform(dx, dy, 0), pTarget = p.transform(dx, dy, 0);
        int[] at = template(nTarget);
        if (at == null || at[0] < 4 || at[0] > 11 || at[1] < 4 || at[1] > 11) { p.sendMessage("You cannot push the block there."); return; }
        if (!World.isFloorFree(0, nTarget.getX(), nTarget.getY()) || !push && !World.isFloorFree(0, pTarget.getX(), pTarget.getY())) { p.sendMessage("Something is blocking the way."); return; }
        if (occupied(nTarget) || !push && occupied(pTarget)) { p.sendMessage("A block is blocking the way."); return; }
        for (Player m : f.members) if (m != p && m.matches(nTarget)) { p.sendMessage("A party member is blocking the way."); return; }
        xp(p, Skills.STRENGTH);
        p.lock(2);
        n.resetWalkSteps();
        n.addWalkSteps(nTarget.getX(), nTarget.getY(), 1, false);
        p.resetWalkSteps();
        p.setNextForceMovement(new ForceMovement(pTarget, 1, dx > 0 ? ForceMovement.EAST : dx < 0 ? ForceMovement.WEST : dy > 0 ? ForceMovement.NORTH : ForceMovement.SOUTH));
        p.setNextAnimation(new Animation(3065));
        pending = 2;
    }
    private int pending;
    @Override void tick() { if (pending > 0 && --pending == 0) check(); }

    @Override boolean claimsItemOnNpc(NPC n, int itemId) { return NPCS.get(n) == this && vial(itemId) >= 0; }
    static int vial(int itemId) { for (int i = 0; i < VIALS.length; i++) if (VIALS[i] == itemId) return i; return -1; }
    @Override void itemOnNpc(Player p, NPC n, int slot, int itemId) {
        int c = vial(itemId);
        Item held = p.getInventory().getItem(slot);
        if (c < 0 || held == null || held.getId() != itemId) return;
        boolean recolour = n.getId() != BLOCK[theme];
        p.getInventory().items.set(slot, null); p.getInventory().refresh();
        p.setNextAnimation(new Animation(832));
        // native NPCs do not transform: the coloured block replaces the plain one on its tile
        for (int i = 0; i < blocks.length; i++) if (blocks[i] == n) blocks[i] = replaceNpc(n, BLOCK[theme] + c + 1);
        if (recolour) mishap(p);
        check();
    }
    /** Recolouring a block: one of the wiki's random effects (a moderate hit, or being frozen solid for a while). */
    private void mishap(Player p) {
        if (random().nextBoolean()) { p.sendMessage("You fail to mix the compounds correctly, resulting in an alchemical accident."); Native950DgSkillerEffects.hurt(p, 0.25); }
        else { p.sendMessage("The reaction is violently endothermic, freezing you solid!"); p.lock(16); hurt(p, 0.1); }
    }
    void check() {
        if (solved) return;
        for (NPC b : blocks) {
            if (b == null) return;
            int[] at = template(b);
            int c = colour(b);
            if (at == null || c < 0 || RECESS[c][0] != at[0] || RECESS[c][1] != at[1]) return;
        }
        solve();
    }
}
