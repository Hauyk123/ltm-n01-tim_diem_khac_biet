package com.game.client.control;

import com.game.client.view.GameView;
import com.game.client.view.LobbyView;
import com.game.client.view.LoginView;
import com.game.model.Request;
import com.game.model.User;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.List;
import javax.swing.SwingUtilities;

public class ClientControl {
    private LoginView loginView;
    private LobbyView lobbyView;
    private GameView gameView;
    private Socket clientSocket;
    private String serverHost = "localhost";
    private int serverPort = 8888;
    private ObjectOutputStream oos;
    private String loggedInUsername;

    public ClientControl(LoginView view) {
        this.loginView = view;
        loginView.addLoginListener(new LoginListener());
        loginView.addRegisterListener(new RegisterListener());
        connectToServer();
    }

    private void connectToServer() {
        try {
            clientSocket = new Socket(serverHost, serverPort);
            oos = new ObjectOutputStream(clientSocket.getOutputStream());
            Thread listenerThread = new Thread(new ServerListener());
            listenerThread.start();
        } catch (Exception e) {
            loginView.showMessage("Error: Cannot connect to the server.");
            e.printStackTrace();
        }
    }

    private void sendRequest(Request request) {
        try {
            if (oos != null) {
                oos.writeObject(request);
                oos.flush();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    class LoginListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            User user = loginView.getUser();
            if (user.getUsername().isEmpty() || user.getPassword().isEmpty()) {
                loginView.showMessage("Username and Password cannot be empty.");
                return;
            }
            loggedInUsername = user.getUsername();
            sendRequest(new Request("LOGIN", user));
        }
    }

    class RegisterListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            User user = loginView.getUser();
            if (user.getUsername().isEmpty() || user.getPassword().isEmpty()) {
                loginView.showMessage("Username and Password cannot be empty.");
                return;
            }
            sendRequest(new Request("REGISTER", user));
        }
    }

    class ChallengeListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            String opponent = lobbyView.getSelectedUser();
            if (opponent == null || opponent.isEmpty()) {
                lobbyView.showMessage("Please select a player to challenge.");
                return;
            }
            if (opponent.equals(loggedInUsername)) {
                lobbyView.showMessage("You cannot challenge yourself.");
                return;
            }
            sendRequest(new Request("CHALLENGE", opponent));
            lobbyView.showMessage("Challenge sent to " + opponent);
        }
    }
    
    class ImageClickListener extends MouseAdapter {
        @Override
        public void mouseClicked(MouseEvent e) {
            Point clickPoint = e.getPoint();
            sendRequest(new Request("CLICK", clickPoint));
        }
    }
    
    class ExitListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (gameView != null) {
                boolean confirm = gameView.showExitConfirmation();
                if (confirm) {
                    gameView.dispose();
                    sendRequest(new Request("SURRENDER", null));
                    
                    if (lobbyView == null || !lobbyView.isVisible()) {
                        lobbyView = new LobbyView();
                        lobbyView.addChallengeListener(new ChallengeListener());
                        lobbyView.setVisible(true);
                    }
                }
            }
        }
    }

    class ServerListener implements Runnable {
        private ObjectInputStream ois;

        @Override
        public void run() {
            try {
                ois = new ObjectInputStream(clientSocket.getInputStream());
                while (true) {
                    final Object response = ois.readObject();
                    SwingUtilities.invokeLater(() -> handleServerResponse(response));
                }
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    if (loginView.isVisible()) loginView.showMessage("Disconnected from server.");
                    else if (lobbyView != null && lobbyView.isVisible()) lobbyView.showMessage("Disconnected from server.");
                    else if (gameView != null && gameView.isVisible()) gameView.showMessage("Disconnected from server.");
                });
            }
        }

        private void handleServerResponse(Object response) {
            if (response instanceof String) {
                handleStringResponse((String) response);
            } else if (response instanceof List) {
                handleListResponse((List<?>) response);
            } else if (response instanceof Request) {
                handleRequestResponse((Request) response);
            }
        }
        
        private void handleStringResponse(String message) {
            if (message.equals("LOGIN_SUCCESS")) {
                loginView.dispose();
                lobbyView = new LobbyView();
                lobbyView.addChallengeListener(new ChallengeListener());
                lobbyView.setVisible(true);
            } else {
                if (loginView.isVisible()) loginView.showMessage(message);
                else if (lobbyView != null && lobbyView.isVisible()) lobbyView.showMessage(message);
            }
        }
        
        private void handleListResponse(List<?> list) {
            if (lobbyView != null && !list.isEmpty() && list.get(0) instanceof String) {
                lobbyView.updateOnlineUsers((List<String>) list);
            }
        }
        
        private void handleRequestResponse(Request request) {
            String action = request.getAction();
            
            if ("CHALLENGE_INVITATION".equals(action)) {
                String challengerName = (String) request.getData();
                boolean accepted = lobbyView.showChallengeConfirmation(challengerName);
                String answer = accepted ? "YES" : "NO";
                sendRequest(new Request("CHALLENGE_RESPONSE", new Object[]{challengerName, answer}));
            } 
            else if ("START_GAME".equals(action)) {
                if (lobbyView != null) lobbyView.dispose();
                
                Object[] data = (Object[]) request.getData();
                String opponentName = (String) data[0];
                String firstPlayer = (String) data[1];

                gameView = new GameView();
                gameView.setPlayerNames(loggedInUsername, opponentName);
                gameView.updateTurnInfo(firstPlayer + " goes first.");
                gameView.addImageClickListener(new ImageClickListener());
                gameView.addExitListener(new ExitListener());
                gameView.setVisible(true);
            }
            else if ("CLICK_RESULT_CORRECT".equals(action)) {
                Object[] data = (Object[]) request.getData();
                String clickerUsername = (String) data[0];
                Point point = (Point) data[1];
                int scoreClicker = (int) data[2];
                int scoreOther = (int) data[3];

                if (gameView != null) {
                    gameView.markCorrectPoint(clickerUsername, point);
                    if (clickerUsername.equals(loggedInUsername)) {
                        gameView.updateScores(scoreClicker, scoreOther);
                    } else {
                        gameView.updateScores(scoreOther, scoreClicker);
                    }
                }
            }
            else if ("SWITCH_TURN".equals(action)) {
                String currentPlayer = (String) request.getData();
                if (gameView != null) {
                    gameView.updateTurnInfo(currentPlayer + "'s turn.");
                }
            }
            else if ("GAME_END".equals(action)) {
                String result = (String) request.getData();
                if (gameView != null) {
                    String message = "Game Over! ";
                    if (result.equals("Draw")) {
                        message += "It's a draw.";
                    } else {
                        message += "Winner is " + result;
                    }
                    gameView.showMessage(message);
                }
            }
        }
    }
}