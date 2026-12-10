package org.drivehub.repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public final class TestDb {
    public static final String URL = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1";
    public static final String USER = "sa";
    public static final String PASSWORD = "";

    private TestDb() {
    }

    public static RentalRepository freshRepository() {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
             PreparedStatement stmt = conn.prepareStatement("DROP ALL OBJECTS")) {
            stmt.execute();
        } catch (SQLException e) {
            throw new IllegalStateException("Не удалось очистить тестовую БД", e);
        }
        RentalRepository repository = new RentalRepository(URL, USER, PASSWORD);
        repository.initDatabase();
        return repository;
    }
}
