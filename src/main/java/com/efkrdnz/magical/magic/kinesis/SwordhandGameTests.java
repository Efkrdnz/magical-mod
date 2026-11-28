package com.efkrdnz.magical.magic.kinesis;

import com.efkrdnz.magical.MagicalMod;
import com.efkrdnz.magical.classes.MagicalClasses;
import com.efkrdnz.magical.entity.steel.HurledWeaponEntity;
import com.efkrdnz.magical.entity.steel.SwordHostEntity;
import com.efkrdnz.magical.magic.MagicContent;
import com.efkrdnz.magical.magic.MagicPassiveContent;
import com.efkrdnz.magical.magic.PlayerMagicState;
import com.efkrdnz.magical.magic.kinesis.steel.Cut;
import com.efkrdnz.magical.magic.kinesis.steel.Swordhand;
import com.efkrdnz.magical.magic.kinesis.steel.WeaponKind;
import com.efkrdnz.magical.magic.skill.kinesis.KinesisHand;
import com.efkrdnz.magical.magic.skill.kinesis.ReadyHands;
import com.efkrdnz.magical.magic.skill.kinesis.steel.Guests;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordWeapons;
import com.efkrdnz.magical.magic.skill.kinesis.steel.SwordhandService;
import com.efkrdnz.magical.magic.sword.SwordService;
import com.efkrdnz.magical.magic.sword.rack.SwordArms;
import com.efkrdnz.magical.magic.sword.stance.SwordStance;
import com.efkrdnz.magical.registry.MagicalAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Swordhand against a real level: swords lent and given back on every way out, what a swing lands, what it cuts out of the air, and what is thrown and shot. */
@GameTestHolder(MagicalMod.MODID)
@PrefixGameTestTemplate(false)
public final class SwordhandGameTests {
    static final String TEMPLATE = "unwaking_empty";

    private SwordhandGameTests() {}

    static ServerPlayer wielder(GameTestHelper helper, String name, Item... rack) {
        ServerPlayer player = KinesisGameTests.caster(helper, name, MagicContent.TELEKINESIS_5);
        SwordService.forget(player.getUUID());
        for (ResourceLocation rung : new ResourceLocation[] {MagicalClasses.SWORD_SUMMONER, MagicalClasses.SWORD_RIDER, MagicalClasses.SWORD_SAINT, MagicalClasses.SWORD_GOD}) {
            state(player).unlockClass(rung);
        }
        state(player).unlockPassive(MagicPassiveContent.WEAPON_GOD.id());
        SwordService.refreshRung(player, state(player));
        for (int socket = 0; socket < 12; socket++) {
            SwordArms.rack(player).setItem(socket, socket < rack.length ? new ItemStack(rack[socket]) : ItemStack.EMPTY);
        }
        SwordService.refreshRack(player, state(player));
        state(player).setMana(state(player).maxMana());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setOnGround(true);
        ReadyHands.forget(player.getUUID());
        ReadyHands.choose(player, HandStance.SWORDHAND);
        helper.assertTrue(ReadyHands.out(player), "choosing the stance did not call the hands");
        return player;
    }

    static PlayerMagicState state(ServerPlayer player) {
        return player.getData(MagicalAttachments.MAGIC_STATE);
    }

    static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = KinesisGameTests.husk(helper, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0D);
        husk.setHealth(400.0F);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        return husk;
    }

    static void press(ServerPlayer player, KinesisGesture gesture) {
        KinesisHand.gesture(player, gesture);
    }

    static void tap(ServerPlayer player) {
        press(player, KinesisGesture.RIGHT);
        press(player, KinesisGesture.RIGHT_UP);
    }

    static ItemStack right(ServerPlayer player) {
        return SwordhandService.arm(player, HandPair.RIGHT);
    }

    static ItemStack left(ServerPlayer player) {
        return SwordhandService.arm(player, HandPair.LEFT);
    }

    static int present(ServerPlayer player) {
        return Integer.bitCount(SwordService.presentMask(player, state(player)));
    }

    static void done(GameTestHelper helper, ServerPlayer player) {
        KinesisGameTests.release(player);
        ReadyHands.forget(player.getUUID());
        SwordService.sheathe(player, state(player));
        SwordService.forget(player.getUUID());
        helper.getLevel().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(60.0D), husk -> KinesisGameTests.isOurs(helper, husk)).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(HurledWeaponEntity.class, player.getBoundingBox().inflate(80.0D)).forEach(Entity::discard);
        KinesisGameTests.done(helper);
    }

    // ---- lent ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_1")
    public static void theStanceCallsTheSwordsAndEachHandTakesOne(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-take-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD);
        helper.assertTrue(state(player).swordArray().drawn(), "the swords were not called");
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(right(player).is(Items.IRON_SWORD) && left(player).is(Items.DIAMOND_SWORD), "the hands hold " + right(player) + " and " + left(player));
            helper.assertTrue(present(player) == 1, present(player) + " swords stand with two lent of three");
            helper.assertTrue(SwordService.spendSwords(player, state(player), 3) == 1, "a lent sword was spent");
            ReadyHands.dismiss(player);
        });
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(right(player).isEmpty() && left(player).isEmpty(), "put away, the hands still hold something");
            helper.assertTrue(present(player) == 2, "two lent of three, one spent: " + present(player) + " came home");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 260, batch = "kinesis_swordhand_2")
    public static void noReturnClockTouchesALentSword(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-clock-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD);
        helper.runAtTickTime(4, () -> {
            SwordService.spendSwords(player, state(player), 1);
            helper.assertTrue(present(player) == 0, present(player) + " swords stand");
        });
        helper.onEachTick(() -> {
            if (helper.getTick() > 4 && helper.getTick() < 200 && helper.getTick() % 10 == 0) {
                SwordService.slowTick(player, state(player));
                helper.assertTrue(SwordService.presentMask(player, state(player)) == 0 || SwordService.presentMask(player, state(player)) == 0b100,
                        "a clock brought home " + Integer.toBinaryString(SwordService.presentMask(player, state(player))));
            }
        });
        helper.runAtTickTime(200, () -> {
            helper.assertTrue(present(player) == 1, "the sword that was away is not home: " + present(player));
            helper.assertTrue(right(player).is(Items.IRON_SWORD) && left(player).is(Items.DIAMOND_SWORD), "the hands lost theirs");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_3")
    public static void everyOtherWayOutGivesThemBack(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-out-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD);
        helper.runAtTickTime(4, () -> ReadyHands.choose(player, HandStance.BRAWL));
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(present(player) == 3 && right(player).isEmpty(), "another stance kept them: " + present(player));
            ReadyHands.choose(player, HandStance.SWORDHAND);
        });
        helper.runAtTickTime(9, () -> {
            helper.assertTrue(present(player) == 1, "taken again: " + present(player));
            SwordStance other = state(player).swordArray().stance() == SwordStance.GUARD ? SwordStance.CROWN : SwordStance.GUARD;
            state(player).swordArray().setStance(other);
            SwordService.noteStance(player, other);
        });
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(present(player) == 1 && !right(player).isEmpty(), "a change of sword stance: " + present(player));
            SwordService.sheathe(player, state(player));
        });
        helper.runAtTickTime(15, () -> {
            helper.assertTrue(right(player).isEmpty() && left(player).isEmpty(), "sheathed, the hands still hold something");
            SwordService.draw(player, state(player));
        });
        helper.runAtTickTime(18, () -> {
            helper.assertTrue(present(player) == 1 && right(player).is(Items.IRON_SWORD), "drawn again: " + present(player));
            SwordArms.rack(player).setItem(0, ItemStack.EMPTY);
            SwordService.refreshRack(player, state(player));
        });
        helper.runAtTickTime(21, () -> {
            helper.assertTrue(right(player).is(Items.DIAMOND_SWORD) && left(player).is(Items.GOLDEN_SWORD), "out of the rack: " + right(player) + " and " + left(player));
            ReadyHands.spend(player, HandPair.RIGHT, 40, true);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(right(player).isEmpty() && left(player).is(Items.GOLDEN_SWORD) && present(player) == 1, "a broken hand kept its sword");
            done(helper, player);
        });
    }

    // ---- the swing ----

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_4")
    public static void aSwingLandsTheWeaponsHitAsManyTimesAsTheRungSays(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-swing-test", Items.IRON_SWORD);
        Husk husk = husk(helper, new BlockPos(2, 1, 7));
        int[] mana = new int[1];
        helper.runAtTickTime(14, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            mana[0] = state(player).mana();
            tap(player);
            helper.assertTrue(SwordhandService.hands(player) == HandPair.RIGHT, "the hands at it are " + SwordhandService.hands(player));
        });
        helper.runAtTickTime(17, () -> helper.assertTrue(husk.getHealth() == 400.0F, "it landed before it landed"));
        helper.runAtTickTime(20, () -> {
            double wanted = SwordArms.weaponHit(helper.getLevel(), new ItemStack(Items.IRON_SWORD), player, husk, helper.getLevel().damageSources().playerAttack(player))
                    * Swordhand.swords(4);
            double took = 400.0F - husk.getHealth();
            helper.assertTrue(Math.abs(took - wanted) < 0.1D, "a swing took " + took + ", not " + wanted);
            helper.assertTrue(state(player).mana() == mana[0] - MagicContent.SWORDHAND_CUT.baseManaCost(), "it cost " + (mana[0] - state(player).mana()));
        });
        helper.runAtTickTime(28, () -> {
            helper.assertTrue(SwordhandService.hands(player) == 0, "the hand never came back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_5")
    public static void withNoSwordTheButtonIsAPunch(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-punch-test", Items.IRON_SWORD);
        Husk husk = husk(helper, new BlockPos(2, 1, 4));
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(left(player).isEmpty(), "one sword went into two hands");
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.LEFT);
            press(player, KinesisGesture.LEFT_UP);
        });
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(husk.getHealth() < 400.0F, "the empty hand did nothing");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_6")
    public static void aSwingCutsAShotOutOfTheAir(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-shot-test", Items.IRON_SWORD);
        Husk archer = husk(helper, new BlockPos(2, 1, 18));
        Arrow[] arrow = new Arrow[1];
        helper.runAtTickTime(14, () -> {
            arrow[0] = new Arrow(helper.getLevel(), archer, new ItemStack(Items.ARROW), null);
            arrow[0].setPos(player.getX(), player.getY() + 1.4D, player.getZ() + 8.0D);
            arrow[0].setNoGravity(true);
            arrow[0].setDeltaMovement(0.0D, 0.0D, -1.0D);
            helper.getLevel().addFreshEntity(arrow[0]);
            tap(player);
        });
        helper.runAtTickTime(21, () -> {
            helper.assertTrue(arrow[0].isRemoved(), "the arrow is still there, at " + arrow[0].position().subtract(player.position()));
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "and it hurt");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_7")
    public static void theWheelTakesTheNextWeaponThatIsThere(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-next-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD);
        helper.runAtTickTime(14, () -> {
            press(player, KinesisGesture.FARTHER);
            helper.assertTrue(right(player).is(Items.GOLDEN_SWORD) && left(player).is(Items.IRON_SWORD), "both step: " + right(player) + " and " + left(player));
            helper.assertTrue(present(player) == 1, "two of three are lent, and " + present(player) + " stand");
            done(helper, player);
        });
    }

    // ---- thrown and shot ----

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_swordhand_8")
    public static void aRaisedPoleIsThrownAndComesBack(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-hurl-test", Items.TRIDENT);
        Husk husk = husk(helper, new BlockPos(2, 1, 18));
        // The ground past it does not tick: what is thrown turns back at a wall.
        for (int x = 0; x < 5; x++) {
            for (int y = 1; y < 6; y++) {
                helper.setBlock(new BlockPos(x, y, 22), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
        helper.assertTrue(SwordWeapons.kind(new ItemStack(Items.TRIDENT)) == WeaponKind.POLE, "a trident is no pole");
        helper.runAtTickTime(14, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.RIGHT);
        });
        helper.runAtTickTime(40, () -> press(player, KinesisGesture.RIGHT_UP));
        helper.runAtTickTime(48, () -> helper.assertTrue(!helper.getLevel().getEntitiesOfClass(HurledWeaponEntity.class, player.getBoundingBox().inflate(80.0D)).isEmpty(),
                "nothing was thrown"));
        helper.runAtTickTime(100, () -> {
            double worth = Swordhand.worth(4, Cut.HURL, WeaponKind.POLE);
            double once = SwordArms.weaponHit(helper.getLevel(), new ItemStack(Items.TRIDENT), player, husk, helper.getLevel().damageSources().playerAttack(player)) * worth;
            double took = 400.0F - husk.getHealth();
            helper.assertTrue(Math.abs(took - 2.0D * once) < 0.2D, "out and back it took " + took + ", not twice " + once);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(HurledWeaponEntity.class, player.getBoundingBox().inflate(80.0D)).isEmpty(), "it never came back");
            helper.assertTrue(right(player).is(Items.TRIDENT) && present(player) == 0, "the hand has " + right(player));
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_swordhand_9")
    public static void aBowHeldDownAndLetGoShootsWhatIsFarOff(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-bow-test", Items.BOW, Items.IRON_SWORD);
        Husk husk = husk(helper, new BlockPos(2, 1, 22));
        helper.runAtTickTime(14, () -> {
            KinesisGameTests.look(player, husk.getBoundingBox().getCenter());
            press(player, KinesisGesture.RIGHT);
            helper.assertTrue(SwordhandService.hands(player) == HandPair.BOTH, "a bow is drawn by two hands, not " + SwordhandService.hands(player));
        });
        helper.runAtTickTime(38, () -> press(player, KinesisGesture.RIGHT_UP));
        helper.runAtTickTime(60, () -> {
            double took = 400.0F - husk.getHealth();
            helper.assertTrue(Math.abs(took - Swordhand.arrow(4, 1.0D, 0)) < 0.2D, "a full draw took " + took);
            helper.assertTrue(SwordhandService.hands(player) == 0 && left(player).is(Items.IRON_SWORD), "the hands are not free again");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_b")
    public static void oneSwordIsNeverInBothHands(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-twice-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD, Items.NETHERITE_SWORD);
        helper.runAtTickTime(4, () -> {
            press(player, KinesisGesture.FARTHER);
            SwordArms.rack(player).setItem(3, ItemStack.EMPTY);
            SwordService.refreshRack(player, state(player));
        });
        helper.runAtTickTime(8, () -> {
            ItemStack left = SwordhandService.arm(player, HandPair.LEFT);
            ItemStack right = SwordhandService.arm(player, HandPair.RIGHT);
            helper.assertTrue(!left.isEmpty() && !right.isEmpty(), "a hand was left without a sword: " + left + ", " + right);
            helper.assertTrue(!left.is(right.getItem()), "both hands hold " + left);
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_a")
    public static void theStanceGoesWithTheClass(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-class-test", Items.IRON_SWORD);
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(state(player).hasUnlocked(MagicContent.SWORDHAND_CUT.id()), "both halves brought no Swordhand");
            SwordService.sheathe(player, state(player));
            SwordArms.rack(player).setItem(0, ItemStack.EMPTY);
            SwordService.refreshRack(player, state(player));
            press(player, KinesisGesture.RIGHT);
            press(player, KinesisGesture.RIGHT_UP);
            helper.assertTrue(!state(player).swordArray().drawn(), "an empty rack was drawn");
            done(helper, player);
        });
    }

    // ---- the blade catch ----

    static final Item[] SIX = {Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD, Items.STONE_SWORD, Items.NETHERITE_SWORD, Items.WOODEN_SWORD};

    private static Husk armed(GameTestHelper helper, BlockPos at, Item weapon) {
        Husk husk = husk(helper, at);
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        return husk;
    }

    private static boolean blow(GameTestHelper helper, Husk husk, ServerPlayer player) {
        player.invulnerableTime = 0;
        float health = player.getHealth() + player.getAbsorptionAmount() + state(player).barrier();
        husk.doHurtTarget(helper.getLevel(), player);
        return player.getHealth() + player.getAbsorptionAmount() + state(player).barrier() < health;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120, batch = "kinesis_swordhand_c")
    public static void aBlowIsCaughtAndItsBladeIsAGuest(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-catch-test", Items.IRON_SWORD, Items.DIAMOND_SWORD);
        Husk husk = armed(helper, new BlockPos(4, 1, 6), Items.NETHERITE_AXE);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))));
        helper.runAtTickTime(14, () -> {
            double attack = husk.getAttributeValue(Attributes.ATTACK_DAMAGE);
            helper.assertFalse(blow(helper, husk, player), "the blow landed");
            helper.assertTrue(SwordhandService.hands(player) == HandPair.BOTH, "two palms catch a blade, not " + SwordhandService.hands(player));
            helper.assertTrue(husk.getMainHandItem().is(Items.NETHERITE_AXE), "the weapon was taken out of its hand");
            helper.assertTrue(husk.getAttributeValue(Attributes.ATTACK_DAMAGE) < attack - 5.0D, "its weapon is still worth " + husk.getAttributeValue(Attributes.ATTACK_DAMAGE));
            helper.assertFalse(blow(helper, husk, player), "it struck again out of their palms");
        });
        helper.runAtTickTime(20, () -> helper.assertTrue(husk.getDeltaMovement().horizontalDistanceSqr() < 0.01D, "it was not held"));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(Guests.count(player) == 1, Guests.count(player) + " guests");
            double back = husk.position().subtract(player.position()).horizontalDistance();
            helper.assertTrue(back > 4.5D, "it was thrown back to " + back);
            press(player, KinesisGesture.FARTHER);
            press(player, KinesisGesture.FARTHER);
        });
        helper.runAtTickTime(44, () -> {
            helper.assertTrue(right(player).is(Items.NETHERITE_AXE) || left(player).is(Items.NETHERITE_AXE), "no hand could take it up: " + right(player) + " and " + left(player));
            SwordService.sheathe(player, state(player));
        });
        helper.runAtTickTime(48, () -> {
            helper.assertTrue(Guests.count(player) == 0, "a guest outlived a sheathe");
            helper.assertTrue(player.getInventory().countItem(Items.NETHERITE_AXE) == 0, "a guest became an item");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 80, batch = "kinesis_swordhand_d")
    public static void aBlowFromBehindAndAnotherTooSoonAreNotCaught(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-catch-refusals-test", Items.IRON_SWORD, Items.DIAMOND_SWORD);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))));
        Husk behind = armed(helper, new BlockPos(4, 1, 2), Items.IRON_SWORD);
        Husk before = armed(helper, new BlockPos(4, 1, 6), Items.IRON_SWORD);
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(blow(helper, behind, player), "a blow from behind was caught");
            helper.assertFalse(blow(helper, before, player), "a blow from before was not");
            helper.assertTrue(blow(helper, behind, player), "with both palms on an edge, another was caught");
        });
        helper.runAtTickTime(42, () -> {
            before.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 6))));
            player.setHealth(player.getMaxHealth());
            helper.assertTrue(blow(helper, before, player) , "two in a second were caught by hands whose clock was running: " + state(player).isSkillOnCooldown(MagicContent.SWORDHAND_CATCH.id()));
            done(helper, player);
        });
    }

    // ---- the Host ----

    static void both(ServerPlayer player) {
        press(player, KinesisGesture.RIGHT);
        press(player, KinesisGesture.LEFT);
        press(player, KinesisGesture.RIGHT_UP);
        press(player, KinesisGesture.LEFT_UP);
    }

    private static SwordHostEntity host(GameTestHelper helper, ServerPlayer player) {
        return helper.getLevel().getEntitiesOfClass(SwordHostEntity.class, player.getBoundingBox().inflate(40.0D)).stream()
                .filter(each -> each.ownerId() == player.getId()).findFirst().orElse(null);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "kinesis_swordhand_e")
    public static void theHostGoesToWhatIsLookedAtAndCutsWithItsWielder(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-host-test", SIX);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 2))));
        Husk husk = husk(helper, new BlockPos(4, 1, 18));
        husk.setNoAi(true);
        float[] health = new float[2];
        helper.runAtTickTime(14, () -> both(player));
        helper.runAtTickTime(24, () -> {
            SwordHostEntity host = host(helper, player);
            helper.assertTrue(host != null && host.arms().size() == 4, "the Host is " + (host == null ? "not there" : host.arms().size() + " strong"));
            helper.assertTrue(host.targetId() == husk.getId(), "they went elsewhere");
            helper.assertTrue(present(player) == 0, present(player) + " swords are still in the formation");
            helper.assertTrue(husk.getHealth() == 400.0F, "they struck before they were there");
        });
        helper.runAtTickTime(70, () -> {
            health[0] = husk.getHealth();
            helper.assertTrue(health[0] < 400.0F, "none of them has had its turn");
            tap(player);
        });
        helper.runAtTickTime(80, () -> {
            health[1] = health[0] - husk.getHealth();
            helper.assertTrue(health[1] > 5.0F, "a swing of theirs brought only " + health[1]);
            // Out of reach of the hands themselves, so all of it was the Host's.
            player.setYRot(180.0F);
            both(player);
        });
        helper.runAtTickTime(92, () -> {
            helper.assertTrue(host(helper, player) != null && host(helper, player).isHome(), "they were not called home");
        });
        helper.runAtTickTime(104, () -> both(player));
        helper.runAtTickTime(116, () -> {
            helper.assertTrue(host(helper, player) == null, "they were not sent away");
            helper.assertTrue(present(player) == 4, present(player) + " came back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_swordhand_f")
    public static void roundTheirWielderEachMeetsOneThingAndIsSpent(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-rank-test", SIX);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 6))));
        Husk behind = armed(helper, new BlockPos(4, 1, 4), Items.IRON_SWORD);
        behind.setNoAi(true);
        player.setXRot(-60.0F);
        helper.runAtTickTime(14, () -> both(player));
        helper.runAtTickTime(24, () -> {
            SwordHostEntity host = host(helper, player);
            helper.assertTrue(host != null && host.isHome(), "they are not round their wielder");
            helper.assertFalse(blow(helper, behind, player), "a blow from behind came through four of them");
            helper.assertTrue(SwordService.away(player, state(player)) == 1, SwordService.away(player, state(player)) + " are away");
            Arrow arrow = new Arrow(helper.getLevel(), player.getX(), player.getY() + 1.0D, player.getZ() - 8.0D, new ItemStack(Items.ARROW), null);
            arrow.setDeltaMovement(0.0D, 0.05D, 2.0D);
            helper.getLevel().addFreshEntity(arrow);
        });
        helper.runAtTickTime(36, () -> {
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the arrow came through");
            SwordHostEntity host = host(helper, player);
            int spent = 0;
            for (int i = 0; i < host.arms().size(); i++) {
                spent += host.isSpent(i) ? 1 : 0;
            }
            helper.assertTrue(spent == 2, spent + " of them have met something");
            ReadyHands.dismiss(player);
        });
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(host(helper, player) == null, "the Host outlived the stance");
            helper.assertTrue(present(player) + SwordService.away(player, state(player)) == 6, "swords were lost: " + present(player) + " here, " + SwordService.away(player, state(player)) + " away");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "kinesis_swordhand_g")
    public static void aChangeOfFormationEndsTheHostAndGivesEverySwordBack(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-host-ends-test", SIX);
        helper.runAtTickTime(14, () -> both(player));
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(host(helper, player) != null, "they did not come");
            SwordArms.rack(player).setItem(0, ItemStack.EMPTY);
            SwordService.refreshRack(player, state(player));
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(host(helper, player) == null, "the Host stands on numbers that are nothing now");
            helper.assertTrue(present(player) == 3, present(player) + " of the five stand with two in the hands");
            helper.assertFalse(ItemStack.matches(right(player), left(player)), "one sword is in both hands");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_h")
    public static void twoSwordsAreNoHost(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-host-few-test", Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.GOLDEN_SWORD);
        int[] mana = new int[1];
        helper.runAtTickTime(14, () -> {
            mana[0] = state(player).mana();
            both(player);
        });
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(host(helper, player) == null, "one sword came as a Host");
            helper.assertTrue(state(player).mana() >= mana[0] - 6, "it was billed: " + mana[0] + " to " + state(player).mana());
            helper.assertFalse(state(player).isSkillOnCooldown(MagicContent.SWORDHAND_HOST.id()), "its clock runs");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_i")
    public static void aBladeLetGoOfTooSoonIsItsOwnersAgain(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-let-go-test", Items.IRON_SWORD, Items.DIAMOND_SWORD);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))));
        Husk husk = armed(helper, new BlockPos(4, 1, 6), Items.NETHERITE_AXE);
        double[] attack = new double[1];
        helper.runAtTickTime(14, () -> {
            attack[0] = husk.getAttributeValue(Attributes.ATTACK_DAMAGE);
            helper.assertFalse(blow(helper, husk, player), "the blow landed");
        });
        helper.runAtTickTime(17, () -> ReadyHands.dismiss(player));
        helper.runAtTickTime(22, () -> {
            helper.assertTrue(husk.getAttributeValue(Attributes.ATTACK_DAMAGE) == attack[0], "its weapon is worth " + husk.getAttributeValue(Attributes.ATTACK_DAMAGE) + " and was worth " + attack[0]);
            helper.assertTrue(Guests.count(player) == 0, "it is a guest for all that");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_j")
    public static void anotherWeaponInTheSameSocketEndsTheHost(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-host-swap-test", SIX);
        helper.runAtTickTime(14, () -> both(player));
        helper.runAtTickTime(24, () -> {
            helper.assertTrue(host(helper, player) != null, "they did not come");
            SwordArms.rack(player).setItem(4, new ItemStack(Items.STONE_SWORD));
            SwordService.refreshRack(player, state(player));
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(host(helper, player) == null, "the Host swings what is in nobody's rack");
            helper.assertTrue(present(player) == 4, present(player) + " came back");
            done(helper, player);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 60, batch = "kinesis_swordhand_k")
    public static void aTridentIsStruckDownAndNotCut(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, "swordhand-trident-test", SIX);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 6))));
        player.setXRot(-60.0F);
        ThrownTrident[] thrown = new ThrownTrident[1];
        helper.runAtTickTime(14, () -> both(player));
        helper.runAtTickTime(24, () -> {
            thrown[0] = new ThrownTrident(helper.getLevel(), player.getX(), player.getY() + 1.0D, player.getZ() - 8.0D, new ItemStack(Items.TRIDENT));
            thrown[0].setDeltaMovement(0.0D, 0.05D, 2.0D);
            helper.getLevel().addFreshEntity(thrown[0]);
        });
        helper.runAtTickTime(34, () -> {
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "it came through");
            helper.assertTrue(thrown[0].isAlive(), "somebody's trident is gone");
            thrown[0].discard();
            done(helper, player);
        });
    }
}
