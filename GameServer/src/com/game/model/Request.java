// File: com/game/model/Request.java
package com.game.model;

import java.io.Serializable;

// Lớp này cũng phải implement Serializable để gửi qua mạng
public class Request implements Serializable {
    // ID để đảm bảo tương thích khi truyền dữ liệu
    private static final long serialVersionUID = 2L; 
    
    private String action; // Ví dụ: "LOGIN", "REGISTER"
    private Object data;   // Dữ liệu đi kèm, ví dụ: đối tượng User

    public Request(String action, Object data) {
        this.action = action;
        this.data = data;
    }

    public String getAction() {
        return action;
    }

    public Object getData() {
        return data;
    }
}