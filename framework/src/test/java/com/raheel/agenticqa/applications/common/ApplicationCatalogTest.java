package com.raheel.agenticqa.applications.common;

import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the shared boundary rather than browser behaviour: each approved application must be
 * reached through its own adapter, so shared orchestration never needs application page classes.
 */
class ApplicationCatalogTest {

    @Test
    void resolvesEachApprovedApplicationToItsMatchingAdapter() {
        ApplicationCatalog catalog = new ApplicationCatalog();

        assertThat(catalog.adapter(ApplicationUnderTest.ORANGE_HRM).application())
                .isEqualTo(ApplicationUnderTest.ORANGE_HRM);
        assertThat(catalog.adapter(ApplicationUnderTest.JUICE_SHOP).application())
                .isEqualTo(ApplicationUnderTest.JUICE_SHOP);
    }
}
