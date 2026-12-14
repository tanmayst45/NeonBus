package com.busbook.repo;

import com.busbook.exception.BusBookingException;
import com.busbook.exception.DatabaseException;
import java.io.IOException;
import java.nio.file.*;
import java.sql.*;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * All JDBC plumbing in one place: opening connections, transactions, rollback, exception translation.
 * Configure with env vars DB_URL, DB_USER, DB_PASS.
 */
public class Database {
    /** Bump when db/schema.sql changes shape. Bus/booking tables are rebuilt; user accounts are kept. */
    private static final String SCHEMA_VERSION = "3";

    /** A unit of work against one connection. May throw SQLException and our own business exceptions. */
    @FunctionalInterface
    public interface SqlWork<T> { T run(Connection c) throws SQLException, BusBookingException; }

    private final String url, user, pass;

    public Database() {
        this(env("DB_URL", "jdbc:mysql://localhost:3306/neonbus?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"),
             env("DB_USER", "root"), env("DB_PASS", ""));
    }
    public Database(String url, String user, String pass) { this.url = url; this.user = user; this.pass = pass; }

    private static String env(String k, String d) { String v = System.getenv(k); return v == null || v.isBlank() ? d : v; }
    public String describe() { return url.replaceAll("\\?.*", "") + " as user '" + user + "'"; }

    private Connection open() throws SQLException { return DriverManager.getConnection(url, user, pass); }

    /** Read-only work (auto-commit). */
    public <T> T read(SqlWork<T> work) throws BusBookingException {
        try (Connection c = open()) {
            return work.run(c);
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    /** Atomic work: commit if it succeeds, roll back if ANYTHING throws. */
    public <T> T inTransaction(SqlWork<T> work) throws BusBookingException {
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (BusBookingException | RuntimeException e) {   // business rule broken -> undo, rethrow as-is
                rollbackQuietly(c);
                throw e;
            } catch (SQLException e) {                              // DB problem -> undo, translate
                rollbackQuietly(c);
                throw new DatabaseException(e);
            }
        } catch (SQLException e) {
            throw new DatabaseException(e);
        }
    }

    private static void rollbackQuietly(Connection c) {
        try { c.rollback(); } catch (SQLException ignored) { /* connection is closing anyway */ }
    }

    /**
     * Creates the tables from db/schema.sql. If the stored schema version is older (or missing), the bus and
     * booking tables are dropped first so they can be rebuilt with the new shape; users are never touched.
     */
    public void initSchema(Path schemaFile) throws BusBookingException {
        final String script;
        try {
            script = Files.readAllLines(schemaFile).stream()
                    .filter(l -> !l.trim().startsWith("--")).collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new DatabaseException("Cannot read " + schemaFile + " (run the app from the project folder)", e);
        }
        read(c -> {
            try (Statement st = c.createStatement()) {
                st.execute("CREATE TABLE IF NOT EXISTS app_meta (k VARCHAR(40) PRIMARY KEY, v VARCHAR(40) NOT NULL) ENGINE=InnoDB");
                String version = null;
                try (ResultSet rs = st.executeQuery("SELECT v FROM app_meta WHERE k = 'schema_version'")) {
                    if (rs.next()) version = rs.getString(1);
                }
                if (!SCHEMA_VERSION.equals(version)) {
                    st.execute("SET FOREIGN_KEY_CHECKS = 0");
                    st.execute("DROP TABLE IF EXISTS booking_seats, bookings, bus_features, bus_stops, buses");
                    st.execute("SET FOREIGN_KEY_CHECKS = 1");
                    if (version != null || tableExists(c, "users"))
                        System.out.println("  Upgrading database to schema v" + SCHEMA_VERSION + ": demo buses and old bookings are reset (accounts kept).");
                }
                for (String sql : Arrays.stream(script.split(";")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList()))
                    st.execute(sql);
                if (!columnExists(c, "users", "phone"))      // databases created before profiles existed
                    st.execute("ALTER TABLE users ADD COLUMN phone VARCHAR(15) NOT NULL DEFAULT ''");
                for (String col : new String[]{"from_point", "to_point"})   // added later; existing bookings are kept
                    if (!columnExists(c, "bookings", col))
                        st.execute("ALTER TABLE bookings ADD COLUMN " + col + " VARCHAR(80) NOT NULL DEFAULT ''");
                st.execute("REPLACE INTO app_meta (k, v) VALUES ('schema_version', '" + SCHEMA_VERSION + "')");
            }
            return null;
        });
    }

    private static boolean columnExists(Connection c, String table, String column) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?")) {
            ps.setString(1, table); ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }

    private static boolean tableExists(Connection c, String table) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?")) {
            ps.setString(1, table);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        }
    }
}
