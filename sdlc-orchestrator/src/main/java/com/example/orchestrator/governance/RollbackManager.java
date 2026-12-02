package com.example.orchestrator.governance;

import com.example.orchestrator.agents.RoleAgent;

import java.util.List;
import java.util.Map;

public class RollbackManager {
    public void rollbackFrom(String stage, List<RoleAgent> orderedAgents, Map<String, String> artifacts) {
        boolean remove = false;
        for (RoleAgent agent : orderedAgents) {
            if (agent.stage().equals(stage)) {
                remove = true;
            }
            if (remove) {
                artifacts.remove(agent.stage());
            }
        }
    }
}
