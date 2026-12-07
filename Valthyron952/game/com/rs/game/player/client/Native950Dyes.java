package com.rs.game.player.client;

import com.google.gson.*;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Source-derived ordinary dyes. Stateful pouch/amulet and loyalty-shop colours are separate systems. */
public final class Native950Dyes {
    static final class Recipe {
        final int[] input,output;final double xp;final String source;
        Recipe(JsonObject row){input=ids(row.getAsJsonArray("input"));output=ids(row.getAsJsonArray("output"));xp=row.get("xp").getAsDouble();source=row.get("source").getAsString();}
        private static int[] ids(JsonArray a){int[] result=new int[a.size()];for(int i=0;i<a.size();i++)result[i]=a.get(i).getAsInt();return result;}
        Item[] outputs(){Item[] items=new Item[output.length];for(int i=0;i<items.length;i++)items[i]=new Item(output[i],1);return items;}
    }
    private static final JsonObject DATA=load();
    private static final List<Recipe> RECIPES=recipesFromData();
    private static Object verified;
    private Native950Dyes(){}
    static List<Recipe> recipes(){return RECIPES;}
    static Recipe recipe(int a,int b){for(Recipe r:RECIPES)if(r.input[0]==a&&r.input[1]==b||r.input[0]==b&&r.input[1]==a)return r;return null;}
    public static boolean handlesPair(int a,int b){return recipe(a,b)!=null;}
    private static boolean ordinary(Item item){return item!=null&&item.getAmount()==1&&Native950ItemState.supported(item)&&Native950ItemState.capture(item).isEmpty();}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()&&!p.closeInterfaceLocked
        &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&p.getNextWorldTile()==null&&!p.isNative950ForceMovementActive()&&p.getNextForceMovement()==null&&!p.hasWalkSteps();}
    /** Stage exact selected inputs before callbacks, then revalidate the full carried state and session. */
    public static boolean use(Player p,int aSlot,int aId,int bSlot,int bId){
        Recipe r=recipe(aId,bId);if(r==null||!ready(p)||aSlot<0||aSlot>=28||bSlot<0||bSlot>=28||aSlot==bSlot)return false;
        verify();Native950Containers c=Native950Skilling.containers(p);if(c==null||!c.ownsInventory(p))return false;
        Item a=p.getInventory().getItem(aSlot),b=p.getInventory().getItem(bSlot);
        if(!ordinary(a)||!ordinary(b)||a.getId()!=aId||b.getId()!=bId)return false;
        Item[] outputs=r.outputs();Native950Containers.EquipmentChange plan=c.prepareItemExchange(new int[]{aSlot,bSlot},new int[]{aId,bId},new int[]{1,1},outputs);
        if(plan.result.moved==0)return false;
        Object controller=p.getControlerManager().getControler();Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        double xp=p.getSkills().getXp(Skills.CRAFTING);int level=p.getSkills().getLevel(Skills.CRAFTING);boolean xpLocked=p.isXpLocked();
        if(!p.getControlerManager().canDeleteInventoryItem(aId,1)||!p.getControlerManager().canDeleteInventoryItem(bId,1))return false;
        for(Item item:outputs)if(!p.getControlerManager().canAddInventoryItem(item.getId(),1))return false;
        if(!ready(p)||channel!=p.getRealChannel()||!origin.matches(p)||controller!=p.getControlerManager().getControler()
            ||c!=Native950Skilling.containers(p)||!c.ownsInventory(p)||xp!=p.getSkills().getXp(Skills.CRAFTING)||level!=p.getSkills().getLevel(Skills.CRAFTING)||xpLocked!=p.isXpLocked())return false;
        if(plan.commit().moved==0)return false;
        if(r.xp>0)p.getSkills().addXp(Skills.CRAFTING,r.xp);
        p.getInventory().refresh();p.sendMessage("You make "+Native950Production.name(r.output[0])+".");return true;
    }
    private static JsonObject load(){try(InputStream in=Native950Dyes.class.getResourceAsStream("/native950/dyes-950.json")){
        if(in==null)throw new IOException("Missing ordinary dye catalogue");return new JsonParser().parse(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
    }catch(IOException|RuntimeException e){throw new IllegalStateException("Invalid ordinary dye catalogue",e);}}
    private static List<Recipe> recipesFromData(){List<Recipe> rows=new ArrayList<>();Set<String> pairs=new HashSet<>();Set<Integer> used=new HashSet<>();
        for(JsonElement entry:DATA.getAsJsonArray("rows")){Recipe r=new Recipe(entry.getAsJsonObject());
            if(r.input.length!=2||r.input[0]==r.input[1]||r.output.length<1||r.output.length>2||(r.xp!=0&&r.xp!=2.5)
                ||!r.source.startsWith("https://runescape.wiki/w/")||!pairs.add(Math.min(r.input[0],r.input[1])+":"+Math.max(r.input[0],r.input[1])))throw new IllegalStateException("Invalid dye recipe");
            for(int id:r.input)used.add(id);for(int id:r.output)used.add(id);rows.add(r);
        }
        if(rows.size()!=74||used.size()!=31||DATA.getAsJsonObject("pins").entrySet().size()!=used.size()||DATA.getAsJsonObject("identities").entrySet().size()!=used.size())throw new IllegalStateException("Incomplete ordinary dye catalogue");
        for(int id:used)if(!DATA.getAsJsonObject("pins").has(Integer.toString(id))||!DATA.getAsJsonObject("identities").has(Integer.toString(id)))throw new IllegalStateException("Unpinned dye item "+id);
        return Collections.unmodifiableList(rows);
    }
    public static synchronized void verify(){if(verified!=null&&verified==Cache.STORE)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Dyes require paired950 cache");
        try{for(Map.Entry<String,JsonElement> pin:DATA.getAsJsonObject("pins").entrySet()){
            int id=Integer.parseInt(pin.getKey());byte[] data=Cache.STORE.getIndexes()[19].getFile(id>>>8,id&255);if(data==null)throw new IOException("Missing dye item "+id);
            StringBuilder hash=new StringBuilder();for(byte value:MessageDigest.getInstance("SHA-256").digest(data))hash.append(String.format("%02x",value&255));
            if(!pin.getValue().getAsString().equals(hash.toString()))throw new IOException("Dye item cache drift "+id);
            ItemDefinitions d=Native950CacheItems.definition(id);
            if(d==null||d.noted||d.lendTemplateId!=-1||d.isStackable()||!d.getName().equals(DATA.getAsJsonObject("identities").get(pin.getKey()).getAsString()))throw new IOException("Nonordinary dye identity "+id);
        }}catch(Exception e){throw new IllegalStateException("Dye catalogue verification failed",e);}verified=Cache.STORE;
    }
}