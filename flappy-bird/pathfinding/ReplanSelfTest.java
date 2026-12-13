import java.util.List;
import java.util.Random;

class ReplanSelfTest {
    private static int failures;
    private static int checks;

    public static void main(String[] args) {
        edgeCases();
        randomTrials(500, 100, new Random(42));
        System.out.println("Checked " + checks + " times, " + failures + " failures");
        if (failures > 0) {
            System.exit(1);
        }
    }

    private static void edgeCases() {
        Grid g = new Grid(5, 5);
        expectSame("start = goal", g, new Cell(2, 2), new Cell(2, 2));

        Grid wall = MapLoader.parseAscii(List.of(
                "..#..",
                "..#..",
                "..#.."));
        ReplanFullPathFinder full = new ReplanFullPathFinder();
        ReplanCheckPathFinder check = new ReplanCheckPathFinder();
        Cell s = new Cell(0, 0), t = new Cell(4, 0);
        compare("no path", wall, full, check, s, t);
        change(wall, full, check, new Cell(2, 1), 1);
        compare("open wall -> path exists", wall, full, check, s, t);

        change(wall, full, check, new Cell(2, 1), Grid.BLOCKED);
        compare("block again -> path lost", wall, full, check, s, t);

        Grid detour = MapLoader.parseAscii(List.of(
                ".......",
                ".#####.",
                "......."));
        full = new ReplanFullPathFinder();
        check = new ReplanCheckPathFinder();
        s = new Cell(0, 1);
        t = new Cell(6, 1);
        compare("detour", detour, full, check, s, t);
        change(detour, full, check, new Cell(3, 1), 9);
        compare("open expensive cell (not cheaper)", detour, full, check, s, t);
        change(detour, full, check, new Cell(3, 1), 1);
        change(detour, full, check, new Cell(2, 1), 1);
        change(detour, full, check, new Cell(4, 1), 1);
        change(detour, full, check, new Cell(1, 1), 1);
        change(detour, full, check, new Cell(5, 1), 1);
        compare("open cheap shortcut", detour, full, check, s, t);

        change(detour, full, check, new Cell(3, 1), 9);
        compare("cost increase on path cell", detour, full, check, s, t);

        change(detour, full, check, s, Grid.BLOCKED);
        compare("start cell blocked", detour, full, check, s, t);
    }

    private static void randomTrials(int trials, int changesPerTrial, Random r) {
        for (int trial = 0; trial < trials; trial++) {
            int w = 5 + r.nextInt(30), h = 5 + r.nextInt(30);
            Grid g = new Grid(w, h);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (r.nextInt(100) < 25) {
                        g.block(x, y);
                    } else {
                        g.unblock(x, y, 1 + r.nextInt(5));
                    }
                }
            }
            Cell start = new Cell(r.nextInt(w), r.nextInt(h));
            Cell goal = new Cell(r.nextInt(w), r.nextInt(h));
            ReplanFullPathFinder full = new ReplanFullPathFinder();
            ReplanCheckPathFinder check = new ReplanCheckPathFinder();
            PathResult last = compare("trial " + trial + " start", g, full, check, start, goal);

            for (int k = 0; k < changesPerTrial; k++) {
                int roll = r.nextInt(100);
                if (roll < 15 && last.found && last.path.size() > 1) {
                    start = last.path.get(Math.min(last.path.size() - 1, 1 + r.nextInt(3)));
                } else if (roll < 20) {
                    start = new Cell(r.nextInt(w), r.nextInt(h));
                } else if (roll < 30) {
                    goal = new Cell(r.nextInt(w), r.nextInt(h));
                } else {
                    Cell c;
                    if (roll < 55 && last.found && last.path.size() > 0) {
                        c = last.path.get(r.nextInt(last.path.size()));
                    } else {
                        c = new Cell(r.nextInt(w), r.nextInt(h));
                    }
                    int newCost = r.nextInt(3) == 0 ? Grid.BLOCKED : 1 + r.nextInt(5);
                    change(g, full, check, c, newCost);
                }
                last = compare("trial " + trial + " change " + (k + 1), g, full, check, start, goal);
            }
        }
    }

    private static void change(Grid g, PathFinder a, PathFinder b, Cell c, int newCost) {
        if (newCost == Grid.BLOCKED) {
            g.block(c.x(), c.y());
        } else {
            g.unblock(c.x(), c.y(), newCost);
        }
        a.onCellChanged(g, c);
        b.onCellChanged(g, c);
    }

    private static void expectSame(String label, Grid g, Cell s, Cell t) {
        compare(label, g, new ReplanFullPathFinder(), new ReplanCheckPathFinder(), s, t);
    }

    private static PathResult compare(String label, Grid g, PathFinder a, PathFinder b, Cell s, Cell t) {
        PathResult ref = new DijkstraPathFinder().route(g, s, t);
        check(label, g, a, a.route(g, s, t), ref, s, t);
        PathResult rb = b.route(g, s, t);
        check(label, g, b, rb, ref, s, t);
        return rb;
    }

    private static void check(String label, Grid g, PathFinder f, PathResult got, PathResult ref, Cell s, Cell t) {
        checks++;
        String why = null;
        if (got.found != ref.found || got.totalCost != ref.totalCost) {
            why = "cost " + got.found + "/" + got.totalCost + " but Dijkstra " + ref.found + "/" + ref.totalCost;
        } else if (got.found) {
            why = validatePath(g, got, s, t);
        }
        if (why != null) {
            failures++;
            if (failures <= 10) {
                System.out.println("FAIL [" + f.name() + "] " + label + ": " + why);
            }
        }
    }

    private static String validatePath(Grid g, PathResult r, Cell s, Cell t) {
        List<Cell> p = r.path;
        if (p.isEmpty() || !p.get(0).equals(s) || !p.get(p.size() - 1).equals(t)) {
            return "path does not start at start or does not end at goal";
        }
        int sum = 0;
        for (int i = 1; i < p.size(); i++) {
            Cell a = p.get(i - 1), b = p.get(i);
            if (Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y()) != 1) {
                return "path is broken at " + b;
            }
            if (g.isBlocked(b.x(), b.y())) {
                return "path goes through blocked cell " + b;
            }
            sum += g.cost[b.y()][b.x()];
        }
        return sum == r.totalCost ? null : "path cost sum " + sum + " differs from totalCost " + r.totalCost;
    }
}
