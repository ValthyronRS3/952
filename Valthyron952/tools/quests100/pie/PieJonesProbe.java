package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

/** Let Them Eat Pie round 2 survey: Head Farmer Jones's Trade through a real NPC click, and his store's Free! section. */
public final class PieJonesProbe {
    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Jones probe", Native950QLetThemEatPie.QUEST_KEY, new WorldTile(2888, 3466, 0), k -> {
            com.rs.utils.data.parsers.misc.ShopsDataParser.init();
            k.liveWorld(new WorldTile(2889, 3468, 0));
            NPC jones = k.npc(14860, new WorldTile(2889, 3468, 0));
            System.out.println("jones " + jones + " options " + java.util.Arrays.toString(new String[]{jones.getNative950MenuOption(1), jones.getNative950MenuOption(2), jones.getNative950MenuOption(3), jones.getNative950MenuOption(4), jones.getNative950MenuOption(5)}));
            System.out.println("channel " + k.p().getRealChannel() + " active " + (k.p().getRealChannel() != null && k.p().getRealChannel().isActive()));
            k.npc(jones, "Trade");
            System.out.println("player " + k.p() + " viewing " + Native950ShopUi.viewing(k.p()) + " chat " + k.chatSinceStep() + " dialogue " + k.f.dialogue());
            com.rs.game.player.content.shops.ShopViewer store = Native950ShopUi.viewing(k.p());
            for (int s = 0; s < 4; s++) System.out.println("free cell " + s + " = " + (store == null ? "-" : Native950FreeSamples.itemAt(k.p(), store, s)));
            if (store != null) {
                k.button(1265, Native950FreeSamples.FREE_GRID, 2, 1, 1942);
                System.out.println("after take: potatoes " + k.f.amount(1942) + " chat " + k.chatSinceStep());
                k.button(1265, Native950FreeSamples.FREE_GRID, 2, 1, 1942);
                System.out.println("after second take: potatoes " + k.f.amount(1942) + " chat " + k.chatSinceStep());
                k.closeModal();
                System.out.println("closed: viewing " + Native950ShopUi.viewing(k.p()));
            }
            System.out.println("after ticks viewing " + Native950ShopUi.viewing(k.p()) + " chat " + k.chatSinceStep());
            com.rs.game.player.Player p = k.p();
            System.out.println("shopId " + Native950Shops.shopId(14860) + " handles " + Native950Shops.handles(jones, 5) + " withinDistance " + p.withinDistance(jones, 2)
                    + " canInteract " + Native950NpcReach.canInteract(p, jones) + " locked " + p.isLocked() + " next " + p.getNextWorldTile() + " click5 " + p.getControlerManager().processNPCClick5(jones)
                    + " controller " + p.getControlerManager().getControler() + " dialogue " + p.getDialogueManager().getDialogue() + " refusal " + Native950QuestHooks.shopRefusal(p, jones));
            Native950Shops.interact(p, jones, 5);
            System.out.println("direct interact viewing " + Native950ShopUi.viewing(p));
            System.out.println("openShop " + com.rs.utils.data.parsers.misc.ShopsDataParser.openShop(p, 2072) + " viewing " + Native950ShopUi.viewing(p));
            k.summary("probe");
        });
    }
}
