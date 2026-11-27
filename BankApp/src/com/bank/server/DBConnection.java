package com.bank.server;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Task 3: Database connectivity using JDBC.
 * Creates connections to the MySQL database "bankdb".
 */
public class DBConnection {

    // ======== CHANGE THESE TWO LINES TO MATCH YOUR MYSQL SETUP ========
    private static final String USER = "root";
    private static final String PASSWORD = "Anmol@321";
    // ==================================================================

    private static final String URL =
            "jdbc:mysql://localhost:3306/bankdb"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC driver not found. "
                    + "Put mysql-connector-j-8.0.33.jar inside the 'lib' folder.");
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
