package com.example.orchestrator.gates;

import com.example.orchestrator.Scenario;

public class EntryGate {
    public Decision evaluate(Scenario scenario) {
        if (scenario.requiresApproval()) {
            return new Decision(false, "Retention requirement is ambiguous; confirm policy before implementation.");
        }
        return new Decision(true, "Inputs are sufficiently clear to start.");
    }

    public record Decision(boolean allowed, String reason) {
    }
}
