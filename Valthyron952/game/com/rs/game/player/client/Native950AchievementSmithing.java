package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.TemporaryAttributes.Key;
import java.util.UUID;

/** Project-local history travels through the existing unique-item save/bank codec. */
final class Native950AchievementSmithing {
    private static final long SEEN=1L<<18, FAILED=1L<<19, SUPERHEAT_CYCLE=1L<<20;
    /** One uninterrupted 0-to-full heat cycle using only the paid Superheat Item spell. */
    static void heated(Player p,Native950SmithingProject project,int before,boolean magic){
        int product=project.productId;
        if(product<45779||product>45804||(product-45779)%5!=0)return;
        UUID id=(UUID)project.item.getAttributes().get(Key.ITEM_UUID);long bits=id.getLeastSignificantBits();
        if(!magic)bits&=~SUPERHEAT_CYCLE;
        else if(before==0)bits|=SUPERHEAT_CYCLE;
        project.item.getAttributes().put(Key.ITEM_UUID,new UUID(id.getMostSignificantBits(),bits));
        if(magic&&(bits&SUPERHEAT_CYCLE)!=0&&project.heat>=project.maximumHeat)Native950AchievementEvents.mark(p,2870,0);
    }
    static void strike(Player p,Native950SmithingProject project,int afterHeat){
        Item item=project.item;UUID id=(UUID)item.getAttributes().get(Key.ITEM_UUID);long bits=id.getLeastSignificantBits();
        if((bits&SEEN)==0&&project.progress>0)bits|=FAILED; // Older partially-worked items have no proven history.
        bits|=SEEN;
        int cap=project.unbonusedCap(p);
        if(project.heat*3<cap*2||afterHeat*3<cap*2)bits|=FAILED;
        item.getAttributes().put(Key.ITEM_UUID,new UUID(id.getMostSignificantBits(),bits));
    }
    static void completed(Player p,Native950SmithingProject project,Native950SmithingAssets.Row row){
        UUID id=(UUID)project.item.getAttributes().get(Key.ITEM_UUID);
        if(row.level>=60&&(id.getLeastSignificantBits()&(SEEN|FAILED))==SEEN)Native950AchievementEvents.mark(p,2869,0);
        if(row.burial&&row.set&&Native950SmithingWorkshop.inWorkshop(p))Native950AchievementEvents.mark(p,2874,0);
        Native950LeaguesGlobal.smithed(p,row.id,row.bar,row.quantity);
    }
    private Native950AchievementSmithing(){}
}
