package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.hitbar.HitBar;
import com.rs.game.player.Player;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Properties;

/** Authored focus-window sprite pair 34641/34640, measured against the Wiki's Tailoring screenshot.
 * Bars 52 and 55 share these pixels. The exact retail ID remains unproven: 52 is selected because its
 * non-fading lifetime survives server-tick refreshes; expiry and stopping explicitly remove it.
 */
public final class Native950TailoringGauge extends HitBar {
    public static final int TYPE=52;
    private static Object verifiedStore;
    private final int fill;private final boolean removal;
    private Native950TailoringGauge(int fill,boolean removal){this.fill=fill;this.removal=removal;}
    public int getType(){return TYPE;}
    public int getPercentage(){return fill;}
    public boolean isRemoval(){return removal;}
    static void focus(Player player,long remaining,long duration){
        if(remaining<=0||duration<=0){clear(player);return;}
        verifyCacheBindings();
        player.getNextHitBars().removeIf(bar->bar instanceof Native950TailoringGauge);
        int fill=(int)(Math.min(remaining,duration)*255L/duration);
        player.getNextHitBars().add(new Native950TailoringGauge(fill,false));
    }
    static void clear(Player player){
        player.getNextHitBars().removeIf(bar->bar instanceof Native950TailoringGauge);
        player.getNextHitBars().add(new Native950TailoringGauge(0,true));
    }
    public static synchronized void verifyCacheBindings(){
        if(Cache.STORE!=null&&verifiedStore==Cache.STORE)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Tailoring focus needs the native cache");
        Properties pins=new Properties();
        try(InputStream in=Native950TailoringGauge.class.getResourceAsStream("/native950/tailoring-focus-950.properties")){
            if(in==null)throw new IllegalStateException("Missing Tailoring focus bindings");pins.load(in);
            for(String key:pins.stringPropertyNames()){
                String[] parts=key.split("\\.");int id=Integer.parseInt(parts[1]);
                byte[] raw=parts[0].equals("hitbar")?Cache.STORE.getIndexes()[2].getFile(72,id):Cache.STORE.getIndexes()[8].getFile(id,0);
                if(raw==null)throw new IllegalStateException("Missing "+key);StringBuilder hash=new StringBuilder();
                for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                if(!hash.toString().equals(pins.getProperty(key)))throw new IllegalStateException("Changed Tailoring focus "+key);
            }
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException broken){throw new IllegalStateException(broken);}
        verifiedStore=Cache.STORE;
    }
}
