import java.util.Random;

class ReplanExperiment {
    enum Scenario {
        RANDOM_ANYWHERE("Random cell changes anywhere"),
        HIT_PATH("Block a cell on the path"),
        OPEN_ONLY("Only open blocked cells"),
        GOAL_MOVES("Bird moves every step"),
        HAWK_WALKS("Hawk walks along path + random changes");

        final String label;

        Scenario(String label) {
            this.label = label;
        }
    }

    static class Stats {
        long nanos;
        long expanded;
        int replans;
    }

    public static void main(String[] args) {
        int[] sizes = {50, 100, 300};
        int steps = 300;

        for (Scenario s : Scenario.values()) {
            run(s, 50, 50, 7);
        }
        System.out.println("size,scenario,method,replans,total expanded,total time (ms),wrong cost");
        for (int n : sizes) {
            for (Scenario s : Scenario.values()) {
                Stats[] st = run(s, n, steps, 1);
                print(n, s, "Full", st[0], st[2].replans);
                print(n, s, "Check", st[1], st[2].replans);
            }
        }
        gameLike();
    }

    private static void print(int n, Scenario s, String who, Stats st, int wrong) {
        System.out.printf("%dx%d,%s,%s,%d,%d,%.2f,%d%n", n, n, s.label, who, st.replans, st.expanded,
                st.nanos / 1e6, wrong);
    }

    static Stats[] run(Scenario sc, int n, int steps, long seed) {
        Random r = new Random(seed);
        Grid g = new Grid(n, n);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (r.nextInt(100) < 20) {
                    g.block(x, y);
                }
            }
        }
        Cell start = new Cell(0, 0), goal = new Cell(n - 1, n - 1);
        g.unblock(0, 0, 1);
        g.unblock(n - 1, n - 1, 1);

        ReplanFullPathFinder full = new ReplanFullPathFinder();
        ReplanCheckPathFinder check = new ReplanCheckPathFinder();
        full.setRecordExplored(false);
        check.setRecordExplored(false);
        DijkstraPathFinder ref = new DijkstraPathFinder();
        ref.recordExplored = false;
        Stats sf = new Stats(), sc2 = new Stats(), wrong = new Stats();
        Cell prevBlocked = null;

        PathResult last = full.route(g, start, goal);
        check.route(g, start, goal);
        full.replanCount = 0;
        check.replanCount = 0;

        for (int k = 0; k < steps; k++) {
            switch (sc) {
                case RANDOM_ANYWHERE -> toggle(g, full, check, new Cell(r.nextInt(n), r.nextInt(n)));
                case HIT_PATH -> {
                    if (prevBlocked != null) {
                        set(g, full, check, prevBlocked, 1);
                        prevBlocked = null;
                    }
                    if (last.found && last.path.size() > 2) {
                        Cell c = last.path.get(1 + r.nextInt(last.path.size() - 2));
                        set(g, full, check, c, Grid.BLOCKED);
                        prevBlocked = c;
                    } else {
                        toggle(g, full, check, new Cell(r.nextInt(n), r.nextInt(n)));
                    }
                }
                case OPEN_ONLY -> {
                    Cell c = new Cell(r.nextInt(n), r.nextInt(n));
                    if (g.isBlocked(c.x(), c.y())) {
                        set(g, full, check, c, 1);
                    }
                }
                case GOAL_MOVES -> {
                    toggle(g, full, check, new Cell(r.nextInt(n), r.nextInt(n)));

                    for (int tries = 0; tries < 8; tries++) {
                        int d = r.nextInt(4);
                        Cell next = new Cell(goal.x() + (d == 0 ? 1 : d == 1 ? -1 : 0), goal.y() + (d == 2 ? 1 : d == 3 ? -1 : 0));
                        if (!g.isBlocked(next.x(), next.y())) {
                            goal = next;
                            break;
                        }
                    }
                }
                case HAWK_WALKS -> {
                    if (last.found && last.path.size() > 1) {
                        start = last.path.get(1);
                    }
                    if (k % 2 == 0) {
                        toggle(g, full, check, new Cell(r.nextInt(n), r.nextInt(n)));
                    }
                }
            }
            if (g.isBlocked(start.x(), start.y()) || g.isBlocked(goal.x(), goal.y())) {
                g.unblock(start.x(), start.y(), 1);
                g.unblock(goal.x(), goal.y(), 1);
                full.onCellChanged(g, start);
                check.onCellChanged(g, start);
                full.onCellChanged(g, goal);
                check.onCellChanged(g, goal);
            }
            PathResult a = full.route(g, start, goal);
            PathResult b = check.route(g, start, goal);
            sf.nanos += a.nanos;
            sf.expanded += a.expanded;
            sc2.nanos += b.nanos;
            sc2.expanded += b.expanded;
            PathResult d = ref.route(g, start, goal);
            if (a.totalCost != d.totalCost || b.totalCost != d.totalCost) {
                wrong.replans++;
            }
            last = b;
        }
        sf.replans = full.replanCount;
        sc2.replans = check.replanCount;
        return new Stats[] {sf, sc2, wrong};
    }

    private static void toggle(Grid g, PathFinder a, PathFinder b, Cell c) {
        set(g, a, b, c, g.isBlocked(c.x(), c.y()) ? 1 : Grid.BLOCKED);
    }

    private static void set(Grid g, PathFinder a, PathFinder b, Cell c, int cost) {
        if (cost == Grid.BLOCKED) {
            g.block(c.x(), c.y());
        } else {
            g.unblock(c.x(), c.y(), cost);
        }
        a.onCellChanged(g, c);
        b.onCellChanged(g, c);
    }

    private static void gameLike() {
        GameGrid gg = new GameGrid(GamePanel.WIDTH_PX, GamePanel.HEIGHT_PX);
        Pipe pipe = new Pipe(GamePanel.WIDTH_PX, GamePanel.HEIGHT_PX, null, null);
        pipe.rand = new Random(3);
        pipe.reset();
        gg.sync(pipe);
        ReplanFullPathFinder full = new ReplanFullPathFinder();
        ReplanCheckPathFinder check = new ReplanCheckPathFinder();
        Stats sf = new Stats(), sc = new Stats();
        int wrong = 0;
        DijkstraPathFinder ref = new DijkstraPathFinder();
        for (int frame = 0; frame < 3000; frame++) {
            pipe.update();
            for (Cell c : gg.sync(pipe)) {
                full.onCellChanged(gg.grid, c);
                check.onCellChanged(gg.grid, c);
            }
            int birdY = 300 + (int) (120 * Math.sin(frame / 25.0));
            Cell goal = gg.cellAt(Player.X + Player.WIDTH / 2, birdY);
            Cell start = gg.cellAt(10, birdY + 40);
            PathResult a = full.route(gg.grid, start, goal);
            PathResult b = check.route(gg.grid, start, goal);
            sf.nanos += a.nanos;
            sf.expanded += a.expanded;
            sc.nanos += b.nanos;
            sc.expanded += b.expanded;
            if (a.totalCost != b.totalCost || a.totalCost != ref.route(gg.grid, start, goal).totalCost) {
                wrong++;
            }
        }
        System.out.printf("18x32 (game),Pipe slides + bird flies,Full,%d,%d,%.2f,%d%n", full.replanCount, sf.expanded, sf.nanos / 1e6, wrong);
        System.out.printf("18x32 (game),Pipe slides + bird flies,Check,%d,%d,%.2f,%d%n", check.replanCount, sc.expanded, sc.nanos / 1e6, wrong);
    }
}
