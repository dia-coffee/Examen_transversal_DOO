package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionMySQL {
    private static final String URL =
            "jdbc:mysql://localhost:3306/RutaLimpia";
    private static final String USER = "root";
    private static final String PASSWORD = "1234";
    private ConexionMySQL() {
    }
    public static Connection abrir() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
    public static void cerrar(Connection con) {
        if (con != null) {
            try {
                con.close();
            } catch (SQLException ignored) {
            }
        }
    }
}