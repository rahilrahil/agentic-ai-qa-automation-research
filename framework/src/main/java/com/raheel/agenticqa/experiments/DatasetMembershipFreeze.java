package com.raheel.agenticqa.experiments;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Freezes membership before held-out execution and rejects later reassignment. */
public final class DatasetMembershipFreeze {
    private final Map<String, String> membership;

    private DatasetMembershipFreeze(Map<String, String> membership) {
        this.membership = Map.copyOf(membership);
    }

    public static DatasetMembershipFreeze freeze(Iterable<ScenarioMatrix.ScenarioSlot> slots) {
        Map<String, String> membership = java.util.stream.StreamSupport.stream(slots.spliterator(), false)
                .collect(Collectors.toUnmodifiableMap(ScenarioMatrix.ScenarioSlot::id,
                        slot -> slot.datasetGroup().name()));
        return new DatasetMembershipFreeze(membership);
    }

    public void verify(Iterable<ScenarioMatrix.ScenarioSlot> slots) {
        Map<String, String> current = java.util.stream.StreamSupport.stream(slots.spliterator(), false)
                .collect(Collectors.toMap(ScenarioMatrix.ScenarioSlot::id,
                        slot -> slot.datasetGroup().name()));
        if (!membership.equals(current)) {
            throw new IllegalStateException("Dataset membership changed after freeze");
        }
    }
}
