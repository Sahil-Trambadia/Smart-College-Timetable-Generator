package com.college.timetable.database;

import com.college.timetable.exception.DatabaseException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Tiny helper around PreparedStatement so repositories stay short and always use prepared statements. */
public final class Jdbc {
    @FunctionalInterface public interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }
    @FunctionalInterface public interface Work<T> { T run(Connection c) throws SQLException; }

    private final ConnectionManager connections;

    public Jdbc(ConnectionManager connections) { this.connections = connections; }

    public ConnectionManager connections() { return connections; }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (Connection c = connections.open()) {
            return query(c, sql, mapper, params);
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public static <T> List<T> query(Connection c, String sql, RowMapper<T> mapper, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> list = new ArrayList<>();
                while (rs.next()) list.add(mapper.map(rs));
                return list;
            }
        }
    }

    /** Executes INSERT/UPDATE/DELETE and returns the affected row count. */
    public int update(String sql, Object... params) {
        try (Connection c = connections.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    /** Executes an INSERT ... RETURNING id statement. */
    public long insertReturningId(String sql, Object... params) {
        try (Connection c = connections.open()) {
            return insertReturningId(c, sql, params);
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public static long insertReturningId(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    /** Runs several statements as ONE transaction: all succeed or none is applied. */
    public <T> T inTransaction(Work<T> work) {
        try (Connection c = connections.open()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw translate(e);
        }
    }

    public static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p == null) ps.setObject(i + 1, null);
            else if (p instanceof java.time.LocalDate d) ps.setDate(i + 1, Date.valueOf(d));
            else if (p instanceof Enum<?> e) ps.setString(i + 1, e.name());
            else ps.setObject(i + 1, p);
        }
    }

    public static DatabaseException translate(SQLException e) {
        String state = e.getSQLState();
        if ("23505".equals(state)) return new DatabaseException("That value already exists (duplicate). " + detail(e), e);
        if ("23503".equals(state)) return new DatabaseException(
                "This record is still used by other data (for example assignments or a generated timetable), so it cannot be deleted or changed this way.", e);
        if ("23514".equals(state)) return new DatabaseException("A value is outside the allowed range. " + detail(e), e);
        if ("42P01".equals(state)) return new DatabaseException("A table is missing. Restart the application so it can create the schema.", e);
        if ("42501".equals(state)) return new DatabaseException("The PostgreSQL user has no permission for this action: " + e.getMessage(), e);
        return new DatabaseException("Database error: " + e.getMessage(), e);
    }

    private static String detail(SQLException e) {
        String m = e.getMessage();
        int i = m == null ? -1 : m.indexOf("Detail:");
        return i >= 0 ? m.substring(i).trim() : "";
    }
}
