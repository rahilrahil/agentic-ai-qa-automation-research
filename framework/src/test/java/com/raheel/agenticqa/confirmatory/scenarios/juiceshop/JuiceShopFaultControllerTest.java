package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Structure checks only: nothing here starts, stops or rebuilds the application. */
class JuiceShopFaultControllerTest {
    private static final Path FAULTS = Path.of("faults/confirmatory/juice");

    @Test
    void everySourceFaultHasAPatchAndEveryProxyFaultItsRules() {
        JuiceShopFaultCatalog.sourceFaults().keySet()
                .forEach(id -> assertTrue(Files.exists(FAULTS.resolve(id + ".patch")), "missing patch for " + id));
        for (String id : new String[] {"JS-TIM-2", "JS-TIM-3", "JS-ENV-1", "JS-ENV-2", "JS-DEV-TIM", "JS-DEV-ENV"}) {
            assertTrue(Files.exists(FAULTS.resolve(JuiceShopFaultCatalog.proxyFault(id).rulesFile())), "missing rules for " + id);
        }
        assertEquals(JuiceShopFaultCatalog.ProxyKind.SESSION_LOSS, JuiceShopFaultCatalog.proxyFault("JS-ENV-3").kind());
    }

    @Test
    void faultIdsAreSourceOrProxyNeverBoth() {
        JuiceShopFaultCatalog.sourceFaults().keySet()
                .forEach(id -> assertTrue(JuiceShopFaultCatalog.proxyFault(id) == null, id + " is in both catalogs"));
        assertFalse(JuiceShopFaultCatalog.isKnown("PC-LOC-1"));
    }

    @Test
    void propertiesEscapingKeepsBackslashesAndNonAsciiCharacters() {
        assertEquals("a\\\\\"b\\u00e9\\u000a", JuiceShopFaultController.escapeForProperties("a\\\"bé\n"));
    }

    @Test
    void rejectsUnknownFaultsAndOtherApplicationsWithoutTouchingTheEnvironment() {
        JuiceShopFaultController controller = new JuiceShopFaultController(Path.of("").toAbsolutePath());
        assertThrows(IllegalArgumentException.class, () -> controller.activate("PC-LOC-1"));
        assertThrows(IllegalArgumentException.class, () -> controller.baseline(ApplicationUnderTest.SPRING_PET_CLINIC));
    }
}
