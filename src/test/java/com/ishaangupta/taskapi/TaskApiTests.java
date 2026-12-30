package com.ishaangupta.taskapi;

import java.util.List;
import java.util.Map;

/**
 * Dependency-free test runner: ./test.sh
 * Covers validation, status transitions, filtering/pagination and JSON.
 */
public class TaskApiTests {
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        TaskService service = new TaskService(new InMemoryTaskRepository());

        test("create applies defaults", () -> {
            Task task = service.create(Map.of("title", "First task"));
            assertEquals(TaskStatus.OPEN, task.getStatus());
            assertEquals(Priority.MEDIUM, task.getPriority());
        });

        test("create rejects missing title", () ->
                assertThrows(() -> service.create(Map.of("priority", "HIGH"))));

        test("create rejects blank title", () ->
                assertThrows(() -> service.create(Map.of("title", "   "))));

        test("create rejects unknown priority", () ->
                assertThrows(() -> service.create(Map.of("title", "x", "priority", "URGENT"))));

        test("create rejects bad dueDate", () ->
                assertThrows(() -> service.create(Map.of("title", "x", "dueDate", "31-01-2027"))));

        test("update status flow", () -> {
            Task task = service.create(Map.of("title", "Flow"));
            service.update(task.getId(), Map.of("status", "IN_PROGRESS"));
            Task done = service.update(task.getId(), Map.of("status", "DONE"));
            assertEquals(TaskStatus.DONE, done.getStatus());
        });

        test("terminal status cannot change", () -> {
            Task task = service.create(Map.of("title", "Terminal"));
            service.update(task.getId(), Map.of("status", "DONE"));
            assertThrows(() -> service.update(task.getId(), Map.of("status", "OPEN")));
        });

        test("get unknown id is 404", () -> {
            try {
                service.get(java.util.UUID.randomUUID());
                throw new AssertionError("expected ApiException");
            } catch (ApiException e) {
                assertEquals(404, e.getHttpStatus());
            }
        });

        test("list filters and paginates", () -> {
            TaskService fresh = new TaskService(new InMemoryTaskRepository());
            for (int i = 0; i < 5; i++) fresh.create(Map.of("title", "Task " + i));
            List<Task> page = fresh.list(null, "2", "0");
            assertEquals(2, page.size());
            List<Task> open = fresh.list("OPEN", "50", "0");
            assertEquals(5, open.size());
            List<Task> done = fresh.list("DONE", "50", "0");
            assertEquals(0, done.size());
        });

        test("list rejects bad limit", () ->
                assertThrows(() -> service.list(null, "0", "0")));

        test("delete removes task", () -> {
            Task task = service.create(Map.of("title", "Delete me"));
            service.delete(task.getId());
            assertThrows(() -> service.get(task.getId()));
        });

        test("json round trip", () -> {
            Map<String, Object> parsed = Json.parseObject(
                    "{\"title\":\"A \\\"quoted\\\" task\",\"priority\":\"HIGH\",\"dueDate\":null}");
            assertEquals("A \"quoted\" task", parsed.get("title"));
            assertEquals("HIGH", parsed.get("priority"));
        });

        test("json rejects garbage", () ->
                assertThrows(() -> Json.parseObject("not json")));

        test("task json escapes strings", () -> {
            Task task = service.create(Map.of("title", "Quote \" and newline"));
            String json = Json.taskToJson(task);
            if (!json.contains("\\\"")) throw new AssertionError("quote not escaped: " + json);
        });

        System.out.println("Passed: " + passed + ", Failed: " + failed);
        if (failed > 0) System.exit(1);
    }

    private static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("FAIL " + name + ": " + t.getMessage());
        }
    }

    private static void assertEquals(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertThrows(Runnable body) {
        try {
            body.run();
        } catch (ApiException expected) {
            return;
        }
        throw new AssertionError("expected ApiException");
    }
}
