package com.rs.game.player.client;

import com.google.gson.*;
import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;

/** The current517 editor:18 selectors and their authored template containers, never live item copies. */
public final class Native950BankPresetUi {
    private static final int FACE=517,SELECTED=22179,EDITOR=39433,PAGE=49662;
    private static Object verified;
    private final Player player;private final Channel channel;private final BooleanSupplier available;
    private final Runnable cancelInput,refreshContainers;
    private int selected,page;private boolean active,editor,side;
    private final Native950BankPresets.View[] sent=new Native950BankPresets.View[Native950BankPresets.COUNT];
    private int[][] sentFamiliar;
    Native950BankPresetUi(Player player,Channel channel,BooleanSupplier available,Runnable cancelInput,Runnable refresh){
        this.player=player;this.channel=channel;this.available=available;this.cancelInput=cancelInput;refreshContainers=refresh;
        player.getTemporaryAttributtes().put(UI_KEY,this); // BIG8P2 bankui: reachable from the bank drag route
    }
    /** BIG8P2 bankui: the preset being edited (editor open), or -1; the beast of burden row is 18. */
    private static final Object UI_KEY=new Object();
    static Native950BankPresetUi of(Player p){Object o=p==null?null:p.getTemporaryAttributtes().get(UI_KEY);return o instanceof Native950BankPresetUi?(Native950BankPresetUi)o:null;}
    static int editing(Player p){Native950BankPresetUi ui=of(p);return ui==null||!ui.active||!ui.editor?-1:ui.selected;}
    /** Redraws the preset containers after a change made outside this screen's buttons (a backpack drag). */
    static void republish(Player p){Native950BankPresetUi ui=of(p);if(ui!=null)ui.publish();}
    /** Restore an actor changed optimistically by the client even when the server rejects the edit. */
    static void restorePreview(Player p){Native950BankPresetUi ui=of(p);if(ui!=null){ui.invalidateSelected();ui.publish();}}
    private void invalidateSelected(){if(selected<BOB)sent[selected]=null;else sentFamiliar=null;}
    void open(){
        if(!Cache.isFlatReadOnly()||Cache.STORE==null)return;verify();active=true;selected=0;page=0;editor=false;side=false;
        Arrays.fill(sent,null);sentFamiliar=null;
        // Name selection is a client-local dropdown; initialise once, then preserve choices during this bank visit.
        for(Row row:Data.ROWS)bit(row.name,0);
        for(int component:new int[]{69,74,77,80,84,86,152,153,295,297,299,302,303,306,310})event(component,-1,-1,2);
        event(68,-1,-1,0x7fe);event(119,0,100,14);
        event(267,1,19,14);event(268,1,18,2);event(269,1,18,2);event(270,1,19,2); // BIG8P2 bankui: row 19 = beast of burden preset, 270 toggles
        event(279,0,Native950BankFamiliarPreset.SLOTS-1,0x402|Native950ActionBarEvents.DROP_TARGET);event(289,0,18,0x402|Native950ActionBarEvents.DROP_TARGET);
        publish();
    }
    void close(){active=false;editor=false;side=false;}
    private void event(int component,int first,int last,int flags){channel.write(Native950Packets.interfaceEvents(FACE,component,first,last,flags));}
    private void bit(int id,int value){channel.write(Native950Packets.varbitSmall(id,value));}
    private static boolean control(int c){return c==68||c==69||c==74||c==77||c==80||c==84||c==86||c==119||c==152||c==153
        ||c>=267&&c<=270||c==279||c==289||c==295||c==297||c==299||c==302||c==303||c==306||c==310;}
    boolean handle(Native950Actions.InterfaceAction a){
        if(a.interfaceId()!=FACE||!control(a.componentId()))return false;
        if(!active||!available.getAsBoolean())return true;
        int component=a.componentId(),slot=a.slot(),op=a.option();
        if(component==279||component==289){
            if(!editor||selected==BOB&&component==289||slot<0||slot>=(component==279?(selected==BOB?Native950BankFamiliarPreset.SLOTS:28):19))return true;
            Native950BankPresets.View view=Native950BankPresets.view(player,selected);
            int[] ids=selected==BOB?Native950BankFamiliarPreset.view(player)[0]:component==279?view.inventoryIds:view.equipmentIds;
            // CS14393 clears the actor before IF_BUTTON1 is serialized. Examine retains its identity.
            if(ids[slot]<0||a.itemId()!=ids[slot]&&!(op==1&&a.itemId()==-1)){if(op==1){invalidateSelected();publish();}return true;}
            if(op==10){Native950ItemCatalog.Entry item=Native950Skilling.containers(player).itemType(ids[slot]);if(item!=null)player.sendMessage(item.name+" (saved preset).");return true;}
            if(op!=1)return true;cancelInput.run();
            String reason=selected==BOB?Native950BankFamiliarPreset.remove(player,slot,ids[slot]):Native950BankPresets.remove(player,selected,component==289,slot,ids[slot]);
            if(reason!=null)invalidateSelected();result(reason,"Preset item removed.");return true;
        }
        if(a.itemId()!=-1)return true;
        if(component==267||component==268||component==269||component==270){
            if(!editor||slot<1||slot>(component==267||component==270?19:18)||op<1||op>(component==267?3:1))return true;
            cancelInput.run();int index=slot-1;
            if(component==267&&slot==19){selected=BOB;if(op==1)publish();else if(op==2)loadFamiliar();else result(Native950BankFamiliarPreset.reset(player),"Beast of burden preset reset.");return true;} // BIG8P2 bankui
            if(component==267){selected=index;if(op==1)publish();else if(op==2)load(0);else result(Native950BankPresets.reset(player,index),"Preset reset.");}
            else if(component==268)result(Native950BankPresets.toggleInventory(player,index),null);
            else if(component==269)result(Native950BankPresets.toggleEquipment(player,index),null);
            else if(slot<19)result(Native950BankFamiliarPreset.toggle(player,index),null);
            return true;
        }
        if(component==119){
            if(op<1||op>3)return true;cancelInput.run();
            if(slot==0&&op==1){editor=!editor;publish();return true;}
            if(slot==100&&op==1){page=1-page;publish();return true;}
            if(slot<1||slot>9)return true;selected=page*9+slot-1;
            if(op==1)load(0);else if(op==2)result(Native950BankPresets.save(player,selected),"Preset saved.");else{editor=true;publish();}
            return true;
        }
        if(slot!=-1||op<1||op>(component==68?10:1))return true;
        cancelInput.run();
        if(component==68){if(op==10)loadFamiliar();else{selected=page*9+op-1;load(0);}return true;} // BIG8P2 bankui: op 10 = beast of burden preset
        switch(component){
            case 69:editor=!editor;publish();break;
            case 152:side=false;publish();break;case 153:side=true;publish();break;
            case 86:case 310:editor=false;publish();break; // Authored Return to Bank and editor Close.
            case 74:if(editor&&selected<BOB)load(1);break;case 77:if(editor&&selected<BOB)load(2);break;case 84:if(editor){if(selected==BOB)loadFamiliar();else load(0);}break;
            case 303:if(editor){if(selected==BOB)result(Native950BankFamiliarPreset.save(player),"Beast of burden preset saved.");else result(Native950BankPresets.save(player,selected),"Preset saved.");}break; // BIG8P2 bankui
            case 295:if(editor&&selected<BOB)result(Native950BankPresets.toggleInventory(player,selected),null);break;
            case 297:if(editor&&selected<BOB)result(Native950BankPresets.toggleEquipment(player,selected),null);break;
            case 306:if(editor)result(Native950BankFamiliarPreset.toggleExact(player),null);break;
            case 80:if(editor)loadFamiliar();break; // BIG8P2 bankui: "Load only the beast of burden from the selected preset."
            case 299:if(editor&&selected<BOB)result(Native950BankFamiliarPreset.toggle(player,selected),null);break;
            case 302:break; // Client-local name dropdown; its selection is not sent as a server action.
            default:break;
        }
        return true;
    }
    /** BIG8P2 bankui: the one beast of burden preset (row 19). */
    private static final int BOB=18;
    private void loadFamiliar(){
        String reason=Native950BankFamiliarPreset.load(player,available);
        if(reason==null){refreshContainers.run();player.sendMessage("Beast of burden preset loaded.");}else player.sendMessage(reason);publish();
    }
    private void load(int mode){String reason=Native950BankPresets.load(player,selected,mode,available);if(reason==null){Native950Bankers.presetLoaded(player,selected);refreshContainers.run();player.sendMessage("Preset "+(selected+1)+" loaded.");}else player.sendMessage(reason);publish();}
    private void result(String reason,String success){if(reason!=null)player.sendMessage(reason);else if(success!=null)player.sendMessage(success);publish();}
    private void publish(){
        if(!active||!available.getAsBoolean())return;
        Native950BankPresets.View[] views=Native950BankPresets.views(player);
        for(int i=0;i<18;i++){
            Row row=Data.ROWS[i];Native950BankPresets.View view=views[i],previous=sent[i];
            bit(row.invOff,view.inventoryEnabled?0:1);bit(row.eqOff,view.equipmentEnabled?0:1);bit(row.bob,Native950BankFamiliarPreset.enabled(player,i)?1:0); // BIG8P2 bankui
            if(previous==null||!Arrays.equals(previous.inventoryIds,view.inventoryIds)||!Arrays.equals(previous.inventoryAmounts,view.inventoryAmounts))
                channel.write(Native950Packets.inventoryFull(row.inventory,false,view.inventoryIds,view.inventoryAmounts));
            if(previous==null||!Arrays.equals(previous.equipmentIds,view.equipmentIds)||!Arrays.equals(previous.equipmentAmounts,view.equipmentAmounts))
                channel.write(Native950Packets.inventoryFull(row.equipment,false,view.equipmentIds,view.equipmentAmounts));
            sent[i]=view;
        }
        int[][] bob=Native950BankFamiliarPreset.view(player);
        if(!Arrays.deepEquals(sentFamiliar,bob))channel.write(Native950Packets.inventoryFull(Native950BankFamiliarPreset.PREVIEW,false,bob[0],bob[1]));
        sentFamiliar=bob;
        Native950BankPresets.View view=selected<BOB?views[selected]:Native950BankPresets.view(player,selected);
        bit(24930,1);bit(SELECTED,selected+1);bit(EDITOR,editor?1:0);bit(45191,side?1:0);bit(PAGE,page);
        bit(22186,view.inventoryEnabled?0:1);bit(22187,view.equipmentEnabled?0:1);bit(26188,selected==BOB||Native950BankFamiliarPreset.enabled(player,selected)?1:0);bit(45228,Native950BankFamiliarPreset.exactMatching(player)?1:0); // BIG8P2 bankui: 26188 familiar checkbox of the selected preset
        channel.write(Native950Packets.varp(7751,0));channel.write(Native950Packets.varp(7752,0));channel.write(Native950Packets.varp(7753,0));
        channel.write(Native950Packets.runClientScript(13746,side?1:0));channel.write(Native950Packets.runClientScript(13943));
        channel.write(Native950Packets.runClientScript(592));
        if(editor){
            channel.write(Native950Packets.runClientScript(13945));
            if(selected<BOB)channel.write(Native950Packets.runClientScript(8471,(FACE<<16)|283,Data.ROWS[selected].equipment)); // BIG8P2 bankui: row 19 has no equipment
        }
    }
    private static final class Row{final int inventory,equipment,name,invOff,eqOff,bob;
        Row(JsonObject j){inventory=j.get("inventory").getAsInt();equipment=j.get("equipment").getAsInt();name=j.get("nameVarbit").getAsInt();invOff=j.get("inventoryDisabledVarbit").getAsInt();eqOff=j.get("equipmentDisabledVarbit").getAsInt();bob=j.get("familiarEnabledVarbit").getAsInt();}}
    private static final class Data{
        static final JsonObject JSON=read();static final Row[] ROWS=rows();
        private static JsonObject read(){try(InputStream in=Native950BankPresetUi.class.getResourceAsStream("/native950/bank-presets-950.json")){
            if(in==null)throw new IllegalStateException("Missing bank preset bindings");return new JsonParser().parse(new InputStreamReader(in,StandardCharsets.UTF_8)).getAsJsonObject();
        }catch(IOException e){throw new IllegalStateException(e);}}
        private static Row[] rows(){JsonArray data=JSON.getAsJsonArray("rows");if(data.size()!=18)throw new IllegalStateException("Expected18preset bindings");Row[] rows=new Row[18];for(int i=0;i<18;i++){JsonObject j=data.get(i).getAsJsonObject();if(j.get("slot").getAsInt()!=i+1)throw new IllegalStateException("Preset order changed");rows[i]=new Row(j);}return rows;}
    }
    public static synchronized void verify(){
        if(Cache.STORE==verified&&verified!=null)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Bank presets require current cache");
        try{for(Map.Entry<String,JsonElement> entry:Data.JSON.getAsJsonObject("bindings").entrySet()){
            String[] key=entry.getKey().split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(key[0])].getFile(Integer.parseInt(key[1]),Integer.parseInt(key[2]));
            if(raw==null)throw new IllegalStateException("Missing preset binding "+entry.getKey());StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
            if(!entry.getValue().getAsString().equals(hash.toString()))throw new IllegalStateException("Changed preset binding "+entry.getKey());
        }}catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}verified=Cache.STORE;
    }
}
