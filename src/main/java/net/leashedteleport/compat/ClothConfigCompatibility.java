package net.leashedteleport.compat;

import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;

public final class ClothConfigCompatibility {
    private ClothConfigCompatibility() {
    }

    public static boolean isCompatible(Version version) {
        if (version == null) return false;
        try {
            return VersionPredicate.parse(">=26.4-").test(version);
        } catch (VersionParsingException exception) {
            return false;
        }
    }
}
