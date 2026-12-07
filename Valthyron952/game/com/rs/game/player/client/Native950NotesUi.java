package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;

/** Native Notes34/1417. The current toolbar/rows are dynamic, not the old910 button indices.
 * Optional tag25 is committed through the normal character checkpoint, never a sidecar file. */
public final class Native950NotesUi {
    public static final int TAG=25, CAPACITY=30, MAX_TEXT=50;
    private static final int FRAME=1418,INPUT=1469,FRAME_PARENT=(1477<<16)|750,INPUT_PARENT=(1418<<16)|2;
    // CS16569/16547: 96797461 =1477:789; CS13536 positions its wrapper1477:788.
    private static final int COLOUR_PARENT=789;
    private static Object verified;
    private final Thread owner=Thread.currentThread();
    private final Player player;private final Channel channel;private final BooleanSupplier available;
    private final Runnable verifier;private final LongSupplier clock;
    private int selected=-1,colourFace=-1,colourParent=-1;
    private Pending pending;
    private static final class Pending {
        final int face,parent,index;final byte[] original;final long time;
        Pending(int face,int parent,int index,byte[] original,long time){this.face=face;this.parent=parent;this.index=index;this.original=original;this.time=time;}
    }
    static final class Note {
        final String text;final int colour;
        Note(String text,int colour){if(!validText(text)||colour<0||colour>3)throw new IllegalArgumentException("Invalid note");this.text=text;this.colour=colour;}
    }
    public Native950NotesUi(Player player,Channel channel,BooleanSupplier available){this(player,channel,available,Native950NotesUi::verify,System::nanoTime);}
    Native950NotesUi(Player player,Channel channel,BooleanSupplier available,Runnable verifier,LongSupplier clock){
        this.player=Objects.requireNonNull(player);this.channel=Objects.requireNonNull(channel);this.available=Objects.requireNonNull(available);this.verifier=Objects.requireNonNull(verifier);this.clock=Objects.requireNonNull(clock);
    }
    /** Invoke after each34 or1417 mount: its onLoad2442 intentionally clears all30 text variables. */
    public void opened(int face){checkOwner();if(!face(face)||!mounted(face))return;verifier.run();publish();}
    public void closed(int face){checkOwner();if(pending!=null&&pending.face==face)cancelInput();if(colourFace==face)closeColour();}
    public boolean active(){checkOwner();return pending!=null;}
    private boolean ready(){return available.getAsBoolean()&&player.getRealChannel()==channel&&channel.isActive()&&!player.isDead()&&!player.isLocked()&&!player.closeInterfaceLocked;}
    private static boolean face(int face){return face==34||face==1417;}
    private boolean mounted(int face){return player.getInterfaceManager().getInterfaceParentId(face)!=-1;}
    private byte[] raw(){return Native950FeatureState.stored(player).get(TAG);}
    private List<Note> notes(){return decode(raw());}
    public boolean handle(Native950Actions.InterfaceAction a){
        checkOwner();int face=a.interfaceId(),component=a.componentId();
        if(face==975){
            if(colourFace==-1)return false;
            if(a.slot()!=-1||a.itemId()!=-1||a.option()!=1)return true;
            if(!ready()||!colourOwner()){closeColour();return true;}
            if(component==16){closeColour();return true;}
            int colour=component==13?0:component==11?1:component==6?2:component==9?3:-1;
            if(colour<0)return false;
            List<Note> notes=notes();if(selected>=0&&selected<notes.size()){
                Note old=notes.get(selected);notes.set(selected,new Note(old.text,colour));commit(notes);
            }
            closeColour();publish();return true;
        }
        if(!face(face))return false;
        int rows=face==34?12:9,toolbar=face==34?16:13;
        if(component!=rows&&component!=toolbar)return false;
        System.out.println("[Native950Notes] action face="+face+" component="+component+" option="+a.option()
                +" slot="+a.slot()+" item="+a.itemId()+" ready="+ready()+" parent="
                +player.getInterfaceManager().getInterfaceParentId(face)+" count="+notes().size());
        if(!ready()||!mounted(face)||a.itemId()!=-1)return true;
        verifier.run();
        if(component==toolbar){
            if(a.slot()==1&&a.option()==1)begin(face,-1);return true;
        }
        List<Note> notes=notes();int at=noteIndex(a.slot());
        if(at<0||at>=notes.size()||a.option()<1||a.option()>4)return true;
        cancelInput();closeColour();
        switch(a.option()){
            case 1:selected=selected==at?-1:at;selection();break;
            case 2:selected=at;begin(face,at);break;
            case 3:
                selected=at;selection();colourFace=face;colourParent=player.getInterfaceManager().getInterfaceParentId(face);
                // The local onOp first creates empty979 here. Replace only the notes-owned popup.
                channel.write(Native950Packets.openSub(1477,COLOUR_PARENT,975,true));
                player.getInterfaceManager().registerNativeOpen(975,1477,COLOUR_PARENT);
                channel.write(Native950Packets.runClientScript(13536,218,80,(face<<16)|rows,rowSlot(at),1,0,0,140,40));
                break;
            case 4:notes.remove(at);if(commit(notes)){selected=-1;publish();}break;
            default:break;
        }
        return true;
    }
    private void begin(int face,int at){
        if(pending!=null)return;
        List<Note> notes=notes();
        if(at<0&&notes.size()>=CAPACITY){message("You may only have 30 notes.");return;}
        if(at>=notes.size())return;
        if(mounted(FRAME)||mounted(INPUT)||player.getNative950Dialogues()!=null&&player.getNative950Dialogues().isOpen()){
            message("Please finish the current input before editing notes.");return;
        }
        pending=new Pending(face,player.getInterfaceManager().getInterfaceParentId(face),at,raw(),clock.getAsLong());
        channel.write(Native950Packets.openSub(1477,750,FRAME,true));channel.write(Native950Packets.openSub(FRAME,2,INPUT,true));
        player.getInterfaceManager().registerNativeOpen(FRAME,1477,750);player.getInterfaceManager().registerNativeOpen(INPUT,FRAME,2);
        channel.write(Native950Packets.hideInterface(1477,748,false));
        if(at>=0)channel.write(Native950Packets.varcString(2510,notes.get(at).text)); // script110 consumes2510 as the initial text
        channel.write(Native950Packets.runClientScript(110,at<0?"Enter a new note (up to 50 characters):":"Edit this note (up to 50 characters):"));
    }
    public boolean handle(Native950Actions.StringDialogueAction a){
        checkOwner();if(pending==null)return false;
        Pending request=pending;boolean owns=inputOwner();cancelInput();
        if(a.isNameDialogue()||!owns||!ready()||clock.getAsLong()-request.time>120000000000L
                ||player.getInterfaceManager().getInterfaceParentId(request.face)!=request.parent||!Arrays.equals(raw(),request.original))return true;
        String text=a.text()==null?"":a.text().trim();
        if(!validText(text)){message("Enter 1 to 50 plain-text characters for your note.");return true;}
        List<Note> notes=notes();
        if(request.index<0){if(notes.size()>=CAPACITY)return true;selected=notes.size();notes.add(new Note(text,0));}
        else{if(request.index>=notes.size())return true;selected=request.index;notes.set(selected,new Note(text,notes.get(selected).colour));}
        if(commit(notes))publish();return true;
    }
    /** Esc/PAUSE cancels immediately. Opening scripts can emit a CLOSE_MODAL echo, which gets a short grace. */
    public boolean closeModal(){checkOwner();if(pending==null)return false;if(clock.getAsLong()-pending.time>=1500000000L)cancelInput();return true;}
    public boolean cancelInput(){
        checkOwner();if(pending==null)return false;pending=null;
        if(!inputOwner())return true;
        channel.write(Native950Packets.runClientScript(1548,9));
        channel.write(Native950Packets.closeSub(FRAME,2));channel.write(Native950Packets.closeSub(1477,750));
        player.getInterfaceManager().unregisterNativeOpen(INPUT);player.getInterfaceManager().unregisterNativeOpen(FRAME);
        channel.write(Native950Packets.hideInterface(1477,748,true));channel.write(Native950Packets.runClientScript(1364));return true;
    }
    public void close(){checkOwner();cancelInput();closeColour();}
    private boolean inputOwner(){return player.getInterfaceManager().getInterfaceParentId(FRAME)==FRAME_PARENT&&player.getInterfaceManager().getInterfaceParentId(INPUT)==INPUT_PARENT;}
    private boolean colourOwner(){return colourFace!=-1&&player.getInterfaceManager().getInterfaceParentId(colourFace)==colourParent&&player.getInterfaceManager().getInterfaceParentId(975)==((1477<<16)|COLOUR_PARENT);}
    private void closeColour(){
        boolean owns=colourOwner();colourFace=-1;colourParent=-1;
        if(owns){channel.write(Native950Packets.runClientScript(16547));channel.write(Native950Packets.closeSub(1477,COLOUR_PARENT));player.getInterfaceManager().unregisterNativeOpen(975);}
    }
    private void selection(){player.getVarsManager().setVar(98,selected);channel.write(Native950Packets.varp(98,selected));}
    private void publish(){
        List<Note> notes=notes();if(selected>=notes.size())selected=-1;
        player.getVarsManager().setVar(97,1);channel.write(Native950Packets.varp(97,1));selection();
        int first=0,second=0;
        for(int i=0;i<CAPACITY;i++){
            Note note=i<notes.size()?notes.get(i):null;
            channel.write(Native950Packets.varcString(2254+i,note==null?"":note.text));
            if(note!=null){if(i<16)first|=note.colour<<(2*i);else second|=note.colour<<(2*(i-16));}
        }
        player.getVarsManager().setVar(99,first);player.getVarsManager().setVar(100,second);
        channel.write(Native950Packets.varp(99,first));channel.write(Native950Packets.varp(100,second));
        for(int face:new int[]{34,1417})if(mounted(face)){
            for(int index=0;index<CAPACITY;index++){int slot=rowSlot(index);channel.write(Native950Packets.interfaceEvents(face,face==34?12:9,slot,slot,30));}
            channel.write(Native950Packets.interfaceEvents(face,face==34?16:13,1,1,2));
            channel.write(Native950Packets.runClientScript(2443,face));
        }
    }
    // Current CC_CREATE_GROUP/CC_FINDCHILD3: group0 uses its child index directly;
    // other groups occupy 256-wide ranges beginning at 4096. Each notes row acts on child0.
    static int rowSlot(int index){if(index<0||index>=CAPACITY)throw new IllegalArgumentException("Note index");return index==0?0:(index+15)<<8;}
    static int noteIndex(int slot){if(slot==0)return 0;if(slot<4096||(slot&255)!=0)return -1;int index=(slot>>>8)-15;return index>=1&&index<CAPACITY?index:-1;}
    private boolean commit(List<Note> notes){
        byte[] bytes=encode(notes);
        try{
            // Account for fields materialized only at checkpoint, not merely the stored envelope.
            Native950FeatureState.capture(player).with(TAG,bytes);
            Native950FeatureState.put(player,TAG,bytes);return true;
        }catch(IllegalArgumentException full){message("Your saved notes cannot be expanded right now.");return false;}
    }
    private void message(String text){channel.write(Native950Packets.gameMessage(0,text));}
    private void checkOwner(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Notes belong to the world thread");}
    static boolean validText(String text){
        if(text==null||text.length()<1||text.length()>MAX_TEXT||!text.equals(text.trim()))return false;
        for(int i=0;i<text.length();i++){char c=text.charAt(i);if(c<' '||c=='<'||c=='>'||c==127)return false;}
        return Charset.forName("windows-1252").newEncoder().canEncode(text);
    }
    static byte[] encode(List<Note> notes){
        if(notes==null||notes.size()>CAPACITY)throw new IllegalArgumentException("Notes capacity");
        if(notes.isEmpty())return null;
        try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(1);out.writeByte(notes.size());
            for(Note note:notes){if(note==null||!validText(note.text)||note.colour<0||note.colour>3)throw new IllegalArgumentException("Invalid note");out.writeByte(note.colour);out.writeUTF(note.text);}return bytes.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static List<Note> decode(byte[] bytes){
        if(bytes==null)return new ArrayList<>();
        try{if(bytes.length<2||bytes.length>4592)return new ArrayList<>();DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes));
            if(in.readUnsignedByte()!=1)return new ArrayList<>();int count=in.readUnsignedByte();if(count>CAPACITY)return new ArrayList<>();
            List<Note> notes=new ArrayList<>();for(int i=0;i<count;i++){int colour=in.readUnsignedByte();notes.add(new Note(in.readUTF(),colour));}
            return in.available()==0?notes:new ArrayList<>();
        }catch(IOException|IllegalArgumentException invalid){return new ArrayList<>();}
    }
    public static synchronized void verify(){
        if(Cache.STORE!=null&&verified==Cache.STORE)return;
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Notes require the paired950 cache");
        Properties pins=new Properties();
        try(InputStream in=Native950NotesUi.class.getResourceAsStream("/native950/notes-ui-950.properties")){
            if(in==null)throw new IllegalStateException("Missing notes cache bindings");pins.load(in);
            if(pins.size()<70)throw new IllegalStateException("Incomplete notes cache bindings");
            for(String key:pins.stringPropertyNames()){String[] ids=key.split("\\.");byte[] raw=Cache.STORE.getIndexes()[Integer.parseInt(ids[0])].getFile(Integer.parseInt(ids[1]),Integer.parseInt(ids[2]));
                if(raw==null)throw new IllegalStateException("Missing notes cache file "+key);StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))hash.append(String.format("%02x",b&255));
                NativeCacheVerification.requireBinding("Notes",key,pins.getProperty(key),hash.toString());}
        }catch(RuntimeException e){throw e;}catch(Exception e){throw new IllegalStateException(e);}verified=Cache.STORE;
    }
}
