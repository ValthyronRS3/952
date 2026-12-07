package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Read-only current-cache audit. Asset availability is not rendered-client certification. */
public final class Native950ClassicBossPresentationAcceptance {
    static final String[] KEYS={"king-black-dragon","kalphite-queen","exiled-kalphite-queen","kalphite-king","corporeal-beast","giant-mole","chaos-elemental","dagannoth-kings","bork","barrows-brothers","rise-of-the-six","tztok-jad","har-aken","queen-black-dragon","the-magister","legiones","demon-flash-mob","dungeoneering-floor-bosses","dominion-tower","soul-wars-avatars","nomad","barrelchest","culinaromancer","dream-mentor-bosses","pest-queen"};
    static int checks;
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){try{
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int soundRows=0;Set<Integer> audio=new TreeSet<>();
        for(String key:KEYS){
            boolean resources=Native950ClassicBossPresentationAcceptance.class.getResource(Native950BossDataTable.path(key,"presentation.tsv"))!=null;
            if(resources)Native950BossPresentation.verify(key);
            check(resources||key.equals("barrelchest")||key.equals("soul-wars-avatars"),"unexpected missing presentation table "+key);
            Set<Integer> soundIds=new TreeSet<>();int sounded=0;
            for(int id:Native950BossPresentation.ids(key,"SEQ")){
                AnimationDefinitions sequence=AnimationDefinitions.getAnimationDefinitions(id);
                check(sequence.decodeFailure==null,"sequence decode "+key+":"+id);
                boolean sound=false;
                if(sequence.handledSounds!=null)for(int[] frame:sequence.handledSounds)if(frame!=null&&frame.length>0){
                    sound=true;
                    for(int n=0;n<frame.length;n++){
                        int soundId=n==0?frame[n]>>>8:frame[n];
                        byte[] archive=Native950QuestPinFile.raw("14."+soundId+".0");
                        check(archive!=null&&archive.length>0,"missing embedded sound "+key+" sequence="+id+" sound="+soundId);
                        soundIds.add(soundId);audio.add(soundId);soundRows++;
                    }
                }
                if(sound)sounded++;
            }
            System.out.println(key+" sequences="+Native950BossPresentation.ids(key,"SEQ").size()+" withSound="+sounded+" soundArchives="+soundIds.size()+" HUD="+Native950BossPresentation.ids(key,"HUD"));
        }
        for(String key:new String[]{"king-black-dragon","kalphite-queen","exiled-kalphite-queen","kalphite-king","corporeal-beast","giant-mole","chaos-elemental","tztok-jad","har-aken","queen-black-dragon","the-magister","legiones","rise-of-the-six"})
            check(!Native950BossPresentation.ids(key,"HUD").isEmpty(),"missing retail HUD binding "+key);
        // These public multi-boss battles need per-viewer targeting; last-spawn tracking is incorrect.
        // BOSSAUTH vorago: the Kings' bars are per viewer (Native950BossHud.trackPerViewer) - one retail struct per King - never a shared last-spawn bar
        check(Native950BossPresentation.ids("dagannoth-kings","HUD").equals(java.util.Arrays.asList(4917,4918,4919)),"DK shows each viewer the bar of the King they fight (4917-4919), not a shared last-spawn HUD");
        check(Native950BossPresentation.ids("barrows-brothers","HUD").isEmpty(),"Barrows must not share a last-spawn HUD");
        System.out.println("PASS Native950ClassicBossPresentationAcceptance: "+checks+" checks; "+KEYS.length+" modules inventoried; "+soundRows+" embedded sound references / "+audio.size()+" unique archives available");
    }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
