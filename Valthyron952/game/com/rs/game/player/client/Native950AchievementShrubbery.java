package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

/** Second Shrubbery, Wiki revision 36637058: use raw or cooked herring on a tree. */
final class Native950AchievementShrubbery {
    static boolean accepts(Player p,WorldObject tree,int item) {
        if(item!=345&&item!=347)return false;
        Native950WoodcuttingTables.Tree row=Native950Woodcutting.row(p,tree);
        if(row==null)return false;
        // The Woodcutting table also contains ivy, bamboo and crystal shards; those are not trees.
        return !row.familyName.endsWith("_ivy")&&!row.familyName.equals("bamboo")&&!row.familyName.equals("crystal");
    }
    /** Called after the item-on-scenery router's controller, target and selected-item guards. */
    static void use(Player p,WorldObject tree,int slot,int item) {
        if(p==null||!p.isNative950()||!p.isActive()||p.hasFinished()||p.isDead()||p.isLocked()
                ||p.getNextWorldTile()!=null||p.hasWalkSteps()||!accepts(p,tree,item)
                ||!Native950Woodcutting.current(tree)||!Native950Woodcutting.inReach(p,tree)
                ||slot<0||slot>=28)return;
        Item fish=p.getInventory().getItem(slot);
        if(fish==null||fish.getId()!=item||fish.getAmount()<1||!Native950ItemState.supported(fish))return;
        Native950AchievementEvents.mark(p,354,0);
        p.sendMessage("You try to cut down the tree with your herring.");
    }
    private Native950AchievementShrubbery(){}
}
