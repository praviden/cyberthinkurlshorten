package com.example.orchestrator.gates;

import com.example.orchestrator.agents.RoleAgent;

import java.util.List;
import java.util.Map;

public class ExitGate {
    public boolean evaluate(List<RoleAgent> requiredStages, Map<String, String> artifacts) {
        return requiredStages.stream().allMatch(agent -> artifacts.containsKey(agent.stage())
                && !artifacts.get(agent.stage()).isBlank());
    }
}
