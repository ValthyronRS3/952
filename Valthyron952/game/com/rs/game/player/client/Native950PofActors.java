package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Cache-pinned farm actors owned by the PoF populators, never an ID-wide admission rule. */
final class Native950PofActors {
    private Native950PofActors() { }
    private static final Map<NPC,int[]> OWNED = new IdentityHashMap<>();
    static final int[][] ROWS = rows();
    private static boolean verified;
    private static int[][] rows() {
        List<int[]> rows = new ArrayList<>();
        for (int[] row : Native950PofData.STATIC_NPCS) rows.add(row.clone());
        for (int k=0;k<Native950PofData.BUYER_NPCS.length;k++) rows.add(new int[]{Native950PofData.BUYER_NPCS[k],Native950PofData.BUYER_TILES[k][0],Native950PofData.BUYER_TILES[k][1]});
        rows.add(new int[]{Native950PofFarmhands.CALLIA_NPC,Native950PofFarmhands.TILES[0][0],Native950PofFarmhands.TILES[0][1]});
        rows.add(new int[]{Native950PofFarmhands.ADAM_NPC,Native950PofFarmhands.TILES[1][0],Native950PofFarmhands.TILES[1][1]});
        for(int k=0;k<3;k++) rows.add(new int[]{Native950PofGuild.REQUESTERS[k],Native950PofGuild.REQUESTER_TILES[k][0],Native950PofGuild.REQUESTER_TILES[k][1]});
        rows.add(new int[]{Native950PofGuild.MAMI_NPC,Native950PofGuild.MAMI_TILE[0],Native950PofGuild.MAMI_TILE[1]});
        return rows.toArray(new int[rows.size()][]);
    }
    static synchronized void verify() {
        if(verified)return;
        Native950QuestPinFile.verify("/native950/pof-native-actors-950.properties");
        verified=true;
    }
    /** Called only after this populator has successfully created and registered this exact entity. */
    static void register(NPC npc) {
        verify();
        for(int[]row:ROWS)if(matches(npc,row)){OWNED.put(npc,row);return;}
    }
    static void prune(){OWNED.keySet().removeIf(NPC::hasFinished);}
    private static boolean matches(NPC n,int[]row){return n!=null&&n.isNative950()&&!n.hasFinished()&&n.getId()==row[0]&&n.getX()==row[1]&&n.getY()==row[2]&&n.getPlane()==0;}
    static boolean nativeDefinition(NPC npc){int[]row=OWNED.get(npc);return verified&&row!=null&&matches(npc,row);}
    /** Client-null forms are neither published nor clickable, including before the next viewport tick. */
    static boolean visible(Player player,NPC npc){
        int[]row=OWNED.get(npc);
        if(row!=null&&!matches(npc,row))return false;
        if(row==null&&!Native950Pof.nativeSlotDefinition(npc))return true;
        return form(player,npc)>=0;
    }
    static int form(Player player,NPC npc){
        if(player==null||npc==null)return -1;
        NPCDefinitions d=NPCDefinitions.getNPCDefinitions(npc.getId());
        if(d.transformTo==null)return npc.getId();
        int value=d.varbitId<0?-1:player.getVarsManager().getBitValue(d.varbitId);
        int id=value>=0&&value<d.transformTo.length-1?d.transformTo[value]:d.transformTo[d.transformTo.length-1];
        if(id<0)return -1;
        NPCDefinitions form=NPCDefinitions.getNPCDefinitions(id);
        // 17488 is the authored invisible placeholder for Mami's absent state, with a dummy model.
        return form.name==null||"null".equals(form.name)||form.models.length==0?-1:id;
    }
}

