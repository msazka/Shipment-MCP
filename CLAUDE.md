# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

Requires Java 25 (Gradle toolchain). No linter is configured.

`src/main/resources/application.yaml` is git-ignored. In a fresh clone, create it before building, testing or running: `cp src/main/resources/application.yaml.example src/main/resources/application.yaml`. It sets the loopback bind and the MCP protocol, so do not run the server without it. Mirror any setting change in `application.yaml.example`, without secrets.

```bash
./gradlew build                                      # compile + test + jar
./gradlew test                                       # all tests, on in-memory H2
./gradlew test --tests '*ShipmentToolsTests'         # one class
./gradlew test --tests '*ShipmentToolsTests.unknownShipment'   # one test
DB_PASSWORD=... ./gradlew bootRun                    # run the server; needs PostgreSQL
```

`bootRun` needs a PostgreSQL database; the README has the `docker run` command for it. `DB_PASSWORD` has no default, so startup fails without it. `DB_URL` and `DB_USER` default to `jdbc:postgresql://localhost:5432/shipments` and `shipment`.

To run the tests against PostgreSQL, set `TEST_DB_URL`, `TEST_DB_USER` and `TEST_DB_PASSWORD`. Point them at an empty database: `startsEmpty` and others assume there are no existing shipments.

Connect Claude Code to a running server with `claude mcp add --transport http shipment http://localhost:8080/mcp`.

## Architecture

Spring Boot + Spring AI MCP server (streamable HTTP at `/mcp`). There are no controllers or service/repository layers: `ShipmentTools` is a Spring component whose `@McpTool` methods are the whole API, querying the database directly through `JdbcClient`. Tool and parameter descriptions in the annotations are what the connecting AI model sees, so they are part of the behaviour.

- **Data origin:** the server only knows shipments created through its own tools. It does not fetch carrier tracking data, and there is no seed data.
- **Schema:** `schema.sql` runs on every startup (`spring.sql.init.mode: always`), so its statements must be idempotent. There is no migration tool: editing a `create table if not exists` does not alter an existing database.
- **SQL must work on both PostgreSQL and H2** (`MODE=PostgreSQL`), because `schema.sql` and the queries are shared with the tests.
- **IDs** are `SHP-<n>` from `shipment_seq`, starting at 1001. Sequence values are not rolled back with the tests' transactions, so tests should not assert exact IDs.
- **Statuses** are stored as the `Status` enum name and read back with `Status.valueOf`. The allowed values are also written out in the `list_shipments` parameter description and the README; update these together.
- **Unknown IDs** are handled differently on purpose: `get_shipment_status` returns a `NOT_FOUND` result (covered by a test), while `get_shipment` and `update_shipment_status` throw.
- **Security:** the server has no authentication, so `server.address` is bound to `127.0.0.1`, and `McpSecurityConfig` rejects any `Host` or `Origin` other than `localhost`/`127.0.0.1` to block DNS rebinding. Its bean customizes only the streamable HTTP transport, so changing `spring.ai.mcp.server.protocol` silently drops the check. Add authentication before loosening either.

Tests use `@ActiveProfiles("test")`, which loads `application-test.yaml`; a new `@SpringBootTest` without it would fall back to the PostgreSQL settings. `ShipmentToolsTests` is `@Transactional`, so each test rolls back its rows.

## Editors

The user opens this project in both IntelliJ IDEA and Visual Studio. For editor-specific steps (database connection, run configuration), ask which one they are using or cover both.
