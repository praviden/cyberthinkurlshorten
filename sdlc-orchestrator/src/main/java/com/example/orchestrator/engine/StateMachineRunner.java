package com.example.orchestrator.engine;

import com.example.orchestrator.Scenario;
import com.example.orchestrator.agents.AgentContext;
import com.example.orchestrator.agents.AgentResult;
import com.example.orchestrator.agents.RoleAgent;
import com.example.orchestrator.gates.EntryGate;
import com.example.orchestrator.gates.ExitGate;
import com.example.orchestrator.gates.SecurityPolicyGate;
import com.example.orchestrator.governance.ApprovalCheckpointService;
import com.example.orchestrator.governance.RollbackManager;
import com.example.orchestrator.telemetry.JsonlLineageLogger;
import com.example.orchestrator.telemetry.MetricsCalculator;
import com.example.orchestrator.telemetry.RunMetrics;

import java.util.LinkedHashMap;
import java.util.Map;

public class StateMachineRunner {
    private final DagScheduler scheduler;
    private final EntryGate entryGate;
    private final ExitGate exitGate;
    private final SecurityPolicyGate securityPolicyGate;
    private final ApprovalCheckpointService approvalCheckpointService;
    private final RollbackManager rollbackManager;
    private final ReplanHandler replanHandler;
    private final MetricsCalculator metricsCalculator;

    public StateMachineRunner(DagScheduler scheduler, EntryGate entryGate, ExitGate exitGate,
                              SecurityPolicyGate securityPolicyGate,
                              ApprovalCheckpointService approvalCheckpointService,
                              RollbackManager rollbackManager, ReplanHandler replanHandler,
                              MetricsCalculator metricsCalculator) {
        this.scheduler = scheduler;
        this.entryGate = entryGate;
        this.exitGate = exitGate;
        this.securityPolicyGate = securityPolicyGate;
        this.approvalCheckpointService = approvalCheckpointService;
        this.rollbackManager = rollbackManager;
        this.replanHandler = replanHandler;
        this.metricsCalculator = metricsCalculator;
    }

    public RunOutcome run(Scenario scenario, JsonlLineageLogger logger) {
        long startedNanos = System.nanoTime();
        Map<String, String> artifacts = new LinkedHashMap<>();
        int retries = 0;
        long recoveryMillis = 0;
        logger.log("run.started", null, 0, scenario.description());

        EntryGate.Decision decision = entryGate.evaluate(scenario);
        if (!decision.allowed()) {
            ApprovalCheckpointService.Checkpoint checkpoint = approvalCheckpointService.create(scenario, decision.reason());
            logger.log("approval.pending", null, 0, "checkpointId=" + checkpoint.id()
                    + "; status=" + checkpoint.status() + "; " + checkpoint.reason());
            return outcome(scenario, "PAUSED_FOR_APPROVAL", "Entry gate requires human clarification.",
                    startedNanos, retries, recoveryMillis);
        }
        logger.log("entry_gate.passed", null, 0, "Scenario has sufficient approved inputs.");

        for (RoleAgent agent : scheduler.orderedAgents()) {
            logger.log("stage.started", agent.stage(), 1, "Dependencies satisfied.");
            ReplanHandler.Execution execution = replanHandler.execute(agent,
                    new AgentContext(scenario, Map.copyOf(artifacts)), logger);
            AgentResult result = execution.result();
            retries += execution.retries();
            recoveryMillis += execution.recoveryMillis();
            if (!securityPolicyGate.evaluate(result)) {
                rollbackManager.rollbackFrom(agent.stage(), scheduler.orderedAgents(), artifacts);
                logger.log("rollback.completed", agent.stage(), 1, "Security policy gate rejected stage output.");
                throw new IllegalStateException("Security policy gate rejected stage: " + agent.stage());
            }
            artifacts.put(agent.stage(), result.output());
        }

        if (!exitGate.evaluate(scheduler.orderedAgents(), artifacts)) {
            throw new IllegalStateException("Exit gate rejected incomplete workflow output");
        }
        logger.log("exit_gate.passed", null, 0, "All required workflow stages completed.");
        return outcome(scenario, "COMPLETED", "All workflow stages passed.", startedNanos,
                retries, recoveryMillis);
    }

    private RunOutcome outcome(Scenario scenario, String status, String summary,
                               long startedNanos, int retries, long recoveryMillis) {
        RunMetrics metrics = metricsCalculator.calculate(System.nanoTime() - startedNanos, retries, recoveryMillis);
        return new RunOutcome(scenario.id(), status, summary, metrics);
    }

    public record RunOutcome(String scenarioId, String status, String summary, RunMetrics metrics) {
    }
}
