package com.example.orchestrator.engine;

import com.example.orchestrator.agents.RoleAgent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DagScheduler {
    private final List<RoleAgent> orderedAgents;

    public DagScheduler(List<RoleAgent> agents) {
        this.orderedAgents = topologicalOrder(agents);
    }

    public List<RoleAgent> orderedAgents() {
        return orderedAgents;
    }

    private List<RoleAgent> topologicalOrder(List<RoleAgent> agents) {
        Map<String, RoleAgent> byStage = new HashMap<>();
        for (RoleAgent agent : agents) {
            if (byStage.put(agent.stage(), agent) != null) {
                throw new IllegalArgumentException("Duplicate workflow stage: " + agent.stage());
            }
        }
        for (RoleAgent agent : agents) {
            for (String dependency : agent.dependsOn()) {
                if (!byStage.containsKey(dependency)) {
                    throw new IllegalArgumentException("Unknown dependency '" + dependency
                            + "' for stage " + agent.stage());
                }
            }
        }

        List<RoleAgent> ordered = new ArrayList<>();
        Set<String> completed = new HashSet<>();
        while (ordered.size() < agents.size()) {
            int previousSize = ordered.size();
            for (RoleAgent agent : agents) {
                if (!completed.contains(agent.stage()) && completed.containsAll(agent.dependsOn())) {
                    ordered.add(agent);
                    completed.add(agent.stage());
                }
            }
            if (ordered.size() == previousSize) {
                throw new IllegalArgumentException("Workflow stages contain a cycle or unresolved dependency");
            }
        }
        return List.copyOf(ordered);
    }
}
