package com.example.orchestrator.agents;

import java.util.List;

public class ArchitectureAgent implements RoleAgent {
    @Override
    public String stage() {
        return "architecture";
    }

    @Override
    public List<String> dependsOn() {
        return List.of("requirements");
    }

    @Override
    public AgentResult execute(AgentContext context, int attempt) {
        return new AgentResult(stage(),
                "Spring Boot REST service, relational persistence, short-code cache, and isolated orchestration module.",
                true, true);
    }
}
