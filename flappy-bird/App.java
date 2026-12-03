import javax.swing.*;

import javax.swing.JFrame;

public class App {
    public static void main(String[] args) {
        int boardWidth = 360;
        int boardHeight = 640;

        JFrame frame = new JFrame("Flappy Bird");
        frame.setSize(boardWidth, boardHeight);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        GamePanel panel2 = GamePanel.getInstance();
        frame.addKeyListener(panel2);

        GamePanel panel = new GamePanel();
        frame.add(panel);
    }
}
