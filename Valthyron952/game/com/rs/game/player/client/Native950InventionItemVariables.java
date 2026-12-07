package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.actions.invention.InventionData;
import com.rs.game.player.actions.invention.InventionData.Gizmo;
import com.rs.game.player.actions.invention.InventionData.Perk;
import java.util.HashMap;
import java.util.Map;

/** Native domain5 projection of the saved augmented item's XP and installed gizmos. */
final class Native950InventionItemVariables {
    private static final int[] EMPTY=new int[0];
    private static final Map<Integer,Boolean> TYPES=new HashMap<>();
    private static Object store,verified;
    private Native950InventionItemVariables() { }
    static boolean supports(int id) {
        if(id<0||Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        if(store!=Cache.STORE){TYPES.clear();store=Cache.STORE;}
        Boolean known=TYPES.get(id);if(known!=null)return known;
        boolean supported=Native950InventionItems.kind(id)>0;TYPES.put(id,supported);return supported;
    }
    static int[] of(Item item) {
        if(item==null||item.getAmount()!=1||!supports(item.getId())||!Native950ItemState.supported(item))return EMPTY;
        InventionData data=item.getInventionData();
        if(data==null||data.getOriginalItemId()!=Native950InventionItems.expectedOriginal(item.getId()))return EMPTY;
        verify();
        double xp=data.getXp();if(!Double.isFinite(xp)||xp<0||xp>1000000)return EMPTY;
        int[] packed={0,(int)xp,1,0,2,0,3,0};
        if(Native950InternalArmour.supported(item.getId())){int used=Native950InternalArmour.used(item);if(used<0)return EMPTY;packed=java.util.Arrays.copyOf(packed,10);packed[8]=4;packed[9]=used;}
        Gizmo[] gizmos=data.getGizmos();
        for(int slot=0;slot<2;slot++){
            Gizmo gizmo=gizmos[slot];if(gizmo==null)continue;
            if(slot>=Native950InventionItems.capacity(item.getId()))return EMPTY;
            Perk[] perks=gizmo.getPerks();
            for(int part=0;part<2;part++){
                Perk perk=perks[part];if(perk==null)continue;
                if(perk.getId()<1||perk.getId()>32767||perk.getRank()<0||perk.getRank()>15)return EMPTY;
                packed[3+slot*2]|=perk.getId()<<(part*15);
                packed[7]|=perk.getRank()<<((slot*2+part)*4);
            }
            // Canonical shell provenance also used when dissolving/retrieving this saved gizmo.
            if(gizmo.getMaterialsUsed()!=null&&gizmo.getMaterialsUsed().length>Native950InventionGizmos.SLOTS)
                packed[7]|=1<<(16+slot*4); // CS14926: type1 displays Ancient; type0 ordinary.
        }
        return packed;
    }
    static void verify() {
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/invention-check-950.properties");
        for(int[] r:new int[][]{{30212,0,0,19},{30215,1,0,14},{30216,3,0,3},{30217,1,15,29},
                {30218,3,4,7},{30219,2,0,14},{30220,3,8,11},{30221,2,15,29},{30222,3,12,15},
                {47354,3,16,19},{47355,3,20,23},{32459,4,0,18}}){
            VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(r[0]);
            if(d.varDomain!=5||d.baseVar!=r[1]||d.startBit!=r[2]||d.endBit!=r[3])throw new IllegalStateException("Changed augmented item field "+r[0]);
        }
        verified=Cache.STORE;
    }
}
