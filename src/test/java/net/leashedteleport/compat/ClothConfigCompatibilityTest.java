package net.leashedteleport.compat;

import net.fabricmc.loader.api.Version;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ClothConfigCompatibilityTest {
    @ParameterizedTest
    @CsvSource({
            "26.3.159, false",
            "26.3.999, false",
            "26.4.0-alpha.1, true",
            "26.4.0, true",
            "26.4.159, true",
            "26.5.0, true",
            "unknown, false"
    })
    void checksMinimumClothVersion(String version, boolean expected) throws Exception {
        assertEquals(expected, ClothConfigCompatibility.isCompatible(Version.parse(version)));
    }

    @Test
    void missingVersionIsNotCompatible() {
        assertFalse(ClothConfigCompatibility.isCompatible(null));
    }
}
