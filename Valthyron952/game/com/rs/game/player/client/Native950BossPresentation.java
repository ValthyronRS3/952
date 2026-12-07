package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950NpcMasks;
import com.rs.network.protocol.modern950.Native950PlayerMasks;
import com.rs.network.protocol.modern950.Native950Packets;
import java.lang.ref.WeakReference;
import java.util.*;

/** Cache-pinned presentation, scoped to the battle that queued an effect. Unknown wire blocks stay refused. */
final class Native950BossPresentation {
    private static final Set<String> REGISTERED=Collections.synchronizedSet(new LinkedHashSet<String>());
    private static final Map<String,Map<String,Entry>> TABLES=new HashMap<String,Map<String,Entry>>();
    private static final Map<String,Object> VERIFIED=new HashMap<String,Object>();
    // BOSSFIX gfx: IDENTITY keys. Graphics has value equality, so a WeakHashMap kept the FIRST equal instance as its key; once that
    // instance was collected the entry vanished while an equal, still-queued instance was refused on the wire (GC-timing flake,
    // Native950BRasialAcceptance). Every queue creates its own Graphics, so the exact instance is the key; entries no entity still
    // holds are pruned on each insert, which bounds the map without depending on the garbage collector.
    private static final Map<Graphics,List<Mark>> GRAPHICS=new IdentityHashMap<Graphics,List<Mark>>();
    private static final Map<NPC,Transform> TRANSFORMS=new WeakHashMap<NPC,Transform>();
    private Native950BossPresentation() { }
    static void register(String key){if(Native950BossPresentation.class.getResource(Native950BossDataTable.path(key,"presentation.tsv"))!=null)verify(key);REGISTERED.add(key);}
    static Set<String> registered(){synchronized(REGISTERED){return Collections.unmodifiableSet(new LinkedHashSet<String>(REGISTERED));}}
    static synchronized void verify(String key){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())throw new IllegalStateException("Boss presentation requires the 950 cache");
        if(VERIFIED.get(key)==Cache.STORE)return;
        Map<String,Entry> rows=table(key);
        for(Entry e:rows.values()){
            String pin=pinKey(e.kind,e.id);
            if(pin==null)throw new IllegalStateException("Presentation kind requires protocol evidence not yet implemented: "+e.kind);
            byte[] raw=Native950QuestPinFile.raw(pin);
            if(raw==null||!Native950QuestPinFile.sha(raw).equals(e.sha))throw new IllegalStateException("Changed/missing boss presentation asset "+key+" "+e.kind+" "+e.id);
            if("HUD".equals(e.kind))Native950BossHud.verifyStruct(e.id); // BOSSAV av-telos: a boss-bar config struct must still name its boss (param 8849)
            if("BUFF".equals(e.kind))Native950BuffBar.driveBoss(e.id); // BOSSAV av-telos: a pinned boss buff struct becomes a driven entry (side/countdown from its own params)
        }
        VERIFIED.put(key,Cache.STORE);
    }
    // BOSSAV av-telos: the ids of one kind a boss allow-lists (dev fx listings, HUD defaults)
    static synchronized List<Integer> ids(String key,String kind){
        List<Integer> out=new ArrayList<Integer>();if(key==null||Native950BossPresentation.class.getResource(Native950BossDataTable.path(key,"presentation.tsv"))==null)return out;
        for(Entry e:table(key).values())if(e.kind.equals(kind))out.add(e.id);return out;
    }
    static synchronized boolean allows(String key,String kind,int id){
        if(key==null||id<0)return false;
        if(Native950BossPresentation.class.getResource(Native950BossDataTable.path(key,"presentation.tsv"))==null)return false;
        Entry e=table(key).get(kind+":"+id);if(e==null)return false;verify(key);return true;
    }
    private static Map<String,Entry> table(String key){
        Map<String,Entry> table=TABLES.get(key);if(table!=null)return table;
        table=new LinkedHashMap<String,Entry>();
        for(Map<String,String> row:Native950BossDataTable.load(key,"presentation.tsv")){
            String kind=Native950BossDataTable.required(row,"kind"),sha=Native950BossDataTable.required(row,"sha256"),evidence=Native950BossDataTable.required(row,"evidence"),quote=Native950BossDataTable.required(row,"quoteOrLink");
            int id=Native950BossDataTable.integer(row,"id");
            if(id<0||!sha.matches("[a-f0-9]{64}")||!("a".equals(evidence)||"b".equals(evidence)||"c".equals(evidence))||"-".equals(quote))throw new IllegalArgumentException("Unverified presentation row "+key+" "+kind+" "+id);
            Entry e=new Entry(kind,id,sha);if(table.put(kind+":"+id,e)!=null)throw new IllegalArgumentException("Duplicate presentation row "+kind+":"+id);
        }
        TABLES.put(key,Collections.unmodifiableMap(table));return table;
    }
    static String pinKey(String kind,int id){
        if("SPOT".equals(kind)||"PROJ".equals(kind))return Native950QuestPinFile.spotKey(id);
        if("SEQ".equals(kind)||"LOCSEQ".equals(kind))return Native950QuestPinFile.animationKey(id);
        if("TRANSFORM".equals(kind))return Native950QuestPinFile.npcKey(id);
        if("LOC".equals(kind))return Native950QuestPinFile.objectKey(id);
        if("VARP".equals(kind))return Native950QuestPinFile.varpKey(id);
        if("VARBIT".equals(kind))return Native950QuestPinFile.varbitKey(id);
        // BOSSAV av-telos: AUDIO/HUD/BAR kinds - SOUND = index-14 audio archive (VORBIS_SOUND/VORBIS_SPEECH_SOUND id space),
        // HUD/BUFF = struct (boss-bar config struct / buff-bar struct), IFACE = the interface's component 0, BAR = headbar config 2/72
        if("SOUND".equals(kind))return "14."+id+".0";
        if("JINGLE".equals(kind))return "jingle."+id; // BOSSAUTH heart: an index-40 jingle archive, pinned like the level-up jingles (Native950QuestPinFile.raw "jingle.<id>")
        if("HUD".equals(kind)||"BUFF".equals(kind))return Native950QuestPinFile.structKey(id);
        if("IFACE".equals(kind))return "3."+id+".0";
        if("BAR".equals(kind))return "2.72."+id;
        return null;
    }
    private static final class Entry{final String kind,sha;final int id;Entry(String k,int i,String s){kind=k;id=i;sha=s;}}
    private static final class Mark{final WeakReference<Entity> entity;final WeakReference<Native950BossBattle> battle;Mark(Entity e,Native950BossBattle b){entity=new WeakReference<Entity>(e);battle=new WeakReference<Native950BossBattle>(b);}}
    private static final class Transform{final int id;final WeakReference<Native950BossBattle> battle;Transform(int id,Native950BossBattle b){this.id=id;battle=new WeakReference<Native950BossBattle>(b);}}
    private static Native950BossBattle battle(Entity e){return e instanceof NPC?Native950BossBattle.of((NPC)e):e instanceof Player?Native950BossBattle.ofMember((Player)e):null;}
    private static boolean member(Entity e,Native950BossBattle b){return e!=null&&b!=null&&!b.closed()&&(e instanceof NPC?Native950BossBattle.of((NPC)e)==b:e instanceof Player&&(b.roster().contains((Player)e)||b.participants().containsKey((Player)e)));}
    private static boolean permitted(Entity e,Native950BossBattle b,String kind,int id){
        if(!member(e,b)){refuse(b,"foreign-entity:"+kind);return false;}
        if(!allows(b.owner().key(),kind,id)){refuse(b,"unlisted:"+kind+":"+id);return false;}return true;
    }
    private static void refuse(Native950BossBattle b,String reason){if(b!=null)b.recordRefusal("presentation:"+reason,1);}
    static void graphic(Entity on,int spotanim,Native950BossBattle b){
        if(spotanim==-1&&member(on,b)){on.setNextGraphics(new Graphics(-1));return;} // BOSSES10-VIS raksha: clear the slot of a looping cache spot (no id admitted)
        if(!permitted(on,b,"SPOT",spotanim))return;
        Graphics graphic=new Graphics(spotanim);synchronized(GRAPHICS){pruneGraphics();List<Mark> marks=new ArrayList<Mark>();marks.add(new Mark(on,b));GRAPHICS.put(graphic,marks);}on.setNextGraphics(graphic); // BOSSES10-VIS raksha; BOSSFIX gfx: identity key
    }
    /** BOSSFIX gfx: drop marks whose instance no live entity still has queued (called under the GRAPHICS lock). */
    private static void pruneGraphics(){
        for(Iterator<Map.Entry<Graphics,List<Mark>>> it=GRAPHICS.entrySet().iterator();it.hasNext();){
            Map.Entry<Graphics,List<Mark>> entry=it.next();Graphics g=entry.getKey();boolean held=false;
            for(Mark m:entry.getValue()){Entity x=m.entity.get();if(x!=null&&(x.getNextGraphics1()==g||x.getNextGraphics2()==g||x.getNextGraphics3()==g||x.getNextGraphics4()==g)){held=true;break;}}
            if(!held)it.remove();
        }
    }
    static void animate(Entity e,int sequence,Native950BossBattle b){if(permitted(e,b,"SEQ",sequence))e.setNextAnimation(new Animation(sequence));}
    /**
     * One sequence in slot 0, {@code -1} pads in the other three (947 NPC baseline
     * {@code (id,-1,-1,-1,0)}). Some animaya clips blank when every slot repeats the same id.
     */
    static void animatePrimary(Entity e,int sequence,Native950BossBattle b){
        if(permitted(e,b,"SEQ",sequence))e.setNextAnimation(new Animation(sequence,-1,-1,-1,0));
    }
    static void transform(NPC npc,int form,Native950BossBattle b){
        if(!permitted(npc,b,"TRANSFORM",form))return;
        boolean claimed=false;for(int id:b.key().forms)if(id==form)claimed=true;
        if(!claimed){refuse(b,"unclaimed-transform:"+form);return;}
        int size=Native950BossProfiles.profile(b.key().key,form).size;
        if(b.fight(npc)==null){
            // Placed service actors have no combat profile. Only same-footprint, pinned forms are allowed.
            if(npc.getSize()!=size)throw new IllegalArgumentException("A placed boss actor cannot resize");
            npc.setNative950Definition(form);
        }else npc.setNative950BossDefinition(form,size);
        synchronized(TRANSFORMS){TRANSFORMS.put(npc,new Transform(form,b));}
    }
    static void say(NPC npc,String text,Native950BossBattle b){if(member(npc,b)&&text!=null)npc.setNextForceTalk(new ForceTalk(text));else refuse(b,"foreign-entity:chat");}
    static void face(NPC npc,Entity e,Native950BossBattle b){if(member(npc,b)&&e!=null)npc.setNextFaceEntity(e);else refuse(b,"foreign-entity:face");}
    static void faceTile(NPC npc,WorldTile t,Native950BossBattle b){if(member(npc,b)&&t!=null)npc.setNextFaceWorldTile(t);else refuse(b,"foreign-entity:face-tile");}
    static boolean allowsGraphic(Graphics g){
        List<Mark> marks;synchronized(GRAPHICS){marks=GRAPHICS.get(g);marks=marks==null?null:new ArrayList<Mark>(marks);}if(marks==null)return false; // BOSSES10-VIS raksha: any mark whose entity holds this exact instance
        for(Mark m:marks){Entity e=m.entity.get();Native950BossBattle b=m.battle.get();
            if(member(e,b)&&(e.getNextGraphics1()==g||e.getNextGraphics2()==g||e.getNextGraphics3()==g||e.getNextGraphics4()==g))return true;
            if(heldInBattle(g,b))return true;} // BOSSES10-VIS rasial: the same battle queued this instance on another of its NPCs/participants
        return false;
    }
    // BOSSES10-VIS rasial: the instance being written was queued by the same battle on another of its NPCs/participants (two conjures, a ghost wall)
    private static boolean heldInBattle(Graphics g,Native950BossBattle b){
        if(g==null||b==null||b.closed())return false;
        List<Entity> in=new ArrayList<Entity>(b.npcs());in.addAll(b.roster().members());in.addAll(b.participants().keySet());
        for(Entity x:in)if(x!=null&&(x.getNextGraphics1()==g||x.getNextGraphics2()==g||x.getNextGraphics3()==g||x.getNextGraphics4()==g)&&member(x,b))return true;
        return false;
    }
    static boolean allowsTransform(NPC npc,int type){Transform t;synchronized(TRANSFORMS){t=TRANSFORMS.get(npc);}return t!=null&&t.id==type&&member(npc,t.battle.get());}
    static boolean extraNpcMasks(NPC npc,Native950NpcMasks.Update update,Player viewer){return Native950BossProtocol.extraNpcMasks(npc,update,viewer);}
    static boolean extraPlayerMasks(Player p,Native950PlayerMasks.Builder b,int viewerIndex){return false;}
    static final class Geometry{
        final int startHeight,endHeight,launchDelay,speed;
        static final Geometry DEFAULT=new Geometry(41,16,35,41);
        Geometry(int start,int end,int delay,int speed){if(start<0||start>255||end<0||end>255||delay<0||delay>65535||speed<1)throw new IllegalArgumentException("Invalid projectile geometry");startHeight=start;endHeight=end;launchDelay=delay;this.speed=speed;}
        @Override public String toString(){return "Geometry["+startHeight+","+endHeight+","+launchDelay+","+speed+"]";}
    }
    static int projectile(NPC from,Entity to,int graphic,Geometry g){
        Native950BossBattle b=battle(from);if(to==null||!permitted(from,b,"PROJ",graphic))return 0;
        int size=Math.max(1,from.getSize());return projectile(b,new WorldTile(from.getCoordFaceX(size),from.getCoordFaceY(size),from.getPlane()),new WorldTile(to),graphic,g);
    }
    static int projectile(WorldTile from,WorldTile to,int graphic,Geometry g){Native950BossBattle b=at(from);if(b==null||!allows(b.owner().key(),"PROJ",graphic)){refuse(b,"unlisted:PROJ:"+graphic);return 0;}return projectile(b,from,to,graphic,g);}
    private static int projectile(Native950BossBattle b,WorldTile from,WorldTile to,int graphic,Geometry g){
        if(g==null||from==null||to==null||from.getPlane()!=to.getPlane()){refuse(b,"projectile-geometry");return 0;}
        int dx=to.getX()-from.getX(),dy=to.getY()-from.getY();
        if(dx< -128||dx>127||dy< -128||dy>127){refuse(b,"projectile-range");return 0;}
        int distance=(int)Math.sqrt((double)dx*dx+(double)dy*dy),end=g.launchDelay+distance*30/Math.max(1,g.speed/10);
        if(end>65535){refuse(b,"projectile-duration");return 0;}
        for(Player viewer:World.getPlayers()){
            int[] zone=zone(viewer,from);if(zone==null)continue;
            write(viewer,Native950Packets.zonePartialFollows(zone[0],zone[1],from.getPlane()),Native950Packets.mapProjAnim(from.getX()&7,from.getY()&7,dx,dy,Native950Projectiles.NO_LOCK_ON,graphic,g.startHeight,g.endHeight,g.launchDelay,end,Native950Projectiles.DEFAULT_ANGLE,Native950Projectiles.SLOPE));
        }
        return (end+29)/30;
    }
    static int tileGraphic(WorldTile tile,int graphic){
        Native950BossBattle b=at(tile);if(b==null||!allows(b.owner().key(),"SPOT",graphic)){refuse(b,"unlisted:SPOT:"+graphic);return 0;}
        int sent=0;for(Player p:World.getPlayers()){int[] z=zone(p,tile);if(z!=null&&write(p,Native950Packets.zonePartialFollows(z[0],z[1],tile.getPlane()),Native950QuestPresentation.mapAnimPacket(tile.getX()&7,tile.getY()&7,graphic,0,0)))sent++;}return sent;
    }
    // BOSSES10-VIS mhekarnahz: battle-scoped (roster + participants only) delivery for an arena several battles share
    // (solo-together: at(tile) is ambiguous there and a broadcast would show one player's telegraphs to another), with the
    // MAP_ANIM angle byte b7 (950 0x140114e02 movzx -> 0x140114e47 mulss pi -> 0x140114e58 mulss 0.25: radians = b7*pi/4).
    static int memberTileGraphic(Native950BossBattle b,WorldTile tile,int graphic,int angle){
        if(b==null||b.closed()||tile==null||angle<0||angle>7||graphic<0||graphic>=0xffff||!allows(b.owner().key(),"SPOT",graphic)){refuse(b,"unlisted:SPOT:"+graphic);return 0;}
        int sent=0;for(Player p:members(b)){int[] z=zone(p,tile);if(z!=null&&write(p,Native950Packets.zonePartialFollows(z[0],z[1],tile.getPlane()),Native950Packets.packet(com.rs.network.protocol.modern950.Native950Protocol.ServerPacket.MAP_ANIM,
                new byte[]{(byte)((tile.getX()&7)<<4|(tile.getY()&7)),(byte)(graphic>>>8),(byte)graphic,0,0,0,0,(byte)angle,0,0,0})))sent++;}return sent;
    }
    static int memberProjectile(NPC from,WorldTile to,int graphic,Geometry g){
        Native950BossBattle b=battle(from);if(to==null||!permitted(from,b,"PROJ",graphic))return 0;
        int size=Math.max(1,from.getSize());WorldTile start=new WorldTile(from.getCoordFaceX(size),from.getCoordFaceY(size),from.getPlane());
        if(g==null||start.getPlane()!=to.getPlane()){refuse(b,"projectile-geometry");return 0;}
        int dx=to.getX()-start.getX(),dy=to.getY()-start.getY();if(dx< -128||dx>127||dy< -128||dy>127){refuse(b,"projectile-range");return 0;}
        int distance=(int)Math.sqrt((double)dx*dx+(double)dy*dy),end=g.launchDelay+distance*30/Math.max(1,g.speed/10);if(end>65535){refuse(b,"projectile-duration");return 0;}
        for(Player viewer:members(b)){int[] zone=zone(viewer,start);if(zone!=null)write(viewer,Native950Packets.zonePartialFollows(zone[0],zone[1],start.getPlane()),Native950Packets.mapProjAnim(start.getX()&7,start.getY()&7,dx,dy,Native950Projectiles.NO_LOCK_ON,graphic,g.startHeight,g.endHeight,g.launchDelay,end,Native950Projectiles.DEFAULT_ANGLE,Native950Projectiles.SLOPE));}
        return (end+29)/30;
    }
    private static Set<Player> members(Native950BossBattle b){Set<Player> out=new LinkedHashSet<Player>(b.roster().members());out.addAll(b.participants().keySet());return out;}
    static int locAnim(WorldObject o,int sequence){Native950BossBattle b=at(o);if(b==null||!allows(b.owner().key(),"LOCSEQ",sequence)||!allows(b.owner().key(),"LOC",o.getId())){refuse(b,"unlisted:LOCSEQ:"+sequence);return 0;}return Native950QuestPresentation.locAnim(o,sequence);}
    private static Native950BossBattle at(WorldTile tile){Native950BossBattle found=null;if(tile==null)return null;for(Native950BossBattle b:Native950BossBattle.live())if(!b.closed()&&b.arena()!=null&&b.arena().contains(tile)){if(found!=null)return null;found=b;}return found;}
    private static int[] zone(Player p,WorldTile tile){
        if(p==null||p.hasFinished()||!p.isNative950()||tile==null||p.getPlane()!=tile.getPlane())return null;
        int[] o=Native950QuestPresentation.origin(p);if(o==null)return null;int x=tile.getX()-o[0],y=tile.getY()-o[1];return x<0||y<0||x>=Native950Packets.SCENE_SIZE||y>=Native950Packets.SCENE_SIZE?null:new int[]{x>>3,y>>3};
    }
    private static boolean write(Player p,Native950Packets.Packet... packets){if(p==null||!p.isNative950()||!Native950PacketDispatcher.isTransportAttached(p.getRealChannel()))return false;for(Native950Packets.Packet packet:packets)p.getRealChannel().write(packet);return true;}
    // Unresearched UI/mask kinds are visible refusals until their protocol owner supplies evidence.
    // BOSSAV av-telos: HUD overlays (IFACE rows) mount in the retail "HUD Overlays" slot through Native950BossHud (enum 7716 key 1005)
    static void overlay(Player p,int iface,boolean open){Native950BossBattle b=battle(p);if(!open){Native950BossHud.closeOverlay(p,iface);return;}if(!permitted(p,b,"IFACE",iface))return;Native950BossHud.openOverlay(p,b,iface);}
    // BOSSAV av-telos: the id is a pinned 950 VARP/VARBIT row, so it is written as-is (VARBIT_LARGE / VARP_LARGE); the 910 facade
    // (getPackets().sendVarBit) resolves ids through the UI binding table and dropped every boss var it does not declare.
    static void var(Player p,int id,int value,boolean varbit){Native950BossBattle b=battle(p);if(!permitted(p,b,varbit?"VARBIT":"VARP",id))return;write(p,varbit?Native950Packets.varbitLarge(id,value):Native950Packets.varp(id,value));}
    static void hint(Player p,Entity e,WorldTile tile){if(battle(p)==null)return;if(e instanceof NPC)Native950QuestPresentation.hintArrow(p,(NPC)e);else if(e instanceof Player)Native950QuestPresentation.hintArrow(p,(Player)e);else if(tile!=null)Native950QuestPresentation.hintArrow(p,tile);else Native950QuestPresentation.clearHintArrow(p);}
    static void camera(Player p,Camera shot){refuse(battle(p),"unsupported:CAM:"+(shot==null?"null":shot.kind));}
    // BOSSAV av-telos: AUDIO. VORBIS_SOUND 54 (sound effect) and VORBIS_SPEECH_SOUND 44 (voice channel), both derived from the 950
    // parsers (reports/quests100-protocol.md s4; builders Native950QuestPresentation.soundPacket/voicePacket). An id must be a
    // SOUND row of the battle's boss (pinned index-14 archive with evidence) and the listener a member of that battle; sounds
    // attached to sequence frames need no call - the client plays them with the animation.
    static boolean sound(Player p,int id){return audio(p,battle(p),id,false,0);}
    static boolean voice(Player p,int id){return audio(p,battle(p),id,true,0);}
    /** Every member (roster and damage participants) of the battle hears it; returns how many clients it was written to. */
    static int sound(Native950BossBattle b,int id){return audio(b,id,false,0);}
    /** Same as {@link #sound(Native950BossBattle,int)} with a VORBIS_SOUND delay (client cycles). */
    static int sound(Native950BossBattle b,int id,int delay){return audio(b,id,false,delay);}
    static int voice(Native950BossBattle b,int id){return audio(b,id,true,0);}
    // BOSSAUTH solak: boss fight MUSIC. A battle names a track of the cache-pinned music catalogue (Native950MusicUi rows =
    // enum 1345 name / enum 1351 archive) that its members hear while they stand in its arena. Native950Session's regional
    // music supplier asks musicFor(...); without a battle track (every other boss) the region's track is returned unchanged.
    private static final Map<Native950BossBattle,Integer> MUSIC=new WeakHashMap<Native950BossBattle,Integer>();
    static boolean music(Native950BossBattle b,int trackId){if(b==null||b.closed())return false;if(Native950MusicUi.row(trackId)==null){refuse(b,"unlisted:MUSIC:"+trackId);return false;}synchronized(MUSIC){MUSIC.put(b,trackId);}return true;}
    static void clearMusic(Native950BossBattle b){if(b!=null)synchronized(MUSIC){MUSIC.remove(b);}}
    static int musicTrack(Native950BossBattle b){Integer id;synchronized(MUSIC){id=b==null||b.closed()?null:MUSIC.get(b);}return id==null?-1:id;}
    static Native950RegionMusicCatalog.Track musicFor(Player p,Native950RegionMusicCatalog.Track fallback){
        synchronized(MUSIC){if(MUSIC.isEmpty())return fallback;MUSIC.keySet().removeIf(Native950BossBattle::closed);if(MUSIC.isEmpty())return fallback;} // hot path (every session, every tick)
        Native950BossBattle b=p==null?null:battle(p);int id=musicTrack(b);if(id<0||b.arena()!=null&&!b.arena().contains(p))return fallback;
        Native950MusicUi.Row row=Native950MusicUi.row(id);return row==null?fallback:new Native950RegionMusicCatalog.Track(row.name,row.id,row.archive);
    }
    // BOSSAUTH heart: JINGLE - an index-40 jingle the RS3 wiki names on its File: page ({{Non-free music track|type=jingle|id=N}}),
    // allow-listed as a JINGLE row of the battle's boss; every member hears it through the session's regional-music owner
    // (Native950PacketDispatcher.sendNative950Jingle -> MUSIC_JINGLE), which restores the regional track when it finishes.
    static int jingle(Native950BossBattle b,int id){
        if(b==null||b.closed()){refuse(b,"foreign-entity:JINGLE");return 0;}
        if(!allows(b.owner().key(),"JINGLE",id)){refuse(b,"unlisted:JINGLE:"+id);return 0;}
        int sent=0;for(Player p:members(b))if(p.isNative950()&&!p.hasFinished()&&p.getPackets() instanceof Native950PacketDispatcher){((Native950PacketDispatcher)p.getPackets()).sendNative950Jingle(id);sent++;}return sent;
    }
    private static int audio(Native950BossBattle b,int id,boolean voice,int delay){
        if(b==null||b.closed()){refuse(b,"foreign-entity:SOUND");return 0;}
        if(!allows(b.owner().key(),"SOUND",id)){refuse(b,"unlisted:SOUND:"+id);return 0;}
        if(delay<0||delay>0xffff){refuse(b,"sound-delay:"+delay);return 0;}
        int sent=0;for(Player p:members(b))if(audio(p,b,id,voice,delay))sent++;return sent;
    }
    private static boolean audio(Player p,Native950BossBattle b,int id,boolean voice,int delay){
        if(!permitted(p,b,"SOUND",id))return false;
        return write(p,voice?Native950QuestPresentation.voicePacket(id,Native950QuestPresentation.DEFAULT_LOOPS,delay,Native950QuestPresentation.DEFAULT_VOLUME)
                :Native950QuestPresentation.soundPacket(id,Native950QuestPresentation.DEFAULT_LOOPS,delay,Native950QuestPresentation.DEFAULT_VOLUME,Native950QuestPresentation.DEFAULT_RATE));
    }
    // BOSSAV av-telos: BUFF - a member's buff/debuff bar entry for an allow-listed struct (BUFF row; driven by Native950BuffBar.driveBoss);
    // ticks > 0 also publishes the struct's own countdown when it has one. Cleared by clearBuff, or when the player leaves the battle.
    static boolean buff(Player p,int struct,int ticks){Native950BossBattle b=battle(p);if(!permitted(p,b,"BUFF",struct))return false;if(!Native950BuffBar.driven(struct)){refuse(b,"undriven:BUFF:"+struct);return false;}Native950BossHud.buff(p,b,struct,Math.max(0,ticks));return true;}
    static void clearBuff(Player p,int struct){Native950BossHud.clearBuff(p,struct);}
    static void npcName(NPC npc,Player viewer,String name){refuse(battle(npc),"unsupported:NAME");}
    // BOSSAV av-telos: BAR = an NPC/player headbar of an allow-listed type (config 2/72, BAR row), fill 0..255 (the hitbar's own
    // percent unit, hp*255/max). It rides the verified hitbar list of the entity's next update (Native950Hitbars admits it).
    static void bar(Entity e,int barId,int fill){Native950BossBattle b=battle(e);if(fill<0||fill>255){refuse(b,"bar-fill:"+fill);return;}if(!permitted(e,b,"BAR",barId))return;e.getNextHitBars().add(new BossBar(e,b,barId,fill));}
    static final class BossBar extends com.rs.game.hitbar.HitBar{
        final WeakReference<Entity> entity;final WeakReference<Native950BossBattle> battle;final int type,fill;
        BossBar(Entity e,Native950BossBattle b,int type,int fill){entity=new WeakReference<Entity>(e);battle=new WeakReference<Native950BossBattle>(b);this.type=type;this.fill=fill;}
        @Override public int getType(){return type;}
        @Override public int getPercentage(){return fill;}
    }
    /** Native950Hitbars: a queued boss bar is written only while its battle still owns the entity and still lists the type. */
    static boolean allowsBar(com.rs.game.hitbar.HitBar bar){
        if(!(bar instanceof BossBar))return false;BossBar x=(BossBar)bar;Entity e=x.entity.get();Native950BossBattle b=x.battle.get();
        return e!=null&&member(e,b)&&allows(b.owner().key(),"BAR",x.type)&&e.getNextHitBars()!=null&&e.getNextHitBars().contains(bar);
    }
    static void playerTint(Player p,int hsl,int ticks){refuse(battle(p),"unsupported:PLAYER_TINT");}
    static void scene(Player p,boolean on){refuse(battle(p),"unsupported:SCENE");}
    static final class Camera{final String kind;final int[] args;Camera(String kind,int... args){if(kind==null||kind.isEmpty())throw new IllegalArgumentException("A camera shot needs a kind");this.kind=kind;this.args=args==null?new int[0]:args.clone();}}
    static int refusals(Native950BossBattle b){return b==null?0:b.refusalCount();}
    static Map<String,Integer> refusalReasons(Native950BossBattle b){return b==null?Collections.<String,Integer>emptyMap():b.refusalReasons();}
}
