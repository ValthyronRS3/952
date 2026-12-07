package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.WorldTile;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * BOSSES foundation: the instance interface 1591 in slot 1007 (Central Interface 1477:733/736; varp 5144 = instance
 * struct, varps 5142/5143 settings, varbits 27138-27144; buttons 4 HM, 109 practice, 20/21 max players, 24/25 min combat,
 * 28/29 spawn speed, 32/33 protection, 56 Start, 104 Join, 118 Rejoin, 51 Close) and the instance timer 861 (slot 1021,
 * varp 9925, CS2 15913-15915) - FOUNDATION 2.10, ENCOUNTERS.md 9.1.
 *
 * <p>DIALOGUE-UI: "Private encounter" opens 1591 ({@link Native950BossInstanceWindow}, which decodes CS2 11053-11059)
 * for every spec with a cache instance struct; the DECISIONS #10 fallback (a default normal-mode, Standard-speed
 * instance, or the Corp/KBD/KQ solo/group chat menu) remains only for a spec without one or when the window cannot be
 * shown. Join-by-name uses its own short-lived H1 prompt (a PIN-protected instance then asks for its PIN). BOSSAUTH gwd1:
 * the 861 timer is bound (countdown + "Collection log" button) - see the timer section below.
 */
final class Native950BossInstanceUi {
    /** Interface ids from ENCOUNTERS.md 9.1 (not bound until R6). */
    static final int INSTANCE_INTERFACE = 1591, TIMER_INTERFACE = 861;
    private static final int JOIN_FRAME = 1418, JOIN_INPUT = 1469;
    private static final int JOIN_FRAME_PARENT = (1477 << 16) | 750, JOIN_INPUT_PARENT = (JOIN_FRAME << 16) | 2;
    private static final long JOIN_PROMPT_TICKS = 200L;
    private static final Map<Player, JoinPrompt> JOINING = new IdentityHashMap<Player, JoinPrompt>();
    /** BOSSAUTH citadel: a boss's own join wording from its transcript ({prompt, no-instance answer}); keys without a row keep the generic texts. */
    private static final Map<String, String[]> JOIN_TEXTS = new java.util.concurrent.ConcurrentHashMap<String, String[]>();
    static void joinTexts(String key, String prompt, String noInstance) { JOIN_TEXTS.put(key, new String[]{prompt, noInstance}); } // BOSSAUTH citadel

    private static final class JoinPrompt {
        final String key;
        final long openedTick;
        JoinPrompt(String key, long openedTick) { this.key = key; this.openedTick = openedTick; }
    }

    private Native950BossInstanceUi() { }

    /** START_PRIVATE fallback while 1591 is unpinned: normal mode at Standard speed. */
    static void open(Player p, Native950BossInstanceSpec spec) {
        open(p,spec,()->null);
    }
    static void open(Player p, Native950BossInstanceSpec spec, Supplier<String> entryRefusal) {
        if (p == null || spec == null) return;
        if (Native950Instances.of(p) != null) {
            p.sendMessage("Leave your current instance before starting a private boss encounter.");
            return;
        }
        if (Native950BossInstanceWindow.open(p, spec, null, settings -> start(p, spec, entryRefusal, settings))) return;
        if("corporeal-beast".equals(spec.key())||"king-black-dragon".equals(spec.key())||"kalphite-queen".equals(spec.key())){
            WorldTile origin=new WorldTile(p);Channel channel=p.getRealChannel();long opened=Native950BossClock.now();
            p.getDialogueManager().startDialogue(new Dialogue(){
                boolean active;
                public void start(){active=true;sendOptionsDialogue("Private encounter","Solo encounter.","Group encounter (up to "+spec.maxPlayers()+").","Cancel.");}
                private boolean ready(){return p.isActive()&&!p.hasFinished()&&!p.isDead()&&!p.isLocked()
                    &&channel!=null&&channel==p.getRealChannel()&&channel.isActive()&&Native950BossClock.now()-opened<=200
                    &&p.withinDistance(origin,5)&&Native950Instances.of(p)==null&&p.getNextWorldTile()==null;}
                public void run(int face,int component){
                    if(!active||face!=1188)return;active=false;end();
                    if((component!=OPTION_1&&component!=OPTION_2)||!ready())return;
                    String refusal=Native950LeagueRelics.bossesSkipKc(p)?null:entryRefusal.get();if(refusal!=null&&!refusal.isEmpty()){p.sendMessage(refusal);return;}
                    if(!ready())return;
                    Native950BossInstances.Settings settings=new Native950BossInstances.Settings();settings.maxPlayers=component==OPTION_1?1:spec.maxPlayers();
                    Native950BossInstances.create(p,spec,settings);
                }
                public void finish(){active=false;}
            });return;
        }
        Native950BossInstances.Settings defaults = new Native950BossInstances.Settings();
        p.sendMessage("The default private encounter is starting in normal mode with Standard spawn speed.");
        Native950BossInstances.create(p, spec, defaults);
    }

    /** The instance window's Start: the entrance's requirements once more, then the instance with the chosen settings. */
    static void start(Player p, Native950BossInstanceSpec spec, Supplier<String> entryRefusal, Native950BossInstances.Settings settings) {
        String refusal = Native950LeagueRelics.bossesSkipKc(p) ? null : entryRefusal == null ? null : entryRefusal.get();
        if (refusal != null && !refusal.isEmpty()) { p.sendMessage(refusal); return; }
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance before starting a private boss encounter."); return; }
        try { Native950BossInstances.create(p, spec, settings); }
        catch (IllegalArgumentException | IllegalStateException refused) { p.sendMessage(refused.getMessage()); }
    }

    /** Opens a name prompt owned by this class; the reply is consumed by H1 through the boss system module. */
    static void joinPrompt(Player p, String key) { joinPrompt(p, key, "Whose private boss instance would you like to join?"); }

    /** BOSSAUTH zamorak: the same prompt with a boss's own transcript question (Transcript:Golden Palace (scenery) for Amascut). */
    static void joinPrompt(Player p, String key, String question) {
        if (p == null || key == null || !p.isNative950() || p.hasFinished() || !p.isActive()) return;
        if (Native950BossInstances.of(p) != null) {
            p.sendMessage("Leave your current instance before joining another one.");
            return;
        }
        int frameParent = p.getInterfaceManager().getInterfaceParentId(JOIN_FRAME);
        int inputParent = p.getInterfaceManager().getInterfaceParentId(JOIN_INPUT);
        if (frameParent != -1 || inputParent != -1 || p.getDialogueManager().hasDialogue()) {
            p.sendMessage("Finish your current input before joining a boss instance.");
            return;
        }
        Channel channel = p.getRealChannel();
        if (channel == null || !channel.isActive()) return;
        closePrompt(p);
        JOINING.put(p, new JoinPrompt(key, Native950BossClock.now()));
        channel.write(Native950Packets.openSub(1477, 750, JOIN_FRAME, true));
        channel.write(Native950Packets.openSub(JOIN_FRAME, 2, JOIN_INPUT, true));
        p.getInterfaceManager().registerNativeOpen(JOIN_FRAME, 1477, 750);
        p.getInterfaceManager().registerNativeOpen(JOIN_INPUT, JOIN_FRAME, 2);
        channel.write(Native950Packets.hideInterface(1477, 748, false));
        String[] own = JOIN_TEXTS.get(key); // BOSSAUTH citadel
        String fallback = "Whose private boss instance would you like to join?";
        String ask = question != null && !question.equals(fallback) ? question : own != null && own[0] != null ? own[0] : fallback; // BOSSAUTH zamorak: a caller's own question first
        channel.write(Native950Packets.runClientScript(110, ask));
    }

    /** The system module consumes only the prompt it opened. */
    static boolean text(Player p, Native950Actions.StringDialogueAction action) {
        JoinPrompt pending = p == null ? null : JOINING.get(p);
        if (pending == null) return false;
        boolean valid = action != null && !action.isNameDialogue() && p.isNative950() && p.isActive() && !p.hasFinished()
                && Native950BossClock.now() - pending.openedTick <= JOIN_PROMPT_TICKS
                && p.getInterfaceManager().getInterfaceParentId(JOIN_FRAME) == JOIN_FRAME_PARENT
                && p.getInterfaceManager().getInterfaceParentId(JOIN_INPUT) == JOIN_INPUT_PARENT;
        closePrompt(p);
        if (!valid) { p.sendMessage("That private-instance input expired. Try again."); return true; }
        String owner = ownerName(action.text());
        if (owner == null) { p.sendMessage("Enter a valid player name."); return true; }
        Native950BossInstances.Session target = Native950BossInstances.owned(owner, pending.key);
        String[] own = JOIN_TEXTS.get(pending.key); // BOSSAUTH citadel: the transcript's answer for a name without an instance
        if (target == null && own != null && own[1] != null) { p.sendMessage(own[1]); return true; }
        if (target != null && target.settings().protection == Native950BossInstances.Protection.PIN && !Native950BossInstances.isOwner(target, p)) {
            Native950BossInstanceWindow.askPin(p, pending.key, owner); // DIALOGUE-UI: the window's PIN protection
            return true;
        }
        if (!Native950BossInstances.join(p, pending.key, owner))
            p.sendMessage("That player has no joinable private instance of this boss.");
        return true;
    }

    static boolean closeModal(Player p) { return closePrompt(p); }
    static boolean cancelInput(Player p) { return closePrompt(p); }
    static void onLogout(Player p) { closePrompt(p); TIMERS.remove(p); }

    /** Expire abandoned prompts on the boss clock; refresh the instance timers (BOSSAUTH gwd1). */
    static void tick() {
        refreshTimers();
        long now = Native950BossClock.now();
        for (Map.Entry<Player, JoinPrompt> row : new java.util.ArrayList<Map.Entry<Player, JoinPrompt>>(JOINING.entrySet())) {
            Player p = row.getKey();
            boolean expired = now - row.getValue().openedTick > JOIN_PROMPT_TICKS;
            boolean interrupted = p == null || p.getInterfaceManager().getInterfaceParentId(JOIN_FRAME) != JOIN_FRAME_PARENT
                    || p.getInterfaceManager().getInterfaceParentId(JOIN_INPUT) != JOIN_INPUT_PARENT;
            if (expired || interrupted) {
                closePrompt(p);
                if (expired && p != null && p.isActive() && !p.hasFinished())
                    p.sendMessage("That private-instance input expired. Try again.");
            }
        }
    }
    /** A 1591 button (routed by {@code sys:boss-instances}). */
    static boolean handleButton(Player p, Native950Actions.InterfaceAction action) { return Native950BossInstanceWindow.handle(p, action); }
    // ------------------------------------------------------------------ BOSSAUTH gwd1 (FRAMEWORK CHANGE): the boss instance timer
    /*
     * Wiki Instance (rev 37158127), 12 Jul 2021: "Added a boss instance timer. The timer includes a button which opens the
     * Boss Collection Log ... the timer will show 59 minutes and X seconds (depending when the instance started) instead of
     * the full 60 minutes." Cache 2721: enum 7716 key 1021 -> struct 28660 "Boss Kill Timer", param 3503 wrapper 1477:653,
     * param 3505 host 1477:655 (ENCOUNTERS.md's 654/656 are wrong); interface 861 root onLoad 15913 ("The time remaining
     * before this instance expires.") arms 15914 -> 15915 every client cycle, which prints
     *   minutes = varp 9925 - op0x0380() - 1, seconds = (3000 - cycle counter) / 50, "HH:MM:SS" / "MM:SS",
     *   and "00:00" + "This instance has expired." below zero.
     * op 0x0380 is the client's current time in Unix minutes (the port timer script 7632 compares it with
     * 22,000,000 + a varbit the server fills with millis / 60000 - 22,000,000), so varp 9925 is the expiry time in Unix
     * minutes. The window is shown to every member of a timed boss instance (also after it expired, while they are still
     * inside: the script's own "This instance has expired." state) and closed when they leave it.
     */
    static final int TIMER_SLOT_KEY = 1021, TIMER_SLOT_STRUCT = 28660, TIMER_ROOT = 1477, TIMER_WRAPPER = 653, TIMER_HOST = 655, TIMER_VARP = 9925;
    private static final Map<Player, TimerShown> TIMERS = new java.util.WeakHashMap<Player, TimerShown>();
    private static Object timerVerified;
    private static final class TimerShown { Native950BossInstances.Session session; int minute = Integer.MIN_VALUE; }

    /** Publishes the 861 countdown for a session member (opens it once; varp 9925 is re-sent only when its minute changes). */
    static void timer(Player p, Native950BossInstances.Session session) {
        if (p == null || !p.isNative950() || p.hasFinished()) return;
        TimerShown shown = TIMERS.get(p);
        if (session == null || !timed(session) || !session.members().contains(p)) { if (shown != null) closeTimer(p); return; }
        Channel channel = p.getRealChannel();
        if (channel == null || !channel.isActive()) return;
        verifyTimerSlot();
        int minute = expiryMinute(session);
        if (shown == null) TIMERS.put(p, shown = new TimerShown());
        if (shown.minute != minute || shown.session != session) { channel.write(Native950Packets.varp(TIMER_VARP, minute)); shown.minute = minute; }
        if (shown.session != session) {
            channel.write(Native950Packets.openSub(TIMER_ROOT, TIMER_HOST, TIMER_INTERFACE, true));
            p.getInterfaceManager().registerNativeOpen(TIMER_INTERFACE, TIMER_ROOT, TIMER_HOST);
            channel.write(Native950Packets.hideInterface(TIMER_ROOT, TIMER_WRAPPER, false));
            shown.session = session;
        }
    }
    /** Once per world tick: every member of every live timed session gets the window; anyone who left loses it. */
    static void refreshTimers() {
        java.util.Set<Player> members = java.util.Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
        for (Native950BossInstances.Session s : Native950BossInstances.live()) {
            if (!timed(s)) continue;                       // an expired arena keeps showing "00:00" / "This instance has expired."
            for (Player p : s.members()) if (p != null && Native950BossInstances.of(p) == s) { members.add(p); timer(p, s); }
        }
        for (Player p : new java.util.ArrayList<Player>(TIMERS.keySet())) if (p != null && !members.contains(p)) closeTimer(p);
    }
    /** The expiry instant of {@code session} in Unix minutes: what varp 9925 holds. */
    static int expiryMinute(Native950BossInstances.Session session) {
        long remainingMillis = Math.max(0L, session.expiresTick() - Native950BossClock.now()) * 600L;
        return (int) ((com.rs.utils.Utils.currentTimeMillis() + remainingMillis) / 60000L);
    }
    /** Minutes the client prints for {@code varp} at {@code nowMillis} (CS2 15915: varp - op0x0380 - 1). */
    static int shownMinutes(int varp, long nowMillis) { return varp - (int) (nowMillis / 60000L) - 1; }
    static boolean timed(Native950BossInstances.Session s) { return s != null && s.expiresTick() != Long.MAX_VALUE && !s.instance().released(); }
    static boolean timerShown(Player p) { TimerShown s = p == null ? null : TIMERS.get(p); return s != null && s.session != null; }
    /*
     * 861:6 op 1 "Collection log" (cache: optionMask 2, onLoad 12110 tooltip "Open the boss collection log for the boss you
     * are currently fighting."; wiki Instance 12 Jul 2021 "The timer includes a button which opens the Boss Collection Log
     * for the enemy you're currently facing."). Native950Interactions routes the click to the Adventures > Beasts browser
     * (Native950Navigation.openBossCollection, the Death's office route) and Native950Beasts.openBossLog(log) shows the
     * boss's log overlay 656 (the identity's log= id).
     */
    static final int TIMER_COLLECTION_LOG = 6;
    /** True for the 861 "Collection log" click of a member whose timer window is shown. */
    static boolean collectionLogButton(Player p, Native950Actions.InterfaceAction a) {
        return p != null && a != null && a.interfaceId() == TIMER_INTERFACE && a.componentId() == TIMER_COLLECTION_LOG && a.option() == 1 && timerShown(p);
    }
    /** The boss collection log (identity {@code log=}) of the boss the member's instance fights; -1 when it has none. */
    static int collectionLog(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null) return -1;
        Native950BossKey key = s.battle() != null ? s.battle().key() : null;
        if (key == null) { Native950BossModule m = Native950BossRegistry.module(s.key()); key = m == null ? null : m.bossKey(); }
        return key == null ? -1 : key.log;
    }
    private static void closeTimer(Player p) {
        TimerShown shown = TIMERS.remove(p);
        if (shown == null || shown.session == null || p.hasFinished()) return;
        Channel channel = p.getRealChannel();
        if (channel != null && channel.isActive()) {
            channel.write(Native950Packets.closeSub(TIMER_ROOT, TIMER_HOST));
            channel.write(Native950Packets.hideInterface(TIMER_ROOT, TIMER_WRAPPER, true));
        }
        p.getInterfaceManager().unregisterNativeOpen(TIMER_INTERFACE);
    }
    /** The slot must still be "Boss Kill Timer" at 1477:653 / 1477:655 (a changed cache refuses the window). */
    private static synchronized void verifyTimerSlot() {
        if (com.rs.cache.Cache.STORE == null) throw new IllegalStateException("The boss instance timer requires the 950 cache");
        if (timerVerified == com.rs.cache.Cache.STORE) return;
        com.rs.cache.loaders.rs3.RS3ClientScriptMap slots = com.rs.cache.loaders.rs3.RS3ClientScriptMap.getMap(7716);
        Object struct = slots == null ? null : slots.getValue(TIMER_SLOT_KEY);
        com.rs.cache.loaders.rs3.RS3GeneralRequirementMap slot = struct instanceof Integer ? com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap((Integer) struct) : null;
        Object w = slot == null ? null : slot.getValue(3503), h = slot == null ? null : slot.getValue(3505);
        if (!(struct instanceof Integer) || (Integer) struct != TIMER_SLOT_STRUCT || !"Boss Kill Timer".equals(slot.getValue(3493))
                || !(w instanceof Integer) || (Integer) w != ((TIMER_ROOT << 16) | TIMER_WRAPPER) || !(h instanceof Integer) || (Integer) h != ((TIMER_ROOT << 16) | TIMER_HOST))
            throw new IllegalStateException("950 enum 7716 key 1021 is no longer the Boss Kill Timer slot 1477:653/655");
        timerVerified = com.rs.cache.Cache.STORE;
    }

    private static boolean closePrompt(Player p) {
        JoinPrompt prompt = p == null ? null : JOINING.remove(p);
        if (prompt == null) return false;
        Channel channel = p.getRealChannel();
        boolean owns = p.getInterfaceManager().getInterfaceParentId(JOIN_FRAME) == JOIN_FRAME_PARENT
                && p.getInterfaceManager().getInterfaceParentId(JOIN_INPUT) == JOIN_INPUT_PARENT;
        if (channel != null && channel.isActive() && owns) {
            channel.write(Native950Packets.runClientScript(1548, 9));
            channel.write(Native950Packets.closeSub(JOIN_FRAME, 2));
            channel.write(Native950Packets.closeSub(1477, 750));
            p.getInterfaceManager().unregisterNativeOpen(JOIN_INPUT);
            p.getInterfaceManager().unregisterNativeOpen(JOIN_FRAME);
            channel.write(Native950Packets.hideInterface(1477, 748, true));
            channel.write(Native950Packets.runClientScript(1364));
        }
        return true;
    }

    private static String ownerName(String raw) {
        if (raw == null) return null;
        String name = raw.trim().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        return name.matches("[a-z0-9 ]{1,12}") ? name : null;
    }
}
