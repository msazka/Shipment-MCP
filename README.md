# Shipment MCP

An [MCP](https://modelcontextprotocol.io) server that lets AI assistants such as Claude create, look up and update shipments. Built with Spring Boot and Spring AI, with data stored in PostgreSQL.

It only knows about shipments created through its own tools. It does not fetch live tracking data from carriers.

## What this project covers

- Creating shipments, looking them up, listing them and updating their status from an AI assistant
- An MCP server over streamable HTTP, at `http://localhost:8080/mcp`
- Storage in PostgreSQL, so shipments survive a restart
- Local-only access: requests from other hosts or websites are rejected
- Automated tests for the tools and the access check

Not covered: live carrier tracking, user accounts or login, and a web interface.

## Requirements

| Requirement | Used for |
|---|---|
| Java 25 (JDK) | Building and running the server |
| Docker | Running PostgreSQL 16. You can use your own PostgreSQL instead |
| Claude Code or another MCP client that supports streamable HTTP | Using the tools |
| Free ports 8080 and 5432 | The server and the database |

You don't need to install Gradle, because the included `./gradlew` script downloads it. Spring Boot 4.2, Spring AI 2.1 and the other libraries are downloaded during the build.

## Tools

| Tool | What it does |
|---|---|
| `create_shipment` | Creates a shipment from an origin, a destination and an optional carrier |
| `get_shipment` | Returns one shipment by ID, e.g. `SHP-1001` |
| `get_shipment_status` | Returns a shipment's carrier, status, detail and last update |
| `list_shipments` | Lists all shipments, optionally filtered by status |
| `update_shipment_status` | Changes the status and replaces the detail text |

Statuses: `CREATED`, `LABEL_FAILED`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`.

## Run it

Clone the project first:

```bash
git clone https://github.com/msazka/Shipment-MCP.git
cd Shipment-MCP
```

1. Create your local configuration. Git ignores this file:

   ```bash
   cp src/main/resources/application.yaml.example src/main/resources/application.yaml
   ```

2. Start PostgreSQL, using your own password:

   ```bash
   docker run -d --name shipment-db \
     -e POSTGRES_DB=shipments \
     -e POSTGRES_USER=shipment \
     -e POSTGRES_PASSWORD=choose-a-password \
     -p 127.0.0.1:5432:5432 \
     -v shipment-data:/var/lib/postgresql/data \
     postgres:16
   ```

3. Start the server with the same password:

   ```bash
   DB_PASSWORD=choose-a-password ./gradlew bootRun
   ```

   The table is created on first start. Keep this terminal open while you use the server.

   To avoid typing the password each time, replace `${DB_PASSWORD}` in your `application.yaml` with it. Never put it in `application.yaml.example`, which is committed.

4. Connect Claude Code:

   ```bash
   claude mcp add --transport http shipment http://localhost:8080/mcp
   ```

The server has no authentication, so it only accepts connections from your own computer (`server.address` in `application.yaml`) and rejects requests whose `Host` or `Origin` is not `localhost` or `127.0.0.1` (`McpSecurityConfig`). Add authentication before changing that.

## Example requests

Once connected, ask your assistant in plain language:

- "Create a shipment from Karachi to Hamburg with DHL"
- "Where is SHP-1001?"
- "Mark SHP-1001 as in transit"
- "List all delivered shipments"

## Configuration

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/shipments` |
| `DB_USER` | `shipment` |
| `DB_PASSWORD` | none, must be set |

## Tests

Create `application.yaml` first (step 1 above).

```bash
./gradlew test
```

Tests use an in-memory H2 database. To run them against PostgreSQL, set `TEST_DB_URL`, `TEST_DB_USER` and `TEST_DB_PASSWORD`. Use an empty database, because the tests expect no existing shipments.
