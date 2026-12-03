package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class ConexionMySQL {

    private static final String URL =
            "jdbc:mysql://127.0.0.1:3306/RUTALIMPIA?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Santiago";
    private static final String USER = "alumno_java";
    private static final String PASSWORD = "duoc2026";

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