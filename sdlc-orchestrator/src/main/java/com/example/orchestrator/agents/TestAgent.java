package com.example.orchestrator.agents;

import java.util.List;

public class TestAgent implements RoleAgent {
    @Override
    public String stage() {
        return "test";
    }

    @Override
    public List<String> dependsOn() {
        return List.of("code");
    }

    @Override
    public AgentResult execute(AgentContext context, int attempt) {
        if (context.scenario().brownfield() && attempt == 1) {
            return new AgentResult(stage(), "Regression test exposed a compatibility issue; replan required.",
                    false, true);
        }
        return new AgentResult(stage(), "Unit and integration checks pass for the scenario.", true, true);
    }
}
