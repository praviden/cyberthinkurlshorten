package com.example.orchestrator.agents;

import java.util.List;

public class CodeAgent implements RoleAgent {
    @Override
    public String stage() {
        return "code";
    }

    @Override
    public List<String> dependsOn() {
        return List.of("architecture");
    }

    @Override
    public AgentResult execute(AgentContext context, int attempt) {
        return new AgentResult(stage(),
                "Service changes prepared with input validation, idempotency, rate limiting, and analytics.",
                true, true);
    }
}
