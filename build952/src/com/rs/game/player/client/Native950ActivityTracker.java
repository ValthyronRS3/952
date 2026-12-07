package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950CacheReader;
import com.rs.network.protocol.modern950.Native950Actions.InterfaceAction;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.util.*;
import java.util.function.IntConsumer;

/** Native path selection and five Activity Tracker slots. Preferences only: never awards progress. */
public final class Native950ActivityTracker {
    public static final int TAG=30;
    private static final Properties DATA=load();
    private static final int[] PATHS=ids(DATA.getProperty("paths"));
    private static final Native950CacheReader CACHE=new Native950CacheReader.Flat();
    private static Object verified;
    private final Player player;private final Channel channel;private final IntConsumer achievements;
    private boolean dropdown;
    static final class State {
        final int[] type=new int[5],id={-1,-1,-1,-1,-1},favourite={-1,-1,-1,-1};
        int book,category,selected;
    }
    public Native950ActivityTracker(Player p,Channel c,IntConsumer achievements){player=p;channel=c;this.achievements=achievements;p.getTemporaryAttributtes().put(ACTIVITY_KEY,this);} // BIG8P2 dnd: registered for activity (type 6) rows
    // BIG8P2 dnd: type 6 = an Adventures activity (minigame / D&D), id = its enum 6452 key (1-based); scripts 8229/9407.
    static final Object ACTIVITY_KEY=new Object();static final int ACTIVITY_ROWS=51;
    public static Native950ActivityTracker of(Player p){Object t=p.getTemporaryAttributtes().get(ACTIVITY_KEY);return t instanceof Native950ActivityTracker?(Native950ActivityTracker)t:null;}
    public boolean isActivityTracked(int key){State s=read(player);for(int i=0;i<5;i++)if(s.type[i]==6&&s.id[i]==key)return true;return false;}
    public boolean trackActivity(int key,boolean remove){if(!ready()||key<1||key>ACTIVITY_ROWS)return false;return track(6,key,remove);}
    /** Slot32's authored content is1855, not the legacy1854 once mounted on now-unrelated371. */
    public void bootstrap(){
        verify();publish();
        if(player.getInterfaceManager().getInterfaceParentId(1855)==-1&&!player.getInterfaceManager().containsInterfaceAtParent(1477,388)){
            channel.write(Native950Packets.openSub(1477,388,1855,true));player.getInterfaceManager().registerNativeOpen(1855,1477,388);
            channel.write(Native950Packets.hideInterface(1477,386,true));
        }
        if(!Native950PersistentHudLayouts.hasSaved(player)){int wrapper=(1477<<16)|386;
        channel.write(Native950Packets.runClientScript(11145,300,300,0,0,wrapper));channel.write(Native950Packets.runClientScript(13268,12,80,2,2,wrapper));
        channel.write(Native950Packets.runClientScript(8361,32));channel.write(Native950Packets.hideInterface(1477,386,true));channel.write(Native950Packets.runClientScript(8707,32));channel.write(Native950Packets.runClientScript(8708,32,8));}refresh();
    }
    public void restored(int face){if(face==1855){publish();refresh();}}
    public void opened(int menu,int page){
        if(menu==0&&page==4||menu==3&&page==6){verify();publish();refresh();paths();}
    }
    public void closed(int menu,int page){if(menu==0&&page==4||menu==3&&page==6)dropdown=false;}
    private boolean ready(){return player.getRealChannel()==channel&&channel.isActive()&&player.isActive()&&!player.hasFinished()&&!player.isDead();}
    private boolean pathsMounted(){return player.getInterfaceManager().getInterfaceParentId(1895)==((1448<<16)|7);}
    private boolean trackerMounted(){int at=player.getInterfaceManager().getInterfaceParentId(1855);return at==((1477<<16)|388)||at==((1448<<16)|3)||at==((1448<<16)|5);}
    static State read(Player p){return decode(Native950FeatureState.stored(p).get(TAG));}
    public static boolean validAchievement(int task){return task>=0&&task<65535&&CACHE.fileExists(57,task>>>7,task&127);}
    public boolean isAchievementTracked(int task){State s=read(player);for(int i=0;i<5;i++)if(s.type[i]==2&&s.id[i]==task)return true;return false;}
    public boolean isAchievementFavourite(int task){return index(read(player).favourite,task)>=0;}
    public boolean trackAchievement(int task,boolean remove){if(!ready()||!validAchievement(task))return false;return track(2,task,remove);}
    /**
     * Keeps rows the player chose. Rows holding one of {@code managed} are the league list: a completed one is
     * cleared, and empty rows are filled from {@code show} in order. Login calls this before the player is active.
     */
    public void showManaged(int[] managed,int[] show){
        if(managed==null||show==null||player.getRealChannel()!=channel||!channel.isActive()||player.hasFinished()||player.isDead())return;
        State s=read(player);boolean[] kept=new boolean[show.length];boolean changed=false;
        for(int i=0;i<5;i++){
            if(s.type[i]!=2||index(managed,s.id[i])<0)continue;
            int want=index(show,s.id[i]);
            if(want>=0&&!kept[want])kept[want]=true;
            else{s.type[i]=0;s.id[i]=-1;changed=true;}
        }
        for(int i=0,w=0;i<5;i++){
            if(s.type[i]!=0)continue;
            while(w<show.length&&(kept[w]||!validAchievement(show[w])))w++;
            if(w>=show.length)break;
            s.type[i]=2;s.id[i]=show[w];kept[w]=true;changed=true;
        }
        if(!changed||!save(s))return;publish();refresh();
    }
    public boolean favouriteAchievement(int task,boolean remove){
        if(!ready()||!validAchievement(task))return false;State s=read(player);int at=index(s.favourite,task);
        if(remove){if(at<0)return true;s.favourite[at]=-1;}else if(at<0){at=index(s.favourite,-1);if(at<0){message("You can favourite up to four achievements.");return false;}s.favourite[at]=task;}
        if(!save(s))return false;publish();return true;
    }
    // 952: Adventure Guide pins. Type 11 = tier, 12 = path, 13 = step (client script 21440 / 8229).
    static boolean guide(int type){return type>=11&&type<=13;}
    public boolean isGuidePinned(int type,int id){State s=read(player);for(int i=0;i<5;i++)if(s.type[i]==type&&s.id[i]==id)return true;return false;}
    /** Pins or unpins; returns whether the tracker changed. */
    public boolean toggleGuidePin(int type,int id){if(!ready()||!guide(type)||id<0)return false;return track(type,id,isGuidePinned(type,id));}
    private boolean track(int type,int id,boolean remove){
        State s=read(player);int at=-1;for(int i=0;i<5;i++)if(s.type[i]==type&&s.id[i]==id){at=i;break;}
        if(remove){if(at<0)return true;s.type[at]=0;s.id[at]=-1;if(type==3&&s.selected==id)s.selected=0;}
        else if(at<0){for(int i=0;i<5;i++)if(s.type[i]==0){at=i;break;}if(at<0){message("The Activity Tracker can hold five activities. Remove one before adding another.");return false;}s.type[at]=type;s.id[at]=id;}
        if(!save(s))return false;publish();refresh();return true;
    }
    public boolean handle(InterfaceAction a){
        if(!ready())return false;
        if(dropdown&&!(a.interfaceId()==1477&&a.componentId()==897))dropdown=false;
        if(a.interfaceId()==1477&&a.componentId()==897&&dropdown){
            dropdown=false;if(!pathsMounted()||a.itemId()!=-1||a.option()!=1)return true;
            State s=read(player);int[] categories=book(s.book);if(a.slot()<0||a.slot()>=categories.length)return true;
            s.category=a.slot();if(save(s)){publish();paths();}return true;
        }
        if(a.interfaceId()==1855&&a.componentId()==5&&trackerMounted()){
            if(a.itemId()!=-1||a.slot()<0||a.slot()>=5||a.option()!=1&&a.option()!=6)return true;
            State s=read(player);int row=0,at=-1;for(int i=0;i<5;i++)if(s.type[i]!=0){if(row++==a.slot()){at=i;break;}}if(at<0)return true;
            if(a.option()==6){track(s.type[at],s.id[at],true);return true;}
            setVar(8741,at+1);
            if(s.type[at]==2&&achievements!=null)achievements.accept(s.id[at]);
            else if(s.type[at]==3){s.selected=s.id[at];if(save(s)){publish();paths();refresh();}}return true;
        }
        if(a.interfaceId()!=1895||!pathsMounted())return false;
        if(a.itemId()!=-1||a.option()!=1)return true;State s=read(player);
        if(a.componentId()==6&&a.slot()==-1){dropdown=true;channel.write(Native950Packets.interfaceEvents(1477,897,0,book(s.book).length-1,2));return true;}
        if(a.componentId()==40&&a.slot()==-1){s.book=(s.book+1)%5;s.category=0;if(save(s)){publish();paths();}return true;}
        if(a.componentId()==35&&a.slot()==-1){s.category=0;s.selected=0;if(save(s)){publish();paths();}return true;}
        if((a.componentId()==26||a.componentId()==31)&&a.slot()==-1){int bit=a.componentId()==26?48342:48343;setBit(bit,1-player.getVarsManager().getBitValue(bit));paths();return true;}
        if(a.componentId()==19&&a.slot()>=0){
            // Authored filters use client quest/achievement predicates. Never map a filtered row
            // against unfiltered enum order and accidentally follow another path.
            if(player.getVarsManager().getBitValue(48342)!=0||player.getVarsManager().getBitValue(48343)!=0){
                setBit(48342,0);setBit(48343,0);paths();message("Showing all paths. Please select the path again.");return true;
            }
            int[] categories=book(s.book);if(s.category<=0||s.category>=categories.length)return true;
            int[] rows=ids(DATA.getProperty("category."+categories[s.category]));if(a.slot()>=rows.length)return true;
            int path=Integer.parseInt(DATA.getProperty("path."+rows[a.slot()],"-1"));if(Arrays.binarySearch(PATHS,path)<0)return true;
            if(s.selected==path){s.selected=0;if(save(s)){publish();paths();}return true;}
            // Tracking a locked path does not fulfil its requirements or mark any step complete.
            if(!track(3,path,false))return true;s=read(player);s.selected=path;if(save(s)){publish();paths();refresh();}return true;
        }
        return true;
    }
    private void publish(){State s=read(player);for(int i=0;i<5;i++){setBit(44834+i*2,s.type[i]);setBit(44835+i*2,s.type[i]==3||s.type[i]==6/*BIG8P2 dnd*/||guide(s.type[i])?s.id[i]:0);setVar(9622+i,s.type[i]==2?s.id[i]:-1);}for(int i=0;i<4;i++)setVar(9616+i,s.favourite[i]);setVar(8729,s.book);setVar(7123,s.category);setVar(7124,s.selected);}
    /** Redraws the rows so their progress text is read again. */
    void redraw(){refresh();}
    private void refresh(){if(trackerMounted()){channel.write(Native950Packets.interfaceEvents(1855,5,0,4,66));channel.write(Native950Packets.runClientScript(9057,1));}}
    private void paths(){if(!pathsMounted())return;for(int button:new int[]{6,26,31,35,40})channel.write(Native950Packets.interfaceEvents(1895,button,-1,-1,2));channel.write(Native950Packets.interfaceEvents(1895,19,0,1023,2));channel.write(Native950Packets.runClientScript(13585));}
    private void setVar(int id,int value){player.getVarsManager().setVar(id,value);channel.write(Native950Packets.varp(id,value));}
    private void setBit(int id,int value){player.getVarsManager().setVarBit(id,value);channel.write(Native950Packets.varbitLarge(id,value));}
    private void message(String text){channel.write(Native950Packets.gameMessage(0,text));}
    private boolean save(State s){try{Native950FeatureState.put(player,TAG,encode(s));return true;}catch(IllegalArgumentException full){message("Your Activity Tracker preferences could not be saved because optional character storage is full.");return false;}}
    static byte[] encode(State s){try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(1);out.writeByte(s.book);out.writeByte(s.category);out.writeInt(s.selected);for(int i=0;i<5;i++){out.writeByte(s.type[i]);out.writeInt(s.id[i]);}for(int id:s.favourite)out.writeInt(id);return bytes.toByteArray();}catch(IOException impossible){throw new AssertionError(impossible);}}
    static State decode(byte[] bytes){State s=new State();if(bytes==null)return s;try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))){if(in.readUnsignedByte()!=1)return s;s.book=in.readUnsignedByte();s.category=in.readUnsignedByte();s.selected=in.readInt();if(s.book>=5||s.category>=book(s.book).length||s.selected!=0&&Arrays.binarySearch(PATHS,s.selected)<0)return new State();Set<String> seen=new HashSet<>();for(int i=0;i<5;i++){int type=in.readUnsignedByte(),id=in.readInt();if(type==0?id!=-1:type==2?!validAchievement(id):type==3?Arrays.binarySearch(PATHS,id)<0:type==6/*BIG8P2 dnd*/?id<1||id>ACTIVITY_ROWS:guide(type)?id<0:true)return new State();if(type!=0&&!seen.add(type+":"+id))return new State();s.type[i]=type;s.id[i]=id;}Set<Integer> fav=new HashSet<>();for(int i=0;i<4;i++){int id=in.readInt();if(id!=-1&&(!validAchievement(id)||!fav.add(id)))return new State();s.favourite[i]=id;}return in.available()==0?s:new State();}catch(IOException bad){return new State();}}
    private static int index(int[] values,int value){for(int i=0;i<values.length;i++)if(values[i]==value)return i;return -1;}
    static int[] book(int book){return ids(DATA.getProperty("book."+book));}
    private static int[] ids(String value){if(value==null||value.isEmpty())return new int[0];String[] split=value.split(",");int[] out=new int[split.length];for(int i=0;i<out.length;i++)out[i]=Integer.parseInt(split[i]);return out;}
    public static synchronized void verify(){if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Tracker requires paired950 cache");if(verified==Cache.STORE)return;for(String key:DATA.stringPropertyNames())if(key.startsWith("pin.")){String[] id=key.substring(4).split("/");if(!DATA.getProperty(key).equals(CACHE.sha256(Integer.parseInt(id[0]),Integer.parseInt(id[1]),Integer.parseInt(id[2]))))throw new IllegalStateException("Changed Tracker binding "+key);}verified=Cache.STORE;}
    private static Properties load(){Properties p=new Properties();try(InputStream in=Native950ActivityTracker.class.getResourceAsStream("/native950/activity-tracker-950.properties")){if(in==null)throw new IllegalStateException("Missing Tracker bindings");p.load(in);return p;}catch(IOException e){throw new IllegalStateException(e);}}
}
