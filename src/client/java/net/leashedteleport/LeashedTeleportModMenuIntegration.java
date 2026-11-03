package net.leashedteleport;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;
import net.leashedteleport.compat.ClothConfigCompatibility;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.network.chat.Component;

public final class LeashedTeleportModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("cloth-config")) {
            return notice("Install Cloth Config for Minecraft 26.4 to edit the configuration here. You can also edit config/leashedteleport.json and use /leashedteleport reload.");
        }
        var cloth = FabricLoader.getInstance().getModContainer("cloth-config");
        if (cloth.isEmpty() || !ClothConfigCompatibility.isCompatible(cloth.get().getMetadata().getVersion())) {
            return notice("The configuration menu requires Cloth Config for Minecraft 26.4. The installed version cannot render this screen safely. Until you update it, edit config/leashedteleport.json and use /leashedteleport reload.");
        }

        return LeashedTeleportClothConfigScreen::create;
    }

    private static ConfigScreenFactory<?> notice(String message) {
        return parent -> new AlertScreen(() -> Minecraft.getInstance().setScreenAndShow(parent),
                Component.literal("Leashed Teleport"), Component.literal(message));
    }
}
