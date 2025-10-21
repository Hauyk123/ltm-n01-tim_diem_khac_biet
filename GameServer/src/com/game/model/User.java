package com.game.model;

import java.io.Serializable; // Bắt buộc để gửi đối tượng qua mạng

public class User implements Serializable {
    // ID để đảm bảo tương thích khi truyền dữ liệu
    private static final long serialVersionUID = 1L; 
    
    private String username;
    private String password;

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    // Các hàm getter và setter
    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}