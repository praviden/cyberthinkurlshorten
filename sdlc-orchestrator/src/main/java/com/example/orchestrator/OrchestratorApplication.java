package com.example.orchestrator;

import com.example.orchestrator.agents.ArchitectureAgent;
import com.example.orchestrator.agents.CodeAgent;
import com.example.orchestrator.agents.DocsAgent;
import com.example.orchestrator.agents.RequirementsAgent;
import com.example.orchestrator.agents.RoleAgent;
import com.example.orchestrator.agents.TestAgent;
import com.example.orchestrator.engine.DagScheduler;
import com.example.orchestrator.engine.ReplanHandler;
import com.example.orchestrator.engine.StateMachineRunner;
import com.example.orchestrator.gates.EntryGate;
import com.example.orchestrator.gates.ExitGate;
import com.example.orchestrator.gates.SecurityPolicyGate;
import com.example.orchestrator.governance.ApprovalCheckpointService;
import com.example.orchestrator.governance.RollbackManager;
import com.example.orchestrator.telemetry.JsonlLineageLogger;
import com.example.orchestrator.telemetry.MetricsCalculator;
import com.example.orchestrator.engine.StateMachineRunner.RunOutcome;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

public class OrchestratorApplication {
    public static void main(String[] args) throws IOException {
        Arguments arguments = Arguments.parse(args);
        List<Scenario> scenarios = arguments.all()
                ? ScenarioCatalog.ALL
                : List.of(ScenarioCatalog.find(arguments.scenario()));
        StateMachineRunner runner = createRunner();
        for (Scenario scenario : scenarios) {
            runScenario(runner, scenario, arguments.outputDirectory());
        }
    }

    private static StateMachineRunner createRunner() {
        List<RoleAgent> agents = List.of(new RequirementsAgent(), new ArchitectureAgent(), new CodeAgent(),
                new TestAgent(), new DocsAgent());
        return new StateMachineRunner(new DagScheduler(agents), new EntryGate(), new ExitGate(),
                new SecurityPolicyGate(), new ApprovalCheckpointService(), new RollbackManager(),
                new ReplanHandler(1), new MetricsCalculator());
    }

    private static void runScenario(StateMachineRunner runner, Scenario scenario, Path outputDirectory)
            throws IOException {
        Path scenarioDirectory = outputDirectory.resolve(scenario.id());
        RunOutcome outcome;
        try (JsonlLineageLogger logger = new JsonlLineageLogger(scenario.id(),
                scenarioDirectory.resolve("lineage.jsonl"))) {
            outcome = runner.run(scenario, logger);
            logger.log("run.finished", null, 0, outcome.status());
        }

        Files.writeString(scenarioDirectory.resolve("metrics.json"),
                "{\"scenarioId\":\"" + scenario.id() + "\",\"status\":\"" + outcome.status()
                        + "\",\"latencyMillis\":" + outcome.metrics().latencyMillis()
                        + ",\"retries\":" + outcome.metrics().retries()
                        + ",\"mttrMillis\":" + outcome.metrics().mttrMillis() + "}\n",
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        Files.writeString(scenarioDirectory.resolve("outcome.json"),
                "{\"scenarioId\":\"" + scenario.id() + "\",\"status\":\"" + outcome.status()
                        + "\",\"summary\":\"" + outcome.summary() + "\"}\n",
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        System.out.println(scenario.id() + ": " + outcome.status() + " (retries="
                + outcome.metrics().retries() + ", latencyMs=" + outcome.metrics().latencyMillis() + ")");
    }

    private record Arguments(boolean all, String scenario, Path outputDirectory) {
        private static Arguments parse(String[] args) {
            boolean all = false;
            String scenario = null;
            Path outputDirectory = Path.of("runs");
            for (int i = 0; i < args.length; i++) {
                if ("--all".equals(args[i])) {
                    all = true;
                } else if ("--output".equals(args[i])) {
                    if (i + 1 >= args.length) {
                        throw new IllegalArgumentException("--output requires a directory path");
                    }
                    outputDirectory = Path.of(args[++i]);
                } else if (scenario == null) {
                    scenario = args[i];
                } else {
                    throw new IllegalArgumentException("Unexpected argument: " + args[i]);
                }
            }
            if (all == (scenario != null)) {
                throw new IllegalArgumentException("Usage: --all | <01-greenfield|02-brownfield|03-ambiguous> "
                        + "[--output <directory>]");
            }
            return new Arguments(all, scenario, outputDirectory);
        }
    }
}
