# Architecture

## URL shortener service

`url-shortener-service` is a Spring Boot 3 REST application. `LinkController` accepts URL creation and analytics requests; `RedirectController` resolves short codes and issues HTTP 302 responses. `LinkService` validates and persists links, implements optional idempotency, and records redirect events. `AnalyticsService` reads aggregate click counts from the JPA repository.

The entities are:

- `ShortLink`: code, destination URL, creation time, optional expiry.
- `ClickEvent`: code, click time, referrer, and user-agent. Client IP is deliberately not retained.
- `IdempotencyRecord`: request-key digest and created short code.

H2 is used by default. Redirect targets are cached in bounded Caffeine storage for up to ten minutes, with expiry timestamps checked on cache hits. A separate bounded Caffeine cache tracks fixed one-minute request windows per directly observed client IP.

### API

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/links` | Create a short link; accepts optional `Idempotency-Key` |
| `GET` | `/{shortCode}` | Record a click and redirect |
| `GET` | `/api/links/{shortCode}/analytics` | Return the aggregate click count |

Creation JSON:

```json
{
  "url": "https://example.com/path",
  "customCode": "optional-alias",
  "expiresAt": "2030-01-01T00:00:00Z"
}
```

URL checks require HTTP(S), a host, and no embedded credentials. Localhost names and literal local/private IP addresses are rejected. The service does not fetch submitted destinations. DNS hostnames are not resolved, so this is not intended as a general-purpose SSRF boundary for a service that fetches URLs.

## SDLC orchestrator

`sdlc-orchestrator` is a standalone Java CLI module. The `DagScheduler` topologically orders role adapters for requirements, architecture, code, tests, and docs. `StateMachineRunner` coordinates entry/exit gates, security checks, approval checkpoints, and telemetry. A failed stage can be retried by `ReplanHandler`; failed security output is removed from the current in-memory artifact map by `RollbackManager`.

The current adapters are deterministic fixtures, not LLM integrations. They provide predictable traces for greenfield completion, brownfield retry, and ambiguity pausing. The ambiguous scenario emits a pending approval checkpoint and stops before execution; approval is not automatically granted.

Each run writes:

- `lineage.jsonl`: timestamped stage and gate events.
- `metrics.json`: completion status, elapsed latency, retry count, and recovery-time estimate.
- `outcome.json`: concise run status.

Metrics are illustrative process timings. MTTR is averaged recovery duration for retry attempts; it is zero when there is no recovery. No artifacts are executed or deployed by the orchestrator.
