package com.example.nanonodenexus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Öffnet die SQLite-Datenbank des Spiels. */
public class DBConnection {

    /** Liegt im Benutzerordner, damit Spielstände ein "mvn clean" und einen Ordnerwechsel überstehen. */
    public static Path defaultPath() {
        String override = System.getProperty("nnn.db");
        return override != null ? Path.of(override)
                : Path.of(System.getProperty("user.home"), ".nanonode-nexus", "nexus.db");
    }

    public static Connection connect(Path file) throws SQLException {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Class.forName("org.sqlite.JDBC");
        } catch (IOException | ClassNotFoundException e) {
            throw new SQLException("Cannot open database " + file, e);
        }
        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }
}
