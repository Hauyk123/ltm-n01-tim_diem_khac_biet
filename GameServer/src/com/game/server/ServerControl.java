package com.game.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;

public class ServerControl {
    // Danh sách để quản lý tất cả các client đang kết nối.
    // Dùng synchronizedList để đảm bảo an toàn khi nhiều luồng cùng truy cập.
    public static List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) {
        int port = 8888;
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server is running on port " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket);
                clients.add(clientHandler); // Thêm client mới vào danh sách
                clientHandler.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
    // Gửi một đối tượng đến tất cả các client đang online.
    public static void broadcast(Object message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.sendMessage(message);
            }
        }
    }
    
    // Xóa một client khỏi danh sách và cập nhật lại cho mọi người.
    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        broadcast(getOnlineUsernames());
    }

    // Lấy danh sách username của những người đã đăng nhập.
    public static List<String> getOnlineUsernames() {
        List<String> onlineUsers = new ArrayList<>();
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.isLoggedIn()) {
                    onlineUsers.add(client.getLoggedInUsername());
                }
            }
        }
        return onlineUsers;
    }

    /**
     * Tìm ClientHandler của một người dùng dựa vào username.
     * @param username Tên người dùng cần tìm.
     * @return ClientHandler tương ứng hoặc null nếu không tìm thấy.
     */
    public static ClientHandler findClientByUsername(String username) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.isLoggedIn() && client.getLoggedInUsername().equals(username)) {
                    return client;
                }
            }
        }
        return null;
    }
}