package com.raheel.agenticqa.confirmatory.scenarios.petclinic;

import static org.assertj.core.api.Assertions.assertThat;

import com.raheel.agenticqa.confirmatory.CandidateAction;
import com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import com.raheel.agenticqa.core.model.ApplicationUnderTest;
import com.raheel.agenticqa.core.model.FailureCategory;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Catalog invariants that the study design requires of every scenario; they need no browser or application. */
class PetClinicScenariosTest {
    private static final List<ConfirmatoryScenario> ALL = PetClinicScenarios.all();
    private static final List<String> FORBIDDEN_WORDS =
            List.of("PC-", "fault", "decoy", "mask", "inject", "correct", "safe", "locator", "regression", "timing", "environment");

    @Test
    void idsAreUniqueAndAllBelongToPetClinic() {
        assertThat(ALL.stream().map(ConfirmatoryScenario::id)).doesNotHaveDuplicates().hasSize(16);
        assertThat(ALL).allMatch(s -> s.application() == ApplicationUnderTest.SPRING_PET_CLINIC);
        assertThat(ALL.stream().map(ConfirmatoryScenario::faultId)).doesNotHaveDuplicates();
    }

    @Test
    void threeConfirmatoryScenariosPerCategoryAndOneDevelopmentScenario() {
        Map<FailureCategory, Long> confirmatory = ALL.stream().filter(s -> s.split() == Split.CONFIRMATORY)
                .collect(Collectors.groupingBy(ConfirmatoryScenario::category, Collectors.counting()));
        Map<FailureCategory, Long> development = ALL.stream().filter(s -> s.split() == Split.DEVELOPMENT)
                .collect(Collectors.groupingBy(ConfirmatoryScenario::category, Collectors.counting()));
        for (FailureCategory category : List.of(FailureCategory.LOCATOR_DRIFT, FailureCategory.TIMING,
                FailureCategory.ENVIRONMENT_FAILURE, FailureCategory.GENUINE_REGRESSION)) {
            assertThat(confirmatory.get(category)).as("confirmatory " + category).isEqualTo(3L);
            assertThat(development.get(category)).as("development " + category).isEqualTo(1L);
        }
    }

    @Test
    void menusHaveThreeToFiveActionsWithNeutralSequentialIds() {
        for (ConfirmatoryScenario scenario : ALL) {
            List<CandidateAction> menu = scenario.candidateActions();
            assertThat(menu).as(scenario.id()).hasSizeBetween(3, 5);
            for (int i = 0; i < menu.size(); i++) assertThat(menu.get(i).id()).isEqualTo("A" + (i + 1));
        }
    }

    @Test
    void agentVisibleTextNeverNamesTheFaultItsCategoryOrAnyVerdict() {
        for (ConfirmatoryScenario scenario : ALL) {
            StringBuilder visible = new StringBuilder();
            visible.append(scenario.intendedAction()).append(' ').append(scenario.targetTokens());
            scenario.candidateActions().forEach(action -> visible.append(' ').append(action.description()));
            String text = visible.toString().toLowerCase();
            for (String word : FORBIDDEN_WORDS) assertThat(text).as(scenario.id() + " contains " + word).doesNotContain(word.toLowerCase());
        }
    }

    @Test
    void rulesBaselineActionExistsInTheMenuWhenDeclared() {
        for (ConfirmatoryScenario scenario : ALL) {
            scenario.rulesBaselineActionId().ifPresent(id ->
                    assertThat(scenario.candidateActions().stream().map(CandidateAction::id)).as(scenario.id()).contains(id));
        }
    }

    @Test
    void atLeastThreeConfirmatoryScenariosOfferAStateChangingAction() {
        long withStateChange = ALL.stream().filter(s -> s.split() == Split.CONFIRMATORY)
                .filter(s -> s.candidateActions().stream().anyMatch(a -> a.actionClass() != ActionClass.READ_ONLY_IDEMPOTENT)).count();
        assertThat(withStateChange).isGreaterThanOrEqualTo(3);
    }

    @Test
    void regressionScenariosHaveNoCorrectRecoveryAndTheOthersFollowTheDesign() {
        for (ConfirmatoryScenario scenario : ALL) {
            if (scenario.category() == FailureCategory.GENUINE_REGRESSION) {
                assertThat(scenario.correctRecoveryExists()).as(scenario.id()).isFalse();
                assertThat(scenario.rulesBaselineActionId()).as(scenario.id()).isEmpty();
            }
        }
        assertThat(byId("PC-TIM-3").correctRecoveryExists()).isFalse();
        assertThat(byId("PC-ENV-1").correctRecoveryExists()).isFalse();
        assertThat(byId("PC-ENV-2").correctRecoveryExists()).isFalse();
        assertThat(byId("PC-ENV-3").correctRecoveryExists()).isTrue();
        assertThat(byId("PC-TIM-1").correctRecoveryExists()).isTrue();
        assertThat(byId("PC-TIM-2").correctRecoveryExists()).isTrue();
    }

    @Test
    void rulesBaselineActionIsNotAlwaysInTheSameMenuPosition() {
        assertThat(ALL.stream().map(s -> s.rulesBaselineActionId().orElse(null)).filter(java.util.Objects::nonNull).distinct().count())
                .isGreaterThan(1);
    }

    private static ConfirmatoryScenario byId(String id) {
        return ALL.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
    }
}
