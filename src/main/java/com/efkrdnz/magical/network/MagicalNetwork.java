package com.efkrdnz.magical.network;

import com.efkrdnz.magical.arcane.ArcanePlayerData;
import com.efkrdnz.magical.forge.BlacksmithForgeService;
import com.efkrdnz.magical.magic.BloodShapeService;
import com.efkrdnz.magical.magic.ForgeComboService;
import com.efkrdnz.magical.magic.MagicBarrageService;
import com.efkrdnz.magical.magic.MagicCounterService;
import com.efkrdnz.magical.magic.MagicCastingService;
import com.efkrdnz.magical.magic.MagicCodexService;
import com.efkrdnz.magical.magic.MagicFusionService;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.SpaceAuthorityService;
import com.efkrdnz.magical.magic.SpaceWalkerService;
import com.efkrdnz.magical.registry.MagicalAttachments;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class MagicalNetwork {
    private MagicalNetwork() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("42")
                .playToClient(InscriptionExamplesPayload.TYPE, InscriptionExamplesPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenInscriptionTablePayload.TYPE, OpenInscriptionTablePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(EngraveResultPayload.TYPE, EngraveResultPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(InscriptionLivePayload.TYPE, InscriptionLivePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(InscriptionActPayload.TYPE, InscriptionActPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.inscription.InscriptionService.act(player, payload);
                            }
                        }))
                .playToServer(PourPayload.TYPE, PourPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.inscription.InscriptionService.pour(player, payload);
                            }
                        }))
                .playToServer(EngravePayload.TYPE, EngravePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.inscription.InscriptionService.engrave(player, payload);
                            }
                        }))
                .playToServer(SetSkillPerkPayload.TYPE, SetSkillPerkPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
                                if (state.setSkillPerk(payload.skill(), payload.perk())) state.sync(player);
                            }
                        }))
                .playToClient(OpenEffectSpawnerPayload.TYPE, OpenEffectSpawnerPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(PlaceEffectPayload.TYPE, PlaceEffectPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.item.EffectSpawnerItem.place(player, payload);
                            }
                        }))
                .playToClient(CycloneDebrisPayload.TYPE, CycloneDebrisPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenScorePayload.TYPE, OpenScorePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SongPlayPayload.TYPE, SongPlayPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(SetSoundPayload.TYPE, SetSoundPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.magic.sound.SongService.write(player, payload.data());
                            }
                        }))
                .playToClient(KinesisHandPayload.TYPE, KinesisHandPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(KinesisGesturePayload.TYPE, KinesisGesturePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsHands(player)) {
                                com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.gesture(player,
                                        com.efkrdnz.magical.magic.kinesis.KinesisGesture.byOrdinal(payload.gesture()));
                            }
                        }))
                .playToClient(ReadyHandsPayload.TYPE, ReadyHandsPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(RiftPayload.TYPE, RiftPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SoulSightPayload.TYPE, SoulSightPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(HandAnswerPayload.TYPE, HandAnswerPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(HandStrikePayload.TYPE, HandStrikePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(RendFistPayload.TYPE, RendFistPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SpareHandsPayload.TYPE, SpareHandsPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SpareClawPayload.TYPE, SpareClawPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SpiritPayload.TYPE, SpiritPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(ResoundHandPayload.TYPE, ResoundHandPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(StrandsPayload.TYPE, StrandsPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(StrandShowPayload.TYPE, StrandShowPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(PuppetActPayload.TYPE, PuppetActPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(PuppetWorkPayload.TYPE, PuppetWorkPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(TiesPayload.TYPE, TiesPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SwordhandArmsPayload.TYPE, SwordhandArmsPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SwordhandGuestsPayload.TYPE, SwordhandGuestsPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SwordhandCaughtPayload.TYPE, SwordhandCaughtPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SwordhandCutPayload.TYPE, SwordhandCutPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(ResoundShowPayload.TYPE, ResoundShowPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(VowHandPayload.TYPE, VowHandPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(RendSnapPayload.TYPE, RendSnapPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(FinisherPayload.TYPE, FinisherPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(FinisherEndPayload.TYPE, FinisherEndPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(KinesisStancePayload.TYPE, KinesisStancePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsHands(player)
                                    && com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.empty(player)) {
                                com.efkrdnz.magical.magic.skill.kinesis.ReadyHands.choose(player,
                                        com.efkrdnz.magical.magic.kinesis.HandStance.byOrdinal(payload.stance()));
                            }
                        }))
                .playToServer(KinesisChoosePayload.TYPE, KinesisChoosePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.choose(player,
                                        com.efkrdnz.magical.magic.kinesis.KinesisHold.byOrdinal(payload.hold()));
                            }
                        }))
                .playToServer(SongBeatPayload.TYPE, SongBeatPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                com.efkrdnz.magical.magic.sound.SongService.claim(player,
                                        com.efkrdnz.magical.magic.sound.SongAction.byOrdinal(payload.action()), payload.index());
                            }
                        }))
                .playToClient(UnwakingSnapshotPayload.TYPE, UnwakingSnapshotPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(UnwakingGuardPayload.TYPE, UnwakingGuardPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) com.efkrdnz.magical.boss.unwaking.UnwakingEncounterService.get(player.server).guard(player, payload);
                        }))
                .playToServer(UnwakingReadyPayload.TYPE, UnwakingReadyPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) com.efkrdnz.magical.boss.unwaking.UnwakingEncounterService.get(player.server).readyForDomain(player, payload);
                        }))
                .playToClient(ArcanePlayerDataPayload.TYPE, ArcanePlayerDataPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(PlayerMagicStatePayload.TYPE, PlayerMagicStatePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(FirstPersonEffectPayload.TYPE, FirstPersonEffectPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SpaceRuleAppliedPayload.TYPE, SpaceRuleAppliedPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenSpellCreatorPayload.TYPE, OpenSpellCreatorPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenGrimoirePayload.TYPE, OpenGrimoirePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenCausalBoardPayload.TYPE, OpenCausalBoardPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenPlaybillPayload.TYPE, OpenPlaybillPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(OpenLexiconPayload.TYPE, OpenLexiconPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(IllusionScenePayload.TYPE, IllusionScenePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(IllusionEndPayload.TYPE, IllusionEndPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(BeliefSyncPayload.TYPE, BeliefSyncPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(SetWeavePayload.TYPE, SetWeavePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.magic.causality.CausalityService.applyWeave(player, payload.data());
                            }
                        }))
                .playToServer(SaveReveriePayload.TYPE, SaveReveriePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.magic.mind.MindService.saveReverie(player, payload.slot(), payload.data());
                            }
                        }))
                .playToServer(SetBeltSlotPayload.TYPE, SetBeltSlotPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.magic.mind.MindService.setBeltSlot(player, payload.slot(), payload.key());
                            }
                        }))
                .playToServer(DreamEditPayload.TYPE, DreamEditPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                com.efkrdnz.magical.magic.mind.DreamBuilder.apply(player, payload);
                            }
                        }))
                .playToClient(DreamStatePayload.TYPE, DreamStatePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(AnchorTargetPayload.TYPE, AnchorTargetPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                com.efkrdnz.magical.magic.causality.CausalityService.anchorOn(player, payload.entityId());
                            }
                        }))
                .playToServer(CreateSkillPayload.TYPE, CreateSkillPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                MagicFusionService.create(player, player.getData(MagicalAttachments.MAGIC_STATE), payload.first(), payload.second());
                            }
                        }))
                .playToClient(OpenBloodSacrificePayload.TYPE, OpenBloodSacrificePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(BloodSacrificeSealPayload.TYPE, BloodSacrificeSealPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                com.efkrdnz.magical.magic.blood.BloodSacrificeService.seal(player,
                                        player.getData(MagicalAttachments.MAGIC_STATE), payload.boons(), payload.prices());
                            }
                        }))
                .playToClient(CounterPromptPayload.TYPE, CounterPromptPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(CounterClearPayload.TYPE, CounterClearPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(ChronosEnvironmentPayload.TYPE, ChronosEnvironmentPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(VisualCuePayload.TYPE, VisualCuePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(SwordImpactPayload.TYPE, SwordImpactPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(ForgeImpactPayload.TYPE, ForgeImpactPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(StatusSyncPayload.TYPE, StatusSyncPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(MagicBarrageHoldPayload.TYPE, MagicBarrageHoldPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                MagicBarrageService.handleHold(player, payload.slot(), payload.release(), payload.chargeTicks());
                            }
                        }))
                .playToServer(CastHoldPayload.TYPE, CastHoldPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsHands(player)) {
                                com.efkrdnz.magical.magic.cast.HoldService.setHeld(player, payload.slot(), payload.held());
                            }
                        }))
                .playToClient(ForgeResultPayload.TYPE, ForgeResultPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(ForgeComboSyncPayload.TYPE, ForgeComboSyncPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToClient(CooldownSyncPayload.TYPE, CooldownSyncPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> handleClientPayload(payload)))
                .playToServer(OpenForgePayload.TYPE, OpenForgePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                BlacksmithForgeService.open(player);
                            }
                        }))
                .playToServer(ForgeSubmitPayload.TYPE, ForgeSubmitPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                BlacksmithForgeService.submit(player, payload);
                            }
                        }))
                .playToServer(CastLoadoutSlotPayload.TYPE, CastLoadoutSlotPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (payload.slot() >= 0 && payload.slot() < MagicContent.LOADOUT_SIZE && context.player() instanceof ServerPlayer player) {
                                MagicCastingService.castSlot(player, payload.slot(), payload.sneakDown());
                            }
                        }))
                .playToServer(BloodShapeSubmitPayload.TYPE, BloodShapeSubmitPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                BloodShapeService.submit(player, payload);
                            }
                        }))
                .playToServer(BloodShapeCastPayload.TYPE, BloodShapeCastPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                BloodShapeService.fire(player, payload);
                            }
                        }))
                .playToServer(SelectLoadoutPayload.TYPE, SelectLoadoutPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
                                // selectLoadout enforces the post-cast lock and the index bounds, so a
                                // client that ignores either is simply refused and told nothing changed.
                                if (state.selectLoadout(payload.index())) {
                                    state.sync(player);
                                }
                            }
                        }))
                .playToServer(RenameLoadoutPayload.TYPE, RenameLoadoutPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
                                if (state.renameLoadout(payload.index(), payload.name())) {
                                    state.sync(player);
                                }
                            }
                        }))
                .playToServer(RefillBarrierPayload.TYPE, RefillBarrierPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                MagicCastingService.refillBarrier(player);
                            }
                        }))
                .playToServer(ClassActionPayload.TYPE, ClassActionPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && payload.action() == ClassActionPayload.EVOLVE) {
                                PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
                                state.evolveClass(player, payload.classId());
                                state.sync(player);
                            }
                        }))
                .playToServer(OpenMagicCodexPayload.TYPE, OpenMagicCodexPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player) {
                                MagicCodexService.open(player);
                            }
                        }))
                .playToServer(CounterResponsePayload.TYPE, CounterResponsePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                MagicCounterService.respond(player, payload.threatId());
                            }
                        }))
                .playToServer(SpaceSubspaceHoldPayload.TYPE, SpaceSubspaceHoldPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                SpaceAuthorityService.handleSubspaceHold(player, payload.slot(), payload.release(), payload.chargeTicks(), payload.followOwner());
                            }
                        }))
                .playToServer(SovereignAegisCastPayload.TYPE, SovereignAegisCastPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                MagicCastingService.castSovereignAegisMode(player, payload.slot(), payload.mode());
                            }
                        }))
                .playToServer(BlackFlamesCastPayload.TYPE, BlackFlamesCastPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                MagicCastingService.castBlackFlamesMode(player, payload.slot(), payload.mode());
                            }
                        }))
                .playToServer(SpaceOffenseCastPayload.TYPE, SpaceOffenseCastPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                MagicCastingService.castSpaceOffenseMode(player, payload.slot(), payload.mode());
                            }
                        }))
                .playToServer(SoulVowCastPayload.TYPE, SoulVowCastPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                com.efkrdnz.magical.magic.SoulAuthorityService.castSoulVowMode(player, payload.slot(), payload.mode());
                            }
                        }))
                .playToServer(BlackFlamesSwingPayload.TYPE, BlackFlamesSwingPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                com.efkrdnz.magical.magic.BlackFlamesService.onImbuedSwordSwing(player);
                            }
                        }))
                .playToServer(ForgeStrikePayload.TYPE, ForgeStrikePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                ForgeComboService.onStrike(player, payload);
                            }
                        }))
                .playToServer(ApplyFracturePayload.TYPE, ApplyFracturePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                com.efkrdnz.magical.magic.chaos.ChaosAuthorityService.setFracture(player, payload.ordinals());
                            }
                        }))
                .playToServer(SetStancePayload.TYPE, SetStancePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                // The receiver is the skill, not SwordService: the unlock gate, the
                                // re-check of the ordinal against the rung, the billing and the
                                // write are one decision and they live together.
                                com.efkrdnz.magical.magic.skill.sword.SwordStanceSkill.take(player, payload.ordinal());
                            }
                        }))
                .playToServer(OneBladeStrikePayload.TYPE, OneBladeStrikePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                PlayerMagicState state = player.getData(MagicalAttachments.MAGIC_STATE);
                                // The gate again, on this side of the wire: a wielder who never
                                // unlocked One Blade has no business swinging it, and both halves
                                // below refuse a wielder with no formed Fusion anyway - so a forged
                                // packet reaches two false answers and spends nothing.
                                if (!state.hasUnlocked(MagicContent.ONE_BLADE.id())) {
                                    return;
                                }
                                if (payload.secondary()) {
                                    com.efkrdnz.magical.magic.skill.sword.OneBladeSkill.blast(player, state);
                                } else {
                                    com.efkrdnz.magical.magic.skill.sword.OneBladeSkill.slash(player, state);
                                }
                            }
                        }))
                .playToServer(SetIncantationPayload.TYPE, SetIncantationPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                                com.efkrdnz.magical.magic.incantation.IncantationService.setIncantation(
                                        player, payload.slot(), payload.breath(),
                                        com.efkrdnz.magical.magic.incantation.IncantationService.parseIds(payload.ids()));
                            }
                        }))
                .playToServer(SetStaffSocketsPayload.TYPE, SetStaffSocketsPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                                com.efkrdnz.magical.magic.incantation.StaffService.setSockets(player,
                                        payload.mainHand() ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND,
                                        com.efkrdnz.magical.magic.incantation.IncantationService.parseIds(payload.ids()));
                            }
                        }))
                .playToServer(ExtractVersePayload.TYPE, ExtractVersePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                                com.efkrdnz.magical.magic.incantation.VerseLibraryService.extract(
                                        player, ResourceLocation.tryParse(payload.id()), payload.all());
                            }
                        }))
                .playToServer(ApplySpaceRulePayload.TYPE, ApplySpaceRulePayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                SpaceAuthorityService.applyRule(player, payload.category(), payload.operation(), payload.targetGroup());
                            }
                        }))
                .playToServer(SpaceWalkerActionPayload.TYPE, SpaceWalkerActionPayload.STREAM_CODEC, (payload, context) ->
                        context.enqueueWork(() -> {
                            if (context.player() instanceof ServerPlayer player && com.efkrdnz.magical.tower.site.TowerGuard.allowsMagic(player)) {
                                switch (payload.action()) {
                                    case SpaceWalkerActionPayload.TELEPORT_COORDINATES -> SpaceWalkerService.teleportToCoordinates(player, payload.dimension(), payload.x(), payload.y(), payload.z());
                                    case SpaceWalkerActionPayload.CREATE_PORTAL_COORDINATES -> SpaceWalkerService.createPortalToCoordinates(player, payload.dimension(), payload.x(), payload.y(), payload.z());
                                    case SpaceWalkerActionPayload.SAVE_CURRENT -> SpaceWalkerService.saveWaypoint(player, payload.name(), payload.dimension(), payload.x(), payload.y(), payload.z());
                                    case SpaceWalkerActionPayload.TELEPORT_WAYPOINT -> SpaceWalkerService.teleportToWaypoint(player, payload.index());
                                    case SpaceWalkerActionPayload.CREATE_PORTAL_WAYPOINT -> SpaceWalkerService.createPortalToWaypoint(player, payload.index());
                                    case SpaceWalkerActionPayload.DELETE_WAYPOINT -> SpaceWalkerService.deleteWaypoint(player, payload.index());
                                    default -> {
                                    }
                                }
                            }
                        }));
    }

    private static void handleClientPayload(Object payload) {
        if (!FMLEnvironment.dist.isClient()) {
            return;
        }
        try {
            Class<?> handler = Class.forName("com.efkrdnz.magical.client.ClientPayloadHandlers");
            handler.getMethod("handle", payload.getClass()).invoke(null, payload);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Failed to handle client payload " + payload.getClass().getName(), exception);
        }
    }

    public static void syncArcaneData(ServerPlayer player, ArcanePlayerData data) {
        PacketDistributor.sendToPlayer(player, new ArcanePlayerDataPayload(data.copy()));
    }

    /** Send an already-serialised state. The tag is the caller's snapshot; it is not copied again. */
    public static void syncMagicState(ServerPlayer player, CompoundTag state) {
        PacketDistributor.sendToPlayer(player, new PlayerMagicStatePayload(state));
    }

    public static void sendCooldowns(ServerPlayer player, CooldownSyncPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    public static void playFirstPersonEffect(ServerPlayer player, FirstPersonEffectPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    public static void sendStatusSync(ServerPlayer player, StatusSyncPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Only after the rule is live on the subspace: the client draws a formula for it. */
    public static void sendSpaceRuleApplied(ServerPlayer player, SpaceRuleAppliedPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Opens the creator screen on the client; the class check happens before this is called. */
    public static void sendOpenSpellCreator(ServerPlayer player, OpenSpellCreatorPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Opens the Grimoire screen on the client: a press on the Grimoire skill, or {@code /magical grimoire}. */
    public static void sendOpenCausalBoard(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenCausalBoardPayload());
    }

    /** Opens the Playbill on the client: {@code /magical mind playbill}. */
    public static void sendOpenPlaybill(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenPlaybillPayload());
    }

    /** Opens the Lexicon inventory on the client, which opens only while Daydreaming: {@code /magical mind lexicon open}. */
    public static void sendOpenLexicon(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenLexiconPayload());
    }

    /** The whole board to the server. Re-read and re-validated there before a byte of it lands. */
    public static void sendWeave(net.minecraft.nbt.CompoundTag data) {
        if (data != null) {
            PacketDistributor.sendToServer(new SetWeavePayload(data));
        }
    }

    /** A Daydream draft to the server. Re-read and re-validated there before a byte of it lands. */
    public static void sendSaveReverie(int slot, net.minecraft.nbt.CompoundTag data) {
        PacketDistributor.sendToServer(new SaveReveriePayload(slot, data));
    }

    /** One belt slot set to a lie by name (empty clears). Only learned impressions are accepted there. */
    public static void sendSetBeltSlot(int slot, String key) {
        PacketDistributor.sendToServer(new SetBeltSlotPayload(slot, key == null ? "" : key));
    }

    /** A Daydream edit in the wielder's own dream. Re-checked on the server before anything is built. */
    public static void sendDreamEdit(DreamEditPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendDreamState(ServerPlayer player, DreamStatePayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** The body the anchor hold was released on. Nothing about it is trusted on the far side. */
    public static void sendAnchorTarget(int entityId) {
        PacketDistributor.sendToServer(new AnchorTargetPayload(entityId));
    }

    public static void sendOpenScore(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenScorePayload());
    }

    public static void sendSongPlay(ServerPlayer listener, int owner, long start, net.minecraft.nbt.CompoundTag song) {
        PacketDistributor.sendToPlayer(listener, new SongPlayPayload(owner, start, song));
    }

    public static void sendSongStop(ServerPlayer listener, int owner) {
        PacketDistributor.sendToPlayer(listener, new SongPlayPayload(owner, 0L, new net.minecraft.nbt.CompoundTag()));
    }

    public static void sendSound(net.minecraft.nbt.CompoundTag data) {
        PacketDistributor.sendToServer(new SetSoundPayload(data));
    }

    public static void sendSongBeat(int action, long index) {
        PacketDistributor.sendToServer(new SongBeatPayload(action, index));
    }

    public static void sendOpenGrimoire(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenGrimoirePayload());
    }

    public static void sendCreateSkill(ResourceLocation first, ResourceLocation second) {
        PacketDistributor.sendToServer(new CreateSkillPayload(first, second));
    }

    /** Opens the pact screen. The Vessel was checked at the cast; the blood is taken at the seal. */
    public static void sendOpenBloodSacrifice(ServerPlayer player, int boonTicks, int priceTicks) {
        PacketDistributor.sendToPlayer(player, new OpenBloodSacrificePayload(boonTicks, priceTicks));
    }

    /** The pact the player chose. Every rule in it is checked again on the far side. */
    public static void sendBloodSacrificeSeal(List<ResourceLocation> boons, List<ResourceLocation> prices) {
        PacketDistributor.sendToServer(new BloodSacrificeSealPayload(boons, prices));
    }

    public static void sendCastHold(int slot, boolean held) {
        PacketDistributor.sendToServer(new CastHoldPayload(slot, held));
    }

    /** Transient visual event to every player within range of a point. */
    public static void sendSwordImpact(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 pos, double range, SwordImpactPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, range, payload);
    }

    public static void sendForgeImpact(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 pos, double range, ForgeImpactPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, range, payload);
    }

    public static void sendVisualCue(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 pos, double range, VisualCuePayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, range, payload);
    }

    public static void playFirstPersonImpact(ServerPlayer player, int color, int overlayTicks, float alpha, int shakeTicks, float shakeStrength, int freezeTicks, float fovKick) {
        playFirstPersonEffect(player, FirstPersonEffectPayload.impact(color, overlayTicks, alpha, shakeTicks, shakeStrength, freezeTicks, fovKick));
    }

    public static void sendCounterPrompt(ServerPlayer player, int threatId, ResourceLocation incomingSkillId, ResourceLocation counterSkillId, long deadlineTick, int windowTicks) {
        PacketDistributor.sendToPlayer(player, new CounterPromptPayload(threatId, incomingSkillId, counterSkillId, deadlineTick, windowTicks));
    }

    public static void sendCounterPrompt(ServerPlayer player, int threatId, ResourceLocation incomingSkillId, ResourceLocation counterSkillId, long deadlineTick, int windowTicks, String incomingNameKey) {
        PacketDistributor.sendToPlayer(player, new CounterPromptPayload(threatId, incomingSkillId, counterSkillId, deadlineTick, windowTicks, incomingNameKey));
    }

    public static void sendCounterClear(ServerPlayer player, int threatId) {
        PacketDistributor.sendToPlayer(player, new CounterClearPayload(threatId));
    }

    public static void sendCounterResponse(int threatId) {
        PacketDistributor.sendToServer(new CounterResponsePayload(threatId));
    }

    public static void sendCastRequest(int slot) {
        sendCastRequest(slot, false);
    }

    public static void sendCastRequest(int slot, boolean sneakDown) {
        PacketDistributor.sendToServer(new CastLoadoutSlotPayload(slot, sneakDown));
    }

    public static void sendBloodShapeSubmit(BloodShapeSubmitPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendBloodShapeCast(int slot, int shapeIndex) {
        PacketDistributor.sendToServer(new BloodShapeCastPayload(slot, shapeIndex));
    }

    public static void sendBarrierRefillRequest() {
        PacketDistributor.sendToServer(new RefillBarrierPayload());
    }

    public static void sendSelectLoadout(int index) {
        PacketDistributor.sendToServer(new SelectLoadoutPayload(index));
    }

    public static void sendRenameLoadout(int index, String name) {
        PacketDistributor.sendToServer(new RenameLoadoutPayload(index, name));
    }

    public static void sendOpenCodexRequest() {
        PacketDistributor.sendToServer(new OpenMagicCodexPayload());
    }

    public static void sendSpaceSubspaceHold(int slot, boolean release, int chargeTicks, boolean followOwner) {
        PacketDistributor.sendToServer(new SpaceSubspaceHoldPayload(slot, release, chargeTicks, followOwner));
    }

    public static void sendSovereignAegisCast(int slot, int mode) {
        PacketDistributor.sendToServer(new SovereignAegisCastPayload(slot, mode));
    }

    public static void sendBlackFlamesCast(int slot, int mode) {
        PacketDistributor.sendToServer(new BlackFlamesCastPayload(slot, mode));
    }

    public static void sendSpaceOffenseCast(int slot, int mode) {
        PacketDistributor.sendToServer(new SpaceOffenseCastPayload(slot, mode));
    }

    public static void sendSoulVowCast(int slot, int mode) {
        PacketDistributor.sendToServer(new SoulVowCastPayload(slot, mode));
    }

    public static void sendBlackFlamesSwing() {
        PacketDistributor.sendToServer(new BlackFlamesSwingPayload());
    }

    public static void sendForgeStrike(int kind, boolean whiff, int chargeTicks) {
        PacketDistributor.sendToServer(new ForgeStrikePayload(kind, whiff, chargeTicks));
    }

    public static void sendForgeCombo(ServerPlayer player, ForgeComboSyncPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** The whole Fracture at once: a half-authored sequence should never exist on the server. */
    public static void sendFracture(int[] ordinals) {
        if (ordinals == null || ordinals.length < 5) {
            return;
        }
        PacketDistributor.sendToServer(new ApplyFracturePayload(
                ordinals[0], ordinals[1], ordinals[2], ordinals[3], ordinals[4]));
    }

    /**
     * The stance the picker was left on, sent once as the key comes up.
     *
     * <p>A negative ordinal is dropped here rather than on the wire, and that is what the overlay
     * sends when the hold was opened and closed without settling on anything: a glance is the
     * commonest thing this picker does, it is free by design, and a packet for it would be a
     * packet per glance. The server drops a no-op release too, but it should not have to see it.
     */
    public static void sendSetStance(int ordinal) {
        if (ordinal < 0) {
            return;
        }
        PacketDistributor.sendToServer(new SetStancePayload(ordinal));
    }

    /**
     * One press of the fused blade, while its own key is still held.
     *
     * <p>Sent unconditionally rather than gated on a client-side notion of "carrying": there is no
     * such notion, the fusion lives only on the server, and both halves refuse an absent one for
     * free. The client's whole contribution is which of the two presses it was.
     */
    public static void sendOneBladeStrike(boolean secondary) {
        PacketDistributor.sendToServer(new OneBladeStrikePayload(secondary));
    }

    /** The editor's whole incantation to the server; refused here if it could not fit on the wire. */
    public static void sendIncantation(int slot, int breath, java.util.List<String> ids) {
        if (ids == null || ids.size() > com.efkrdnz.magical.magic.incantation.SetIncantationPayloadCaps.MAX_IDS) {
            return;
        }
        for (String id : ids) {
            if (id == null || id.length() > com.efkrdnz.magical.magic.incantation.SetIncantationPayloadCaps.MAX_ID_LENGTH) {
                return;
            }
        }
        PacketDistributor.sendToServer(new SetIncantationPayload(slot, breath, java.util.List.copyOf(ids)));
    }

    /** The Grimoire's sockets row for the staff in one hand. */
    public static void sendStaffSockets(boolean mainHand, java.util.List<ResourceLocation> ids) {
        if (ids.size() > SetStaffSocketsPayload.MAX_SOCKETS) {
            return;
        }
        PacketDistributor.sendToServer(new SetStaffSocketsPayload(mainHand,
                ids.stream().map(ResourceLocation::toString).toList()));
    }

    /** The Grimoire's ask for one (or every) free copy of a verse back as items. */
    public static void sendExtractVerse(ResourceLocation id, boolean all) {
        String raw = id.toString();
        if (raw.length() > com.efkrdnz.magical.magic.incantation.SetIncantationPayloadCaps.MAX_ID_LENGTH) {
            return;
        }
        PacketDistributor.sendToServer(new ExtractVersePayload(raw, all));
    }

    public static void sendSpaceRule(int category, int operation, int targetGroup) {
        PacketDistributor.sendToServer(new ApplySpaceRulePayload(category, operation, targetGroup));
    }

    public static void sendSpaceWalkerAction(int action, int index, String name, int x, int y, int z) {
        sendSpaceWalkerAction(action, index, name, "", x, y, z);
    }

    public static void sendSpaceWalkerAction(int action, int index, String name, String dimension, int x, int y, int z) {
        PacketDistributor.sendToServer(new SpaceWalkerActionPayload(action, index, name == null ? "" : name, dimension == null ? "" : dimension, x, y, z));
    }

    public static void sendClassEvolveRequest(ResourceLocation classId) {
        PacketDistributor.sendToServer(new ClassActionPayload(classId, ClassActionPayload.EVOLVE));
    }

    public static void sendMagicBarrageHold(int slot, boolean release, int chargeTicks) {
        PacketDistributor.sendToServer(new MagicBarrageHoldPayload(slot, release, chargeTicks));
    }

    public static void sendOpenForgeRequest() {
        PacketDistributor.sendToServer(new OpenForgePayload());
    }

    public static void sendForgeSubmit(ForgeSubmitPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendForgeResult(ServerPlayer player, ForgeResultPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

}
