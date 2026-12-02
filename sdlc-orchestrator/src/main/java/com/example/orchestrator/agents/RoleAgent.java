package com.example.orchestrator.agents;

import java.util.List;

public interface RoleAgent {
    String stage();

    List<String> dependsOn();

    AgentResult execute(AgentContext context, int attempt);
}
