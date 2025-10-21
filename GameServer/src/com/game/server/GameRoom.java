package com.game.server;

import com.game.model.DifferenceSpot;
import com.game.model.Request;
import java.awt.Point;
import java.util.List;

public class GameRoom {
    private ClientHandler player1, player2, currentPlayer;
    private int score1 = 0, score2 = 0;
    private List<DifferenceSpot> differences;
    private int remainingSpots;

    public GameRoom(ClientHandler player1, ClientHandler player2) {
        this.player1 = player1;
        this.player2 = player2;
        this.currentPlayer = player1;

        this.differences = new DatabaseManager().getDifferencesForLevel(1);
        if (this.differences != null) {
            this.remainingSpots = this.differences.size();
        } else {
            this.remainingSpots = 0;
        }
        
        startGame();
    }

    private void startGame() {
        System.out.println("Game started between " + player1.getLoggedInUsername() + " and " + player2.getLoggedInUsername());
        player1.sendMessage(new Request("START_GAME", new Object[]{player2.getLoggedInUsername(), currentPlayer.getLoggedInUsername()}));
        player2.sendMessage(new Request("START_GAME", new Object[]{player1.getLoggedInUsername(), currentPlayer.getLoggedInUsername()}));
    }

    public synchronized void handlePlayerClick(ClientHandler player, Point clickData) {
        if (player != currentPlayer) {
            player.sendMessage("It's not your turn!");
            return;
        }

        DifferenceSpot foundSpot = null;
        for (DifferenceSpot spot : differences) {
            if (!spot.isFound() && spot.contains(clickData)) {
                foundSpot = spot;
                break;
            }
        }

        if (foundSpot != null) {
            foundSpot.setFound(true);
            remainingSpots--;

            if (player == player1) score1 += 10;
            else score2 += 10;
            
            Object[] resultData = new Object[]{player.getLoggedInUsername(), clickData, player == player1 ? score1 : score2, player == player1 ? score2 : score1};
            broadcast(new Request("CLICK_RESULT_CORRECT", resultData));

            if (remainingSpots == 0) {
                String winner = score1 > score2 ? player1.getLoggedInUsername() : (score2 > score1 ? player2.getLoggedInUsername() : "Draw");
                broadcast(new Request("GAME_END", winner));
            }
        } else {
            switchTurn();
            broadcast(new Request("SWITCH_TURN", currentPlayer.getLoggedInUsername()));
        }
    }
    
    /**
     * Xử lý khi một người chơi đầu hàng.
     * @param surrenderingPlayer Người chơi đã nhấn nút Exit.
     */
    public synchronized void handleSurrender(ClientHandler surrenderingPlayer) {
        System.out.println(surrenderingPlayer.getLoggedInUsername() + " has surrendered.");

        // Xác định người chiến thắng là người còn lại
        ClientHandler winner = (surrenderingPlayer == player1) ? player2 : player1;
        
        // Gửi thông báo kết quả cho cả hai
        broadcast(new Request("GAME_END", winner.getLoggedInUsername()));
    }
    
    private void switchTurn() {
        if (currentPlayer == player1) {
            currentPlayer = player2;
        } else {
            currentPlayer = player1;
        }
    }

    private void broadcast(Request request) {
        player1.sendMessage(request);
        player2.sendMessage(request);
    }
}