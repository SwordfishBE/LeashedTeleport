package net.leashedteleport.permission;

import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.fabricmc.loader.api.FabricLoader;
import net.leashedteleport.LeashedTeleportMod;
import net.leashedteleport.config.LeashedTeleportConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class PermissionManager {

    public static final String USE_PERMISSION = "leashedteleport.use";
    public static final String CROSS_DIMENSION_TELEPORT_PERMISSION =
            "leashedteleport.crossdimensionteleport";
    public static final String ENDER_PEARL_TELEPORT_PERMISSION =
            "leashedteleport.enderpearlteleport";
    public static final String CHORUS_FRUIT_TELEPORT_PERMISSION =
            "leashedteleport.chorusfruitteleport";

    private static final Identifier USE_NODE = fabricNode(USE_PERMISSION);
    private static final Identifier CROSS_DIMENSION_NODE = fabricNode(CROSS_DIMENSION_TELEPORT_PERMISSION);
    private static final Identifier ENDER_PEARL_NODE = fabricNode(ENDER_PEARL_TELEPORT_PERMISSION);
    private static final Identifier CHORUS_FRUIT_NODE = fabricNode(CHORUS_FRUIT_TELEPORT_PERMISSION);

    private static boolean luckPermsInstalled;
    private static boolean luckPermsActive;

    private PermissionManager() {
    }

    public static void refreshState() {
        luckPermsInstalled = FabricLoader.getInstance().isModLoaded("luckperms");
        luckPermsActive = LeashedTeleportConfig.get().isUseLuckPerms() && luckPermsInstalled;

        if (luckPermsActive) {
            LeashedTeleportMod.LOGGER.debug("[{}] LuckPerms permissions are active.", LeashedTeleportMod.MOD_NAME);
            return;
        }

        if (LeashedTeleportConfig.get().isUseLuckPerms()) {
            LeashedTeleportMod.LOGGER.warn(
                    "[{}] useLuckPerms is enabled, but LuckPerms is not installed. Everyone can use Leashed Teleport.",
                    LeashedTeleportMod.MOD_NAME);
            return;
        }

        LeashedTeleportMod.LOGGER.debug("[{}] LuckPerms integration is disabled in the config.", LeashedTeleportMod.MOD_NAME);
    }

    public static boolean isLuckPermsInstalled() {
        return luckPermsInstalled;
    }

    public static boolean isLuckPermsActive() {
        return luckPermsActive;
    }

    public static boolean canUse(ServerPlayer player) {
        return can(player, USE_NODE);
    }

    public static boolean canCrossDimensionTeleport(ServerPlayer player) {
        return can(player, CROSS_DIMENSION_NODE);
    }

    public static boolean canEnderPearlTeleport(ServerPlayer player) {
        return can(player, ENDER_PEARL_NODE);
    }

    public static boolean canChorusFruitTeleport(ServerPlayer player) {
        return can(player, CHORUS_FRUIT_NODE);
    }

    private static boolean can(ServerPlayer player, Identifier node) {
        return !luckPermsActive || ((PermissionContextOwner) player).checkPermission(node, false);
    }

    private static Identifier fabricNode(String luckPermsNode) {
        // LuckPerms maps the Fabric namespace:path back to the existing dotted node.
        return Identifier.parse(luckPermsNode.replaceFirst("\\.", ":"));
    }
}
