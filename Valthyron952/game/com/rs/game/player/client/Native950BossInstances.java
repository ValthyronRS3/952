package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BOSSES foundation: RS3 boss instances (FOUNDATION 2.10). Free (DECISIONS #9), one hour from creation, survive the
 * owner leaving and the world emptying, and can be rejoined while live. Membership is removed on exit/death/logout so
 * Death's office can open. All state changes run on the native world thread; expiry uses the boss clock.
 */
final class Native950BossInstances {
    private static final long EXPIRY_GRACE_TICKS = 5L * 100L;

    /** Owner-key -> session. The key uses normalized username plus boss key. */
    private static final Map<String, Session> BY_OWNER_AND_KEY = new LinkedHashMap<String, Session>();
    /** Current native instance membership only; stale rows are pruned by {@link #of} and {@link #tick}. */
    private static final Map<String, Session> BY_MEMBER = new LinkedHashMap<String, Session>();
    /** Last successful admission per player/boss, retained on leave and pruned with the live session. */
    private static final Map<String,Session> LAST_SESSION = new LinkedHashMap<String,Session>();
    private static final List<Session> LIVE = new ArrayList<Session>();

    enum Protection { FFA, PIN, FRIENDS, FRIENDS_CHAT }

    /** The instance settings of the 1591 interface (ENCOUNTERS.md 9.1). */
    static final class Settings {
        boolean hardMode, practice;
        int maxPlayers, minCombat, spawnSpeed;
        Protection protection = Protection.FFA;
        int pin;
    }

    /** One RS3 boss instance: the instance square, owner, members, expiry, settings and the current battle (staged fights). */
    static final class Session {
        private final String key, owner;
        private final Native950Instances.Instance instance;
        private final Native950BossInstanceSpec spec;
        private final Settings settings;
        private final long createdTick, expiresTick;
        private Native950BossBattle battle;
        /** The owner's player object (protection reads their Friends List / Friends Chat; null for test sessions). */
        private Player ownerPlayer;
        private boolean expired, contentsLost, expiryMessageSent;
        private long expiredTick = -1L;

        Session(String key, String owner, Native950Instances.Instance instance, Native950BossInstanceSpec spec, Settings settings, long createdTick) {
            if (key == null || owner == null || instance == null || spec == null || settings == null) throw new IllegalArgumentException("Incomplete boss session");
            this.key = key; this.owner = owner; this.instance = instance; this.spec = spec; this.settings = settings;
            this.createdTick = createdTick; this.expiresTick = (spec.localSolo()||spec.persistentGroup())?Long.MAX_VALUE:createdTick + spec.lifetimeTicks();
        }

        String key() { return key; }
        String owner() { return owner; }
        Player ownerPlayer() { return ownerPlayer; }
        Native950Instances.Instance instance() { return instance; }
        Native950BossInstanceSpec spec() { return spec; }
        /** The CURRENT battle (staged fights); null before the contents are built. */
        Native950BossBattle battle() { return battle; }
        /** Closes the current battle and opens the next stage in this instance. */
        Native950BossBattle open(Native950BossAreas.Area arena, Native950BossRandom random) {
            if (expired()) throw new IllegalStateException("This boss instance has expired");
            if (instance.released()) throw new IllegalStateException("This boss instance has been released");
            if (battle != null && !battle.closed()) battle.close();
            Native950BossModule module = Native950BossRegistry.module(key);
            if (module == null) throw new IllegalStateException("No boss module is registered for " + key);
            Native950BossBattle next = Native950BossBattle.open(module, module.bossKey(), this, arena, random);
            try {
                next.setHardMode(settings.hardMode);
                next.setPractice(settings.practice);
            } catch (RuntimeException | Error failure) {
                next.close();
                throw failure;
            }
            battle = next;
            for(Player member:members())battle.roster().admit(member);
            return battle;
        }
        long createdTick() { return createdTick; }
        long expiresTick() { return expiresTick; }
        boolean expired() { return expired || Native950BossClock.now() >= expiresTick; }
        /** Single-attempt instances; timed expiry is finalized by {@link Native950BossInstances#tick()}. */
        void expire() {
            if (!expired) { expired = true; expiredTick = Native950BossClock.now(); }
        }
        /** True after a world tear-down removed the contents; the next entry re-runs {@code spec.onBuilt}. */
        boolean contentsLost() { return contentsLost; }
        void setContentsLost(boolean lost) { this.contentsLost = lost; }
        Settings settings() { return settings; }
        List<Player> members() { return instance.released() ? Collections.<Player>emptyList() : instance.players(); }
        private boolean expiryStarted() { return expired; }
        private long expiredTick() { return expiredTick; }
        private boolean expiryMessageSent() { return expiryMessageSent; }
        private void markExpiryMessageSent() { expiryMessageSent = true; }
    }

    private Native950BossInstances() { }

    /** Free (DECISIONS #9); replaces the owner's previous session of this key. */
    static Session create(Player owner, Native950BossInstanceSpec spec, Settings settings) {
        if (owner == null || spec == null || settings == null)
            throw new IllegalArgumentException("A boss instance needs an owner, spec and settings");
        if (!owner.isNative950()) throw new IllegalArgumentException("A native 950 player is required");
        if (spec.localSolo()?spec.template().isTimed():!spec.template().isTimed()) throw new IllegalArgumentException("Instance template lifetime differs from the authored spec");
        Settings selected = settings(spec, settings, owner);
        String refusal=Native950LeagueRelics.bossesSkipKc(owner)?null:spec.entryRefusal(owner);if(refusal!=null){owner.sendMessage(refusal);return null;}
        String ownerName = playerKey(owner);
        if (Native950Instances.of(owner) != null)
            throw new IllegalStateException("Leave the current instance before starting a boss instance");
        Session previous = BY_OWNER_AND_KEY.get(ownerKey(ownerName, spec.key()));
        if (previous != null) release(previous);

        Native950Instances.Instance instance = null;
        Session session = null;
        try {
            instance = Native950Instances.enter(owner, spec.template());
            WorldTile arrival = instance.tileOf(spec.arrival());
            if (arrival == null || !sameTile(arrival, instance.entryTile()))
                throw new IllegalArgumentException("The boss arrival must map to the timed template entry");
            instance.setReturnTile(owner, spec.exit());
            session = new Session(spec.key(), ownerName, instance, spec, selected, Native950BossClock.now());
            session.ownerPlayer = owner;
            BY_OWNER_AND_KEY.put(ownerKey(ownerName, spec.key()), session);
            BY_MEMBER.put(ownerName, session);
            LIVE.add(session);
            buildContents(session);
            spec.entered(owner);
            LAST_SESSION.put(ownerKey(ownerName,spec.key()),session);
            return session;
        } catch (RuntimeException | Error failure) {
            if (session != null) release(session);
            else if (instance != null && !instance.released()) Native950Instances.expire(instance);
            throw failure;
        }
    }
    static boolean rejoin(Player p, String key) {
        if (p == null || key == null) return false;
        Session session = LAST_SESSION.get(ownerKey(playerKey(p),key));
        if(session==null)session=owned(p.getUsername(),key);
        return enter(session, p, -1, true);
    }

    /** Max players, minimum combat and the 1591 protection enforced (a PIN-protected instance needs the PIN overload). */
    static boolean join(Player p, String key, String ownerName) { return join(p, key, ownerName, -1); }

    /** Joins with the PIN the joiner entered (-1: none entered). */
    static boolean join(Player p, String key, String ownerName, int pin) {
        if (p == null || key == null || ownerName == null) return false;
        return enter(owned(ownerName, key), p, pin, false);
    }

    /** Walks the member to the session's return tile; the session itself remains rejoinable. */
    static boolean leave(Player p) {
        Session session = of(p);
        if(session==null||!Native950Instances.leave(p))return false;
        if(session.battle()!=null)session.battle().roster().release(p);
        return true;
    }

    /** BOSSAUTH gwd1: the live sessions (the 861 instance timer refreshes every member once per tick). */ static List<Session> live() { return new ArrayList<Session>(LIVE); }
    /** Current boss session membership (stale rows are removed after Native950Instances.sweep). */
    static Session of(Player p) {
        if (p == null) return null;
        String name = playerKey(p);
        Session session = BY_MEMBER.get(name);
        if (session == null) return null;
        if (session.instance().released()) {
            forgetReleased(session);
            return null;
        }
        if (Native950Instances.of(p) != session.instance()) {
            if (BY_MEMBER.get(name) == session) BY_MEMBER.remove(name);
            if(session.battle()!=null)session.battle().roster().release(p);
            return null;
        }
        return session;
    }

    static Session owned(String ownerName, String key) {
        if (ownerName == null || key == null) return null;
        Session session = BY_OWNER_AND_KEY.get(ownerKey(ownerName, key));
        if (session != null && session.instance().released()) {
            forgetReleased(session);
            return null;
        }
        return session;
    }

    static WorldTile graveTile(Player p) {
        Session session = of(p);
        return session == null ? null : session.spec().grave();
    }

    static WorldTile exitTile(Player p) {
        Session session = of(p);
        return session == null ? null : session.instance().returnTile(p);
    }
    /**
     * Expiry on the boss clock: tell members the arena expired, forbid new battles/admissions, and release when empty;
     * a 5-minute grace evacuates stragglers. No wall clock or scheduler is used.
     */
    static void tick() {
        long now = Native950BossClock.now();
        for (Session session : new ArrayList<Session>(LIVE)) {
            if (session.instance().released()) { forgetReleased(session); continue; }
            refreshMembers(session);
            if (!session.expiryStarted() && now >= session.expiresTick()) session.expire();
            if (!session.expired()) continue;

            if (!session.expiryMessageSent()) {
                for (Player member : session.members())
                    if (member != null && !member.hasFinished()) sendExpiredMessage(session, member);
                session.markExpiryMessageSent();
            }
            if (session.members().isEmpty()) { release(session); continue; }
            if (session.expiredTick() >= 0L && now - session.expiredTick() >= EXPIRY_GRACE_TICKS) {
                for (Player member : new ArrayList<Player>(session.members())) {
                    try {
                        Native950Instances.onLogout(member); // evacuates immediately; timed instances retain an empty square
                        if (BY_MEMBER.get(playerKey(member)) == session) BY_MEMBER.remove(playerKey(member));
                    } catch (Throwable failure) {
                        if (!Native950BossBattle.isolated(failure)) throw failure;
                        Native950BossHooks.failed(session, "instance expiry evacuation", failure);
                    }
                }
                if (session.members().isEmpty()) release(session);
            }
        }
    }

    /** H39: battles have already closed; retain live squares, then rebuild their contents on the next rejoin. */
    static void worldCleared() {
        for (Session session : new ArrayList<Session>(LIVE)) {
            session.battle = null;
            if (session.instance().released()) { forgetReleased(session); continue; }
            session.setContentsLost(true);
            refreshMembers(session);
            if (session.expired() && session.members().isEmpty()) release(session);
        }
    }

    private static Settings settings(Native950BossInstanceSpec spec, Settings source, Player owner) {
        Settings result = new Settings();
        result.hardMode = source.hardMode;
        result.practice = source.practice;
        result.maxPlayers = source.maxPlayers <= 0 ? spec.maxPlayers() : source.maxPlayers;
        result.minCombat = source.minCombat;
        result.spawnSpeed = source.spawnSpeed;
        result.protection = source.protection == null ? Protection.FFA : source.protection;
        result.pin = source.pin;
        if (result.maxPlayers < 1 || result.maxPlayers > spec.maxPlayers())
            throw new IllegalArgumentException("Instance max players must be 1.." + spec.maxPlayers());
        if (result.minCombat < 0) throw new IllegalArgumentException("Minimum combat level cannot be negative");
        if (result.minCombat > owner.getSkills().getCombatLevelWithSummoning()) // the displayed level (varp 1000, client 00d9)
            throw new IllegalArgumentException("You do not meet this instance's minimum combat level");
        if (result.spawnSpeed < 0 || result.spawnSpeed > 2 || (result.spawnSpeed != 0 && !spec.spawnSpeeds()))
            throw new IllegalArgumentException("This boss instance does not support the selected spawn speed");
        if (result.hardMode && !spec.hardModeAllowed()) throw new IllegalArgumentException("Hard mode is not available for this boss");
        if (result.practice && !spec.practiceAllowed()) throw new IllegalArgumentException("Practice mode is not available for this boss");
        if (result.protection == Protection.PIN && (result.pin < 1 || result.pin > 9999))
            throw new IllegalArgumentException("A PIN-protected instance needs a PIN from 1 to 9999");
        return result;
    }

    /** {@code pinProven}: a rejoin of a session this player was already admitted to (its PIN was entered then). */
    private static boolean enter(Session session, Player player, int pin, boolean pinProven) {
        if (session == null || player == null || !player.isNative950() || session.expired() || session.instance().released() || session.spec().localSolo()) return false;
        Session current = of(player);
        if (current == session) return true;
        if (current != null || Native950Instances.of(player) != null) return false;
        if (!admissible(session, player, pin, pinProven)) return false;
        String refusal=Native950LeagueRelics.bossesSkipKc(player)?null:session.spec().entryRefusal(player);if(refusal!=null){player.sendMessage(refusal);return false;}
        if (!Native950Instances.join(player, session.instance())) return false;
        try {
            session.instance().setReturnTile(player, session.spec().exit());
            BY_MEMBER.put(playerKey(player), session);
            if (session.contentsLost()) buildContents(session);
            if(session.battle()!=null)session.battle().roster().admit(player);
            session.spec().entered(player);
            LAST_SESSION.put(ownerKey(playerKey(player),session.key()),session);
            return true;
        } catch (RuntimeException | Error failure) {
            BY_MEMBER.remove(playerKey(player));
            if(session.battle()!=null)session.battle().roster().release(player);
            Native950Instances.onLogout(player);
            throw failure;
        }
    }

    private static boolean admissible(Session session, Player player, int pin, boolean pinProven) {
        if (!session.owner().equals(playerKey(player)) && !protectionAllows(session, player, pin, pinProven)) return false;
        if (player.getSkills().getCombatLevelWithSummoning() < session.settings().minCombat) return false;
        List<Player> members = session.members();
        for (Player member : members) if (member == player) return true;
        if (members.size() >= session.settings().maxPlayers) return false;
        return !session.settings().hardMode || !session.spec().hardModeSoloOnly() || members.isEmpty();
    }

    /**
     * The instance window's Protection (wiki Instance): FFA admits anyone; a PIN admits whoever enters it; Friends only
     * admits the owner's Friends List; Friends Chat only admits players in the owner's Friends Chat channel (the channel
     * the owner is in, or the owner's own channel).
     */
    static boolean isOwner(Session session, Player player) { return session != null && session.owner().equals(playerKey(player)); }

    static boolean protectionAllows(Session session, Player player, int pin, boolean pinProven) {
        Settings s = session.settings();
        switch (s.protection == null ? Protection.FFA : s.protection) {
            case PIN: return pinProven || pin == s.pin;
            case FRIENDS: return Native950Social.hasFriend(session.ownerPlayer(), player);
            case FRIENDS_CHAT: {
                String room = Native950Social.friendsChannel(player);
                if (room == null) return false;
                String ownerRoom = Native950Social.friendsChannel(session.ownerPlayer());
                return room.equals(ownerRoom) || room.equals(Native950SocialState.canonical(session.owner().replace('_', ' ')));
            }
            default: return true;
        }
    }

    private static void buildContents(Session session) {
        try {
            session.spec().onBuilt().accept(session);
            session.setContentsLost(false);
        } catch (RuntimeException | Error failure) {
            Native950BossBattle battle = session.battle();
            if (battle != null && !battle.closed()) battle.close();
            session.battle = null;
            throw failure;
        }
    }

    private static void refreshMembers(Session session) {
        if(session.battle()!=null&&!session.battle().closed()){
            for(Player previous:session.battle().roster().members())if(Native950Instances.of(previous)!=session.instance())session.battle().roster().release(previous);
            for(Player current:session.members())if(Native950Instances.of(current)==session.instance())session.battle().roster().admit(current);
        }
        for (Player member : session.members()) {
            String name = playerKey(member);
            if (Native950Instances.of(member) == session.instance()) BY_MEMBER.put(name, session);
            else if (BY_MEMBER.get(name) == session) BY_MEMBER.remove(name);
        }
    }

    private static void release(Session session) {
        if (session == null) return;
        Native950BossBattle battle = session.battle();
        forget(session);
        try {
            if (battle != null && !battle.closed()) battle.close();
        } finally {
            if (!session.instance().released()) Native950Instances.expire(session.instance());
        }
    }

    private static void forgetReleased(Session session) {
        Native950BossBattle battle = session.battle();
        forget(session);
        if (battle != null && !battle.closed()) battle.close();
    }

    private static void sendExpiredMessage(Session session, Player member) {
        try { member.sendMessage("This arena has now expired and no further bosses will spawn."); }
        catch (Throwable failure) {
            if (!Native950BossBattle.isolated(failure)) throw failure;
            Native950BossHooks.failed(session, "instance expiry message", failure);
        }
    }

    private static void forget(Session session) {
        BY_OWNER_AND_KEY.remove(ownerKey(session.owner(), session.key()), session);
        for (Iterator<Map.Entry<String, Session>> it = BY_MEMBER.entrySet().iterator(); it.hasNext(); )
            if (it.next().getValue() == session) it.remove();
        LAST_SESSION.values().removeIf(value->value==session);
        LIVE.remove(session);
    }

    private static String ownerKey(String owner, String key) {
        return normalize(owner) + '\u0000' + key;
    }

    private static String playerKey(Player player) { return player == null ? "" : normalize(player.getUsername()); }

    private static String normalize(String name) {
        return name == null ? "" : name.trim().toLowerCase().replace(' ', '_');
    }

    private static boolean sameTile(WorldTile a, WorldTile b) {
        return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane();
    }
}
