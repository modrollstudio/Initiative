package studio.modroll.initiative.checks;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import studio.modroll.initiative.config.InitiativeConfig;
import studio.modroll.initiative.config.TestConfigs;

class ChecksIntegrationTest {

    @AfterEach
    void forgetChecks() {
        ChecksIntegration.setPresent(false);
    }

    @Test
    void withoutChecksInstalledItIsInactiveWithoutTouchingChecks() {
        InitiativeConfig.overrideChecksForTesting(TestConfigs.checks().build());
        ChecksIntegration.setPresent(false);
        assertFalse(ChecksIntegration.active());
    }

    @Test
    void switchedOffItIsInactiveWithoutTouchingChecks() {
        InitiativeConfig.overrideChecksForTesting(
                TestConfigs.checks().with("enabled", false).build());
        ChecksIntegration.setPresent(true);
        assertFalse(ChecksIntegration.active());
    }

    @Test
    void installedAndOnItIsEnabledWithoutTouchingChecks() {
        InitiativeConfig.overrideChecksForTesting(TestConfigs.checks().build());
        ChecksIntegration.setPresent(true);
        assertTrue(ChecksIntegration.enabled());
    }

    @Test
    void withoutChecksInstalledOrSwitchedOffItIsNotEnabled() {
        InitiativeConfig.overrideChecksForTesting(TestConfigs.checks().build());
        ChecksIntegration.setPresent(false);
        assertFalse(ChecksIntegration.enabled());
        InitiativeConfig.overrideChecksForTesting(
                TestConfigs.checks().with("enabled", false).build());
        ChecksIntegration.setPresent(true);
        assertFalse(ChecksIntegration.enabled());
    }
}
