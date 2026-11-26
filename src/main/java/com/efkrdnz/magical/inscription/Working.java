package com.efkrdnz.magical.inscription;

import com.efkrdnz.magical.inscription.core.Charge;
import com.efkrdnz.magical.inscription.core.Engine;
import com.efkrdnz.magical.inscription.core.Part;
import com.efkrdnz.magical.inscription.core.Run;
import com.efkrdnz.magical.inscription.core.SlotLevels;
import com.efkrdnz.magical.inscription.core.StepEvent;
import com.efkrdnz.magical.network.InscriptionLivePayload;
import com.efkrdnz.magical.network.InscriptionLivePayload.Happened;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** One inscribed item at work, wherever it is. What is in it is on its stack; this is only the current in it. */
public final class Working {
    final UUID id;
    final Set<Integer> scorched;
    final Run run;
    private long told = -1L;

    private Working(Inscription inscription, Charge charge) {
        this.id = inscription.id();
        this.scorched = charge.scorched();
        this.run = new Run(inscription.circuit(charge.scorched()));
    }

    /** What is cut into this stack begins to run. */
    static Working begin(ItemStack stack) {
        Charge charge = ChargeCodec.of(stack);
        Working working = new Working(Inscription.of(stack), charge);
        ChargeCodec.set(stack, charge.settled(working.run.circuit()));
        return working;
    }

    /** Whether this is still what is cut into it. */
    boolean still(ItemStack stack) {
        Inscription inscription = Inscription.of(stack);
        return inscription != null && inscription.id().equals(id) && ChargeCodec.of(stack).scorched().equals(scorched);
    }

    /** @return whether a caster of it fired and nothing is left in it to fire another */
    boolean step(ItemStack stack, int triggers, Site site) {
        Run.Outcome outcome = run.step(ChargeCodec.of(stack), triggers, part -> InscriptionCast.mute(site, part));
        ChargeCodec.set(stack, outcome.charge());
        long lit = run.state().litNets();
        if (outcome.changed() || told != lit) {
            told = lit;
            site.send(payload(site, false, happened(outcome.events())));
        }
        int light = Inscription.of(stack).drawing().light();
        boolean fired = false;
        for (StepEvent event : outcome.events()) {
            fired |= act(stack, site, event, light);
        }
        return fired && isSpent(ChargeCodec.of(stack));
    }

    private boolean isSpent(Charge charge) {
        for (Part part : run.circuit().parts()) {
            if (part.holdsSlots() && charge.full(part) > 0) {
                return false;
            }
        }
        return true;
    }

    /** Whether it was a caster of a slot. A slot that arrives has been spent, so it is always cast. */
    private boolean act(ItemStack stack, Site site, StepEvent event, int light) {
        Vec3 at = site.end();
        switch (event.type()) {
            case LEFT -> InscriptionFx.left(site.level(), at, event.level());
            case FIZZLE -> InscriptionFx.fizzle(site.level(), at);
            case VENT -> InscriptionFx.vent(site.level(), at);
            case BURST -> InscriptionBurst.at(site, at, event.level());
            case CAST -> {
                return cast(stack, site, event, light, at);
            }
        }
        return false;
    }

    private boolean cast(ItemStack stack, Site site, StepEvent event, int light, Vec3 at) {
        if (event.level() == 0) {
            int wait = Cantrips.take(site.owner());
            if (wait > 0) {
                run.rest(event.part(), steps(wait));
                return false;
            }
        }
        InscriptionCast.Cast cast = InscriptionCast.fire(site, run.circuit().parts().get(event.part()), event.turns());
        run.rest(event.part(), steps(cast.rest()));
        if (!cast.done()) {
            giveBack(stack, event);
            return false;
        }
        InscriptionFx.cast(site.level(), at, event.level(), light);
        InscriptionFx.ring(site, run.circuit().parts().get(event.part()).spell(), event.level(), light);
        return event.level() > 0;
    }

    /** A cast that came to nothing costs nothing. */
    private void giveBack(ItemStack stack, StepEvent event) {
        if (event.battery() >= 0) {
            Part battery = run.circuit().parts().get(event.battery());
            ChargeCodec.set(stack, ChargeCodec.of(stack).poured(battery, SlotLevels.mana(battery.value())));
        }
    }

    private static int steps(int ticks) {
        return (ticks + Engine.TICKS_A_STEP - 1) / Engine.TICKS_A_STEP;
    }

    // ---------------------------------------------------------------- telling

    private List<Happened> happened(List<StepEvent> events) {
        List<Happened> happened = new ArrayList<>();
        for (StepEvent event : events) {
            int cell = run.circuit().parts().get(event.part()).first();
            boolean left = event.type() == StepEvent.Type.LEFT;
            happened.add(new Happened(event.type(), cell, event.level(), left ? event.way().cells() : List.of(),
                    left ? event.way().leaves() : List.of()));
        }
        return happened;
    }

    private InscriptionLivePayload payload(Site site, boolean over, List<Happened> events) {
        return new InscriptionLivePayload(site.where(), id, over, over ? 0L : run.state().litNets(), events);
    }

    /** What is alight in it, for somebody who was not there when it was lit. */
    InscriptionLivePayload now(Site site) {
        return payload(site, false, List.of());
    }

    boolean alight() {
        return run.state().litNets() != 0L;
    }

    /** It runs somewhere else now, or nowhere: whoever was told of it here is told that. */
    void over(Site site) {
        if (told >= 0L) {
            told = -1L;
            site.send(payload(site, true, List.of()));
        }
    }
}
