package com.example.orchestrator.engine;

import com.example.orchestrator.agents.AgentContext;
import com.example.orchestrator.agents.AgentResult;
import com.example.orchestrator.agents.RoleAgent;
import com.example.orchestrator.telemetry.JsonlLineageLogger;

public class ReplanHandler {
    private final int maxRetries;

    public ReplanHandler(int maxRetries) {
        this.maxRetries = maxRetries;
    }

    public Execution execute(RoleAgent agent, AgentContext context, JsonlLineageLogger logger) {
        long recoveryStarted = 0;
        int retries = 0;
        for (int attempt = 1; attempt <= maxRetries + 1; attempt++) {
            AgentResult result = agent.execute(context, attempt);
            logger.log(result.passed() ? "stage.completed" : "stage.failed", agent.stage(), attempt, result.output());
            if (result.passed()) {
                long recoveryMillis = recoveryStarted == 0 ? 0
                        : (System.nanoTime() - recoveryStarted) / 1_000_000;
                return new Execution(result, retries, recoveryMillis);
            }
            if (attempt <= maxRetries) {
                if (recoveryStarted == 0) {
                    recoveryStarted = System.nanoTime();
                }
                retries++;
                logger.log("plan.revised", agent.stage(), attempt, "Retrying after failed stage result.");
            }
        }
        throw new IllegalStateException("Stage failed after " + (maxRetries + 1) + " attempts: " + agent.stage());
    }

    public record Execution(AgentResult result, int retries, long recoveryMillis) {
    }
}
