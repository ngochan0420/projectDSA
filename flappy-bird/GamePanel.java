import java.awt.*;
import java.awt.event.*;
import java.util.List;
import javax.swing.*;

public class GamePanel extends JPanel implements ActionListener, KeyListener {
    static final int WIDTH_PX = 360;
    static final int HEIGHT_PX = 640;

    private final AssetManager assets = new AssetManager();
    private final Player player = new Player();
    private final Pipe pipe = new Pipe(WIDTH_PX, HEIGHT_PX, assets.topPipeImg, assets.bottomPipeImg);
    private final GameManager game = new GameManager(player, pipe);
    private final GameGrid gameGrid = new GameGrid(WIDTH_PX, HEIGHT_PX);
    private final Timer timer = new Timer(20, this);

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH_PX, HEIGHT_PX));
        setFocusable(true);
        addKeyListener(this);
        gameGrid.sync(pipe);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        game.update();
        List<Cell> changed = gameGrid.sync(pipe);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(assets.backgroundImg, 0, 0, WIDTH_PX, HEIGHT_PX, null);
        pipe.draw(g);
        g.drawImage(assets.backgroundImg, 0, Player.GROUND_Y, WIDTH_PX, HEIGHT_PX,
                0, Player.GROUND_Y, WIDTH_PX, HEIGHT_PX, null);
        g.drawImage(assets.birdImg, player.getX(), player.getY(),
                player.getWidth(), player.getHeight(), null);

        g.setColor(new Color(120, 60, 20));    
        g.fillRect(player.getX() - game.getHawkGap(), player.getY(), 34, 24);

        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.drawString("Score: " + game.getScore(), 20, 30);

        if (game.isBirdVisible()) {
        g.drawImage(assets.birdImg, player.getX(), player.getY(),
                    player.getWidth(), player.getHeight(), null);
        }

        if (game.isPlaying() && game.getDangerSeconds() > 0) {
        g.setColor(Color.RED);
        g.drawString("Nguy hiểm: " + game.getDangerSeconds() + "s", 20, 60);
        g.setColor(Color.BLACK);
        }

        if (game.isInMenu()) {
            drawCentered(g, "Nhấn SPACE để chơi", 240);
        } else if (game.isGameOver()) {
            drawCentered(g, "GAME OVER", 220);
            drawCentered(g, "Kỷ lục: " + game.getHighScore(), 255);
            drawCentered(g, "Nhấn SPACE để chơi lại", 290);
        }
    }

    private void drawCentered(Graphics g, String text, int y) {
        int x = (WIDTH_PX - g.getFontMetrics().stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.VK_SPACE) {
            return;
        }
        if (game.isInMenu()) {
            game.startGame();
        } else if (game.isGameOver()) {
            game.restartGame();
        }
        player.jump();
    }

    @Override
    public void keyReleased(KeyEvent e) {}

    @Override
    public void keyTyped(KeyEvent e) {}
}
