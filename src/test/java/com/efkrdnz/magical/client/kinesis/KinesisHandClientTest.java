package com.efkrdnz.magical.client.kinesis;

import com.efkrdnz.magical.magic.kinesis.HandBonds;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.efkrdnz.magical.magic.kinesis.GuardRule;
import com.efkrdnz.magical.magic.kinesis.HandPair;
import com.efkrdnz.magical.magic.kinesis.HandStance;
import com.efkrdnz.magical.magic.kinesis.KinesisHold;
import com.efkrdnz.magical.magic.kinesis.Strike;
import com.efkrdnz.magical.magic.kinesis.KinesisLadder;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand.Phase;
import com.efkrdnz.magical.network.HandAnswerPayload;
import com.efkrdnz.magical.network.HandStrikePayload;
import com.efkrdnz.magical.network.KinesisHandPayload;
import com.efkrdnz.magical.network.ReadyHandsPayload;
import io.netty.buffer.Unpooled;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.StairBlock;
import org.junit.jupiter.api.Test;

/** What the screen says about a hand, what the wire carries of one, and the art it is drawn from. */
class KinesisHandClientTest {

    @Test
    void theHintOffersNothingTheRungCannotDo() {
        assertEquals(List.of("left", "right", "wheel"), KinesisHandHint.keys(Phase.HOLD, HandBonds.of(0), 0, KinesisHold.CAST));
        assertEquals(List.of("left", "wheel"), KinesisHandHint.keys(Phase.HOLD, HandBonds.of(0), 0, KinesisHold.WRING));
        assertEquals(List.of("left", "wheel"), KinesisHandHint.keys(Phase.HOLD, HandBonds.of(1), 1, KinesisHold.CRUSH));
        assertEquals(List.of("left", "right", "wheel"), KinesisHandHint.keys(Phase.HOLD, HandBonds.of(2), 2, KinesisHold.CRUSH));
        assertEquals(List.of("stances"), KinesisHandHint.keys(Phase.AIR, HandBonds.of(0), 0, KinesisHold.CAST));
        assertEquals(List.of("repulse", "stances"), KinesisHandHint.keys(Phase.AIR, HandBonds.of(2), 2, KinesisHold.CAST));
        assertEquals(List.of("stillness", "repulse", "ascension", "stances"), KinesisHandHint.keys(Phase.AIR, HandBonds.of(4), 4, KinesisHold.CAST));
    }

    @Test
    void everyHintIsTranslated() throws IOException {
        String lang = new String(resource("/assets/magical/lang/en_us.json"), StandardCharsets.UTF_8);
        for (Phase phase : Phase.values()) {
            for (int rung = 0; rung < KinesisLadder.RUNGS; rung++) {
                for (KinesisHold hold : KinesisHold.values()) {
                    for (String key : KinesisHandHint.keys(phase, HandBonds.of(rung), rung, hold)) {
                        assertTrue(lang.contains("\"hud.magical.kinesis." + key + "\""), key + " is not translated");
                    }
                }
            }
        }
        for (KinesisHold hold : KinesisHold.values()) {
            assertTrue(lang.contains("\"hud.magical.kinesis.hold." + hold.key() + "\""), hold + " has no name");
            for (boolean right : new boolean[] {false, true}) {
                assertTrue(lang.contains("\"skill.magical." + hold.power(right) + ".desc\""), hold.power(right) + " is not described");
            }
        }
    }

    @Test
    void everyHoldHasAnIconOfItsOwnAndAPoseOfItsOwn() throws IOException {
        Set<Integer> icons = new HashSet<>();
        Set<HandPose> poses = new HashSet<>();
        for (KinesisHold hold : KinesisHold.values()) {
            BufferedImage icon = ImageIO.read(new java.io.ByteArrayInputStream(
                    resource("/assets/magical/textures/gui/sprites/kinesis/hold_" + hold.key() + ".png")));
            assertEquals(16, icon.getWidth());
            assertEquals(16, icon.getHeight());
            assertTrue(icons.add(Arrays.hashCode(icon.getRGB(0, 0, 16, 16, null, 0, 16))), hold + " wears another Hold's icon");
            assertTrue(poses.add(HandPose.of(hold)), hold + " is held like another Hold");
            for (Phase phase : Phase.values()) {
                for (float t = 0.0F; t < 60.0F; t += 0.5F) {
                    HandPose pose = HandPose.of(hold, phase, t);
                    assertTrue(pose.curl() >= 0.0F && pose.curl() <= 1.0F, phase + " curls " + pose.curl());
                    assertTrue(pose.gap() > 0.2F, phase + " puts the palm inside what it holds");
                }
            }
        }
    }

    @Test
    void aHandSurvivesTheWire() {
        KinesisHandPayload sent = new KinesisHandPayload(7, Phase.CLAP.ordinal(), 3, 2, 11, HandPair.BOTH, List.of(4, 9000, 12), 2.5F, new Vec3(1.5D, -60.0D, 8.25D));
        assertEquals(sent, roundTrip(sent));
        KinesisHandPayload empty = new KinesisHandPayload(7, Phase.AIR.ordinal(), 4, 0, 0, HandPair.LEFT, List.of(), 0.0F, Vec3.ZERO);
        assertEquals(empty, roundTrip(empty));
    }

    @Test
    void theReadyHandsSurviveTheWire() {
        ReadyHandsPayload sent = new ReadyHandsPayload(9, true, HandStance.REND.ordinal(),
                com.efkrdnz.magical.magic.kinesis.StanceMode.GATE.ordinal(), new HandPair.Hand(123456789012L, true),
                HandPair.Hand.WHOLE, 4321, -1);
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        ReadyHandsPayload.STREAM_CODEC.encode(buf, sent);
        assertEquals(sent, ReadyHandsPayload.STREAM_CODEC.decode(buf));
        HandAnswerPayload answer = new HandAnswerPayload(9, HandPair.BOTH, GuardRule.Answer.BRACE.ordinal(), new Vec3(1.0D, 2.0D, 3.0D));
        HandAnswerPayload.STREAM_CODEC.encode(buf, answer);
        assertEquals(answer, HandAnswerPayload.STREAM_CODEC.decode(buf));
        HandStrikePayload strike = new HandStrikePayload(9, HandPair.BOTH, Strike.CRASH.ordinal(), 4, 1.5F, 16);
        HandStrikePayload.STREAM_CODEC.encode(buf, strike);
        assertEquals(strike, HandStrikePayload.STREAM_CODEC.decode(buf));
        assertFalse(buf.isReadable(), "bytes were left on the wire");
    }

    @Test
    void everyStanceHasAnIconAndItsWordsAndEveryHandAPip() throws IOException {
        String lang = new String(resource("/assets/magical/lang/en_us.json"), StandardCharsets.UTF_8);
        Set<Integer> icons = new HashSet<>();
        for (HandStance stance : HandStance.values()) {
            BufferedImage icon = ImageIO.read(new java.io.ByteArrayInputStream(
                    resource("/assets/magical/textures/gui/sprites/kinesis/stance_" + stance.key() + ".png")));
            assertEquals(16, icon.getWidth());
            assertTrue(icons.add(Arrays.hashCode(icon.getRGB(0, 0, 16, 16, null, 0, 16))), stance + " wears another stance's icon");
            for (String end : List.of("", ".1", ".2")) {
                assertTrue(lang.contains("\"hud.magical.kinesis.stance." + stance.key() + end + "\""), stance + " lacks " + end);
            }
        }
        for (String side : List.of("left", "right")) {
            BufferedImage pip = ImageIO.read(new java.io.ByteArrayInputStream(
                    resource("/assets/magical/textures/gui/sprites/kinesis/hand_" + side + ".png")));
            assertEquals(HandPips.SIZE, pip.getWidth());
            assertEquals(HandPips.SIZE, pip.getHeight());
        }
        Set<Integer> colors = new HashSet<>();
        for (HandPair.State state : HandPair.State.values()) {
            assertTrue(colors.add(HandPips.color(state)), state + " looks like another state");
        }
        assertEquals(1, HandPips.seconds(1));
        assertEquals(20, HandPips.seconds(400));
        assertEquals(0, HandPips.seconds(-5));
    }

    private static KinesisHandPayload roundTrip(KinesisHandPayload payload) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY, ConnectionType.NEOFORGE);
        KinesisHandPayload.STREAM_CODEC.encode(buf, payload);
        KinesisHandPayload read = KinesisHandPayload.STREAM_CODEC.decode(buf);
        assertFalse(buf.isReadable(), "bytes were left on the wire");
        return read;
    }

    @Test
    void theHandIsDrawnOnTheSheetTheModelReads() throws IOException {
        BufferedImage sheet = ImageIO.read(new java.io.ByteArrayInputStream(resource("/assets/magical/textures/entity/kinesis/hand.png")));
        assertEquals(64, sheet.getWidth());
        assertEquals(64, sheet.getHeight());
        // One texel inside each box the model unwraps: the palm, the wrist, a finger and its tip.
        for (int[] at : new int[][] {{6, 6}, {5, 17}, {27, 4}, {37, 4}}) {
            assertTrue((sheet.getRGB(at[0], at[1]) >>> 24) > 20, "nothing is drawn at " + at[0] + "," + at[1]);
        }
    }

    private static byte[] resource(String path) throws IOException {
        try (InputStream in = KinesisHandClientTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return in.readAllBytes();
        }
    }

    @Test
    void aHandAtTheLensIsThinAndOneAtArmsLengthIsWhole() {
        assertEquals(1.0F, GhostHandRenderer.nearFade(6.0D, 4.0F), 1.0E-4F);
        assertTrue(GhostHandRenderer.nearFade(2.0D, 4.0F) < 0.2F);
        assertTrue(GhostHandRenderer.nearFade(0.0D, 4.0F) > 0.0F);
        assertEquals(1.0F, GhostHandRenderer.nearFade(1.7D, 0.42F), 1.0E-4F);
    }

    @Test
    void aBlowIsThrownAtTheGroundAndNotAtWhatARightClickUses() {
        for (Class<?> ground : new Class<?>[] {GrassBlock.class, StairBlock.class}) {
            assertFalse(BrawlInput.answersUse(ground), ground + " is taken for something to use");
        }
        for (Class<?> used : new Class<?>[] {DoorBlock.class, NoteBlock.class, CakeBlock.class}) {
            assertTrue(BrawlInput.answersUse(used), used + " cannot be used by a brawler");
        }
    }
}