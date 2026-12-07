package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

/**
 * SKILLS11 hunter: one entry point for the hunting techniques added in the 28 Sep 2026 wiki pass, so the existing Hunter
 * routes ({@link Native950HunterTraps#handles}/{@link Native950HunterTraps#interact}, {@link Native950HunterTraps#tick},
 * {@link Native950Hunter#isCatchable}/{@link Native950Hunter#start}) each call in with one line and no shared router changes.
 *
 * <ul>
 *   <li>{@link Native950HunterTracking} - kebbit tracking with the noose wand (wiki "Tracking").</li>
 *   <li>{@link Native950HunterPitfall} - pitfall trapping (wiki "Pitfall trapping").</li>
 *   <li>{@link Native950HunterRabbits} - rabbit burrow flushing for rabbit snaring (wiki "Rabbit snaring").</li>
 *   <li>{@link Native950HunterRareImplings} - pirate/divine/zombie/crystal/ghost implings (wiki "Implings").</li>
 *   <li>{@link Native950HunterCharmingMoths} - barehanded charming moths (wiki "Charming moth").</li>
 * </ul>
 */
public final class Native950HunterSkills11 {
    private Native950HunterSkills11() { }

    public static boolean handlesObject(WorldObject object, int option) {
        return Native950HunterTracking.handles(object, option) || Native950HunterPitfall.handlesObject(object, option)
                || Native950HunterRabbits.handlesObject(object, option)
                || Native950HunterBigGame.handlesObject(object, option) // SKILLS11P2 hunter: Anachronia Big Game Hunter
                || Native950HunterCharmSprites.handlesObject(object, option) // SKILLS11P2 hunter: charm sprites (neverberry bush)
                || Native950HunterSkills15.handlesObject(object, option); // SKILLS15 hunter: Puro-Puro, Penguin Hunter area
    }

    public static boolean interactObject(Player player, WorldObject object, int option) {
        if (Native950HunterTracking.handles(object, option)) return Native950HunterTracking.interact(player, object, option);
        if (Native950HunterPitfall.handlesObject(object, option)) return Native950HunterPitfall.object(player, object, option);
        if (Native950HunterRabbits.handlesObject(object, option)) return Native950HunterRabbits.flush(player, object, option);
        if (Native950HunterBigGame.handlesObject(object, option)) return Native950HunterBigGame.object(player, object, option); // SKILLS11P2
        if (Native950HunterCharmSprites.handlesObject(object, option)) return Native950HunterCharmSprites.bush(player, object); // SKILLS11P2
        if (Native950HunterSkills15.handlesObject(object, option)) return Native950HunterSkills15.interactObject(player, object, option); // SKILLS15
        return false;
    }

    public static boolean handlesNpc(NPC npc, int option) {
        return Native950HunterPitfall.handlesNpc(npc, option) || Native950HunterRareImplings.handlesNpc(npc, option)
                || Native950HunterCharmingMoths.handlesNpc(npc, option)
                || Native950HunterBigGame.handlesNpc(npc, option) // SKILLS11P2 hunter: Big Game Hunter poison frogs
                || Native950HunterCharmSprites.handlesNpc(npc, option) // SKILLS11P2 hunter: charm sprites, Yaktwee
                || Native950HunterSkills15.handlesNpc(npc, option); // SKILLS15 hunter: Elnock, Immenizz, Jim
    }

    /** Spawn admission (Native950SkillNpcPopulation): the new catchable creatures. */
    public static boolean populationCandidate(int npcId) {
        return Native950HunterRareImplings.candidate(npcId) || Native950HunterCharmingMoths.candidate(npcId)
                || Native950HunterCharmSprites.candidate(npcId); // SKILLS11P2: Yaktwee Swinmari Cianta
    }
    public static boolean populationVerified(int npcId, com.rs.cache.loaders.NPCDefinitions d) {
        return Native950HunterRareImplings.verifiedNpc(npcId, d) || Native950HunterCharmingMoths.verifiedNpc(npcId, d)
                || Native950HunterCharmSprites.verifiedNpc(npcId, d); // SKILLS11P2
    }

    public static boolean npc(Player player, NPC npc, int option) {
        if (Native950HunterRareImplings.handlesNpc(npc, option)) return Native950HunterRareImplings.start(player, npc, option);
        if (Native950HunterCharmingMoths.handlesNpc(npc, option)) return Native950HunterCharmingMoths.start(player, npc, option);
        if (Native950HunterBigGame.handlesNpc(npc, option)) return Native950HunterBigGame.npc(player, npc, option); // SKILLS11P2
        if (Native950HunterCharmSprites.handlesNpc(npc, option)) return Native950HunterCharmSprites.npc(player, npc, option); // SKILLS11P2
        if (Native950HunterSkills15.handlesNpc(npc, option)) return Native950HunterSkills15.npc(player, npc, option); // SKILLS15
        return Native950HunterPitfall.tease(player, npc, option);
    }

    /** Once per world tick, before the trap register. */
    public static void tick() { Native950HunterPitfall.tick(); Native950HunterBigGame.tick(); /* SKILLS11P2 */ }
}
