package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.List;

import static com.rs.game.player.client.Native950QHelpingLaniakea.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Transcript:Helping Laniakea (miniquest). Laniakea's slayer conversation stays behind "Talk about something else." */
final class Native950QHelpingLaniakeaDialogue {
    private Native950QHelpingLaniakeaDialogue() { }

    static void open(Native950QHelpingLaniakea q, Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script(q, p, n), () -> Native950QuestReach.nearNpc(p, n) && (q.laniakea(n) || q.archaeologist(n))));
    }
    static void finish(Native950QHelpingLaniakea q, Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> handOver(q, p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }

    private static List<Step> script(Native950QHelpingLaniakea q, Player p, NPC n) {
        if (q.archaeologist(n)) return rock(q, p, n);
        if (q.progress(p) && held(p, FUGU)) return handOver(q, p, n);
        if (q.stage(p) == 0) return offer(p, n);
        if (q.progress(p)) return join(poison(n), steps(menu("Helping Laniakea", labels("Remind me what to do.", "I've got things to do."), briefing(n), steps(END))));
        return poison(n);
    }

    private static List<Step> offer(Player p, NPC n) {
        int id = n.getId();
        List<Step> help = steps(
                say(id, "I always travel light you see. Mobility is crucial and it always helps to not be weighed down. Because of this, I only brought a small assortment of poisons with me."),
                say(id, "I never anticipated creatures this large... I fear my current poisons won't be potent enough to have an effect on them. I need a Fugu, one of the most poisonous fish that has ever existed. If I could get hold of one, I can extract the poison and bottle it in case it's needed in the future. Would you still help me?"),
                accept(p, KEY, "Help Laniakea?", join(steps(say(id, "Thank you!")), briefing(n)),
                        steps(say(id, "Oh, okay then. Hopefully we don't get attacked here before I get hold of that poison or I'll be worried for everyone."))));
        return join(poison(n), steps(
                say(id, "Don't suppose you want to help me out with a little something?"),
                me("Depends on what it happens to be."),
                menu("Help Laniakea?", labels("I'll help you out.", "I've got things to do."), help, steps(END))));
    }

    private static List<Step> poison(NPC n) {
        int id = n.getId();
        return steps(
                say(id, "Poison... Where to begin? How such a tiny drop of liquid may kill a man in either the most peaceful manner or cause them the most painful death you can imagine."),
                say(id, "As you can see, as someone from the Order of Slayer Masters, I remain unmarked and lack the scars you see in my companions. I tend to fight a little cleaner you could say."),
                say(id, "Whilst I can handle myself in the thick of combat, I prefer to inflict poisons upon my enemy and let that do the fighting."),
                me("That sounds like fighting dirty to me."),
                say(id, "It only takes a cut. Once the wound is inflicted I can vanish into the shadows and let the poison do its work."),
                me("How have you not accidentally cut yourself?"),
                say(id, "Over my years of studying different poisons, I saw fit to drink doses of each daily to build up an immunity. Now I could drink a vial of the most deadly poisons and not feel a thing."),
                me("Could you teach me how to make these poisons?"),
                say(id, "I will not."));
    }

    private static List<Step> briefing(NPC n) {
        int id = n.getId();
        return steps(
                say(id, "Fugu are not easy to find, I've seen only a few in my life. I do believe that this island has the correct climate for them to thrive. I recall hearing that they tend to be found in warmer waters."),
                say(id, "One last thing before you head off. Fugu are smart fish. You won't be able to catch one with a regular fishing rod and bait; you will need to make some custom equipment."),
                say(id, "You'll need a fishing rod that will blend in with your environment and a custom fishing lure that shines bright and has a strong odour. If you do this, you may stand a chance at catching one."),
                say(id, "The island should be able to provide everything you need. Thank you again for agreeing to help."),
                me("Well, I wasn't expecting it to be so complicated."),
                say(id, "It will be worth it! Once I have the poison, I will be able to comfortably say that I can protect this camp."));
    }

    private static List<Step> handOver(Native950QHelpingLaniakea q, Player p, NPC n) {
        int id = n.getId();
        return steps(
                say(id, "Wow, a Fugu, you actually managed to find one. Thank you!"),
                me("Well, it wasn't easy."),
                say(id, "Well I appreciate the help, I'll get started on the poison right away. Before I forget, take this as a reward for your help. I found it close to our camp. I'm not really sure what it is, maybe you can find a use for it?"),
                me("Oh wow, it's a totem piece. This will be really useful, thanks!"),
                act(() -> { q.finish(p, n); return steps(END); }));
    }

    private static List<Step> rock(Native950QHelpingLaniakea q, Player p, NPC n) {
        int id = n.getId();
        if (held(p, STONE)) return steps(
                say(id, "Ooo, what have you got there?"),
                me("I'm not too sure, it was a rock I found whilst looking for a Fugu."),
                say(id, "A what?"),
                me("Just an awkward to find fish... It doesn't really matter, can you tell me anything about the rock?"),
                say(id, "Well, it's just a rock. But it does look like there is something inside. I'll see if I can get it out for you."),
                act(() -> q.progress(p) && held(p, STONE) && Native950QuestReach.nearNpc(p, n)
                        && Native950QuestExchange.exchange(p, new Item[]{new Item(STONE, 1)}, new Item[]{new Item(DIRTY, 1)},
                        () -> q.word(p), () -> q.progress(p) && held(p, STONE) && Native950QuestReach.nearNpc(p, n), () -> {})
                        ? null : steps(END)),
                say(id, "It looks like an old piece of jungle wood, you could do with cleaning it up a little. I have a bucket sitting around which would be suitable."),
                me("Thanks, I probably could have smashed that up myself though."),
                say(id, "It's not as easy as it looks. Maybe one day I could teach you."));
        return steps(say(id, "You really should clean up that dirty stick, it may be of use when clean. I have a bucket sitting around which you're welcome to use, it's a bit mucky but will do the job."));
    }
}
