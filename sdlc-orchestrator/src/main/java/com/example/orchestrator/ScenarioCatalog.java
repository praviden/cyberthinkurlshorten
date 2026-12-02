package com.example.orchestrator;

import java.util.List;
import java.util.Map;

public final class ScenarioCatalog {
    public static final List<Scenario> ALL = List.of(
            new Scenario("01-greenfield", "Create a new URL shortener from an approved brief", false, false),
            new Scenario("02-brownfield", "Extend the existing service and recover from a failing test gate", false, true),
            new Scenario("03-ambiguous", "Pause until a product owner clarifies the retention requirement", true, false));

    private static final Map<String, Scenario> BY_ID = ALL.stream().collect(
            java.util.stream.Collectors.toUnmodifiableMap(Scenario::id, scenario -> scenario));

    private ScenarioCatalog() {
    }

    public static Scenario find(String id) {
        Scenario scenario = BY_ID.get(id);
        if (scenario == null) {
            throw new IllegalArgumentException("Unknown scenario: " + id + ". Choose one of "
                    + String.join(", ", BY_ID.keySet()));
        }
        return scenario;
    }
}
