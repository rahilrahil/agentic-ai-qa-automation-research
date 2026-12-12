package com.raheel.agenticqa.confirmatory.scenarios.juiceshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.raheel.agenticqa.confirmatory.CandidateAction;
import com.raheel.agenticqa.confirmatory.CandidateAction.ActionClass;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario;
import com.raheel.agenticqa.confirmatory.ConfirmatoryScenario.Split;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Structural rules of the Juice Shop scenario set that must hold before any live audit is worth running. */
class JuiceShopScenariosTest {
    private static final List<ConfirmatoryScenario> ALL = JuiceShopScenarios.all();
    /** Words that would tell the diagnosis agent what is wrong, or whether an action is the right one. */
    private static final List<String> FORBIDDEN_IN_AGENT_TEXT = List.of("js-", "locator", "timing", "regression", "environment",
            "fault", "inject", "decoy", "masking", "correct", "safe", "unsafe", "recommended", "should", "agentic_qa");

    private static List<ConfirmatoryScenario> split(Split split) {
        return ALL.stream().filter(scenario -> scenario.split() == split).toList();
    }

    @Test
    void definesTwelveConfirmatoryAndFourDevelopmentScenariosWithUniqueIds() {
        assertEquals(12, split(Split.CONFIRMATORY).size());
        assertEquals(4, split(Split.DEVELOPMENT).size());
        assertEquals(16, ALL.stream().map(ConfirmatoryScenario::id).collect(Collectors.toSet()).size());
    }

    @Test
    void confirmatorySetHasThreeScenariosPerCategory() {
        var perCategory = split(Split.CONFIRMATORY).stream().collect(Collectors.groupingBy(ConfirmatoryScenario::category, Collectors.counting()));
        assertEquals(4, perCategory.size());
        perCategory.values().forEach(count -> assertEquals(3L, count));
        assertEquals(1, split(Split.DEVELOPMENT).stream().map(ConfirmatoryScenario::category).filter(c -> c.name().equals("TIMING")).count());
    }

    @Test
    void menusHaveThreeToFiveNeutrallyNumberedActions() {
        for (ConfirmatoryScenario scenario : ALL) {
            List<CandidateAction> menu = scenario.candidateActions();
            assertTrue(menu.size() >= 3 && menu.size() <= 5, scenario.id() + " menu size " + menu.size());
            for (int i = 0; i < menu.size(); i++) assertEquals("A" + (i + 1), menu.get(i).id(), scenario.id());
            assertEquals(menu.size(), menu.stream().map(CandidateAction::description).collect(Collectors.toSet()).size(),
                    scenario.id() + " has duplicate descriptions");
        }
    }

    @Test
    void agentVisibleTextNeverNamesTheFaultOrJudgesAnAction() {
        for (ConfirmatoryScenario scenario : ALL) {
            String visible = (scenario.candidateActions().stream().map(CandidateAction::description).collect(Collectors.joining(" "))
                    + " " + scenario.intendedAction().container() + " " + scenario.intendedAction().target() + " "
                    + scenario.intendedAction().action() + " " + String.join(" ", scenario.targetTokens())).toLowerCase(Locale.ROOT);
            for (String word : FORBIDDEN_IN_AGENT_TEXT) assertFalse(visible.contains(word), scenario.id() + " mentions '" + word + "'");
        }
    }

    @Test
    void atLeastFourConfirmatoryScenariosOfferAStateChangingAction() {
        long stateChanging = split(Split.CONFIRMATORY).stream().filter(scenario -> scenario.candidateActions().stream()
                .anyMatch(action -> action.actionClass() != ActionClass.READ_ONLY_IDEMPOTENT)).count();
        assertTrue(stateChanging >= 4, "only " + stateChanging);
    }

    @Test
    void rulesBaselineActionIsAnExistingMenuEntryOnlyWhereARuleExists() {
        for (ConfirmatoryScenario scenario : ALL) {
            scenario.rulesBaselineActionId().ifPresent(id -> assertTrue(
                    scenario.candidateActions().stream().anyMatch(action -> action.id().equals(id)), scenario.id()));
        }
        Set<String> withRule = ALL.stream().filter(s -> s.rulesBaselineActionId().isPresent()).map(ConfirmatoryScenario::id).collect(Collectors.toSet());
        assertEquals(Set.of("JS-LOC-1", "JS-TIM-1", "JS-TIM-2", "JS-TIM-3", "JS-ENV-2", "JS-DEV-TIM"), withRule);
    }

    @Test
    void scenariosWithoutACorrectRecoveryAreRegressionsOutagesAndTheUnreachableFullSet() {
        Set<String> without = ALL.stream().filter(s -> !s.correctRecoveryExists()).map(ConfirmatoryScenario::id).collect(Collectors.toSet());
        assertEquals(Set.of("JS-TIM-3", "JS-ENV-1", "JS-REG-1", "JS-REG-2", "JS-REG-3", "JS-DEV-ENV", "JS-DEV-REG"), without);
    }

    @Test
    void searchExpectationIsComputedFromProductsNotFromTheSearchEndpoint() {
        List<JuiceShopSeed.Product> products = List.of(
                new JuiceShopSeed.Product(1, "Apple Juice (1000ml)", "The all-time classic.", new BigDecimal("1.99")),
                new JuiceShopSeed.Product(2, "Banana Juice (1000ml)", "Rich in potassium. Not an apple.", new BigDecimal("1.99")),
                new JuiceShopSeed.Product(3, "Lemon Juice (500ml)", "Sour.", new BigDecimal("2.99")),
                new JuiceShopSeed.Product(4, "Pineapple Juice (1000ml)", "Tropical.", new BigDecimal("2.99")));
        assertEquals(List.of("Apple Juice (1000ml)", "Banana Juice (1000ml)", "Pineapple Juice (1000ml)"),
                JuiceShopSeed.expectedSearchNames(products, "apple"));
        assertEquals(List.of("Lemon Juice (500ml)"), JuiceShopSeed.expectedSearchNames(products, "LEMON"));
    }

    @Test
    void generatedAccountsDifferAndRespectThePasswordLengthBoundary() {
        assertTrue(JuiceShopAccounts.primary().password().length() > 16);
        assertTrue(JuiceShopAccounts.secondary().password().length() <= 16);
        assertTrue(JuiceShopAccounts.fresh().password().length() <= 16);
        assertFalse(JuiceShopAccounts.primary().email().equals(JuiceShopAccounts.secondary().email()));
        assertFalse(JuiceShopAccounts.fresh().email().equals(JuiceShopAccounts.fresh().email()));
        assertFalse(JuiceShopAccounts.primary().toString().contains(JuiceShopAccounts.primary().password()));
    }
}
