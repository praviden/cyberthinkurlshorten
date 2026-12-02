package com.example.orchestrator.agents;

import java.util.List;

public class RequirementsAgent implements RoleAgent {
    @Override
    public String stage() {
        return "requirements";
    }

    @Override
    public List<String> dependsOn() {
        return List.of();
    }

    @Override
    public AgentResult execute(AgentContext context, int attempt) {
        return new AgentResult(stage(),
                "Functional scope, API contract, expiry behavior, and privacy expectations captured.",
                true, true);
    }
}
