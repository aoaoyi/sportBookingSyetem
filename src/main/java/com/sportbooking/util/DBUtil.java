package com.sportbooking.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * One place for the database connection settings.
 * Every DAO gets its connection from here:
 *
 *     try (Connection conn = DBUtil.getConnection()) { ... }
 *
 * Each team member only needs to change USER / PASSWORD below
 * to match their own MySQL installation.
 */
public class DBUtil {

    private static final String URL =
            "jdbc:mysql://localhost:3306/sportbooking"
            + "?useSSL=false"
            + "&allowPublicKeyRetrieval=true"
            + "&serverTimezone=Asia/Kuala_Lumpur"
            + "&characterEncoding=UTF-8";

    private static final String USER = "root";
    private static final String PASSWORD = "your_mysql_password";   // <-- change to your own

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException(
                    "MySQL driver not found. Put mysql-connector-j-x.x.x.jar into src/main/webapp/WEB-INF/lib", e);
        }
    }

    private DBUtil() {}

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
