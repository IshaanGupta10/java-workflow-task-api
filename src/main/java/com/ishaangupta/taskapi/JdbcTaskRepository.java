package com.ishaangupta.taskapi;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * PostgreSQL repository using plain JDBC. All queries are parameterised.
 * Schema is created on startup if absent.
 */
public class JdbcTaskRepository implements TaskRepository {
    private final String url;
    private final String user;
    private final String password;

    public JdbcTaskRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
        initialiseSchema();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private void initialiseSchema() {
        String ddl = "CREATE TABLE IF NOT EXISTS tasks ("
                + "id UUID PRIMARY KEY, title VARCHAR(200) NOT NULL, "
                + "description TEXT, status VARCHAR(20) NOT NULL, "
                + "priority VARCHAR(10) NOT NULL, due_date DATE, "
                + "created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL)";
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute(ddl);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialise database schema", e);
        }
    }

    @Override public Task save(Task task) {
        String sql = "INSERT INTO tasks (id,title,description,status,priority,due_date,created_at,updated_at) "
                + "VALUES (?,?,?,?,?,?,?,?) ON CONFLICT (id) DO UPDATE SET "
                + "title=EXCLUDED.title, description=EXCLUDED.description, status=EXCLUDED.status, "
                + "priority=EXCLUDED.priority, due_date=EXCLUDED.due_date, updated_at=EXCLUDED.updated_at";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, task.getId());
            ps.setString(2, task.getTitle());
            ps.setString(3, task.getDescription());
            ps.setString(4, task.getStatus().name());
            ps.setString(5, task.getPriority().name());
            ps.setObject(6, task.getDueDate());
            ps.setTimestamp(7, Timestamp.from(task.getCreatedAt()));
            ps.setTimestamp(8, Timestamp.from(task.getUpdatedAt()));
            ps.executeUpdate();
            return task;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not save task", e);
        }
    }

    @Override public Optional<Task> findById(UUID id) {
        String sql = "SELECT * FROM tasks WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load task", e);
        }
    }

    @Override public List<Task> findAll(TaskStatus status, int limit, int offset) {
        String sql = "SELECT * FROM tasks"
                + (status != null ? " WHERE status = ?" : "")
                + " ORDER BY created_at DESC LIMIT ? OFFSET ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            if (status != null) ps.setString(i++, status.name());
            ps.setInt(i++, limit);
            ps.setInt(i, offset);
            List<Task> results = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not list tasks", e);
        }
    }

    @Override public boolean deleteById(UUID id) {
        String sql = "DELETE FROM tasks WHERE id = ?";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not delete task", e);
        }
    }

    private Task mapRow(ResultSet rs) throws SQLException {
        LocalDate due = rs.getObject("due_date", LocalDate.class);
        return new Task(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                rs.getString("description"),
                TaskStatus.valueOf(rs.getString("status")),
                Priority.valueOf(rs.getString("priority")),
                due,
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("updated_at").toInstant());
    }
}
