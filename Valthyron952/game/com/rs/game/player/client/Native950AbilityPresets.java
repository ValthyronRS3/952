package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions.StringDialogueAction;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.util.*;

/** Named action-bar layouts in the atomic character checkpoint. UI: action-bar cog, option 1. */
public final class Native950AbilityPresets {
    public static final int TAG=35,COUNT=10,MAX_NAME=24;
    private static final Object INPUT=new Object();
    private Native950AbilityPresets() { }
    static final class Entry {
        final String name;final byte[] bar;
        Entry(String name,byte[] bar){
            if(!validName(name)||bar!=null&&!Native950ActionBar.validSaved(bar))throw new IllegalArgumentException("Invalid ability preset");
            this.name=name;this.bar=bar==null?null:bar.clone();
        }
    }
    private static final class Pending {
        final int index;final byte[] before;final long started=System.nanoTime();
        Pending(int index,byte[] before){this.index=index;this.before=before;}
    }
    static boolean validName(String name){return name!=null&&name.matches("[A-Za-z0-9][A-Za-z0-9 _-]{0,23}")&&name.equals(name.trim());}
    private static boolean ready(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
            &&p.getRealChannel()!=null&&p.getRealChannel().isActive()&&Native950ActionBar.snapshot(p)!=null;}
    static Entry[] decode(byte[] data){
        Entry[] rows=new Entry[COUNT];for(int i=0;i<COUNT;i++)rows[i]=new Entry("Preset "+(i+1),null);
        if(data==null)return rows;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(data))){
            if(in.readUnsignedByte()!=1||in.readUnsignedByte()!=COUNT)throw new IOException("Unknown preset version");
            for(int i=0;i<COUNT;i++){
                int length=in.readUnsignedByte();if(length<1||length>MAX_NAME)throw new IOException("Invalid name length");
                byte[] name=new byte[length];in.readFully(name);int size=in.readUnsignedByte();
                if(size>64)throw new IOException("Invalid bar length");
                byte[] bar=size==0?null:new byte[size];if(bar!=null)in.readFully(bar);
                rows[i]=new Entry(new String(name,java.nio.charset.StandardCharsets.US_ASCII),bar);
            }
            if(in.available()!=0)throw new IOException("Trailing preset data");return rows;
        }catch(IOException e){throw new IllegalArgumentException("Unreadable ability presets",e);}
    }
    static byte[] encode(Entry[] rows){
        if(rows==null||rows.length!=COUNT)throw new IllegalArgumentException("Invalid preset count");
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);
            out.writeByte(1);out.writeByte(COUNT);
            for(Entry row:rows){Entry checked=new Entry(row.name,row.bar);byte[] name=checked.name.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
                out.writeByte(name.length);out.write(name);out.writeByte(checked.bar==null?0:checked.bar.length);if(checked.bar!=null)out.write(checked.bar);}
            return bytes.toByteArray();
        }catch(IOException impossible){throw new IllegalStateException(impossible);}
    }
    private static byte[] raw(Player p){return Native950FeatureState.stored(p).get(TAG);}
    static String save(Player p,int index){
        if(!ready(p)||index<0||index>=COUNT)return "You cannot save an ability preset right now.";
        try{Entry[] rows=decode(raw(p));rows[index]=new Entry(rows[index].name,Native950ActionBar.snapshot(p));Native950FeatureState.put(p,TAG,encode(rows));return "Saved "+rows[index].name+".";}
        catch(IllegalArgumentException e){return "Your preset data could not be saved. Existing presets were preserved.";}
    }
    static String load(Player p,int index){
        if(!ready(p)||index<0||index>=COUNT)return "You cannot load an ability preset right now.";
        try{Entry row=decode(raw(p))[index];if(row.bar==null)return "That preset is empty.";
            return Native950ActionBar.restorePreset(p,row.bar)?"Loaded "+row.name+".":"Your ability bar could not be restored.";}
        catch(IllegalArgumentException e){return "Your preset data could not be loaded. Existing presets were preserved.";}
    }
    static boolean rename(Player p,int index,String name,byte[] expected){
        if(!ready(p)||index<0||index>=COUNT||!validName(name)||!Arrays.equals(raw(p),expected))return false;
        try{Entry[] rows=decode(raw(p));rows[index]=new Entry(name,rows[index].bar);Native950FeatureState.put(p,TAG,encode(rows));return true;}
        catch(IllegalArgumentException e){return false;}
    }
    private static void menu(Player p,String title,List<Native950ProductionMenu.Choice> choices){
        Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();
        if(menu!=null){menu.openChoices(title,choices);p.getRealChannel().flush();}
    }
    private static Native950ProductionMenu.Choice choice(String label,Runnable action){return new Native950ProductionMenu.Choice(label,action);}
    public static void open(Player p){
        if(!ready(p))return;cancelInput(p);
        try{Entry[] rows=decode(raw(p));List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
            for(int i=0;i<COUNT;i++){final int index=i;choices.add(choice((i+1)+". "+rows[i].name+(rows[i].bar==null?" (empty)":""),()->options(p,index)));}
            menu(p,"Ability presets",choices);
        }catch(IllegalArgumentException e){p.sendMessage("Your saved ability presets are unreadable; they have been preserved.");}
    }
    private static void options(Player p,int index){
        if(!ready(p))return;
        try{Entry row=decode(raw(p))[index];List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
            if(row.bar!=null)choices.add(choice("Load "+row.name,()->p.sendMessage(load(p,index))));
            choices.add(choice("Save current bar",()->{if(row.bar==null)p.sendMessage(save(p,index));else confirmSave(p,index,row.name,raw(p));}));
            choices.add(choice("Rename",()->prompt(p,index)));
            choices.add(choice("Back",()->open(p)));menu(p,row.name,choices);
        }catch(IllegalArgumentException e){p.sendMessage("Your saved ability presets are unreadable.");}
    }
    private static void confirmSave(Player p,int index,String name,byte[] expected){
        List<Native950ProductionMenu.Choice> choices=new ArrayList<>();
        choices.add(choice("Replace "+name,()->{if(Arrays.equals(raw(p),expected))p.sendMessage(save(p,index));else p.sendMessage("That preset changed. Open it again.");}));
        choices.add(choice("Cancel",()->open(p)));menu(p,"Overwrite saved ability bar?",choices);
    }
    private static boolean inputOwned(Player p){return p.getInterfaceManager().getInterfaceParentId(1418)==((1477<<16)|750)
            &&p.getInterfaceManager().getInterfaceParentId(1469)==((1418<<16)|2);}
    private static void prompt(Player p,int index){
        if(!ready(p)||p.getInterfaceManager().getInterfaceParentId(1418)!=-1||p.getInterfaceManager().getInterfaceParentId(1469)!=-1)return;
        p.getTemporaryAttributtes().put(INPUT,new Pending(index,raw(p)));
        p.getRealChannel().write(Native950Packets.openSub(1477,750,1418,true));p.getRealChannel().write(Native950Packets.openSub(1418,2,1469,true));
        p.getInterfaceManager().registerNativeOpen(1418,1477,750);p.getInterfaceManager().registerNativeOpen(1469,1418,2);
        p.getRealChannel().write(Native950Packets.hideInterface(1477,748,false));p.getRealChannel().write(Native950Packets.varcString(2510,""));
        p.getRealChannel().writeAndFlush(Native950Packets.runClientScript(110,"Preset name (1-24 letters, numbers, spaces, _ or -):"));
    }
    public static boolean text(Player p,StringDialogueAction action){
        Object value=p.getTemporaryAttributtes().get(INPUT);if(!(value instanceof Pending))return false;
        Pending pending=(Pending)value;boolean valid=ready(p)&&inputOwned(p)&&!action.isNameDialogue()&&System.nanoTime()-pending.started<120000000000L;
        cancelInput(p);if(!valid)return true;String name=action.text()==null?"":action.text().trim();
        p.sendMessage(rename(p,pending.index,name,pending.before)?"Preset renamed to "+name+".":"Name invalid or preset changed. Use 1-24 letters, numbers, spaces, _ or -.");
        open(p);return true;
    }
    public static boolean cancelInput(Player p){
        if(p==null||p.getTemporaryAttributtes().remove(INPUT)==null)return false;
        if(inputOwned(p)){
            p.getRealChannel().write(Native950Packets.runClientScript(1548,9));
            p.getRealChannel().write(Native950Packets.closeSub(1418,2));p.getRealChannel().write(Native950Packets.closeSub(1477,750));
            p.getInterfaceManager().unregisterNativeOpen(1469);p.getInterfaceManager().unregisterNativeOpen(1418);
            p.getRealChannel().write(Native950Packets.hideInterface(1477,748,true));p.getRealChannel().write(Native950Packets.runClientScript(1364));
        }return true;
    }
    public static boolean closeModal(Player p){
        Object value=p.getTemporaryAttributtes().get(INPUT);if(!(value instanceof Pending))return false;
        if(System.nanoTime()-((Pending)value).started>1500000000L)cancelInput(p);return true;
    }
}
