package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QNecromancy.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Necromancy!'s conversations, played from <a href="https://runescape.wiki/w/Transcript:Necromancy!">Transcript:Necromancy!</a>
 * (read 3 Oct 2026) page by page, with the spot lines of the tutorial ({@code Player:} lines and game messages) per stage.
 *
 * <p>Stage directions ({@code Qact}: fades, the camera, the sword striking, Death summoning Malignius) are narrated as
 * message boxes where the story needs them; the audio prompt before the cutscene is omitted (this server plays no voice
 * cutscene). The tutorial interface pop-ups ("NECROMANCY" boxes) are narrated as message boxes with their own text; the
 * ritual-selection and talent-tree interfaces are not bound on this revision, so the pedestal places the tutorial's
 * only focus directly and the Well of Souls offers its one talent through an option menu (the transcript's own
 * CONFIRM/CANCEL labels). Rasial and Hermod are drawn for the visit as private actors; Rasial's cutscene lines are
 * voice-over pages.</p>
 */
final class Native950QNecromancyTalk {
    private static final Object PENDING = new Object();
    private final Native950QNecromancy q;

    Native950QNecromancyTalk(Native950QNecromancy q) { this.q = q; }

    // ================================================================= plumbing
    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n, n.getSize() + 1); }
    private static BooleanSupplier onSite(Player p) { return () -> p.isActive() && !p.hasFinished() && !p.isDead() && inSite(p); }
    private static BooleanSupplier beside(Player p, WorldObject o) { return () -> Native950QuestReach.beside(p, o); }
    private static boolean owns(Player p, int id) { return Native950QuestExchange.owns(p, id); }
    private static int held(Player p, int id) { return p.getInventory().getAmountOf(id); }
    /** One free slot, or a stack of this (stackable) item already carried. */
    private static boolean room(Player p, int id) {
        return p.getInventory().hasFreeSlots() || ItemDefinitions.getItemDefinitions(id).isStackable() && held(p, id) > 0;
    }
    private void line(Player p, String text, BooleanSupplier guard) { start(p, () -> steps(me(text)), guard); }
    /** A game message (the transcript's RSFont lines) with nothing else. */
    private static void message(Player p, String text) { p.sendMessage(text); }

    /** A conversation to open as soon as the player is free (after a kill, after the ritual). */
    private void later(Player p, Supplier<List<Step>> script) { p.getTemporaryAttributtes().put(PENDING, script); }
    @SuppressWarnings("unchecked")
    void tick(Player p) {
        Object pending = p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(PENDING);
        if (!(pending instanceof Supplier) || p.getDialogueManager().hasDialogue() || p.isDead() || !inSite(p)) return;
        if (p.getNative950Combat() != null && p.getNative950Combat().engagedTarget(p) != null) return;
        p.getTemporaryAttributtes().remove(PENDING);
        start(p, (Supplier<List<Step>>) pending, onSite(p));
    }
    void endPending(Player p) { if (p != null && p.getTemporaryAttributtes() != null) p.getTemporaryAttributtes().remove(PENDING); }

    /** Hands over {@code amount} of {@code item} at exactly {@code stage} (the supplies, the gear); {@code commit} may be null. */
    private boolean give(Player p, BooleanSupplier guard, int stage, int item, int amount, Runnable commit) {
        if (amount <= 0 || !q.at(p, stage)) return false;
        int flags = q.flags(p);
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, amount)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, stage) && q.flags(p) == flags, commit == null ? () -> { } : commit);
    }

    // ================================================================= the Underworld portal
    void portal(Player p, WorldObject o) {
        int s = q.legalStage(p);
        if (s == 0) { start(p, () -> offer(p, o), beside(p, o)); return; }
        if (s == STARTED || s == SWORD) { start(p, () -> sword(p), beside(p, o)); return; }
        if (s == OFFICE) { toOffice(p); return; }
        travel(p, s > OFFICE && s < COMPLETE ? SITE_ARRIVAL : UM_ARRIVAL);
    }
    private List<Step> offer(Player p, WorldObject o) {
        if (!q.at(p, 0)) return steps(END);
        return steps(me("Wait, was this portal always here?"),
                accept(p, QUEST_KEY, NAME, sword(p), steps(me("I'm not sure I want to mess with this just yet..."))));
    }
    private List<Step> sword(Player p) {
        return steps(me("Here goes nothing... No, wait, here COMES something!"),
                perform(() -> { if (q.at(p, STARTED)) q.set(p, SWORD, 0); }),
                box("A runed sword, Angurvadal, pops out from the portal."),
                me("A...sword? A floating sword? Well, hello!"),
                box("The sword says nothing."),
                me("Are you an animated sword? Can I help you with something?"),
                say(RASIAL, "Yes, that one..."),
                box("The sword starts to swing aggressively!"),
                me("Wait, we can be fri-"),
                box("The sword instantly kills you. Everything goes black..."),
                act(() -> { toOffice(p); return steps(END); }));
    }
    /** Death's office: a private copy of the office (Native950DeathsOffice's room) with the office Death in it. */
    void toOffice(Player p) {
        int s = q.legalStage(p);
        if (s != SWORD && s != OFFICE) return;
        if (Native950Instances.of(p) != null) {
            if (Native950DeathsOffice.officeOf(p) != null && s == SWORD) q.set(p, OFFICE, 0);
            return;
        }
        p.getDialogueManager().finishDialogue();
        Native950Instances.Instance office = null;
        try {
            Native950DeathsOffice.verifyCacheBindings();
            office = Native950Instances.enter(p, Native950DeathsOffice.template());
            if (office.spawn(DEATH_OFFICE, new WorldTile(Native950DeathsOffice.DEATH_X, Native950DeathsOffice.DEATH_Y, 0)) == null)
                throw new IllegalStateException("Death could not be placed");
        } catch (RuntimeException unavailable) {
            if (office != null) Native950Instances.release(office);
            System.out.println("[Valthyron952] Necromancy!: Death's office unavailable for " + p.getUsername() + ": " + unavailable.getMessage());
            p.sendMessage("Death's office cannot be reached right now. Enter the portal again in a moment.");
            return;
        }
        if (s == SWORD) q.set(p, OFFICE, 0);
    }

    // ================================================================= Death's office
    void officeDeath(Player p, NPC n) { start(p, () -> office(p), () -> near(p, n).getAsBoolean() && q.at(p, OFFICE)); }
    private List<Step> office(Player p) {
        if (!q.at(p, OFFICE)) return steps(END);
        return steps(say(DEATH_OFFICE, "The manner of mortal deaths are normally plain to me - but this one was not expected."),
                me("This portal of white light opened up near Draynor."),
                me("When I went to investigate, a sword came out and killed me!"),
                say(DEATH_OFFICE, "A portal..."),
                say(DEATH_OFFICE, "The sword. Tell me what it looked like."),
                me("It was made of black metal, with glowing, green runes carved into the blade."),
                me("I couldn't read them."),
                say(DEATH_OFFICE, "..."),
                say(DEATH_OFFICE, "They say 'Anguish.'"),
                say(DEATH_OFFICE, "He has returned."),
                me("What? Who?"),
                say(DEATH_OFFICE, "If he has chosen you, then we must hurry. I will explain everything when we get there."),
                me("Go with you? Go where?"),
                say(DEATH_OFFICE, "To the Underworld, where life goes on beyond death."),
                say(RASIAL, "Good, my invitation has been accepted."),
                say(RASIAL, "My guest arrives in the Underworld."),
                say(RASIAL, "Up the River of Souls..."),
                say(RASIAL, "...across the Lake of Memories..."),
                say(RASIAL, "...to the City of Um."),
                say(RASIAL, "The Well of Souls is a beacon,"),
                say(RASIAL, "a guiding light to all the vagrant dead."),
                say(RASIAL, "I will give them purpose, direction."),
                say(RASIAL, "They will spread my influence to the world above."),
                say(RASIAL, "You will be the key to my victory."),
                say(RASIAL, "I will teach you."),
                say(RASIAL, "You will be my last apprentice."),
                say(RASIAL, "I am the First Necromancer!"),
                act(() -> {
                    if (!q.at(p, OFFICE)) return steps(END);
                    q.set(p, ARRIVED, 0);
                    p.getDialogueManager().finishDialogue();
                    p.stopAll();
                    p.setNextWorldTile(new WorldTile(SITE_ARRIVAL));
                    return steps(END);
                }));
    }

    // ================================================================= the ritual site characters
    void site(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> siteScript(p, n, guard), guard);
    }
    private List<Step> siteScript(Player p, NPC n, BooleanSupplier guard) {
        int s = q.legalStage(p);
        boolean death = n.getId() == DEATH, sostratus = n.getId() == SOSTRATUS;
        switch (s) {
            case ARRIVED: return death ? visit(p, guard) : steps(END);
            case DUST: return dustReminder();
            case FOCUS: return bones(p, guard);
            case LIGHTS: return candles(p, guard);
            case GLYPHS: return asIWasSaying(p, guard);
            case REPAIR: return degrade(p, guard);
            case RITUAL: return prepared();
            case LANTERN: return (q.questFlags(p) & LANTERN_GIVEN) == 0 && !death ? didYaLearn(p, guard) : (q.questFlags(p) & LANTERN_GIVEN) != 0 ? end(p, guard) : steps(say(DEATH, "They're waiting for you."));
            default: break;
        }
        if (death) return steps(say(DEATH, "They're waiting for you."));
        if (sostratus) return steps(say(SOSTRATUS, "That ritual you performed was impressive."));
        switch (s) {
            case WELL: return steps(say(TED, "Take a closer look at the Well of Souls."));
            case WELL_SEEN: return hmm(p, guard);
            case TROLLS: return guardAnchor(p, guard, false);
            case TALENT: return greatJob(p);
            default: return steps(END);
        }
    }

    /** Rasial's visit, Lupe and Sostratus, and Malignius summoned: Death at stage 20 after the cutscene. */
    private List<Step> visit(Player p, BooleanSupplier guard) {
        String name = p.getDisplayName();
        return steps(
                perform(() -> {
                    Native950QuestNpcs.summon(p, Native950QuestKills.tag(q, TAG_RASIAL), RASIAL, RASIAL_TILE, null, 300, SITE_LEASH);
                    Native950QuestNpcs.summon(p, Native950QuestKills.tag(q, TAG_HERMOD), HERMOD, HERMOD_TILE, null, 300, SITE_LEASH);
                }),
                say(RASIAL, "Good, I hoped you would be prompt."),
                me("I'm always on time!"),
                say(DEATH, "Rasial! What have you done?"),
                say(RASIAL, "The ritual site is yours now, apprentice. I am done with it."),
                me("What are you talking about?"),
                say(DEATH, "Where have the spirits gone? What have you done to my city?"),
                say(RASIAL, "The Underworld is no longer enough for me, my old friend."),
                say(RASIAL, "The souls of this city languished in self-indulgence, slowly fading into nothingness."),
                say(RASIAL, "I have given them purpose. I will forge them into an army, and wage war upon the mortal world."),
                say(RASIAL, "Those who perish will also serve me, until the dead outnumber the living."),
                say(RASIAL, "When I am done, there will be no more need for death."),
                say(DEATH, "You would trap everyone in eternal torment, eternal servitude!"),
                say(RASIAL, "I will set them free of their fear and doubt."),
                say(DEATH, "We will stop you!"),
                say(RASIAL, "Only a trained necromancer can stop me."),
                say(DEATH, "I know..."),
                say(RASIAL, "Which is of course the matter at hand..."),
                me("Why is everyone looking at me?"),
                say(RASIAL, "...my new apprentice."),
                me("I didn't sign up for that!"),
                say(RASIAL, "I have chosen you. Death will prepare you. He has no choice."),
                say(RASIAL, "You may find me in the citadel above. I must prepare for my invasion."),
                say(RASIAL, "Come to me when you are stronger. Defeat me if you can."),
                say(RASIAL, "But the sands of this world's hourglass are running low, apprentice. Do not tarry."),
                perform(() -> { Native950QuestKills.retire(p, q, TAG_RASIAL); Native950QuestKills.retire(p, q, TAG_HERMOD); }),
                box("Rasial and Hermod leave."),
                me("Who was that?"),
                say(DEATH, "His name is Rasial. He was the first necromancer."),
                me("The first ever?"),
                say(DEATH, "On Gielinor at least. I have known him for a very long time."),
                me("Why have I never heard of him?"),
                say(DEATH, "He only rarely leaves the Underworld. This plan of his to attack the living is new."),
                say(DEATH, "Whenever he returns, he acts through others - those he calls his 'apprentices'."),
                me("That's what he said I was!"),
                say(DEATH, "Yes. He has chosen you. When Angurvadal struck you down, you were marked."),
                me("But he said I should try to defeat him."),
                say(DEATH, "It is his twisted method of instruction. He has left you no choice but to learn necromancy."),
                me("Me, learn necromancy? But isn't that evil?"),
                say(DEATH, "..."),
                say(DEATH, "Of all my responsibilities, this is the only one I truly loathe. To enslave the dead is...despicable."),
                say(DEATH, "But Rasial cannot be allowed to triumph. It is the lesser of the two evils."),
                me("I won't accept that. I won't stoop to his methods."),
                say(DEATH, "What do you mean?"),
                me("Necromancy is magic using the souls of the dead, right?"),
                say(DEATH, "Yes."),
                me("Enslaving those souls to do your bidding?"),
                say(DEATH, "Yes."),
                me("Couldn't we just ask them nicely instead?"),
                say(DEATH, "Wha-"),
                say(DEATH, "You can't-"),
                say(DEATH, "I don't think anyone's ever tried that."),
                me("Sounds like a plan to me."),
                say(LUPE, "I-is he gone? Is it s-safe to come out now? I haven't felt this s-scared since I d-died!"),
                say(LUPE, "Oh! Wait... You're him, aren't you? Death! Thank goodness. My name is Lupe! And this here is..."),
                say(SOSTRATUS, "Sostratus! Centurion! Third Legion! That's all you'll get out of me, necromancer scum!"),
                say(LUPE, "It's okay, Sos. That's not a necromancer, that's Death. We can trust him."),
                say(SOSTRATUS, "Oh, right. At your command, Sir, Death, Sir!"),
                say(DEATH, "Rasial is gone. Come, join us."),
                me("Are you from the city? Are you the only ones left?"),
                say(LUPE, "Only a handful of us. Rasial took everyone else!"),
                say(SOSTRATUS, "He drained the Well of Souls almost completely."),
                say(LUPE, "Some sort of dark ritual. He just sucked them all up into his lantern!"),
                say(DEATH, "A communion ritual. He must have created his own vessel, and moved them to it."),
                me("Can we do the same thing? Steal them back?"),
                say(DEATH, "Not from Rasial. We would need to assault his citadel, and you are not yet strong enough."),
                say(DEATH, "But this is the City of Um. It exists to house lost souls. You could use a similar ritual to bring them here."),
                me("How does that help?"),
                say(DEATH, "As you said, a necromancer is empowered by the dead. The more souls you guide here, the more power you can wield."),
                say(SOSTRATUS, "What's this? Necromancy!"),
                me("Don't worry, I'm going to be the good kind. I'll ask first."),
                say(LUPE, "You mean like...convince us to help you? Woo us?"),
                me("Yes, exactly!"),
                say(SOSTRATUS, "What if I don't want to serve?"),
                me("Then you don't have to, that's the whole point."),
                say(LUPE, "Well then, for what it's worth, I'm in."),
                say(SOSTRATUS, "I'm wary, but if that's good enough for Lupe, then it's good enough for me."),
                say(DEATH, "With enough power, you can defeat Rasial, rescue the stolen souls, and put an end to his plans."),
                say(DEATH, "I know the Underworld like no other, but I am no necromancer. We will need a tutor."),
                box("Death summons Malignius Mortifer."),
                say(MALIGNIUS, "What is the meaning of this? Where am I?"),
                say(DEATH, "Malignius Mortifer..."),
                say(MALIGNIUS, "..."),
                say(MALIGNIUS, "No!"),
                say(MALIGNIUS, "I'm far too young! It isn't my time! I have so much to do! I promise to be a better person!"),
                say(MALIGNIUS, "This can't be how it ends! I won't let the mushrooms win!"),
                say(DEATH, "It is not your time. Sadly."),
                say(MALIGNIUS, "Thank Zamorak! But wait...then why am I here?"),
                say(DEATH, "You will instruct " + name + " in the ways of necromancy."),
                me("Hi!"),
                say(MALIGNIUS, "I see. Just one question though. Why should I do that?"),
                say(DEATH, "Have a care how you-"),
                me("Whoah, whoah. Remember we're doing this nicely. Do we have anything we can offer him in return?"),
                say(DEATH, "I will not grant immortality to such a creature."),
                me("What about the city then. You're a necromancer, there must be something to learn in the Underworld."),
                say(MALIGNIUS, "Is this...the fabled City of Um? The spirits told me of it, but I've never seen it."),
                say(DEATH, "You may remain here for as long as you act as a tutor. The sands of your hourglass will not flow while you do."),
                say(MALIGNIUS, "So much lost knowledge...the endless secrets!"),
                me("But no enslaving of souls!"),
                say(MALIGNIUS, "What are you talking about? How are you going to do necromancy?"),
                me("I'm going to ask the souls for permission."),
                say(MALIGNIUS, "That's the stupidest thing I've ever heard. But if you want to do it the hard way, that's on you."),
                say(MALIGNIUS, "Fine, you have a deal. What's first?"),
                me("I need to do something called a 'communion ritual'. Do you know what that is?"),
                say(MALIGNIUS, "Conjure a soul? Guide it to this city? Yes. Let's get started."),
                me("What do I do first?"),
                say(MALIGNIUS, "We're going to need a suitable location, and this spot looks conveniently perfect. Has a necromancer been here recently?"),
                say(SOSTRATUS, "The villain who abducted all our friends!"),
                say(MALIGNIUS, "Er, right."),
                act(() -> {
                    if (!q.at(p, ARRIVED)) return steps(END);
                    q.set(p, DUST, 0);
                    return dustReminder();
                }));
    }
    /** Anchor "Ritual sites vary in size and shape" (the dust stage's reminder for the portal and every character). */
    private List<Step> dustReminder() {
        return steps(say(MALIGNIUS, "Ritual sites vary in size and shape. More powerful necromancers can conduct larger rituals."),
                say(MALIGNIUS, "So we'd better just try a makeshift communion ritual for now."),
                say(MALIGNIUS, "You need to sweep away all the dust before we can start."),
                me("What? Why?"),
                say(MALIGNIUS, "Allergies. Just do the inner area for now."));
    }
    /** After the last mound: the lesson, Lupe's candles, then the bones. */
    private List<Step> dustDone(Player p, BooleanSupplier guard) {
        return join(steps(say(MALIGNIUS, "*achoo* That's better. Now, listen carefully."),
                say(MALIGNIUS, "First, you place a focus on the pedestal to determine the ritual."),
                me("What's a focus?"),
                say(MALIGNIUS, "A focus is an item placed on the central pedestal. Which item depends on the ritual - communion rituals require bones, for example."),
                say(MALIGNIUS, "Then, the surrounding tiles will be perfect for drawing the required glyphs. Different rituals require different glyphs."),
                say(LUPE, "You know what would really set the mood?"),
                me("What?"),
                say(LUPE, "Candles! A few candles would really add a little 'I don't know what', as they say in Ardougne."),
                say(MALIGNIUS, "We have no need for candles. Only the glyphs are required."),
                say(LUPE, "Maybe if you just want any old spirit showing up so you can control it. I thought we were planning to befriend them."),
                me("That's right."),
                say(LUPE, "Then we should use candles! Look, I have some right here."),
                me("Candles it is!"),
                say(MALIGNIUS, "Fine, we'll use the pentagon shaped tiles for the candles."),
                say(LUPE, "Yay, it'll be nec-romantic!"),
                say(MALIGNIUS, "..."),
                me("So I just need to put a focus object on the pedestal, light some candles and draw some glyphs?"),
                say(MALIGNIUS, "There's also some chanting, but let's just take it one step at a time."),
                say(MALIGNIUS, "For a communion ritual, you'll need bones as your focus. You can use these."),
                me("Why are you carrying bones?"),
                say(MALIGNIUS, "I'm a necromancer. Wouldn't it be stranger if I wasn't?")), bones(p, guard));
    }
    /** Anchor "receive-grubby-bones" / "Place the bones onto the pedestal". */
    private List<Step> bones(Player p, BooleanSupplier guard) {
        return steps(act(() -> {
            if (!q.at(p, FOCUS)) return steps(END);
            if (owns(p, GRUBBY_BONES)) return steps(say(MALIGNIUS, "Place the bones onto the pedestal."));
            if (!room(p, GRUBBY_BONES)) return steps(say(MALIGNIUS, "Talk to me again when you have free space for these ritual supplies."));
            if (!give(p, guard, FOCUS, GRUBBY_BONES, 1, null)) return steps(END);
            Native950QuestPresentation.hintArrow(p, PEDESTAL_TILE);
            return steps(item(GRUBBY_BONES, "You're given some ritual supplies."), say(MALIGNIUS, "Place the bones onto the pedestal."));
        }));
    }
    /** Anchor "I suppose you'd better place the" (the candles, Lupe's supplies). */
    private List<Step> candles(Player p, BooleanSupplier guard) {
        return steps(say(MALIGNIUS, "I suppose you'd better place the...candles next."), act(() -> {
            if (!q.at(p, LIGHTS)) return steps(END);
            int missing = 4 - Integer.bitCount(q.questFlags(p) & CANDLES) - held(p, CANDLE_ITEM);
            if (missing <= 0) return null;
            if (!room(p, CANDLE_ITEM)) return steps(say(LUPE, "Talk to me again when you have free space for these ritual supplies."));
            if (!give(p, guard, LIGHTS, CANDLE_ITEM, missing, null)) return steps(END);
            Native950QuestPresentation.clearHintArrow(p);
            return steps(item(CANDLE_ITEM, "You're given some ritual supplies."));
        }));
    }
    /** After the last candle: Lupe's ink, then anchor "As I was saying". */
    private List<Step> candlesDone(Player p, BooleanSupplier guard) {
        return join(steps(say(MALIGNIUS, "Now, the glyphs. To draw them we'll need ink, and I don't know where we'll find some..."),
                say(LUPE, "Oh, I have ink! I sell it in my boutique, next to the candles."),
                me("That's convenient!"),
                say(LUPE, "Sounds like I'd better start stocking up!")), asIWasSaying(p, guard));
    }
    private List<Step> asIWasSaying(Player p, BooleanSupplier guard) {
        return steps(say(MALIGNIUS, "As I was saying, we now need to draw the required glyphs."),
                say(MALIGNIUS, "The specific spot doesn't matter, as long as you draw the correct number and type of glyphs required for your chosen ritual."),
                me("Draw the glyphs. Got it."),
                act(() -> {
                    if (!q.at(p, GLYPHS)) return steps(END);
                    int missing = COMMUNE_INK * (2 - Integer.bitCount(q.questFlags(p) & COMMUNES)) - held(p, INK);
                    return ink(p, guard, GLYPHS, missing);
                }));
    }
    private List<Step> ink(Player p, BooleanSupplier guard, int stage, int missing) {
        if (missing <= 0) return null;
        if (!room(p, INK)) return steps(say(LUPE, "Talk to me again when you have free space for these ritual supplies."));
        if (!give(p, guard, stage, INK, missing, null)) return steps(END);
        return steps(item(INK, "You're given some ritual supplies."));
    }
    /** After the second glyph: anchor "Glyphs and candles will degrade with each ritual" (three more ink). */
    private List<Step> degrade(Player p, BooleanSupplier guard) {
        return steps(say(MALIGNIUS, "Glyphs and candles will degrade with each ritual. If they deplete, you'll need to repair or replace them."),
                say(MALIGNIUS, "I see a depleted glyph there already. It must have been left from the last ritual."),
                say(MALIGNIUS, "You can repair it with the same supplies you need to draw it in the first place."),
                act(() -> q.at(p, REPAIR) ? ink(p, guard, REPAIR, ELEMENTAL_INK - held(p, INK)) : steps(END)));
    }
    /** Anchor "Now everything's prepared". */
    private List<Step> prepared() { return steps(say(MALIGNIUS, "Now everything's prepared, go and stand on the skull platform over there.")); }

    // ================================================================= the tutorial components
    /**
     * A glyph spot, light source spot, mound or component of this player's tutorial site: the transcript's lines per
     * stage, the four steps (clear, candle, glyph, repair), and the durability checks.
     */
    void component(Player p, NPC n, int tag, String label) {
        int s = q.legalStage(p), f = q.questFlags(p), form = n.getId();
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n, 2) && q.legalStage(p) == s;
        if (label == null || s < DUST || s >= COMPLETE) return;
        boolean glyph = tag < TAG_LIGHT, check = "Check durability".equalsIgnoreCase(label);
        if (check) { durability(p, form, s); return; }
        boolean mound = form == MOUND_SQUARE || form == MOUND_PENTAGON;
        switch (s) {
            case DUST:
                if (mound) { clear(p, n, tag, guard); return; }
                if (form == ELEMENTAL_DEPLETED || form == LIGHT_SPOT && tag != TAG_LIGHT && tag != TAG_LIGHT + 3) {
                    line(p, "I should be clearing the dust off this ritual site's component spots.", guard); return;
                }
                line(p, "I don't need to mess with this right now.", guard); return;
            case FOCUS: line(p, "I should place some bones on the pedestal.", guard); return;
            case LIGHTS:
                if (form == LIGHT_SPOT) { placeCandle(p, n, tag, guard); return; }
                if (form == CANDLE) { line(p, "I don't need to mess with this light source right now.", guard); return; }
                line(p, "I need to place the light sources needed for this ritual.", guard); return;
            case GLYPHS:
                if (form == GLYPH_SPOT && glyph) { drawCommune(p, n, tag, guard); return; }
                if (form == COMMUNE) { line(p, "I don't need to mess with this glyph right now.", guard); return; }
                line(p, "I should be drawing the glyphs needed for this ritual.", guard); return;
            case REPAIR:
                if (form == ELEMENTAL_DEPLETED && "Repair".equalsIgnoreCase(label)) { repair(p, n, guard); return; }
                if (form == ELEMENTAL_DEPLETED && "Clear".equalsIgnoreCase(label)) { message(p, "You cannot do that in the tutorial."); return; }
                line(p, "Wait, that's not the broken glyph Malignius Mortifer instructed me to interact with.", guard); return;
            case RITUAL: line(p, "I shouldn't mess with this right now.", guard); return;
            default: line(p, "I'm done messing with that for now.", guard);
        }
    }
    private void durability(Player p, int form, int s) {
        boolean used = s >= WELL;
        if (form == ELEMENTAL_DEPLETED) message(p, "Elemental I (depleted) durability: 0/6");
        else if (form == ELEMENTAL) message(p, "Elemental I durability: " + (used ? 5 : 6) + "/6");
        else if (form == COMMUNE) message(p, "Commune I durability: " + (used ? 5 : 6) + "/6");
        else if (form == CANDLE) message(p, "Basic ritual candle durability: " + (used ? 5 : 6) + "/6");
    }
    private void clear(Player p, NPC n, int tag, BooleanSupplier guard) {
        if (!guard.getAsBoolean() || !q.at(p, DUST)) return;
        int bit = tag == TAG_GLYPH + 1 ? 1 : tag == TAG_GLYPH + 2 ? 2 : tag == TAG_LIGHT ? 4 : tag == TAG_LIGHT + 3 ? 8 : 0;
        if (bit == 0 || (q.questFlags(p) & bit) != 0) return;
        int f = q.questFlags(p) | bit;
        message(p, "You sweep away the mound of dust, freeing up the component spot for use.");
        if (f != MOUNDS) { q.set(p, DUST, f); q.ensureSite(p); return; }
        q.set(p, FOCUS, 0);
        q.ensureSite(p);
        message(p, "Task complete - Clear mounds of dust.");
        BooleanSupplier site = onSite(p); // the clicked spot changes form: open next tick, not bound to it
        later(p, () -> q.at(p, FOCUS) ? dustDone(p, site) : steps(END));
    }
    private void placeCandle(Player p, NPC n, int tag, BooleanSupplier guard) {
        int j = tag - TAG_LIGHT, bit = 1 << (4 + j);
        if (!guard.getAsBoolean() || !q.at(p, LIGHTS) || (q.questFlags(p) & bit) != 0) return;
        int f = q.questFlags(p) | bit;
        boolean last = f == CANDLES;
        int stage = last ? GLYPHS : LIGHTS, flags = last ? 0 : f;
        if (!Native950QuestExchange.ordinaryHeld(p, CANDLE_ITEM, 1)) { message(p, "You don't have the required materials to place this component."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(CANDLE_ITEM, 1)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, LIGHTS) && (q.questFlags(p) & bit) == 0, () -> q.set(p, stage, flags))) return;
        p.getSkills().addXp(com.rs.game.player.Skills.NECROMANCY, CANDLE_XP);
        q.ensureSite(p);
        if (!last) return;
        message(p, "Task complete - Place light sources.");
        BooleanSupplier site = onSite(p); // the clicked spot changes form: open next tick, not bound to it
        later(p, () -> q.at(p, GLYPHS) ? candlesDone(p, site) : steps(END));
    }
    private void drawCommune(Player p, NPC n, int tag, BooleanSupplier guard) {
        int i = tag - TAG_GLYPH, bit = 1 << (8 + i);
        if (i < 0 || i > 3 || !guard.getAsBoolean() || !q.at(p, GLYPHS) || (q.questFlags(p) & bit) != 0) return;
        int f = q.questFlags(p) | bit;
        boolean last = Integer.bitCount(f) == 2;
        int stage = last ? REPAIR : GLYPHS;
        if (!Native950QuestExchange.ordinaryHeld(p, INK, COMMUNE_INK)) { message(p, "You don't have the required materials to draw this component."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(INK, COMMUNE_INK)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, GLYPHS) && (q.questFlags(p) & bit) == 0, () -> q.set(p, stage, f))) return;
        p.getSkills().addXp(com.rs.game.player.Skills.NECROMANCY, GLYPH_XP);
        q.ensureSite(p);
        if (!last) return;
        message(p, "Task complete - Draw glyphs.");
        BooleanSupplier site = onSite(p); // the clicked spot changes form: open next tick, not bound to it
        later(p, () -> q.at(p, REPAIR) ? degrade(p, site) : steps(END));
    }
    private void repair(Player p, NPC n, BooleanSupplier guard) {
        if (!guard.getAsBoolean() || !q.at(p, REPAIR)) return;
        int f = q.questFlags(p);
        if (!Native950QuestExchange.ordinaryHeld(p, INK, ELEMENTAL_INK)) { message(p, "You don't have the required materials to repair this component."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(INK, ELEMENTAL_INK)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, REPAIR), () -> q.set(p, RITUAL, f))) return;
        p.getSkills().addXp(com.rs.game.player.Skills.NECROMANCY, GLYPH_XP);
        q.ensureSite(p);
        message(p, "Task complete - Repair depleted glyph.");
        Native950QuestPresentation.hintArrow(p, PLATFORM_TILE);
        BooleanSupplier site = onSite(p); // the clicked spot changes form: open next tick, not bound to it
        later(p, () -> q.at(p, RITUAL) ? join(steps(me("Is that all of it?"), say(MALIGNIUS, "Everything *looks* to be in order."),
                say(LUPE, "The candles look lovely!"), me("Time to find out if it works.")), prepared()) : steps(END));
    }

    // ================================================================= the scenery
    void pedestal(Player p, WorldObject o, int option) {
        int s = q.legalStage(p);
        BooleanSupplier guard = beside(p, o);
        if (s == FOCUS) {
            if (option == 1) { placeFocus(p, o, guard); return; }
            if (option == 3) { message(p, "You need the following materials to repair Elemental I (depleted): 3 x Basic ghostly ink"); return; }
            if (option == 4) { message(p, "Elemental I (depleted) durability: 0/6"); return; }
            if (option == 5) { message(p, "You cannot do that in the tutorial."); return; }
        }
        line(p, s >= WELL && s < COMPLETE ? "I'm done messing with that for now." : "I shouldn't mess with this right now.", guard);
    }
    private void placeFocus(Player p, WorldObject o, BooleanSupplier guard) {
        if (!Native950QuestExchange.ordinaryHeld(p, GRUBBY_BONES, 1)) { message(p, "You need 1 Grubby bones for this ritual."); return; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(GRUBBY_BONES, 1)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, FOCUS), () -> q.set(p, LIGHTS, 0))) return;
        message(p, "Task complete - Place focus object.");
        Native950QuestPresentation.clearHintArrow(p);
        BooleanSupplier site = onSite(p);
        start(p, () -> q.at(p, LIGHTS) ? candles(p, site) : steps(END), site);
    }
    void platform(Player p, WorldObject o) {
        int s = q.legalStage(p);
        if (s == RITUAL) { Native950QuestPresentation.clearHintArrow(p); q.startRitual(p, o); return; }
        line(p, s >= WELL && s < COMPLETE ? "I'm done messing with that for now." : "I shouldn't mess with this right now.", beside(p, o));
    }
    /** The makeshift communion is complete: Ted. */
    void ritualDone(Player p) {
        Native950QuestPresentation.hintArrow(p, WELL_CENTRE);
        later(p, () -> !q.at(p, WELL) ? steps(END) : steps(
                say(MALIGNIUS, "I can't believe you managed to get it right on your first attempt."),
                say(MALIGNIUS, "Where did the soul go, though?"),
                say(LUPE, "It was drawn into the Well of Souls. The big dish thing over there. It's where we all reside."),
                me("You're inside that thing? How are you right here then?"),
                say(LUPE, "I don't really understand it myself. It's something called a vessel. We're safe inside, but we can still manifest in the city."),
                say(MALIGNIUS, "A vessel! With this you could grow truly powerful. We should perform more rituals!"),
                say(TED, "Oh, hey there, buds!"),
                say(LUPE, "Is that you, Ted? I thought you got stolen away!"),
                say(TED, "Nah, I got knocked down into the lake below. Been freezing my bones off."),
                say(TED, "Felt something calling me back up. Was that you?"),
                me("Yes. It was my communion ritual."),
                say(TED, "Well, thanks bud!"),
                say(TED, "If you don't mind me saying, that ritual you did felt different."),
                say(TED, "The green guy - that felt like I was being pulled away, sucked in. Yours was more like a gentle, guiding hand."),
                say(LUPE, "It was the candles, right? See, I told you. Hey Ted, guess what this mortal is trying to do?"),
                say(TED, "What's that then?"),
                say(LUPE, "Become a powerful necromancer without enslaving any souls."),
                say(TED, "That's new."),
                me("I'm going to stop Rasial - the green guy. Are you in?"),
                say(TED, "Can't say I care for him. I'll help, and I'm sure other spirits will too."),
                me("Thanks, Ted. Can I call you Ted?"),
                say(TED, "Well it used to be Theodora, back in my living days, but now that's just my long dead mother. Ted does me just fine now, if you please."),
                me("Ted it is."),
                say(TED, "Here, lemme show you how the Well of Souls works. Take a closer look."),
                say(TED, "Take a closer look at the Well of Souls.")));
    }

    // ================================================================= the Well of Souls
    void well(Player p, WorldObject o) {
        int s = q.legalStage(p);
        BooleanSupplier guard = beside(p, o);
        if (s == WELL || s == WELL_SEEN) { start(p, () -> firstLook(p, guard), guard); return; }
        if (s == TALENT) { start(p, () -> unlock(p, guard), guard); return; }
        line(p, s >= WELL && s < COMPLETE ? "I'm done messing with that for now." : "I shouldn't mess with this right now.", guard);
    }
    /** "Manage Well of Souls for the first time": the talent tree with Conjure Skeleton Warrior, then anchor "Hmm". */
    private List<Step> firstLook(Player p, BooleanSupplier guard) {
        return steps(menu("Talent tree", labels("Conjure Skeleton Warrior"), steps(
                box("Conjure Skeleton Warrior - Cost: 1 Talent Point"),
                act(() -> {
                    if (q.at(p, WELL)) { q.set(p, WELL_SEEN, q.questFlags(p)); Native950QuestPresentation.clearHintArrow(p); }
                    return q.at(p, WELL_SEEN) ? hmm(p, guard) : steps(END);
                }))));
    }
    /** Anchor "Hmm": Ted, Malignius, the talent note, and Sostratus's siphon. */
    private List<Step> hmm(Player p, BooleanSupplier guard) {
        return join(steps(say(TED, "Hmm, the vessel has filled up enough to offer you more power, but you'll need to earn a talent point to prove you are worthy of it."),
                say(MALIGNIUS, "The communion ritual will guide souls into this vessel. The more souls that reside within, the more power you can tap into."),
                say(MALIGNIUS, "If you want to channel and direct that power, though, you'll need to practice your skills in real combat."),
                box("Unlocking talents in the Well of Souls requires both souls from communion rituals as well as Necromancy XP earned through combat."),
                say(MALIGNIUS, "If you want to fight, you'll need what we in the trade call a 'siphon'. You don't have one do you, skeleton?"),
                say(LUPE, "Sorry, no. Just ink and candles."),
                say(SOSTRATUS, "I do. Take this. Use it with great caution.")), guardAnchor(p, guard, true));
    }
    /** Anchor "receive-death-guard": the death guard (if not owned), the trolls on the first time, then the order to attack. */
    private List<Step> guardAnchor(Player p, BooleanSupplier guard, boolean first) {
        return steps(act(() -> {
            int s = q.legalStage(p);
            if (s != WELL_SEEN && s != TROLLS) return steps(END);
            List<Step> out = steps();
            if (!owns(p, DEATH_GUARD)) {
                if (!room(p, DEATH_GUARD)) return steps(say(MALIGNIUS, "Talk to me again when you have free space for this equipment."));
                int flags = q.questFlags(p);
                if (!give(p, guard, s, DEATH_GUARD, 1, s == WELL_SEEN ? () -> q.set(p, TROLLS, flags) : null)) return steps(END);
                out.add(item(DEATH_GUARD, "You're given a Death guard."));
            } else if (s == WELL_SEEN) q.set(p, TROLLS, q.questFlags(p));
            if (s == WELL_SEEN) out.addAll(steps(say(MALIGNIUS, "A death guard! Excellent."),
                    say(MALIGNIUS, "Weapons like these channel necrotic power into powerful attacks, while protecting you from any backlash."),
                    say(MALIGNIUS, "We must test your newfound power."),
                    perform(() -> q.ensureSite(p)),
                    say(TED, "How about those ghost trolls? They love a good scrap!")));
            out.addAll(steps(say(MALIGNIUS, "Equip that death guard and attack them!"),
                    box("Basic Attack is your core ability, and is automatically triggered in combat. It deals moderate damage and will generate adrenaline which can be spent on other abilities learned as you level necromancy.")));
            return out;
        }));
    }
    /** After the trolls: the talent point, Malignius and Ted (anchor "Great job"). */
    void trollsDone(Player p) {
        later(p, () -> {
            if (!q.at(p, TALENT)) return steps(END);
            if (Native950QNecromancy.ensureTalentPoint(p)) message(p, "Talent tree (Well of Souls) - You have gained 1 talent point!");
            Native950QuestPresentation.hintArrow(p, WELL_CENTRE);
            return join(steps(say(MALIGNIUS, "And that's how it's done!")), greatJob(p));
        });
    }
    private List<Step> greatJob(Player p) {
        return steps(say(TED, "Great job!"), box("You have earned a talent point."),
                say(TED, "Take a look at the Well of Souls again and see if you can learn something new."));
    }
    /** "Managing Well of Souls": Conjure Skeleton Warrior through the talent owner, then anchor "Did ya learn anything". */
    private List<Step> unlock(Player p, BooleanSupplier guard) {
        return steps(menu("Talent tree", labels("Conjure Skeleton Warrior"), steps(
                menu("Conjure Skeleton Warrior - Cost: 1 Talent Point. Are you sure you wish to continue?", labels("CONFIRM", "CANCEL"),
                        steps(act(() -> {
                            if (!q.at(p, TALENT) || !guard.getAsBoolean()) return steps(END);
                            Native950QNecromancy.ensureTalentPoint(p);
                            if (!Native950QNecromancy.learnSkeleton(p)) return steps(END);
                            q.set(p, LANTERN, q.questFlags(p));
                            Native950QuestPresentation.clearHintArrow(p);
                            message(p, "You unlock the talent: Conjure Skeleton Warrior");
                            return join(steps(box("You've unlocked a new ability! Conjure Skeleton Warrior is an ability that calls upon a spirit from the Underworld to fight alongside you and requires ectoplasm to cast. The Skeleton Warrior is filled with an uncontrollable rage and will deal additional damage with each attack.")),
                                    didYaLearn(p, guard));
                        })),
                        steps(END)))));
    }
    /** Anchor "Did ya learn anything": Malignius on conduits, Sostratus's skull lantern, then Death's word. */
    private List<Step> didYaLearn(Player p, BooleanSupplier guard) {
        return steps(say(TED, "Did ya learn anything?"),
                me("Just the ability to call forth the undead to fight alongside me."),
                say(TED, "That's awesome!"),
                say(MALIGNIUS, "If you want to conjure a spirit, you'll need a 'conduit' - something that can connect you to this vessel wherever you are."),
                say(MALIGNIUS, "You there, ghost person. Do you...?"),
                say(SOSTRATUS, "Here."),
                me("Thanks!"),
                act(() -> {
                    if (!q.at(p, LANTERN)) return steps(END);
                    int flags = q.questFlags(p);
                    if ((flags & LANTERN_GIVEN) != 0) return null;
                    if (owns(p, SKULL_LANTERN)) { q.set(p, LANTERN, flags | LANTERN_GIVEN); return null; }
                    if (!room(p, SKULL_LANTERN)) return steps(say(MALIGNIUS, "Talk to me again when you have free space for this equipment."));
                    if (!give(p, guard, LANTERN, SKULL_LANTERN, 1, () -> q.set(p, LANTERN, flags | LANTERN_GIVEN))) return steps(END);
                    return steps(item(SKULL_LANTERN, "You're given a Skull lantern."));
                }),
                say(MALIGNIUS, "Conduits like this lantern allow you to communicate with your minions."),
                say(LUPE, "Minions? That's offensive!"),
                say(MALIGNIUS, "Err...friends?"),
                me("How about we just stick to 'spirits'?"),
                say(LUPE, "Yeah, spirits."),
                say(TED, "Try talking into it."),
                me("What?"),
                say(TED, "Go on!"),
                me("Hellooooo!"),
                say(TED, "I think it's broken."),
                say(MALIGNIUS, "It's not. The connection is magical. It's not a trumpet."),
                say(DEATH, "Excellent. Things are progressing well. All of you, a word please..."),
                act(() -> end(p, guard)));
    }
    /** Anchor "end": Death's word, the ectoplasm, the tour, and the completion. */
    private List<Step> end(Player p, BooleanSupplier guard) {
        if (!q.at(p, LANTERN) || (q.questFlags(p) & LANTERN_GIVEN) == 0) return steps(END);
        if (p.getInventory().getFreeSlots() < 3) {
            message(p, "You need at least 3 free spaces in your Backpack.");
            return steps(say(DEATH, "Before we talk, you should free up some room in your backpack."));
        }
        String name = p.getDisplayName();
        return steps(say(MALIGNIUS, "Conjuring spirits, like your skeleton warrior, requires a material known as ectoplasm."),
                say(MALIGNIUS, "It's not hard to find - you'll accumulate some as a side effect of every ritual you perform."),
                act(() -> {
                    if (!q.at(p, LANTERN)) return steps(END);
                    int flags = q.questFlags(p);
                    if ((flags & ECTO_GIVEN) != 0) return null;
                    if (!give(p, guard, LANTERN, ECTOPLASM, REWARD_ECTOPLASM, () -> q.set(p, LANTERN, flags | ECTO_GIVEN))) return steps(END);
                    return steps(item(ECTOPLASM, "You're given some ectoplasm."));
                }),
                me("Do I want to conjure my skeleton that often?"),
                say(MALIGNIUS, "Every necromancer needs minions, and without your skeleton you'll do far less damage."),
                me("Sounds like I'd better stay stocked up on ectoplasm then."),
                say(LUPE, "We don't sell ectoplasm, but my shop, Soul Supplies, sells ritual supplies like candles and necroplasm."),
                me("I thought you said you didn't sell ectoplasm?"),
                say(LUPE, "Not ectoplasm, necroplasm! It's completely different. Well, I guess it's pretty similar actually when you get down to it."),
                me("What's the difference?"),
                say(LUPE, "Ectoplasm is for conjures. Necroplasm is for rituals."),
                me("Right."),
                say(LUPE, "Come by the shop and I'll see if I have any free stuff for you."),
                say(SOSTRATUS, "Same with me. I have basic necromancy equipment I can give you."),
                me("I thought you hated necromancers?"),
                say(SOSTRATUS, "I do. That's why I have so much of their gear."),
                say(DEATH, "I cannot delay here any longer. This matter is crucial, but I have many other duties to attend to."),
                me("Don't worry, I can handle Rasial."),
                say(DEATH, "In time, perhaps you can, but Rasial is immensely powerful."),
                say(DEATH, "Perform more communion rituals to fill the Well of Souls."),
                say(DEATH, "Do not neglect the practice of real combat - you will need that experience to unlock its true power."),
                say(MALIGNIUS, "I will be here when you are ready to learn more."),
                say(TED, "Yeah, and I'll hang around the vessel here, welcome any spirits who turn up, and recruit 'em for the cause!"),
                box("You can talk to Malignius Mortifer and Ted if you wish to recap anything you've learned in the tutorial."),
                me("Great."),
                say(DEATH, "You can use the portal outside Draynor to return here."),
                me("What if Rasial attacks?"),
                say(DEATH, "His patience is, if not infinite, extremely high. He has already made his move, and now he waits for yours."),
                me("You seemed to know him. Is there something else I need to know? It could be important."),
                say(DEATH, "I will tell you more, but not until your powers have grown. You still have much to learn."),
                me("I'll find you when I have more experience."),
                say(DEATH, "Until next we meet, " + name + "."),
                box("Your Necromancy adventure has begun! On your journey, perform rituals and defeat monsters in combat to level the skill. As you grow, learn new abilities, upgrade your equipment and complete quests that tell the story of Rasial, the first Necromancer."),
                box("Soul Supplies, ran by Lupe, is the City of Um's general store. Head over there to get a variety of ritual supplies - including necroplasm, candles, and ghostly ink."),
                box("Buried Bargains, ran by Sostratus, is the City of Um's equipment shop. Head over there to pick up a set of necromancer robes."),
                box("Necromancy prayers can be unlocked by visiting Selene, in the graveyard. More will become available as you level up Prayer and Necromancy, and complete quests."),
                box("Test your necromancy abilities by fighting some trolls, who can be found in a cave just south of the graveyard."),
                box("As you level up Necromancy, more souls will return to the City of Um. Come back and check in occasionally, as you never know who might show up!"),
                act(() -> {
                    if (!q.at(p, LANTERN) || (q.questFlags(p) & (LANTERN_GIVEN | ECTO_GIVEN)) != (LANTERN_GIVEN | ECTO_GIVEN)) return steps(END);
                    q.retireSite(p);
                    Native950QuestPresentation.clearHintArrow(p);
                    Native950QuestRewards.complete(p, q, LANTERN, 0, REWARD, guard);
                    return steps(END);
                }));
    }

    // ================================================================= after the quest
    /** The owed reward (XP locked at completion): Malignius at the ritual site holds it. */
    void claim(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(say(MALIGNIUS_CITY, "I will be here when you are ready to learn more."),
                act(() -> { Native950QuestRewards.claim(p, q, REWARD, guard); return steps(END); })), guard);
    }
    /** Ted's own conversation (Transcript:Ted, "Talk to"). */
    void tedOrdinary(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        start(p, () -> steps(say(TED, "Hey there, bud! Can I help you with anything?"), tedMenu(p)), guard);
    }
    private Step tedMenu(Player p) {
        return menu("What can Ted help with?", labels("Necromancy equipment.", "Well of Souls tiers.", "Well of Souls talents.", "City of Um inhabitants.", "Nothing right now."),
                steps(act(() -> Native950Rituals.state(p).starterKit ? steps(say(TED, "Don't forget about Sostratus's shop over at the Sunken Market!"), act(() -> steps(tedMenu(p))))
                        : steps(say(TED, "You should check in with Sostratus at his store, 'Buried Bargains' in the Sunken Market. He has a set of necromancer robes for you."),
                        say(TED, "Don't forget about Sostratus's shop over at the Sunken Market!"), act(() -> steps(tedMenu(p)))))),
                steps(say(TED, "Sure thing, bud! Every time you complete a communion ritual, you'll add more souls to the well here."),
                        say(TED, "You'll see there are multiple tiers of talents available to you. The more you fill up the well; the more tiers you can access."),
                        say(TED, "Some of those tiers have other requirements to access them too, like needing to have a certain level of experience as a necromancer."),
                        say(TED, "If you take a closer look at the Well of Souls, you can find more information on each of the tiers."),
                        say(TED, "As you learn more, you'll be able to gain souls for the vessel more quickly, say with greater or powerful communion rituals. There might be other things you can do too."),
                        act(() -> steps(tedMenu(p)))),
                steps(say(TED, "Not a problem, pal! Every tier in the well you unlock grants you access to a number of talents you can learn, like that Conjure Skeleton Warrior ability you got!"),
                        say(TED, "Each of these talents requires ONE talent point to learn them. You earn talent points by using necromancy in combat. The more talent points you've earned, the more it'll take to earn the next one!"),
                        say(TED, "When you look at a talent in the Well of Souls, you can see what it does and what else it might take to make use of it - like, say, necromancy runes, some ectoplasm energy, or adrenaline."),
                        say(TED, "You can also find more info on each talent, which will tell you if there are any other requirements you'll also need to meet in order to learn that talent."),
                        act(() -> steps(tedMenu(p)))),
                steps(act(() -> p.getSkills().getLevelForXp(com.rs.game.player.Skills.NECROMANCY) < 20
                        ? steps(say(TED, "Looks like a group of trolls are making their home in a cave to the south of the city."))
                        : steps(say(TED, "Aww, you've always got me, bud! I'm with ya 'til the end! And beyond, seemingly."), act(() -> steps(tedMenu(p)))))),
                steps(say(TED, "Don't worry. Ya doin' great, bud!")));
    }
}
