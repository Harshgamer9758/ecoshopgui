package com.blockmart.ecoshopgui.managers;

import com.blockmart.ecoshopgui.EcoShopGUI;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.Bukkit;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;

public class DatabaseManager {

    private final EcoShopGUI plugin;
    private final HikariDataSource dataSource;
    private final ExecutorService executor;

    public DatabaseManager(EcoShopGUI plugin, String databasePath) {
        this.plugin = plugin;
        this.executor = Executors.newCachedThreadPool();

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite:" + databasePath);
        config.setPoolName("EcoShopGUI-Pool");
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setMaxLifetime(1800000);
        config.setIdleTimeout(600000);
        config.setConnectionTimeout(30000);
        this.dataSource = new HikariDataSource(config);
    }

    public void connect() {
        try (Connection conn = getConnection()) {
            plugin.getLogger().info("Successfully connected to the database.");
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not connect to the database: " + e.getMessage());
        }
    }

    public void disconnect() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            executor.shutdown();
            plugin.getLogger().info("Database connection closed.");
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public void createTables() {
        CompletableFuture.runAsync(() -> {
            String createTableSQL = "CREATE TABLE IF NOT EXISTS shop_items (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "display_name TEXT NOT NULL," +
                    "material TEXT NOT NULL," +
                    "amount INTEGER NOT NULL," +
                    "price REAL NOT NULL," +
                    "nbt_data TEXT," +
                    "slot INTEGER UNIQUE NOT NULL");";
            try (Connection conn = getConnection();
                 PreparedStatement stmt = conn.prepareStatement(createTableSQL)) {
                stmt.execute();
                plugin.getLogger().info("Shop items table ensured.");
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Error creating shop items table: " + e.getMessage());
            }
        }, executor);
    }

    public CompletableFuture<Void> executeUpdate(String sql, Object... params) {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Database update error: " + e.getMessage());
            }
        }, executor);
    }

    public <T> CompletableFuture<T> executeQuery(String sql, ResultSetProcessor<T> processor, Object... params) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection conn = getConnection();
                 PreparedStatement ps = conn.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                return processor.process(ps.executeQuery());
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Database query error: " + e.getMessage());
                return null;
            }
        }, executor);
    }

    public interface ResultSetProcessor<T> {
        T process(java.sql.ResultSet resultSet) throws SQLException;
    }
}