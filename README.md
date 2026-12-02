# Agentic URL Shortener

A Java 17 / Spring Boot 3 multi-module example containing a REST URL shortener and a deterministic, standalone SDLC orchestration demo.

## Modules

- `url-shortener-service`: Spring MVC API, Spring Data JPA persistence, H2 by default, Caffeine caching, rate limiting, redirects, and click analytics.
- `sdlc-orchestrator`: Java CLI demonstrating a gated requirements-to-documentation workflow, retry/replan behavior, approvals, and JSONL lineage.
- `docs/`: architecture, operational notes, and scenario walkthrough.
- `runs/`: checked-in sample lineage and metrics for the three demo scenarios. The CLI can regenerate these.

## Requirements

- JDK 17+
- Maven 3.9+

## Run the URL shortener

```bash
mvn -pl url-shortener-service spring-boot:run
```

By default the service listens on `http://localhost:8080` and uses an in-memory H2 database. Create a link:

```bash
curl -X POST http://localhost:8080/api/links \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-link-1' \
  -d '{"url":"https://example.com/articles/hello"}'
```

Follow the returned `shortUrl` or use:

```bash
curl -i http://localhost:8080/{shortCode}
curl http://localhost:8080/api/links/{shortCode}/analytics
```

Optional JSON properties are `customCode` (3-32 letters, digits, `_` or `-`) and `expiresAt` (ISO-8601 timestamp). The idempotency key is optional; when supplied, reuse with a different URL returns `409 Conflict`.

Configuration can be supplied with environment variables or Spring properties:

| Property | Default |
| --- | --- |
| `SHORTENER_BASE_URL` | `http://localhost:8080` |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:mem:shortener;DB_CLOSE_DELAY=-1` |
| `SHORTENER_RATE_LIMIT_REQUESTS` | `60` requests per client IP per minute |

Use a persistent database (and add its JDBC driver dependency) plus shared rate-limit/cache infrastructure before running multiple production instances. The in-memory defaults are for local development.

## Run the orchestrator

Run one scenario:

```bash
mvn -pl sdlc-orchestrator exec:java -Dexec.args="01-greenfield"
```

Regenerate all sample run outputs:

```bash
mvn -pl sdlc-orchestrator exec:java -Dexec.args="--all"
```

Run outputs are written under `runs/` by default. To write elsewhere, pass `--output /path/to/output` after the scenario argument. The orchestrator is intentionally deterministic and uses local role adapters; it does not call an LLM, execute generated code, or connect to a ticketing/CI system.

## Build and tests

```bash
mvn verify
```

## Trade-offs and limitations

- Short codes are random and collision-checked; there is no custom-domain management or distributed ID generator.
- The default H2 database, process-local rate limiter, and cache are not production HA configurations.
- URL validation allows HTTP(S), rejects credentials and obvious local/private destinations, and does not resolve hostnames. It does not fetch submitted URLs.
- Analytics retain click time, referrer, and user-agent, but not client IP. Click events and idempotency records currently have no automatic retention cleanup; add retention and consent controls before production use.
- Rate limiting keys off the directly observed client address. Configure trusted proxy handling carefully if deployed behind a proxy.
- The orchestrator simulates stages and gates to demonstrate lineage and control flow; it is not an autonomous production SDLC system.
