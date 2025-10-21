package com.game.server;

import com.game.model.DifferenceSpot;
import com.game.model.User;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;

public class DatabaseManager {
    // --- THAY ĐỔI CÁC THÔNG SỐ NÀY CHO PHÙ HỢP ---
    private static final String DB_URL = "jdbc:mysql://localhost:3306/game_db";
    private static final String USER = "root";
    private static final String PASS = "Hauyk@123"; // 
    // ---------------------------------------------

    public Connection getConnection() {
        Connection conn = null;
        try {
            String dbClass = "com.mysql.cj.jdbc.Driver";
            Class.forName(dbClass);
            conn = DriverManager.getConnection(DB_URL, USER, PASS);
        } catch (ClassNotFoundException | SQLException e) {
            System.err.println("Database connection failed!");
            e.printStackTrace();
        }
        return conn;
    }

    public boolean checkUser(User user) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPassword());
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean registerUser(User user) {
        String checkUserSql = "SELECT id FROM users WHERE username = ?";
        String insertUserSql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (Connection conn = getConnection()) {
            try (PreparedStatement checkStmt = conn.prepareStatement(checkUserSql)) {
                checkStmt.setString(1, user.getUsername());
                if (checkStmt.executeQuery().next()) {
                    return false;
                }
            }
            try (PreparedStatement insertStmt = conn.prepareStatement(insertUserSql)) {
                insertStmt.setString(1, user.getUsername());
                insertStmt.setString(2, user.getPassword());
                int affectedRows = insertStmt.executeUpdate();
                return affectedRows > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<DifferenceSpot> getDifferencesForLevel(int levelId) {
        List<DifferenceSpot> spots = new ArrayList<>();
        String sql = "SELECT differences_data FROM game_levels WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, levelId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                String jsonData = rs.getString("differences_data");
                JSONParser parser = new JSONParser();
                JSONArray jsonArray = (JSONArray) parser.parse(jsonData);
                for (Object obj : jsonArray) {
                    JSONObject spotJson = (JSONObject) obj;
                    long x = (long) spotJson.get("x");
                    long y = (long) spotJson.get("y");
                    long r = (long) spotJson.get("r");
                    spots.add(new DifferenceSpot((int) x, (int) y, (int) r));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return spots;
    }
}