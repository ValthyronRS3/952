package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.Utils;

import java.util.function.IntConsumer;
import java.util.function.BooleanSupplier;

/**
 * BIG8P2 "dnd": the retail skill-selection screen (interface 1263, the XP lamp screen of {@link Native950XpLamps}) for
 * the D&amp;D reward items that retail reads through it - Troll Invasion and Rush of Blood reward books ("Read"), the
 * black pearl ("Crack"), effigy lamps and stars, dragonkin lamps and stars - instead of pass 1's chatbox menus.
 *
 * <p>The screen is opened with exactly {@link Native950XpLamps#open}'s packets (the cache pins are the lamp screen's,
 * checked by {@link Native950XpLamps#verify}): script 785 is given the item id and skill code 0 ("choose"), the client
 * draws the skills and sends the chosen skill code on 1263:74. The server keeps the rules: the item must still be in
 * its slot, the skill must be one the item allows (otherwise "That item cannot grant XP in this skill." and the screen
 * stays), and the reward runs once. The XP preview the client prints comes from the item's own params and may not
 * match a book's formula (live check). Routed from the top of {@link Native950XpLamps#handle} (one marked line each).
 */
final class Native950DndSkillChoice {
    static final int INTERFACE = Native950XpLamps.INTERFACE, ROOT = Native950XpLamps.ROOT, HOST = Native950XpLamps.HOST, WRAPPER = Native950XpLamps.WRAPPER;
    /** Native950XpLamps' component and client-code rows, indexed by engine skill id. */
    private static final int[] COMPONENTS = {14, 26, 20, 16, 32, 38, 44, 36, 48, 46, 30, 42, 40, 24, 18, 28, 22, 34, 52, 54, 50, 58, 56, 60, 62, 64, 66, 68, 69};
    private static final int[] CODES = {1, 5, 2, 6, 3, 7, 4, 16, 18, 19, 15, 17, 11, 14, 13, 9, 8, 10, 20, 21, 12, 23, 22, 24, 25, 26, 27, 28, 29};
    private static final Object STATE = new Object();

    private static final class State {
        final int slot, id; final Item item; final int[] allowed; final IntConsumer chosen; final long opened; final BooleanSupplier current;
        State(Player p, int slot, int id, int[] allowed, IntConsumer chosen) {
            this(slot,id,p.getInventory().getItem(slot),allowed,chosen,null);
        }
        State(int slot,int id,Item item,int[] allowed,IntConsumer chosen,BooleanSupplier current) {
            this.slot=slot;this.id=id;this.item=item;this.allowed=allowed;this.chosen=chosen;this.current=current;this.opened=Utils.currentTimeMillis();
        }
    }
    private Native950DndSkillChoice() { }

    static boolean isOpen(Player p) {
        return p != null && p.getTemporaryAttributtes().get(STATE) instanceof State && p.getInterfaceManager().getInterfaceParentId(INTERFACE) == ((ROOT << 16) | HOST);
    }

    /**
     * Opens the screen for the item in {@code slot}; {@code chosen} runs once with the engine skill id. Falls back to the
     * chatbox chooser when the player has no live channel (headless callers) or the screen is busy.
     */
    static void open(Player p, int slot, int itemId, String question, int[] allowed, IntConsumer chosen) {
        Item item = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (item == null || item.getId() != itemId) { int s = p.getInventory().getItems().lookupSlot(itemId); if (s < 0) return; slot = s; }
        open(p,itemId,question,allowed,chosen,new State(p,slot,itemId,allowed,chosen));
    }

    /** Bank or other storage rewards keep custody in their owner rather than moving a token into the backpack. */
    static void open(Player p,int displayItem,String question,int[] allowed,BooleanSupplier current,IntConsumer chosen) {
        if(current==null||!current.getAsBoolean())return;
        open(p,displayItem,question,allowed,chosen,new State(-1,displayItem,null,allowed,chosen,current));
    }

    private static void open(Player p,int itemId,String question,int[] allowed,IntConsumer chosen,State state) {
        io.netty.channel.Channel c = p.getRealChannel();
        boolean screen;
        try { Native950XpLamps.verify(); screen = c != null && c.isActive() && !Native950XpLamps.isOpen(p); }
        catch (RuntimeException unpinned) { screen = false; }
        if (!screen) { Native950Dnd.talk(p, Native950QuestScript.steps(Native950Dnd.chooseSkill(question, allowed, chosen))); return; }
        p.getTemporaryAttributtes().put(STATE, state);
        c.write(Native950Packets.runClientScript(11145, 560, 382, 0, 0, (ROOT << 16) | WRAPPER));
        c.write(Native950Packets.runClientScript(11145, 560, 366, 0, 0, (ROOT << 16) | HOST));
        c.write(Native950Packets.openSub(ROOT, HOST, INTERFACE, false)); p.getInterfaceManager().registerNativeOpen(INTERFACE, ROOT, HOST);
        c.write(Native950Packets.hideInterface(ROOT, WRAPPER, false));
        for (int component : COMPONENTS) c.write(Native950Packets.interfaceEvents(INTERFACE, component, -1, -1, 2));
        c.write(Native950Packets.interfaceEvents(INTERFACE, 74, 1, 29, 1));
        c.write(Native950Packets.interfaceEvents(INTERFACE, 82, -1, -1, 1));
        c.write(Native950Packets.interfaceEvents(INTERFACE, 91, -1, -1, 2));
        c.write(Native950Packets.runClientScript(785, 1, 1, itemId, 0, question));
        c.write(Native950Packets.runClientScript(1364));
    }

    static boolean allows(State s, int skill) { for (int a : s.allowed) if (a == skill) return true; return false; }
    /** DIALOGUE-UI: the skills the open chooser allows (engine ids), or none. */
    static int[] allowed(Player p) { Object v = p == null ? null : p.getTemporaryAttributtes().get(STATE); return v instanceof State && isOpen(p) ? ((State) v).allowed.clone() : new int[0]; }
    /** The client skill code the screen answers on 1263:74 for engine skill {@code skill}. */
    static int code(int skill) { return CODES[skill]; }

    /** Button clicks on 1263 while this chooser owns it (skill icons are client-local; 91 closes). */
    static boolean handle(Player p, Native950Actions.InterfaceAction a) {
        if (a.interfaceId() != INTERFACE || !isOpen(p)) return false;
        if (a.componentId() == 91) close(p);
        return true;
    }

    /** The confirmation (1263:74, slot = the client's skill code) or cancel (1263:82). */
    static boolean handle(Player p, Native950Actions.DialogueClickAction a) {
        if (a.interfaceId() != INTERFACE || !isOpen(p)) return false;
        if (a.componentId() == 82 && a.slot() == -1) { close(p); return true; }
        if (a.componentId() != 74) return true;
        int skill = -1; for (int i = 0; i < CODES.length; i++) if (CODES[i] == a.slot()) skill = i;
        if (skill < 0) return true;
        State s = (State) p.getTemporaryAttributtes().get(STATE);
        Item now = s.slot<0?null:p.getInventory().getItem(s.slot);
        if (s.current!=null?!s.current.getAsBoolean():now == null || now != s.item || now.getId() != s.id) { p.sendMessage("That item has changed."); close(p); return true; }
        if (!allows(s, skill)) { p.sendMessage("That item cannot grant XP in this skill."); return true; }
        if (p.isXpLocked()) { p.sendMessage("Unlock your experience gains first."); return true; }
        if (p.getSkills().getXp(skill) >= Skills.MAXIMUM_EXP) { p.sendMessage("You already have the maximum XP in this skill."); return true; }
        close(p);
        s.chosen.accept(skill);
        return true;
    }

    static void closeModal(Player p) {
        Object v = p == null ? null : p.getTemporaryAttributtes().get(STATE);
        if (v instanceof State && isOpen(p) && Utils.currentTimeMillis() - ((State) v).opened >= 1500) close(p);
    }

    static void close(Player p) {
        if (p == null) return;
        boolean owned = isOpen(p);
        p.getTemporaryAttributtes().remove(STATE);
        if (!owned) return;
        p.getInterfaceManager().unregisterNativeOpen(INTERFACE);
        io.netty.channel.Channel c = p.getRealChannel();
        if (c == null) return;
        c.write(Native950Packets.closeSub(ROOT, HOST)); c.write(Native950Packets.hideInterface(ROOT, WRAPPER, true));
        c.write(Native950Packets.runClientScript(8389)); c.write(Native950Packets.runClientScript(1364));
    }
}
