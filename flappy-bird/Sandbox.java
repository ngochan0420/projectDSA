import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Random;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class Sandbox extends JPanel {
    static final int COLS = 40;
    static final int ROWS = 28;
    static final int CELL = 20;
    private static final int SWAMP_COST = 4;
    private static final int WALK_EVERY_TICKS = 4;

    private enum Tool { WALL, SWAMP, ERASE, START, GOAL }

    private final Grid grid = new Grid(COLS, ROWS);
    private final DijkstraPathFinder reference = new DijkstraPathFinder();
    private PathFinder finder;
    private Cell start = new Cell(2, 2);
    private Cell goal = new Cell(COLS - 3, ROWS - 3);
    private PathResult result = new PathResult();
    private PathResult referenceResult = new PathResult();
    private Tool tool = Tool.WALL;
    private int shown;
    private boolean playing = true;
    private boolean walking;
    private int searches;
    private long walkedCost;
    private int ticks;
    private Cell lastPainted;

    private final Timer timer = new Timer(40, e -> tick());
    private final Canvas canvas = new Canvas();
    private final JLabel info1 = new JLabel(" ");
    private final JLabel info2 = new JLabel(" ");
    private final JSlider speed = new JSlider(1, 80, 10);
    private final JButton playButton = new JButton("Pause");
    private final JToggleButton walkButton = new JToggleButton("NPC walk");
    private final JComboBox<String> algoBox = new JComboBox<>(new String[] {
        "A*", "Dijkstra", "A* (PriorityQueue)", "Replan Check (A*)"});

    public Sandbox() {
        setLayout(new BorderLayout());
        add(buildControls(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        JPanel south = new JPanel(new java.awt.GridLayout(2, 1));
        south.add(info1);
        south.add(info2);
        add(south, BorderLayout.SOUTH);
        selectAlgorithm(0);
        recompute(true);
        timer.start();
    }

    private JPanel buildControls() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        ButtonGroup group = new ButtonGroup();
        for (Tool t : Tool.values()) {
            JToggleButton b = new JToggleButton(label(t), t == Tool.WALL);
            b.addActionListener(e -> tool = t);
            group.add(b);
            bar.add(b);
        }
        bar.add(algoBox);
        algoBox.addActionListener(e -> {
            selectAlgorithm(algoBox.getSelectedIndex());
            recompute(true);
        });
        playButton.addActionListener(e -> {
            playing = !playing;
            playButton.setText(playing ? "Pause" : "Play");
        });
        bar.add(playButton);
        JButton step = new JButton("Step");
        step.addActionListener(e -> {
            playing = false;
            playButton.setText("Play");
            if (shown < result.explored.size()) {
                shown++;
            }
            refresh();
        });
        bar.add(step);
        JButton skip = new JButton("Skip");
        skip.addActionListener(e -> {
            shown = result.explored.size();
            refresh();
        });
        bar.add(skip);
        walkButton.addActionListener(e -> walking = walkButton.isSelected());
        bar.add(walkButton);
        bar.add(new JLabel("Speed"));
        bar.add(speed);
        JButton random = new JButton("Random");
        random.addActionListener(e -> randomMap());
        bar.add(random);
        JButton clear = new JButton("Clear");
        clear.addActionListener(e -> clearMap());
        bar.add(clear);
        return bar;
    }

    private static String label(Tool t) {
        switch (t) {
            case WALL: return "Wall";
            case SWAMP: return "Swamp (4)";
            case ERASE: return "Erase";
            case START: return "Set start";
            default: return "Set goal";
        }
    }

    private void selectAlgorithm(int index) {
        switch (index) {
            case 1:
                finder = new DijkstraPathFinder();
                break;
            case 2:
                AStarPathFinder pq = new AStarPathFinder();
                pq.useJavaQueue = true;
                finder = pq;
                break;
            case 3:
                finder = new ReplanCheckPathFinder();
                break;
            default:
                finder = new AStarPathFinder();
        }
    }

    private void recompute(boolean animate) {
        result = finder.route(grid, start, goal);
        referenceResult = reference.route(grid, start, goal);
        searches++;
        shown = animate ? 0 : result.explored.size();
        refresh();
    }

    private void tick() {
        ticks++;
        int total = result.explored.size();
        if (playing && shown < total) {
            shown = Math.min(total, shown + speed.getValue());
        } else if (walking && shown >= total && ticks % WALK_EVERY_TICKS == 0) {
            walkStep();
        }
        refresh();
    }

    private void walkStep() {
        if (!result.found || result.path.size() < 2) {
            walking = false;
            walkButton.setSelected(false);
            return;
        }
        Cell next = result.path.get(1);
        walkedCost += grid.cost[next.y()][next.x()];
        start = next;
        recompute(false);
    }

    private void refresh() {
        updateInfo();
        canvas.repaint();
    }

    private void updateInfo() {
        String cost = result.found ? String.valueOf(result.totalCost) : "NO PATH";
        info1.setText(String.format("%s | Cost: %s | Expanded: %d (shown %d) | Time: %.3f ms",
                finder.name(), cost, result.expanded, shown, result.nanos / 1e6));
        boolean same = result.found == referenceResult.found
                && (!result.found || result.totalCost == referenceResult.totalCost);
        String refCost = referenceResult.found ? String.valueOf(referenceResult.totalCost) : "NO PATH";
        info2.setText("Dijkstra reference: " + refCost + " -> " + (same ? "OK" : "MISMATCH")
                + " | Searches: " + searches + " | Walked cost: " + walkedCost);
    }

    private void applyAt(int x, int y) {
        if (x < 0 || y < 0 || x >= COLS || y >= ROWS) {
            return;
        }
        Cell c = new Cell(x, y);
        if (c.equals(lastPainted)) {
            return;
        }
        lastPainted = c;
        boolean special = c.equals(start) || c.equals(goal);
        switch (tool) {
            case WALL:
                if (special || grid.isBlocked(x, y)) {
                    return;
                }
                grid.block(x, y);
                break;
            case SWAMP:
                if (grid.cost[y][x] == SWAMP_COST) {
                    return;
                }
                grid.unblock(x, y, SWAMP_COST);
                break;
            case ERASE:
                if (grid.cost[y][x] == 1) {
                    return;
                }
                grid.unblock(x, y, 1);
                break;
            case START:
                if (grid.isBlocked(x, y) || c.equals(goal)) {
                    return;
                }
                start = c;
                walkedCost = 0;
                recompute(true);
                return;
            default:
                if (grid.isBlocked(x, y) || c.equals(start)) {
                    return;
                }
                goal = c;
                recompute(true);
                return;
        }
        finder.onCellChanged(grid, c);
        recompute(true);
    }

    private void randomMap() {
        Random rnd = new Random();
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                int r = rnd.nextInt(100);
                if (r < 25) {
                    grid.block(x, y);
                } else if (r < 37) {
                    grid.unblock(x, y, SWAMP_COST);
                } else {
                    grid.unblock(x, y, 1);
                }
            }
        }
        grid.unblock(start.x(), start.y(), 1);
        grid.unblock(goal.x(), goal.y(), 1);
        selectAlgorithm(algoBox.getSelectedIndex());
        walkedCost = 0;
        recompute(true);
    }

    private void clearMap() {
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                grid.unblock(x, y, 1);
            }
        }
        selectAlgorithm(algoBox.getSelectedIndex());
        walkedCost = 0;
        recompute(true);
    }

    private final class Canvas extends JPanel {
        Canvas() {
            setPreferredSize(new Dimension(COLS * CELL, ROWS * CELL));
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    lastPainted = null;
                    applyAt(e.getX() / CELL, e.getY() / CELL);
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (tool != Tool.START && tool != Tool.GOAL) {
                        applyAt(e.getX() / CELL, e.getY() / CELL);
                    }
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int y = 0; y < ROWS; y++) {
                for (int x = 0; x < COLS; x++) {
                    int c = grid.cost[y][x];
                    if (c == Grid.BLOCKED) {
                        g.setColor(new Color(45, 45, 50));
                    } else if (c > 1) {
                        g.setColor(new Color(176, 146, 96));
                    } else {
                        g.setColor(new Color(236, 241, 246));
                    }
                    g.fillRect(x * CELL, y * CELL, CELL, CELL);
                }
            }
            List<Cell> explored = result.explored;
            for (int i = 0; i < shown && i < explored.size(); i++) {
                Cell c = explored.get(i);
                g.setColor(i == shown - 1 ? new Color(255, 140, 0, 220) : new Color(255, 225, 90, 170));
                g.fillRect(c.x() * CELL, c.y() * CELL, CELL, CELL);
            }
            boolean complete = shown >= explored.size();
            if (complete && result.found) {
                g.setColor(new Color(40, 190, 90, 210));
                for (Cell c : result.path) {
                    g.fillRect(c.x() * CELL + 4, c.y() * CELL + 4, CELL - 8, CELL - 8);
                }
            }
            g.setColor(new Color(120, 120, 120, 70));
            for (int x = 0; x <= COLS; x++) {
                g.drawLine(x * CELL, 0, x * CELL, ROWS * CELL);
            }
            for (int y = 0; y <= ROWS; y++) {
                g.drawLine(0, y * CELL, COLS * CELL, y * CELL);
            }
            g.setStroke(new BasicStroke(2));
            g.setColor(new Color(30, 90, 220));
            g.fillOval(start.x() * CELL + 2, start.y() * CELL + 2, CELL - 4, CELL - 4);
            g.setColor(new Color(220, 40, 40));
            g.fillOval(goal.x() * CELL + 2, goal.y() * CELL + 2, CELL - 4, CELL - 4);
            if (complete && !result.found) {
                g.setFont(new Font("Arial", Font.BOLD, 36));
                g.setColor(new Color(220, 30, 30));
                g.drawString("NO PATH", COLS * CELL / 2 - 80, ROWS * CELL / 2);
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("NPC Pathfinding Sandbox");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new Sandbox());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
