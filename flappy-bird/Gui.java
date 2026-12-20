import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class Gui extends JPanel implements ActionListener, KeyListener {
    static final int WIDTH_PX = 360;
    static final int HEIGHT_PX = 640;

    private static final Color BLOCKED_COLOR = new Color(255, 0, 0, 70);
    private static final Color EXPLORED_COLOR = new Color(255, 220, 0, 90);
    private static final Color PATH_COLOR = new Color(0, 200, 0, 160);

    private final AssetManager assets = new AssetManager();
    private final Player player = new Player();
    private final Pipe pipe = new Pipe(WIDTH_PX, HEIGHT_PX, assets.topPipeImg, assets.bottomPipeImg);
    private final Simulation sim = new Simulation(player, pipe, new ReplanCheckPathFinder());
    private final Timer timer = new Timer(20, this);
    private boolean debug = false;

    public Gui() {
        setPreferredSize(new Dimension(WIDTH_PX, HEIGHT_PX));
        setFocusable(true);
        addKeyListener(this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        sim.update();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        GameManager game = sim.getGame();

        g.drawImage(assets.backgroundImg, 0, 0, WIDTH_PX, HEIGHT_PX, null);
        pipe.draw(g);
        g.drawImage(assets.backgroundImg, 0, Player.GROUND_Y, WIDTH_PX, HEIGHT_PX,
                0, Player.GROUND_Y, WIDTH_PX, HEIGHT_PX, null);

        if (debug) {
            drawDebug(g);
        }
        drawHawk(g);
        if (game.isBirdVisible()) {
            g.drawImage(assets.birdImg, player.getX(), player.getY(),
                    player.getWidth(), player.getHeight(), null);
        }
        drawTexts(g, game);
        drawWarning(g);
        if (debug) {
            drawStats(g);
        }
    }

    private void drawHawk(Graphics g) {
        GameManager game = sim.getGame();
        if (game.isGameOver() && game.getHawkGap() == 0) {
            g.drawImage(assets.hawkImg, player.getX() - 13, player.getY() - 18, 50, 50, null);
            return;
        }
        if (game.getDangerSeconds() <= 0 || !sim.isHawkActive()) {
            return;
        }
        Cell c = sim.getHawk().getCell();
        if (sim.getGameGrid().grid.isBlocked(c.x(), c.y())) {
            return;
        }
        int x = c.x() * GameGrid.CELL_SIZE;
        int y = c.y() * GameGrid.CELL_SIZE;
        g.drawImage(assets.hawkImg, x - 2, y - 2, 60, 60, null);
    }

    private void drawTexts(Graphics g, GameManager game) {
        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.drawString("Score: " + game.getScore(), 20, 30);

        if (game.isPlaying() && game.getDangerSeconds() > 0) {
            g.setColor(Color.RED);
            g.drawString("DANGER!! " + game.getDangerSeconds() + "s", 20, 60);
            g.setColor(Color.BLACK);
        }

        if (game.isInMenu()) {
            drawCentered(g, "Press SPACE to start", 240);
            drawCentered(g, "Press G: debug view", 275);
        }
        else if (game.isGameOver()) {
            drawCentered(g, "GAME OVER", 220);
            drawCentered(g, "Best: " + game.getHighScore(), 255);
            drawCentered(g, "Press SPACE to start again.", 290);
        }
    }

    private void drawCentered(Graphics g, String text, int y) {
        int x = (WIDTH_PX - g.getFontMetrics().stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    private void drawDebug(Graphics g) {
        Grid grid = sim.getGameGrid().grid;

        for (int y = 0; y < grid.height; y++) {
            for (int x = 0; x < grid.width; x++) {
                if (grid.isBlocked(x, y)) {
                    fillCell(g, x, y, BLOCKED_COLOR);
                }
            }
        }

        PathResult result = sim.getLastResult();
        if (result != null) {
            for (Cell c : result.explored) {
                fillCell(g, c.x(), c.y(), EXPLORED_COLOR);
            }
        }

        for (Cell c : sim.getHawk().getPath()) {
            fillCell(g, c.x(), c.y(), PATH_COLOR);
        }
    }

    private void fillCell(Graphics g, int cx, int cy, Color color) {
        g.setColor(color);
        g.fillRect(cx * GameGrid.CELL_SIZE, cy * GameGrid.CELL_SIZE,
                GameGrid.CELL_SIZE, GameGrid.CELL_SIZE);
    }

    private void drawStats(Graphics g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, HEIGHT_PX - 55, WIDTH_PX, 55);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 12));

        PathResult r = sim.getLastResult();
        String line1;
        if (r == null) {
            line1 = "No path searched yet";
        } else if (!r.found) {
            line1 = "No path found";
        } else {
            line1 = "Cost: " + r.totalCost + " | Expanded: " + r.expanded
                    + (r.expanded == 0 ? " (reused)" : "")
                    + " | Time: " + String.format("%.3f", r.nanos / 1_000_000.0) + " ms";
        }
        g.drawString(line1, 10, HEIGHT_PX - 35);
        g.drawString("Searches: " + sim.getRequestCount() + " / "
                + sim.getFrameCount() + " frames", 10, HEIGHT_PX - 15);
    }

    private void drawWarning(Graphics g) {
        FrameScheduler.FrameReport report = sim.getLastReport();
        if (report != null && report.overBudget) {
            g.setColor(Color.RED);
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.drawString("FRAME BUDGET EXCEEDED (deferred: " + report.deferred + ")", 20, 85);
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_G) {
            debug = !debug;
            return;
        }
        if (e.getKeyCode() != KeyEvent.VK_SPACE) {
            return;
        }
        GameManager game = sim.getGame();
        if (game.isInMenu()) {
            game.startGame();
        } else if (game.isGameOver()) {
            game.restartGame();
        }
        player.jump();
    }

    @Override
    public void keyReleased(KeyEvent e) {
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
