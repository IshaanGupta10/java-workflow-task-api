# Java Workflow Task API

A personal open-source project: a small, layered REST API for workflow tasks,
written in plain Java 17 with no web framework, backed by PostgreSQL.

It demonstrates the backend fundamentals I use professionally — REST API
design, layered architecture, input validation, consistent error responses,
SQL persistence with JDBC, and automated tests — in a codebase small enough
to read end to end.

## Architecture

```
HTTP layer      TaskHttpHandler   routing, JSON in/out, status codes
Service layer   TaskService       validation and business rules
Repository      TaskRepository    interface
                |- InMemoryTaskRepository   (default, zero setup)
                '- JdbcTaskRepository       (PostgreSQL via JDBC)
Model           Task, TaskStatus, Priority
```

Design choices:
- **No framework on purpose**: routing/JSON are explicit, so the request
  lifecycle is visible. In production I would reach for Spring Boot; the
  layering here mirrors that structure.
- **Repository interface** keeps the service testable without a database.
- **Validation in the service layer**, so every entry point gets the same
  rules; errors return a consistent JSON shape (below).
- **Parameterised SQL** everywhere in the JDBC repository (no string-built
  queries with user input).

## API

| Method | Path | Description |
|---|---|---|
| GET | `/health` | Liveness check |
| POST | `/api/tasks` | Create a task |
| GET | `/api/tasks?status=OPEN&limit=50&offset=0` | List tasks (filter + paginate) |
| GET | `/api/tasks/{id}` | Fetch one task |
| PATCH | `/api/tasks/{id}` | Update title/description/status/priority/dueDate |
| DELETE | `/api/tasks/{id}` | Delete a task |

Create example:

```bash
curl -X POST localhost:8080/api/tasks -H 'Content-Type: application/json' -d '{
  "title": "Review supplier certificates",
  "description": "Check expiry dates before month-end",
  "priority": "HIGH",
  "dueDate": "2027-01-31"
}'
```

Error shape (400 validation, 404 not found, 405 wrong method, 500 server):

```json
{"error": {"code": "VALIDATION_ERROR", "message": "title is required"}}
```

## Run it

In-memory mode (JDK 17+ only, no database):

```bash
./run.sh            # compiles and starts on :8080
```

PostgreSQL mode with Docker Compose (app + Postgres 16):

```bash
docker compose up --build
```

Or against your own PostgreSQL:

```bash
export DATABASE_URL=jdbc:postgresql://localhost:5432/tasks
export DATABASE_USER=tasks DATABASE_PASSWORD=tasks
# put the PostgreSQL JDBC driver jar on the classpath:
java -cp out:postgresql.jar com.ishaangupta.taskapi.Main
```

Schema is created automatically on startup (`CREATE TABLE IF NOT EXISTS`).

## Tests

```bash
./test.sh
```

Dependency-free test runner covering service validation, status transitions,
repository behaviour, pagination/filtering and JSON round-tripping. The same
cases map directly onto JUnit tests if a build tool is introduced.

## Layout

- `src/main/java/com/ishaangupta/taskapi/` — application code
- `src/test/java/com/ishaangupta/taskapi/` — tests
- `docker-compose.yml`, `Dockerfile` — containerised app + PostgreSQL
