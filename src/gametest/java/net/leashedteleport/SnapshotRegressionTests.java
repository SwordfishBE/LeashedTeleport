package net.leashedteleport;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.leashedteleport.config.LeashedTeleportConfig;
import net.leashedteleport.handler.LeashTeleportHandler;
import net.leashedteleport.handler.PendingLeashTeleports;
import net.leashedteleport.permission.PermissionManager;
import net.leashedteleport.safety.TeleportSafetyChecker;
import net.leashedteleport.util.LoadedMobLookup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

public class SnapshotRegressionTests {
    private int assertions;

    @GameTest(structure = "leashedteleport-test:arena", maxTicks = 200)
    public void snapshotTeleportPaths(GameTestHelper h) throws Exception {
        var oldConfig = LeashedTeleportConfig.get();
        var config = new LeashedTeleportConfig();
        var configField = LeashedTeleportConfig.class.getDeclaredField("instance");
        configField.setAccessible(true);
        configField.set(null, config);
        PermissionManager.refreshState();
        var player = h.makeMockServerPlayerInLevel();
        var cow = h.spawn(EntityTypes.COW, new Vec3(5.5, 1, 5.5));
        cow.setNoAi(true);
        cow.setNoGravity(true);
        h.runBeforeTestEnd(() -> {
            PendingLeashTeleports.clear(h.getLevel().getServer());
            LeashTeleportHandler.clearAllPending();
            cow.removeLeash();
            cow.discard();
            h.getLevel().getServer().getPlayerList().remove(player);
            try { configField.set(null, oldConfig); } catch (Exception e) { throw new RuntimeException(e); }
            PermissionManager.refreshState();
        });
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) h.setBlock(x, 0, z, Blocks.STONE);
        Vec3 source = h.absoluteVec(new Vec3(5.5, 1, 5.5));
        Vec3 target = h.absoluteVec(new Vec3(15.5, 1, 5.5));
        player.snapTo(source);
        cow.snapTo(source);
        cow.setLeashedTo(player, true);
        player.teleport(transition(player, target, Set.of()));
        check(h, cow.position().distanceToSqr(target) < 0.01 && cow.getLeashHolder() == player,
                "general player teleport carries the leashed cow");
        player.teleport(transition(player, new Vec3(2, 0, 2), Set.of(Relative.X, Relative.Y, Relative.Z)));
        check(h, cow.position().distanceToSqr(target.add(2, 0, 2)) < 0.01, "relative coordinates resolve correctly");
        check(h, LoadedMobLookup.find(h.getLevel(), cow.getUUID(), cow.position()) == cow, "active entity lookup works");

        for (boolean allowed : new boolean[]{false, true}) {
            config.ender_pearl_teleport = allowed;
            player.setHealth(player.getMaxHealth());
            player.snapTo(source);
            cow.snapTo(source);
            cow.setLeashedTo(player, true);
            var pearl = new ThrownEnderpearl(h.getLevel(), player, new ItemStack(Items.ENDER_PEARL));
            try {
                pearl.snapTo(target);
                pearl.setOldPosAndRot();
                h.getLevel().addFreshEntity(pearl);
                var hit = ThrownEnderpearl.class.getDeclaredMethod("onHit", HitResult.class);
                hit.setAccessible(true);
                hit.invoke(pearl, new BlockHitResult(target, Direction.UP, BlockPos.containing(target).below(), false));
            } finally { pearl.discard(); }
            check(h, player.position().distanceToSqr(target) < 0.01, "pearl preserves player teleport");
            check(h, cow.position().distanceToSqr(allowed ? target : source) < 0.01,
                    "actual pearl impact respects mob-follow setting " + allowed);
        }

        for (boolean allowed : new boolean[]{false, true}) {
            config.chorus_fruit_teleport = allowed;
            player.snapTo(target);
            cow.snapTo(target.add(0, 0, 2));
            cow.setLeashedTo(player, true);
            boolean success = new TeleportRandomlyConsumeEffect(0, true)
                    .apply(h.getLevel(), new ItemStack(Items.CHORUS_FRUIT), player);
            check(h, success, "actual chorus effect completes with mob-follow setting " + allowed);
            check(h, cow.getLeashHolder() == player
                            && cow.position().distanceToSqr(allowed ? target : target.add(0, 0, 2)) < 0.01,
                    "chorus preserves leash and safe landing");
        }

        for (String hazard : new String[]{"icicle", "sulfur_spike", "pointed_dripstone"}) {
            var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("minecraft:" + hazard));
            h.setBlock(15, 0, 5, block);
            Vec3 safe = TeleportSafetyChecker.findSafeLocation(h.getLevel(), cow, target.x, target.y, target.z);
            check(h, safe != null && safe.distanceToSqr(target) > 0.01, "vanilla teleport hazard avoided: " + hazard);
            h.setBlock(15, 0, 5, Blocks.STONE);
        }
        System.out.println("LEASHED SNAPSHOT REGRESSIONS PASSED: " + assertions + " assertions");
        h.succeed();
    }

    private static TeleportTransition transition(ServerPlayer player, Vec3 position, Set<Relative> relative) {
        return new TeleportTransition(player.level(), position, Vec3.ZERO, 0, 0, relative, TeleportTransition.DO_NOTHING);
    }

    private void check(GameTestHelper h, boolean condition, String message) {
        h.assertTrue(condition, message);
        assertions++;
    }
}
