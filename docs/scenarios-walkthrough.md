# Scenario walkthrough

## 01-greenfield

The entry gate accepts the brief. The DAG runs requirements → architecture → code → tests → docs. The exit gate confirms all stages produced output. Expected status: `COMPLETED`, with zero retries.

## 02-brownfield

The same workflow is used against an existing service. The test adapter deliberately reports a first-attempt regression. `ReplanHandler` logs the failure, replans, and retries once; the second test attempt passes and the remaining workflow continues. Expected status: `COMPLETED`, with one retry.

## 03-ambiguous

The entry gate recognizes the unresolved retention-policy decision. `ApprovalCheckpointService` creates a `PENDING_APPROVAL` checkpoint, which is recorded as `approval.pending`. No implementation stage runs. Expected status: `PAUSED_FOR_APPROVAL`, with zero retries.

## Reproduce the traces

From the repository root:

```bash
mvn -pl sdlc-orchestrator exec:java -Dexec.args="--all"
```

The command rewrites each scenario's lineage, metrics, and outcome files under `runs/`. Use an individual scenario ID to reproduce just one trace.
