package com.game.client;

import com.game.client.control.ClientControl;
import com.game.client.view.LoginView;

public class ClientRun {
    public static void main(String[] args) {
        // Sử dụng EventQueue để đảm bảo các tác vụ giao diện
        // được thực thi trên đúng luồng (Event Dispatch Thread). Đây là một best practice.
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                LoginView view = new LoginView();
                ClientControl control = new ClientControl(view);
                view.setVisible(true); // Hiển thị cửa sổ đăng nhập
            }
        });
    }
}