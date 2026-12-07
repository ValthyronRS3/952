package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Packets;

/** Paired-cache manual House Teleport rows. These are spells, never Revolution abilities. */
public final class Native950HouseSpellBindings {
    public static final int TYPE=6,PAID_ROW=36,FREE_ROW=264;
    private static Object verified;
    private Native950HouseSpellBindings(){}
    /** Pure save-format validation; no cache or live player is needed to load a layout. */
    public static int structure(int type,int row){return type!=TYPE?-1:row==PAID_ROW?Native950HousingTeleport.PAID:row==FREE_ROW?Native950HousingTeleport.FREE:-1;}
    public static synchronized void verify(){
        if(verified==Cache.STORE&&verified!=null)return;
        if(!Cache.isFlatReadOnly()||RS3ClientScriptMap.getMap(6740).getIntValue(PAID_ROW)!=Native950HousingTeleport.PAID
                ||RS3ClientScriptMap.getMap(6740).getIntValue(FREE_ROW)!=Native950HousingTeleport.FREE)
            throw new IllegalStateException("House Teleport action-bar rows differ from paired950 cache");
        verified=Cache.STORE;
    }
    private static boolean magicSurface(int face,int grid){
        if(grid!=1)return false;if(face==1459)return true;
        int[] r=Native950PowersUi.surface(face);return r!=null&&(r[0]==5||r[0]==33||r[0]==34||r[0]==35||r[0]==36);
    }
    public static boolean sourceOwned(Player p,int face,int grid,int row){
        if(structure(TYPE,row)<0||!magicSurface(face,grid))return false;
        return face==1459?Native950OffensiveAbilities.powersOpen(p,TYPE):Native950PowersUi.mounted(p,face);
    }
    /** Call after broad row-event clears: both current native rows must retain op1 + drag-source. */
    public static void arm(Player p,int face,int grid){
        if(!magicSurface(face,grid))return;verify();
        for(int row:new int[]{PAID_ROW,FREE_ROW})p.getRealChannel().write(Native950Packets.interfaceEvents(face,grid,row,row,Native950ActionBarEvents.POWERS_ROW_EVENTS));
    }
    private static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&!p.isLocked()&&!p.closeInterfaceLocked&&p.getNextWorldTile()==null;}
    /** A native book click; movement/cost/teleblock checks belong to the shared teleport service. */
    public static void activate(Player p,int face,int grid,int row){
        if(!live(p)||!sourceOwned(p,face,grid,row))return;
        Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();
        if(!p.getControlerManager().processButtonClick(face,grid,row,-1,PacketRepository.ACTION_BUTTON1_PACKET)
                ||!live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!sourceOwned(p,face,grid,row))return;
        verify();Native950HousingTeleport.start(p,structure(TYPE,row));
    }
    /** Manual hotkey/click only. ability() deliberately returns null for these rows. */
    public static void activateFromBar(Player p,int slot){
        if(!live(p)||!Native950ActionBar.mounted(p))return;
        int type=Native950ActionBar.type(p,slot),row=Native950ActionBar.id(p,slot),structure=structure(type,row);
        if(structure<0)return;Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();
        int component=Native950ActionBar.FIRST_USE+Native950ActionBar.STRIDE*slot;
        if(!p.getControlerManager().processButtonClick(Native950ActionBar.FACE,component,-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)
                ||!live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!Native950ActionBar.mounted(p)
                ||Native950ActionBar.type(p,slot)!=type||Native950ActionBar.id(p,slot)!=row)return;
        verify();Native950HousingTeleport.start(p,structure);
    }
}
