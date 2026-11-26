package com.raheel.agenticqa.faults;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FaultVariantRunnerTest {
    @Test
    void alwaysResetsAfterACompletedSingleCauseRun() {
        AtomicBoolean reset = new AtomicBoolean();
        FaultVariant variant = new FaultVariant("DEV-ORANGE-LOCATOR-01", ApplicationUnderTest.ORANGE_HRM,
                FailureCategory.LOCATOR_DRIFT);

        FaultVariantRunner.FaultRunResult result = new FaultVariantRunner().run(variant, () -> { }, () -> { },
                () -> { }, () -> reset.set(true));

        assertThat(result.oracleCompleted()).isTrue();
        assertThat(reset).isTrue();
    }

    @Test
    void resetsEvenWhenTheScenarioFailsAndRejectsMixedVariants() {
        AtomicBoolean reset = new AtomicBoolean();
        FaultVariant variant = new FaultVariant("DEV-JUICE-TIMING-01", ApplicationUnderTest.JUICE_SHOP,
                FailureCategory.TIMING);

        assertThatThrownBy(() -> new FaultVariantRunner().run(variant, () -> { },
                () -> { throw new IllegalStateException("controlled failure"); }, () -> { },
                () -> reset.set(true))).isInstanceOf(IllegalStateException.class);
        assertThat(reset).isTrue();
        assertThatThrownBy(() -> new FaultVariant("MIXED-01", ApplicationUnderTest.JUICE_SHOP,
                FailureCategory.MIXED_OR_UNCLEAR)).isInstanceOf(IllegalArgumentException.class);
    }
}
