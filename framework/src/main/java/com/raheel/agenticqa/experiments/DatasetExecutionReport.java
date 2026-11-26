package com.raheel.agenticqa.experiments;

import com.raheel.agenticqa.core.model.ExecutionStatus;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Reports counts without silently replacing incomplete or excluded cases. */
public record DatasetExecutionReport(Map<String, Integer> countsByApplicationCategoryAndSplit,
                                    int incompleteRuns, int excludedCases) {
    public static DatasetExecutionReport summarize(List<ScenarioMatrix.ScenarioSlot> slots,
                                                    List<ScenarioRunRecord> runs,
                                                    List<String> excludedScenarioIds) {
        Map<String, Integer> counts = slots.stream().collect(Collectors.groupingBy(
                slot -> slot.application() + "/" + slot.failureCategory() + "/" + slot.datasetGroup(),
                Collectors.summingInt(slot -> 1)));
        int incomplete = (int) runs.stream().filter(run -> run.status() == ExecutionStatus.INCOMPLETE).count();
        int excluded = excludedScenarioIds == null ? 0 : excludedScenarioIds.size();
        return new DatasetExecutionReport(Map.copyOf(counts), incomplete, excluded);
    }
}
