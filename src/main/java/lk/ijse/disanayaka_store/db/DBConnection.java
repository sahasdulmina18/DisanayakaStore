package lk.ijse.disanayaka_store.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    final String DB_URL = "jdbc:mysql://localhost:3306/disanayaka_stores";
    final String DB_USERNAME = "root";
    final String DB_PASSWORD = "12345";
    
    private static DBConnection dbconnection;
    private Connection conn;
    
     private DBConnection() throws SQLException {
        conn = DriverManager.getConnection(DB_URL, DB_USERNAME, DB_PASSWORD);
    }
    
    public static DBConnection getInstance() throws SQLException {
        if(dbconnection==null) {
            dbconnection = new DBConnection();
        }
        return dbconnection;
    }
    
    public Connection getConnection() throws SQLException {
        return conn;
    }
}
