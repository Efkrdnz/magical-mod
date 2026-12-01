package com.efkrdnz.magical.client;

import com.efkrdnz.magical.client.hud.HudState;
import com.efkrdnz.magical.client.hud.RuleFlash;
import com.efkrdnz.magical.client.screen.creator.SpellCreatorScreen;
import com.efkrdnz.magical.client.screen.sacrifice.BloodSacrificeScreen;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceRuleCategory;
import com.efkrdnz.magical.magic.SpaceRuleOperation;
import com.efkrdnz.magical.magic.SpaceTargetGroup;
import com.efkrdnz.magical.network.ArcanePlayerDataPayload;
import com.efkrdnz.magical.network.ChronosEnvironmentPayload;
import com.efkrdnz.magical.client.hud.ClientCooldowns;
import com.efkrdnz.magical.network.CooldownSyncPayload;
import com.efkrdnz.magical.network.CounterClearPayload;
import com.efkrdnz.magical.network.CounterPromptPayload;
import com.efkrdnz.magical.network.FirstPersonEffectPayload;
import com.efkrdnz.magical.network.OpenBloodSacrificePayload;
import com.efkrdnz.magical.network.OpenSpellCreatorPayload;
import com.efkrdnz.magical.network.ForgeComboSyncPayload;
import com.efkrdnz.magical.network.ForgeResultPayload;
import com.efkrdnz.magical.network.PlayerMagicStatePayload;
import com.efkrdnz.magical.network.SpaceRuleAppliedPayload;
import net.minecraft.client.Minecraft;

public final class ClientPayloadHandlers {
    public static void handle(com.efkrdnz.magical.network.CycloneDebrisPayload payload) {
        com.efkrdnz.magical.client.apex.CycloneClient.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.UnwakingSnapshotPayload payload) {
        ClientUnwakingEncounter.handle(payload);
    }
    private ClientPayloadHandlers() {}

    public static void handle(ArcanePlayerDataPayload payload) {
        ClientArcaneState.set(payload.data());
    }

    public static void handle(PlayerMagicStatePayload payload) {
        ClientMagicState.set(payload.data() == null
                ? new PlayerMagicState()
                : PlayerMagicState.load(payload.data()));
    }

    public static void handle(FirstPersonEffectPayload payload) {
        FirstPersonEffects.apply(payload);
    }

    public static void handle(OpenBloodSacrificePayload payload) {
        BloodSacrificeScreen.open(payload.boonTicks(), payload.priceTicks());
    }

    public static void handle(OpenSpellCreatorPayload payload) {
        SpellCreatorScreen.open(payload.tab(), payload.first().orElse(null), payload.second().orElse(null));
    }

    public static void handle(com.efkrdnz.magical.network.OpenEffectSpawnerPayload payload) {
        com.efkrdnz.magical.client.screen.EffectSpawnerScreen.open(payload);
    }

    public static void handle(com.efkrdnz.magical.network.OpenScorePayload payload) {
        com.efkrdnz.magical.client.screen.sound.ScoreScreen.open();
    }

    public static void handle(com.efkrdnz.magical.network.SoulSightPayload payload) {
        com.efkrdnz.magical.client.soul.ClientSoulSight.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.RiftPayload payload) {
        com.efkrdnz.magical.client.rend.ClientRift.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.ReadyHandsPayload payload) {
        com.efkrdnz.magical.client.kinesis.ClientReadyHands.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.HandAnswerPayload payload) {
        com.efkrdnz.magical.client.kinesis.ClientReadyHands.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.RendSnapPayload payload) {
        com.efkrdnz.magical.client.rend.ClientRend.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.RendFistPayload payload) {
        com.efkrdnz.magical.client.rend.ClientRend.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SpareHandsPayload payload) {
        com.efkrdnz.magical.client.soul.ClientSouls.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SpareClawPayload payload) {
        com.efkrdnz.magical.client.soul.ClientSouls.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SpiritPayload payload) {
        com.efkrdnz.magical.client.soul.ClientSpirits.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.ResoundHandPayload payload) {
        com.efkrdnz.magical.client.resound.ClientResound.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.StrandsPayload payload) {
        com.efkrdnz.magical.client.puppet.ClientPuppets.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.StrandShowPayload payload) {
        com.efkrdnz.magical.client.puppet.ClientPuppets.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.PuppetActPayload payload) {
        com.efkrdnz.magical.client.puppet.ClientPuppets.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.PuppetWorkPayload payload) {
        com.efkrdnz.magical.client.puppet.ClientPuppets.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.TiesPayload payload) {
        com.efkrdnz.magical.client.puppet.ClientPuppets.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SwordhandArmsPayload payload) {
        com.efkrdnz.magical.client.swordhand.ClientSwordhand.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SwordhandGuestsPayload payload) {
        com.efkrdnz.magical.client.swordhand.ClientSwordhand.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SwordhandCaughtPayload payload) {
        com.efkrdnz.magical.client.swordhand.ClientSwordhand.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SwordhandCutPayload payload) {
        com.efkrdnz.magical.client.swordhand.ClientSwordhand.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.ResoundShowPayload payload) {
        com.efkrdnz.magical.client.resound.ClientResound.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.VowHandPayload payload) {
        com.efkrdnz.magical.client.soul.ClientSouls.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.FinisherPayload payload) {
        com.efkrdnz.magical.client.kinesis.finish.ClientFinishers.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.FinisherEndPayload payload) {
        com.efkrdnz.magical.client.kinesis.finish.ClientFinishers.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.HandStrikePayload payload) {
        com.efkrdnz.magical.client.kinesis.ClientReadyHands.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.KinesisHandPayload payload) {
        com.efkrdnz.magical.client.kinesis.ClientKinesisHands.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SongPlayPayload payload) {
        com.efkrdnz.magical.client.sound.ClientSongs.receive(payload);
    }

    public static void handle(com.efkrdnz.magical.network.OpenGrimoirePayload payload) {
        com.efkrdnz.magical.client.screen.grimoire.GrimoireScreen.open();
    }

    public static void handle(com.efkrdnz.magical.network.OpenCausalBoardPayload payload) {
        com.efkrdnz.magical.client.screen.causality.CausalBoardScreen.open();
    }

    public static void handle(com.efkrdnz.magical.network.OpenPlaybillPayload payload) {
        com.efkrdnz.magical.client.screen.mind.PlaybillScreen.open();
    }

    public static void handle(com.efkrdnz.magical.network.OpenLexiconPayload payload) {
        com.efkrdnz.magical.client.screen.mind.LexiconInventoryScreen.open();
    }

    public static void handle(CounterPromptPayload payload) {
        ClientCounterPrompt.receive(payload);
    }

    public static void handle(CounterClearPayload payload) {
        ClientCounterPrompt.clear(payload);
    }

    public static void handle(ChronosEnvironmentPayload payload) {
        ChronosClientEnvironment.handle(payload);
    }

    public static void handle(com.efkrdnz.magical.network.VisualCuePayload payload) {
        com.efkrdnz.magical.client.fx.TransientVisuals.handle(payload);
    }

    public static void handle(com.efkrdnz.magical.network.ForgeImpactPayload payload) {
        com.efkrdnz.magical.client.fx.ForgeImpactParticles.spawn(payload);
    }

    public static void handle(com.efkrdnz.magical.network.SwordImpactPayload payload) {
        com.efkrdnz.magical.client.fx.SwordImpactParticles.spawn(payload);
    }

    public static void handle(com.efkrdnz.magical.network.StatusSyncPayload payload) {
        ClientStatusState.handle(payload);
    }

    public static void handle(com.efkrdnz.magical.network.InscriptionExamplesPayload payload) {
        com.efkrdnz.magical.client.inscription.ClientExamples.accept(payload);
    }

    public static void handle(com.efkrdnz.magical.network.OpenInscriptionTablePayload payload) {
        com.efkrdnz.magical.client.screen.inscription.InscriptionTableScreen.open(payload.laid(), payload.costs());
    }

    public static void handle(com.efkrdnz.magical.network.InscriptionLivePayload payload) {
        com.efkrdnz.magical.client.inscription.ClientInscriptions.accept(payload);
    }

    public static void handle(com.efkrdnz.magical.network.EngraveResultPayload payload) {
        com.efkrdnz.magical.client.screen.inscription.InscriptionTableScreen.engraved(payload);
    }

    public static void handle(ForgeResultPayload payload) {
        ClientForgeResults.accept(payload);
    }

    public static void handle(ForgeComboSyncPayload payload) {
        ClientForgeCombo.accept(payload);
    }

    public static void handle(CooldownSyncPayload payload) {
        ClientCooldowns.accept(payload);
    }

    public static void handle(com.efkrdnz.magical.network.IllusionScenePayload payload) {
        com.efkrdnz.magical.client.mind.ClientMind.accept(payload);
    }

    public static void handle(com.efkrdnz.magical.network.IllusionEndPayload payload) {
        com.efkrdnz.magical.client.mind.ClientMind.accept(payload);
    }

    public static void handle(com.efkrdnz.magical.network.BeliefSyncPayload payload) {
        com.efkrdnz.magical.client.mind.ClientMind.accept(payload);
    }

    public static void handle(com.efkrdnz.magical.network.DreamStatePayload payload) {
        com.efkrdnz.magical.client.mind.ClientDream.accept(payload);
    }

    /** A space rule landed on this player's subspace: the formula flashes. Ordinals off the wire are checked, not trusted. */
    public static void handle(SpaceRuleAppliedPayload payload) {
        SpaceRuleCategory[] categories = SpaceRuleCategory.values();
        SpaceRuleOperation[] operations = SpaceRuleOperation.values();
        SpaceTargetGroup[] targets = SpaceTargetGroup.values();
        if (payload.category() < 0 || payload.category() >= categories.length
                || payload.operation() < 0 || payload.operation() >= operations.length
                || payload.targetGroup() < 0 || payload.targetGroup() >= targets.length) {
            return;
        }
        SpaceRuleCategory category = categories[payload.category()];
        SpaceRuleOperation operation = operations[payload.operation()];
        if (operation.category() != category) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        RuleFlash.begin(category, operation, targets[payload.targetGroup()], HudState.nowTicks(), minecraft.font, HudState.options());
    }
}
