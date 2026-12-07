package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Locale;

/** One-shot raw sequence preview, called only after the local development-command gate. */
public final class Native950NpcAnimationPreview {
    private Native950NpcAnimationPreview(){ }
    static String preview(Player player,String[] args){
        if(args==null||args.length<1)return "Usage: ;;npcanim <sequence> [name filter]";
        final int sequence;
        try{sequence=Integer.parseInt(args[0]);}
        catch(NumberFormatException invalid){return "The sequence must be an integer from 0 to 65535.";}
        if(sequence<0||sequence>65535)return "The sequence must be an integer from 0 to 65535.";
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return "A selected native cache is required.";
        byte[] raw=Cache.STORE.getIndexes()[20].getFile(sequence>>>7,sequence&127);
        if(raw==null||raw.length==0)return "Sequence "+sequence+" is absent from the selected cache.";
        StringBuilder filter=new StringBuilder();
        for(int i=1;i<args.length;i++){if(filter.length()>0)filter.append(' ');filter.append(args[i]);}
        if(filter.length()>80)return "Keep the NPC name filter within 80 characters.";
        String needle=filter.toString().toLowerCase(Locale.ROOT);
        NPC selected=null;int best=Integer.MAX_VALUE;
        for(NPC npc:World.getNPCs()){
            if(npc==null||!npc.isNative950()||npc.hasFinished()||npc.isDead()||npc.getPlane()!=player.getPlane()
                    ||npc.getIndex()<1||World.getNPCs().get(npc.getIndex())!=npc)continue;
            String name=npc.getName();
            if(name==null||!name.toLowerCase(Locale.ROOT).contains(needle))continue;
            int dx=npc.getX()-player.getX(),dy=npc.getY()-player.getY();
            if(Math.max(Math.abs(dx),Math.abs(dy))>12)continue;
            int distance=dx*dx+dy*dy;
            if(distance<best||distance==best&&npc.getIndex()<selected.getIndex()){selected=npc;best=distance;}
        }
        if(selected==null)return "No matching live NPC is within 12 tiles on this plane.";
        // Exactly one queued update. Normal NPC processing resumes on the following tick.
        selected.setNextAnimation(new Animation(sequence,-1,-1,-1,0));
        return "Queued raw sequence "+sequence+" on "+selected.getName()+" (NPC "+selected.getId()+", index "+selected.getIndex()
                +"). Check the client for model compatibility.";
    }
}