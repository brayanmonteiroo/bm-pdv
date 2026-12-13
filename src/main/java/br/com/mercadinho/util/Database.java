package br.com.mercadinho.util;

import br.com.mercadinho.model.Role;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public final class Database {

    private static final Path APP_DATA_DIR = Path.of(System.getProperty("user.home"), ".bm-pdv");
    private static final Path DEFAULT_DB_FILE = APP_DATA_DIR.resolve("loja.db");
    private static final Path LEGACY_PROJECT_DB = Path.of("data", "loja.db");
    private static final Path LEGACY_MERCADINHO_DB = Path.of("data", "mercadinho.db");

    private static Path dbFile = DEFAULT_DB_FILE;
    private static String jdbcUrl = "jdbc:sqlite:" + dbFile;

    private static Connection connection;

    private Database() {
    }

    /** Permite apontar o SQLite para outro arquivo (ex.: testes). */
    public static synchronized void configure(Path databaseFile) {
        close();
        dbFile = databaseFile;
        jdbcUrl = "jdbc:sqlite:" + dbFile;
    }

    public static synchronized void resetToDefault() {
        configure(DEFAULT_DB_FILE);
    }

    public static Path defaultDatabaseFile() {
        return DEFAULT_DB_FILE;
    }

    public static synchronized void initialize() {
        try {
            Path dir = dbFile.getParent() == null ? Path.of(".") : dbFile.getParent();
            Files.createDirectories(dir);
            if (dbFile.equals(DEFAULT_DB_FILE)) {
                migrateLegacyDatabaseIfNeeded();
            }
            connection = DriverManager.getConnection(jdbcUrl);
            connection.setAutoCommit(true);
            runSchema();
            migrateColumns();
            seedAdminIfEmpty();
        } catch (IOException | SQLException e) {
            throw new IllegalStateException("Falha ao inicializar o banco SQLite", e);
        }
    }

    private static void migrateLegacyDatabaseIfNeeded() throws IOException {
        if (Files.exists(DEFAULT_DB_FILE)) {
            return;
        }
        if (Files.exists(LEGACY_PROJECT_DB)) {
            Files.move(LEGACY_PROJECT_DB, DEFAULT_DB_FILE, StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        if (Files.exists(LEGACY_MERCADINHO_DB)) {
            Files.move(LEGACY_MERCADINHO_DB, DEFAULT_DB_FILE, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection(jdbcUrl);
            }
            return connection;
        } catch (SQLException e) {
            throw new IllegalStateException("Não foi possível obter conexão com o banco", e);
        }
    }

    public static synchronized void close() {
        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // ignore on shutdown
            } finally {
                connection = null;
            }
        }
    }

    private static void runSchema() throws SQLException, IOException {
        String schema;
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql não encontrado no classpath");
            }
            schema = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }

        try (Statement statement = getConnection().createStatement()) {
            for (String sql : schema.split(";")) {
                String trimmed = sql.trim();
                if (!trimmed.isEmpty()) {
                    statement.execute(trimmed);
                }
            }
        }
    }

    private static void migrateColumns() throws SQLException {
        addColumnIfMissing("products", "category", "ALTER TABLE products ADD COLUMN category TEXT");
        addColumnIfMissing("products", "unit", "ALTER TABLE products ADD COLUMN unit TEXT NOT NULL DEFAULT 'UN'");
        addColumnIfMissing(
                "products",
                "min_quantity",
                "ALTER TABLE products ADD COLUMN min_quantity INTEGER NOT NULL DEFAULT 0"
        );

        addColumnIfMissing("sales", "customer_id", "ALTER TABLE sales ADD COLUMN customer_id INTEGER");
        addColumnIfMissing(
                "sales",
                "payment_method",
                "ALTER TABLE sales ADD COLUMN payment_method TEXT NOT NULL DEFAULT 'DINHEIRO'"
        );
        addColumnIfMissing(
                "sales",
                "amount_paid",
                "ALTER TABLE sales ADD COLUMN amount_paid REAL NOT NULL DEFAULT 0"
        );
        addColumnIfMissing(
                "sales",
                "change_amount",
                "ALTER TABLE sales ADD COLUMN change_amount REAL NOT NULL DEFAULT 0"
        );
        addColumnIfMissing(
                "sales",
                "status",
                "ALTER TABLE sales ADD COLUMN status TEXT NOT NULL DEFAULT 'COMPLETED'"
        );
    }

    private static void addColumnIfMissing(String table, String column, String alterSql) throws SQLException {
        if (tableColumns(table).contains(column)) {
            return;
        }
        try (Statement statement = getConnection().createStatement()) {
            statement.execute(alterSql);
        }
    }

    private static Set<String> tableColumns(String table) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (Statement statement = getConnection().createStatement();
             ResultSet rs = statement.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) {
                columns.add(rs.getString("name"));
            }
        }
        return columns;
    }

    private static void seedAdminIfEmpty() throws SQLException {
        String countSql = "SELECT COUNT(*) FROM users";
        try (Statement statement = getConnection().createStatement();
             ResultSet rs = statement.executeQuery(countSql)) {
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertSql = """
                INSERT INTO users (username, password_hash, role, active, created_at)
                VALUES (?, ?, ?, 1, ?)
                """;
        try (PreparedStatement ps = getConnection().prepareStatement(insertSql)) {
            ps.setString(1, "admin");
            ps.setString(2, PasswordHasher.hash("admin123"));
            ps.setString(3, Role.ADMIN.name());
            ps.setString(4, LocalDateTime.now().toString());
            ps.executeUpdate();
        }
    }
}
