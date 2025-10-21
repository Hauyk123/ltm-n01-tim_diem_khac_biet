package com.game.server;

import com.game.model.Request;
import com.game.model.User;
import java.awt.Point;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler extends Thread {
    private Socket clientSocket;
    private DatabaseManager dbManager;
    private ObjectOutputStream oos;
    private User loggedInUser;
    private GameRoom gameRoom;

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
        this.dbManager = new DatabaseManager();
    }

    @Override
    public void run() {
        try {
            this.oos = new ObjectOutputStream(clientSocket.getOutputStream());
            ObjectInputStream ois = new ObjectInputStream(clientSocket.getInputStream());
            
            while (true) {
                Request request = (Request) ois.readObject();
                String action = request.getAction();
                
                if ("LOGIN".equals(action)) {
                    User user = (User) request.getData();
                    if (dbManager.checkUser(user)) {
                        this.loggedInUser = user;
                        sendMessage("LOGIN_SUCCESS");
                        ServerControl.broadcast(ServerControl.getOnlineUsernames());
                    } else {
                        sendMessage("Invalid username or password.");
                    }
                } 
                else if ("REGISTER".equals(action)) {
                    User user = (User) request.getData();
                     if (dbManager.registerUser(user)) {
                        sendMessage("Registration successful!");
                    } else {
                        sendMessage("Registration failed. Username may already exist.");
                    }
                }
                else if ("CHALLENGE".equals(action)) {
                    String opponentUsername = (String) request.getData();
                    ClientHandler opponentHandler = ServerControl.findClientByUsername(opponentUsername);
                    if (opponentHandler != null) {
                        Request challengeInvitation = new Request("CHALLENGE_INVITATION", this.getLoggedInUsername());
                        opponentHandler.sendMessage(challengeInvitation);
                    }
                } 
                else if ("CHALLENGE_RESPONSE".equals(action)) {
                    Object[] responseData = (Object[]) request.getData();
                    String challengerUsername = (String) responseData[0];
                    String answer = (String) responseData[1];
                    ClientHandler challengerHandler = ServerControl.findClientByUsername(challengerUsername);
                    if (challengerHandler != null) {
                        if ("YES".equals(answer)) {
                            GameRoom newGameRoom = new GameRoom(challengerHandler, this);
                            this.setGameRoom(newGameRoom);
                            challengerHandler.setGameRoom(newGameRoom);
                        } else {
                            challengerHandler.sendMessage(this.getLoggedInUsername() + " rejected your challenge.");
                        }
                    }
                }
                else if ("CLICK".equals(action)) {
                    if (this.gameRoom != null) {
                        this.gameRoom.handlePlayerClick(this, (Point) request.getData());
                    }
                }
                // THÊM KHỐI LỆNH MỚI NÀY
                else if ("SURRENDER".equals(action)) {
                    if (this.gameRoom != null) {
                        this.gameRoom.handleSurrender(this);
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Client disconnected: " + clientSocket.getInetAddress().getHostAddress());
            // Nếu người chơi đang trong trận mà thoát đột ngột, cũng xử lý như đầu hàng
            if (this.gameRoom != null) {
                this.gameRoom.handleSurrender(this);
            }
            ServerControl.removeClient(this);
        }
    }
    
    public void setGameRoom(GameRoom room) {
        this.gameRoom = room;
    }
    
    public void sendMessage(Object message) {
        try {
            if (oos != null) {
                oos.writeObject(message);
                oos.flush();
            }
        } catch (IOException e) {
            // Client có thể đã ngắt kết nối
        }
    }
    
    public boolean isLoggedIn() {
        return loggedInUser != null;
    }
    
    public String getLoggedInUsername() {
        return loggedInUser != null ? loggedInUser.getUsername() : "";
    }
}