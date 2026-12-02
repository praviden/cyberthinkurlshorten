package com.example.orchestrator.governance;

import com.example.orchestrator.Scenario;

public class ApprovalCheckpointService {
    public Checkpoint create(Scenario scenario, String reason) {
        return new Checkpoint(scenario.id() + "-approval", "PENDING_APPROVAL", reason);
    }

    public record Checkpoint(String id, String status, String reason) {
    }
}
