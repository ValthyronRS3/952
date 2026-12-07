package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;

/** Exact saved doses, scrimshaw duration and owned dwarven mode read by native tooltip5828. */
final class Native950GatheringItemVariables {
    private static final int[] EMPTY=new int[0];
    private static Object verified;
    private Native950GatheringItemVariables() { }
    static boolean supports(int id) { return id==Native950FiremakingPitchCan.USED||tree(id)||dwarven(id); }
    static boolean tree(int id) { return id==26289||id==26290||id==33894||id==26291; }
    static boolean dwarven(int id) { return id>=34518&&id<=34520; }
    static int dwarvenMode(Player owner,int id) { return owner==null||!dwarven(id)?0:Native950GatheringDwarvenTools.mode(owner,id-34518); }
    static int[] of(Player owner,Item item) { return of(item,active(owner,item),item==null?0:dwarvenMode(owner,item.getId())); }
    static boolean active(Player owner,Item item) {
        if(owner==null||item==null||!tree(item.getId()))return false;
        Native950WoodcuttingScrimshaw.Active a=Native950WoodcuttingScrimshaw.active(owner);
        return a!=null&&a.item==item;
    }
    static int[] of(Item item) { return of(item,false); }
    static int[] of(Item item,boolean active) { return of(item,active,0); }
    static int[] of(Item item,boolean active,int dwarvenMode) {
        if(item==null||item.getAmount()!=1||!supports(item.getId())||Cache.STORE==null||!Cache.isFlatReadOnly())return EMPTY;
        if(dwarven(item.getId())) {
            // CS5828 proves only mode27398. It never reads neighboring27399, so do not invent a charge hover.
            if((dwarvenMode!=1&&dwarvenMode!=2)||Native950GatheringDwarvenTools.charge(item)<1)return EMPTY;
            verify();return new int[]{0,dwarvenMode};
        }
        if(tree(item.getId())) {
            int ticks=Native950WoodcuttingScrimshaw.left(item);if(ticks<1)return EMPTY;
            verify();return new int[]{0,(ticks<<1)|(active?1:0)};
        }
        int doses=Native950FiremakingPitchCan.remaining(item);
        if(doses<1||doses>=Native950FiremakingPitchCan.CAPACITY)return EMPTY;
        verify();return new int[]{0,doses};
    }
    static synchronized void verify() {
        if(verified==Cache.STORE&&verified!=null)return;
        Native950QuestPinFile.verify("/native950/gathering-item-variables-950.properties");
        VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(40136);
        if(d.varDomain!=5||d.baseVar!=0||d.startBit!=0||d.endBit!=10)
            throw new IllegalStateException("Changed Pitch can native dose field");
        for(int[] row:new int[][]{{27398,5,0,0,1},{17232,5,0,0,0},{17233,5,0,1,30},{17234,0,3433,0,29}}) {
            d=VarBitDefinitions.getClientVarpBitDefinitions(row[0]);
            if(d.varDomain!=row[1]||d.baseVar!=row[2]||d.startBit!=row[3]||d.endBit!=row[4])
                throw new IllegalStateException("Changed scrimshaw native timer field "+row[0]);
        }
        for(int id=34518;id<=34520;id++)if(Native950CacheItems.definition(id).getCSOpcode(8229,0)!=1)
            throw new IllegalStateException("Changed dwarven mode tooltip selector");
        verified=Cache.STORE;
    }
}
