package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/** Current RS3 defender chain; the paid guild visit owns the eligible drop tier. */
public final class Native950Defenders {
    private Native950Defenders() { }
    public static final int BRONZE=8844,IRON=8845,STEEL=8846,BLACK=8847,MITHRIL=8848,ADAMANT=8849,RUNE=8850,DRAGON=20072;
    static final int[] CHAIN={BRONZE,IRON,STEEL,BLACK,MITHRIL,ADAMANT,RUNE,DRAGON};
    static int index(int id){for(int i=0;i<CHAIN.length;i++)if(CHAIN[i]==id)return i;return -1;}
    static boolean carried(Player p,int id){return p.getInventory().containsItem(id,1)||p.getEquipment().getShieldId()==id;}
    static int highest(Player p){for(int i=CHAIN.length-1;i>=0;i--)if(carried(p,CHAIN[i]))return CHAIN[i];return -1;}
    static int after(int id){return CHAIN[Math.min(CHAIN.length-1,index(id)+1)];}
    static int nextTier(Player p){return after(highest(p));}
    public static boolean isCyclops(NPC npc){return Native950WarriorsGuild.isCyclops(npc);}
    public static Item roll(NPC npc,Player owner){return Native950WarriorsGuild.roll(npc,owner,java.util.concurrent.ThreadLocalRandom.current()::nextInt);}
}