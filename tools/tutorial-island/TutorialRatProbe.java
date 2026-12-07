package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.*;import java.nio.file.*;import java.util.*;import java.security.*;
public class TutorialRatProbe {
 public static void main(String[]a)throws Exception {Cache.initFlatReadOnly(Paths.get(a[0]));
 for(int id:new int[]{25282,950,86,87}){byte[]raw=Cache.STORE.getIndexes()[18].getFile(id>>7,id&127);NPCDefinitions n=NPCDefinitions.decodeStrict947(id,raw,null);System.out.println("NPC "+id+" name="+n.name+" size="+n.size+" combat="+n.combatLevel+" bas="+n.renderEmote+" models="+Arrays.toString(n.models)+" options="+Arrays.toString(n.menuOptions)+" params="+n.clientScriptData+" hash="+hash(raw));
 byte[] bas=Cache.STORE.getIndexes()[2].getFile(32,n.renderEmote);RenderAnimDefinitions r=RenderAnimDefinitions.decodeStrict947(n.renderEmote,bas,null);System.out.println("bas "+n.renderEmote+" stand="+r.standAnimation+" hash="+hash(bas));
 for(int seq:new int[]{5327,5328,5329}) System.out.println("seq "+seq+" cycles="+Native950NpcCombatAnimations.durationCycles(seq)+" compatible="+Native950NpcCombatAnimations.compatibleWithRender(n.renderEmote,seq));
 }
 }
 static String hash(byte[]b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format("%02x",x&255));return s.toString();}
}



