package com.example.orchestrator.agents;

import java.util.List;

public class DocsAgent implements RoleAgent {
    @Override
    public String stage() {
        return "docs";
    }

    @Override
    public List<String> dependsOn() {
        return List.of("test");
    }

    @Override
    public AgentResult execute(AgentContext context, int attempt) {
        return new AgentResult(stage(), "Setup, API usage, architecture, trade-offs, and scenario notes documented.",
                true, true);
    }
}
