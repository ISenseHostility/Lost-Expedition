package isensehostility.lost_expedition.gametest;

import isensehostility.lost_expedition.item.RelicItem;
import isensehostility.lost_expedition.mixin.VaultServerDataAccessor;
import isensehostility.lost_expedition.registry.ModContent;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.VaultBlock;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** What the relics do, and what they cost. */
public class RelicGameTests implements FabricGameTest {
    private static final BlockPos CENTER = new BlockPos(3, 1, 3);

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void feltWrapsHideYouFromSculk(GameTestHelper helper) {
        ServerPlayer player = DigGameTests.player(helper);
        helper.setBlock(CENTER, Blocks.SCULK_SENSOR);
        DigGameTests.use(player, new ItemStack(ModContent.feltWraps));
        helper.assertTrue(RelicItem.charges(player.getMainHandItem()) == 2, "Using a relic should cost a charge");
        helper.runAfterDelay(5, () -> step(helper, player));
        helper.runAfterDelay(20, () -> {
            helper.assertBlockProperty(CENTER, SculkSensorBlock.PHASE, SculkSensorPhase.INACTIVE);
            player.removeAllEffects();
            step(helper, player);
        });
        // The same step without the wraps does set it off, so the sensor was listening.
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(CENTER, SculkSensorBlock.PHASE, SculkSensorPhase.ACTIVE);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void feltWrapsLetYouWalkOnSculk(GameTestHelper helper) {
        ServerPlayer player = DigGameTests.player(helper);
        BlockPos shrieker = CENTER.east();
        helper.setBlock(CENTER, Blocks.SCULK_SENSOR);
        helper.setBlock(shrieker, Blocks.SCULK_SHRIEKER);
        DigGameTests.use(player, new ItemStack(ModContent.feltWraps));
        helper.runAfterDelay(5, () -> {
            tread(helper, player, CENTER);
            tread(helper, player, shrieker);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertBlockProperty(CENTER, SculkSensorBlock.PHASE, SculkSensorPhase.INACTIVE);
            helper.assertBlockProperty(shrieker, SculkShriekerBlock.SHRIEKING, false);
            player.removeAllEffects();
            tread(helper, player, shrieker);
            helper.assertBlockProperty(shrieker, SculkShriekerBlock.SHRIEKING, true);
            tread(helper, player, CENTER);
        });
        helper.runAfterDelay(25, () -> {
            helper.assertBlockProperty(CENTER, SculkSensorBlock.PHASE, SculkSensorPhase.ACTIVE);
            helper.succeed();
        });
    }

    private static void tread(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(at);
        state.getBlock().stepOn(helper.getLevel(), at, state, player);
    }

    private static void step(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().gameEvent(GameEvent.STEP, player.position(), GameEvent.Context.of(player));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void signetFoolsIllagersUntilYouHitOne(GameTestHelper helper) {
        ServerPlayer player = DigGameTests.player(helper);
        Mob pillager = mob(helper, "pillager");
        Mob zombie = mob(helper, "zombie");
        pillager.setTarget(player);
        helper.assertTrue(pillager.getTarget() == player, "Pillagers should be after players");
        DigGameTests.use(player, new ItemStack(ModContent.forgedSignet));
        helper.assertTrue(pillager.getTarget() == null, "The pillager should lose interest");
        pillager.setTarget(player);
        helper.assertTrue(pillager.getTarget() == null, "The pillager should stay fooled");
        zombie.setTarget(player);
        helper.assertTrue(zombie.getTarget() == player, "Zombies don't care about rings");

        zombie.setLastHurtByMob(player);
        helper.assertTrue(player.hasEffect(ModContent.holder(ModContent.DISGUISED)), "Hitting a zombie is no reason for suspicion");
        pillager.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
        helper.assertTrue(!player.hasEffect(ModContent.holder(ModContent.DISGUISED)), "Hitting a pillager should give you away");
        pillager.setTarget(player);
        helper.assertTrue(pillager.getTarget() == player, "The pillager should be after you again");
        helper.succeed();
    }

    private static Mob mob(GameTestHelper helper, String name) {
        Mob mob = (Mob) helper.spawn(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(name)), CENTER);
        mob.setNoAi(true);
        return mob;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void pearlCharmKeepsFatigueAway(GameTestHelper helper) {
        ServerPlayer player = DigGameTests.player(helper);
        player.addEffect(new MobEffectInstance(ModContent.miningFatigue(), 6000, 2));
        helper.assertTrue(player.hasEffect(ModContent.miningFatigue()), "Fatigue should work without the charm");
        DigGameTests.use(player, new ItemStack(ModContent.pearlCharm));
        helper.assertTrue(!player.hasEffect(ModContent.miningFatigue()), "The charm should lift the fatigue you have");
        player.addEffect(new MobEffectInstance(ModContent.miningFatigue(), 6000, 2));
        helper.assertTrue(!player.hasEffect(ModContent.miningFatigue()), "The charm should keep new fatigue away");
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(ModContent.miningFatigue(), 6000, 2));
        helper.assertTrue(player.hasEffect(ModContent.miningFatigue()), "Fatigue should work again once the charm wears off");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filedKeyMakesAVaultForgetYou(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = DigGameTests.player(helper);
        for (VaultState state : new VaultState[]{VaultState.INACTIVE, VaultState.ACTIVE}) {
            helper.setBlock(CENTER, Blocks.AIR);
            helper.setBlock(CENTER, Blocks.VAULT.defaultBlockState().setValue(VaultBlock.STATE, state));
            VaultBlockEntity vault = (VaultBlockEntity) level.getBlockEntity(helper.absolutePos(CENTER));
            var rewarded = ((VaultServerDataAccessor) vault.getServerData()).lost_expedition$getRewardedPlayers();

            ItemStack key = new ItemStack(ModContent.filedKey);
            click(helper, player, key);
            helper.assertTrue(RelicItem.charges(key) == 3, "A vault you haven't opened shouldn't cost a charge");
            rewarded.add(player.getUUID());
            click(helper, player, key);
            helper.assertTrue(rewarded.isEmpty(), "The vault should have forgotten the player when it's " + state);
            helper.assertTrue(RelicItem.charges(key) == 2, "It should cost one charge, " + RelicItem.charges(key) + " left");

            if (state == VaultState.ACTIVE) {
                ItemStack trialKey = new ItemStack(Items.TRIAL_KEY);
                rewarded.add(player.getUUID());
                click(helper, player, trialKey);
                helper.assertTrue(trialKey.getCount() == 1, "The vault should refuse a second key");
                click(helper, player, key);
                click(helper, player, trialKey);
                helper.assertTrue(trialKey.isEmpty(), "The vault should take a key again");
            }
        }
        helper.succeed();
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(CENTER);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void reedSandalsDontSetOffTraps(GameTestHelper helper) {
        ServerPlayer player = DigGameTests.player(helper);
        BlockPos plate = CENTER;
        BlockPos wire = CENTER.east(2);
        helper.setBlock(plate, Blocks.STONE_PRESSURE_PLATE);
        helper.setBlock(wire, Blocks.TRIPWIRE);
        DigGameTests.use(player, new ItemStack(ModContent.reedSandals));
        helper.assertTrue(player.hasEffect(ModContent.holder(ModContent.LIGHT_FOOTED)) && RelicItem.charges(player.getMainHandItem()) == 2, "The sandals should work, and cost a charge");
        // Someone heavy on both, with the same effect.
        List<Mob> mobs = List.of(walker(helper, plate), walker(helper, wire));
        mobs.forEach(mob -> mob.addEffect(new MobEffectInstance(ModContent.holder(ModContent.LIGHT_FOOTED), 1000)));
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(plate, BlockStateProperties.POWERED, false);
            helper.assertBlockProperty(wire, BlockStateProperties.POWERED, false);
            mobs.forEach(Mob::removeAllEffects);
        });
        // Once it wears off, whoever is still on there sets it off.
        helper.runAfterDelay(50, () -> {
            helper.assertBlockProperty(plate, BlockStateProperties.POWERED, true);
            helper.assertBlockProperty(wire, BlockStateProperties.POWERED, true);
            helper.succeed();
        });
    }

    /** A pig that stays where it is. */
    @SuppressWarnings("unchecked")
    private static Mob walker(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE);
        return helper.spawnWithNoFreeWill((EntityType<? extends Mob>) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace("pig")), pos);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void relicsRunOutAndRecharge(GameTestHelper helper) {
        ServerPlayer player = DigGameTests.player(helper);
        ItemStack charm = new ItemStack(ModContent.pearlCharm);
        for (int left = 2; left >= 0; left--) {
            DigGameTests.use(player, charm);
            helper.assertTrue(RelicItem.charges(charm) == left, "Expected " + left + " charges, got " + RelicItem.charges(charm));
            DigGameTests.use(player, charm);
            helper.assertTrue(RelicItem.charges(charm) == left, "Using it again while it works shouldn't cost anything");
            player.removeAllEffects();
        }
        DigGameTests.use(player, charm);
        helper.assertTrue(player.getActiveEffects().isEmpty() && RelicItem.charges(charm) == 0, "A spent relic shouldn't work");

        player.getInventory().add(new ItemStack(ModContent.relicScrap, 2));
        DigGameTests.use(player, charm);
        helper.assertTrue(player.hasEffect(ModContent.holder(ModContent.CLEAR_HEADED)) && DigGameTests.count(player, ModContent.relicScrap) == 1, "It should take a scrap from the inventory");

        Slot slot = player.inventoryMenu.getSlot(9);
        ItemStack scraps = new ItemStack(ModContent.relicScrap, 5);
        helper.assertTrue(charm.overrideOtherStackedOnMe(scraps, slot, ClickAction.SECONDARY, player, null), "Right-clicking a scrap onto a relic should work");
        helper.assertTrue(RelicItem.charges(charm) == 1 && scraps.getCount() == 4, "One scrap is one charge");
        charm.overrideOtherStackedOnMe(scraps, slot, ClickAction.PRIMARY, player, null);
        helper.assertTrue(RelicItem.charges(charm) == 3 && scraps.getCount() == 2, "Left-clicking should fill it up");
        helper.assertTrue(!charm.overrideOtherStackedOnMe(scraps, slot, ClickAction.PRIMARY, player, null), "A full relic should swap like any other item");
        helper.succeed();
    }
}
