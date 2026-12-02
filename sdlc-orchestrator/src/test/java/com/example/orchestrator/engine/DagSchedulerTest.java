package com.example.orchestrator.engine;

import com.example.orchestrator.agents.AgentContext;
import com.example.orchestrator.agents.AgentResult;
import com.example.orchestrator.agents.RoleAgent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DagSchedulerTest {
    @Test
    void ordersStagesByDependencies() {
        RoleAgent downstream = agent("docs", List.of("tests"));
        RoleAgent upstream = agent("tests", List.of());
        assertEquals(List.of("tests", "docs"),
                new DagScheduler(List.of(downstream, upstream)).orderedAgents().stream()
                        .map(RoleAgent::stage).toList());
    }

    @Test
    void rejectsUnknownDependenciesAndCycles() {
        assertThrows(IllegalArgumentException.class,
                () -> new DagScheduler(List.of(agent("docs", List.of("missing")))));
        assertThrows(IllegalArgumentException.class,
                () -> new DagScheduler(List.of(agent("one", List.of("two")), agent("two", List.of("one")))));
    }

    private RoleAgent agent(String stage, List<String> dependencies) {
        return new RoleAgent() {
            @Override
            public String stage() {
                return stage;
            }

            @Override
            public List<String> dependsOn() {
                return dependencies;
            }

            @Override
            public AgentResult execute(AgentContext context, int attempt) {
                return new AgentResult(stage, "ok", true, true);
            }
        };
    }
}
