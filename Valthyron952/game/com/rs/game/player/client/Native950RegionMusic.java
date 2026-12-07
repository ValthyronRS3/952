package com.rs.game.player.client;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.IntConsumer;

/** Session-owned audio, resolved from the final tile and retired synchronously on logout. */
public final class Native950RegionMusic {
    private final Function<Integer, Native950RegionMusicCatalog.Track> catalog;
    private final IntConsumer play,overlay;
    private boolean started,closed,manual,playlistEnabled,shuffle;
    private int region=-1,archive=-1,replayRequested=-1,jingle=-1;
    private Native950RegionMusicCatalog.Track selected,regional,loop;
    private List<Native950RegionMusicCatalog.Track> playlist=Collections.emptyList();
    private long changes;

    /** Compatibility for callers without an independently framed jingle sink. */
    public Native950RegionMusic(Function<Integer,Native950RegionMusicCatalog.Track> catalog,IntConsumer play) {
        this(catalog,play,null);
    }
    public Native950RegionMusic(Function<Integer,Native950RegionMusicCatalog.Track> catalog,IntConsumer play,IntConsumer overlay) {
        this.catalog=Objects.requireNonNull(catalog,"catalog");this.play=Objects.requireNonNull(play,"play");this.overlay=overlay;
    }
    public void start(int regionId) {
        if(closed||started)return;started=true;update(regionId);
    }
    public void update(int regionId) {
        if(!started||closed)return;
        Native950RegionMusicCatalog.Track current=catalog.apply(regionId);
        boolean changed=(current==null?-1:current.trackId)!=(regional==null?-1:regional.trackId);
        if(region==regionId&&replayRequested==-1&&!changed)return;
        boolean moved=region!=regionId,first=region==-1,replay=replayRequested==archive&&archive>=0;
        regional=current;
        Native950RegionMusicCatalog.Track next=selected;
        if(loop!=null)next=loop;
        else if(playlistEnabled&&!playlist.isEmpty()) {
            if(first||index(selected)<0)next=playlist.get(0);
            else if(replay)next=next();
        } else if(moved||changed&&!manual)next=regional;
        // A prior-region completion never restarts the old manual selection after movement.
        boolean repeat=replay&&(!moved||loop!=null||playlistEnabled);
        region=regionId;replayRequested=-1;
        if(moved&&loop==null&&!playlistEnabled)manual=false;
        select(next,first||repeat);
    }
    private void select(Native950RegionMusicCatalog.Track track,boolean force) {
        int next=track==null?-1:track.archiveId;selected=track;
        if(force||next!=archive) {archive=next;replayRequested=-1;jingle=-1;play.accept(archive);changes++;}
        else archive=next;
    }
    /** An unlocked manual selection lasts until a region transition or programmed next track. */
    public boolean playTrack(Native950RegionMusicCatalog.Track track) {
        if(!started||closed||track==null)return false;
        replayRequested=-1;manual=true;select(track,true);return true;
    }
    /** Immutable playback program, installed before start when restoring saved preferences. */
    public void playlist(List<Native950RegionMusicCatalog.Track> tracks,boolean enabled,boolean random) {
        if(closed)return;
        List<Native950RegionMusicCatalog.Track> copy=new ArrayList<>();Set<Integer> ids=new HashSet<>();
        for(Native950RegionMusicCatalog.Track track:tracks) {
            if(track==null||!ids.add(track.trackId)||copy.size()>=100)throw new IllegalArgumentException("Invalid music playlist");
            copy.add(track);
        }
        boolean wasEnabled=playlistEnabled;playlist=Collections.unmodifiableList(copy);
        playlistEnabled=enabled&&!playlist.isEmpty();shuffle=random;
        if(!started||loop!=null)return;
        if(playlistEnabled&&index(selected)<0){manual=false;select(playlist.get(0),true);}
        else if(wasEnabled&&!playlistEnabled){manual=false;select(regional,false);}
    }
    public void loop(Native950RegionMusicCatalog.Track track) {
        if(closed)return;loop=track;
        if(started&&track!=null){manual=true;select(track,false);}
    }
    public boolean skip() {
        if(!started||closed||!playlistEnabled||playlist.isEmpty())return false;
        replayRequested=-1;loop=null;manual=false;select(next(),true);return true;
    }
    private int index(Native950RegionMusicCatalog.Track track) {
        if(track!=null)for(int i=0;i<playlist.size();i++)if(playlist.get(i).trackId==track.trackId)return i;
        return -1;
    }
    private Native950RegionMusicCatalog.Track next() {
        int current=index(selected),size=playlist.size();
        if(current<0)return playlist.get(0);
        int step=shuffle&&size>1?1+ThreadLocalRandom.current().nextInt(size-1):1;
        return playlist.get((current+step)%size);
    }
    public boolean isManual(){return manual;}
    public boolean isClosed(){return closed;}
    public boolean playlistEnabled(){return playlistEnabled;}
    /** Client110 represents both natural completion and native unmute; one notification per tick. */
    public void requestReplay(int archiveId) {
        if(closed||archiveId<0)return;
        if(archiveId==jingle) {
            jingle=-1;if(started)play.accept(archive);return;
        }
        if(started&&archiveId==archive)replayRequested=archiveId;
    }
    /** Opcode105 retains the music object; its type10 cleanup resumes that object client-side. */
    public void playJingle(int archiveId) {
        if(!started||closed||archiveId<0)return;
        if(overlay!=null){overlay.accept(archiveId);return;}
        jingle=archiveId;replayRequested=-1;play.accept(archiveId);
    }
    public void close(){closed=true;replayRequested=-1;jingle=-1;}
    public int jingleArchiveId(){return jingle;}
    public int regionId(){return region;}
    public int archiveId(){return archive;}
    public int trackId(){return selected==null?-1:selected.trackId;}
    public String trackName(){return selected==null?"":selected.name;}
    public int regionalTrackId(){return regional==null?-1:regional.trackId;}
    public String regionalTrackName(){return regional==null?"":regional.name;}
    public long changes(){return changes;}
}
