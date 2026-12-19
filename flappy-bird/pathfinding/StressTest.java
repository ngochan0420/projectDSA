import java.util.Locale;
import java.util.Random;

class StressTest {
    static final int[] AGENTS = {20, 50, 100};
    static final int[] SIZES = {50, 100, 200, 500};
    static final int FRAMES = 200;
    static final int CHANGES_PER_FRAME = 3;

    public static void main(String[] args) {
        long budgetMs = args.length > 0 ? Long.parseLong(args[0]) : 2;
        String algo = args.length > 1 ? args[1].toLowerCase() : "astar";
        System.out.printf("Budget/frame = %d ms, algorithm = %s, frames = %d%n", budgetMs, algo, FRAMES);
        System.out.println("size,agents,avg_queries_per_frame,deferred_avg,over_budget_frames_pct,longest_wait_frames,avg_frame_ms,p95_frame_ms");

        for (int size : SIZES) {
            for (int agents : AGENTS) {
                run(size, agents, budgetMs * 1_000_000L, algo);
            }
        }
    }

    static void run(int size, int agents, long budgetNanos, String algo) {
        MapGenerator.GeneratedMap map = MapGenerator.generate(MapGenerator.Type.RANDOM, size, 7);
        Grid g = map.grid();
        Random rnd = new Random(42);

        PathFinder finder;
        if (algo.equals("dijkstra")) {
            DijkstraPathFinder d = new DijkstraPathFinder();
            d.recordExplored = false;
            finder = d;
        } else {
            AStarPathFinder a = new AStarPathFinder();
            a.recordExplored = false;
            finder = a;
        }
        FrameScheduler scheduler = new FrameScheduler(finder, budgetNanos);

        Cell[] pos = new Cell[agents];
        Cell[] goal = new Cell[agents];
        for (int i = 0; i < agents; i++) {
            pos[i] = freeCell(g, rnd);
            goal[i] = freeCell(g, rnd);
        }

        long queries = 0, deferredSum = 0, longestWait = 0;
        int overBudget = 0;
        double[] frameMs = new double[FRAMES];

        for (int f = 0; f < FRAMES; f++) {
            for (int k = 0; k < CHANGES_PER_FRAME; k++) {
                int x = rnd.nextInt(g.width), y = rnd.nextInt(g.height);
                if (g.isBlocked(x, y)) {
                    g.unblock(x, y, 1);
                } else if (!(x == pos[0].x() && y == pos[0].y())) {
                    g.block(x, y);
                }
                finder.onCellChanged(g, new Cell(x, y));
            }
            for (int i = 0; i < agents; i++) {
                if (pos[i].equals(goal[i]) || g.isBlocked(goal[i].x(), goal[i].y())) {
                    goal[i] = freeCell(g, rnd);
                }
                if (g.isBlocked(pos[i].x(), pos[i].y())) {
                    pos[i] = freeCell(g, rnd);
                }
                scheduler.request(i, pos[i], goal[i]);
            }

            FrameScheduler.FrameReport rep = scheduler.runFrame(g);
            frameMs[f] = rep.usedNanos / 1e6;
            queries += rep.results.size();
            deferredSum += rep.deferred;
            longestWait = Math.max(longestWait, rep.longestWait);
            if (rep.overBudget) {
                overBudget++;
            }
            for (int i = 0; i < agents; i++) {
                PathResult r = scheduler.lastResult(i);
                if (r != null && r.found && r.path.size() > 1 && r.path.get(0).equals(pos[i])) {
                    Cell next = r.path.get(1);
                    if (!g.isBlocked(next.x(), next.y())) {
                        pos[i] = next;
                    }
                }
            }
        }

        java.util.Arrays.sort(frameMs);
        double avg = java.util.Arrays.stream(frameMs).average().orElse(0);
        double p95 = frameMs[(int) Math.ceil(0.95 * FRAMES) - 1];
        System.out.printf(Locale.ROOT, "%dx%d,%d,%.1f,%.1f,%.1f,%d,%.3f,%.3f%n",
                size, size, agents, queries / (double) FRAMES, deferredSum / (double) FRAMES,
                100.0 * overBudget / FRAMES, longestWait, avg, p95);
    }

    private static Cell freeCell(Grid g, Random rnd) {
        while (true) {
            int x = rnd.nextInt(g.width), y = rnd.nextInt(g.height);
            if (!g.isBlocked(x, y)) {
                return new Cell(x, y);
            }
        }
    }
}
