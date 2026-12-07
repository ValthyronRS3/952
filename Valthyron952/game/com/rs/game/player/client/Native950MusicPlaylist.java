package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Saved non-economic music preferences and the cache-authored 100 playlist slots. */
final class Native950MusicPlaylist {
    static final int FEATURE=11,LIMIT=100,EMPTY=32767;
    private static final int[][] SLOTS=load();
    private final Player player;
    private final Native950RegionMusic music;
    private final List<Integer> ids=new ArrayList<>();
    private boolean enabled,shuffle;
    private int loop=-1;
    Native950MusicPlaylist(Player player,Native950RegionMusic music) {
        this.player=player;this.music=music;
        byte[] bytes=Native950FeatureState.stored(player).get(FEATURE);
        if(bytes!=null)try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(bytes))) {
            if(in.readUnsignedByte()!=1)throw new IOException("Playlist version");
            int flags=in.readUnsignedByte(),loopId=in.readUnsignedShort(),count=in.readUnsignedByte();
            if((flags&~7)!=0||count>LIMIT||in.available()!=count*2)throw new IOException("Playlist shape");
            for(int i=0;i<count;i++){int id=in.readUnsignedShort();if(allowed(id)&&!ids.contains(id))ids.add(id);}
            enabled=(flags&1)!=0&&!ids.isEmpty();shuffle=(flags&2)!=0;
            if((flags&4)!=0&&allowed(loopId))loop=loopId;
        }catch(IOException malformed){ids.clear();enabled=false;shuffle=false;loop=-1;}
        apply();
    }
    private boolean allowed(int id) {
        Native950MusicUi.Row row=Native950MusicUi.row(id);
        return row!=null&&(row.free()||Native950MusicPlayer.isUnlocked(player,id))&&Native950MusicUi.available(row);
    }
    private static int[][] load() {
        int[][] result=new int[LIMIT][2];int count=0;
        try(InputStream raw=Native950MusicPlaylist.class.getResourceAsStream("/native950/music-playlist-950.tsv")) {
            if(raw==null)throw new IOException("Missing playlist slots");
            BufferedReader in=new BufferedReader(new InputStreamReader(raw,StandardCharsets.UTF_8));String line;
            while((line=in.readLine())!=null)if(!line.isEmpty()&&!line.startsWith("#")) {
                String[] f=line.split("\t");if(f.length!=5||count>=LIMIT||Integer.parseInt(f[0])!=count)throw new IOException("Invalid playlist slots");
                int low=Integer.parseInt(f[3]),high=Integer.parseInt(f[4]);
                if(low!=(count%2)*15||high!=low+14)throw new IOException("Invalid playlist bits");
                result[count++]=new int[]{Integer.parseInt(f[2]),low};
            }
            if(count!=LIMIT)throw new IOException("Incomplete playlist slots");
        }catch(IOException e){throw new IllegalStateException(e);}
        return result;
    }
    private Native950RegionMusicCatalog.Track track(int id) {
        Native950MusicUi.Row row=Native950MusicUi.row(id);
        return row==null?null:new Native950RegionMusicCatalog.Track(row.name,row.id,row.archive);
    }
    private void apply() {
        music.loop(track(loop));
        List<Native950RegionMusicCatalog.Track> tracks=new ArrayList<>();for(int id:ids)tracks.add(track(id));
        music.playlist(tracks,enabled,shuffle);
    }
    private void save() {
        byte[] bytes=new byte[5+ids.size()*2];bytes[0]=1;
        bytes[1]=(byte)((enabled?1:0)|(shuffle?2:0)|(loop>=0?4:0));int l=loop<0?EMPTY:loop;
        bytes[2]=(byte)(l>>>8);bytes[3]=(byte)l;bytes[4]=(byte)ids.size();
        for(int i=0;i<ids.size();i++){bytes[5+i*2]=(byte)(ids.get(i)>>>8);bytes[6+i*2]=(byte)(int)ids.get(i);}
        Native950FeatureState.put(player,FEATURE,bytes);
    }
    boolean add(int id) {
        if(!allowed(id)||ids.contains(id))return false;
        if(ids.size()==LIMIT){player.sendMessage("Your playlist is full (100 tracks).");return false;}
        ids.add(id);apply();save();return true;
    }
    boolean remove(int id) {
        if(!ids.remove(Integer.valueOf(id)))return false;
        if(ids.isEmpty())enabled=false;apply();save();return true;
    }
    int at(int slot){return slot<0||slot>=ids.size()?-1:ids.get(slot);}
    void toggle(){if(ids.isEmpty()){player.sendMessage("Add a music track to your playlist first.");return;}enabled=!enabled;apply();save();}
    void clear(){ids.clear();enabled=false;apply();save();}
    void shuffle(){shuffle=!shuffle;apply();save();}
    void loop(int id){if(!allowed(id))return;loop=loop==id?-1:id;apply();save();}
    void skip(){if(music.skip()){loop=-1;save();}}
    void play(int id,boolean fromPlaylist) {
        if(!allowed(id))return;loop=-1;music.loop(null);
        if(!music.playTrack(track(id)))return;
        if(fromPlaylist){enabled=true;apply();}save();
    }
    int loopId(){return loop;}
    List<Integer> snapshot(){return Collections.unmodifiableList(new ArrayList<>(ids));}
    Map<Integer,Integer> values() {
        Map<Integer,Integer> values=new TreeMap<>();
        for(int i=0;i<LIMIT;i++) {
            int base=SLOTS[i][0],low=SLOTS[i][1],mask=32767<<low;
            int value=values.containsKey(base)?values.get(base):player.getVarsManager().getValue(base);
            value=(value&~mask)|((i<ids.size()?ids.get(i):EMPTY)<<low);values.put(base,value);
        }
        int first=values.get(76)&0x3fffffff;
        values.put(76,first|(enabled?1<<30:0)|(shuffle?1<<31:0));
        values.put(82,(player.getVarsManager().getValue(82)&~32767)|(music.trackId()<0?EMPTY:music.trackId()));
        values.put(33,(player.getVarsManager().getValue(33)&~65535)|((loop<0?EMPTY:loop)<<1)|(loop>=0?1:0));
        return values;
    }
}
