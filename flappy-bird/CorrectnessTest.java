import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CorrectnessTest {
    private static Map<String, Supplier<PathFinder>> algorithms() {
        Map<String, Supplier<PathFinder>> m = new LinkedHashMap<>();
        m.put("A*", AStarPathFinder::new);
        m.put("Replan Full (A*)", ReplanFullPathFinder::new);
        m.put("Replan Check (A*)", ReplanCheckPathFinder::new);
        return m;
    }

    @Test
    @DisplayName("No path: every algorithm reports found=false, like Dijkstra")
    void noPath() {
        Grid wall = MapLoader.parseAscii(List.of(
                "..#..",
                "..#..",
                "..#.."));
        assertAllMatchDijkstra(wall, new Cell(0, 0), new Cell(4, 2), "wall splits map");

        Grid enclosedGoal = MapLoader.parseAscii(List.of(
                ".....",
                "..#..",
                ".#.#.",
                "..#.."));
        assertAllMatchDijkstra(enclosedGoal, new Cell(0, 0), new Cell(2, 2), "goal enclosed");

        Grid blockedGoal = MapLoader.parseAscii(List.of(
                "...",
                "..#"));
        assertAllMatchDijkstra(blockedGoal, new Cell(0, 0), new Cell(2, 1), "goal is itself a wall");

        Grid blockedStart = MapLoader.parseAscii(List.of(
                "#..",
                "..."));
        assertAllMatchDijkstra(blockedStart, new Cell(0, 0), new Cell(2, 1), "start is itself a wall");

        for (long seed = 0; seed < 6; seed++) {
            MapGenerator.GeneratedMap m = MapGenerator.generate(MapGenerator.Type.NO_PATH, 60, seed);
            PathResult ref = new DijkstraPathFinder().route(m.grid(), m.start(), m.goal());
            assertFalse(ref.found, "generator promised no path: " + m.describe());
            assertAllMatchDijkstra(m.grid(), m.start(), m.goal(), m.describe());
        }
    }

    @Test
    @DisplayName("Detours with different costs: cheapest route wins, not the shortest one")
    void detoursWithDifferentCosts() {
        Grid detour = MapLoader.parseAscii(List.of(
                ".........",
                ".#######.",
                ".9999999.",
                ".#######.",
                "........."));
        Cell s = new Cell(0, 2);
        Cell t = new Cell(8, 2);
        PathResult r = new DijkstraPathFinder().route(detour, s, t);
        assertTrue(r.found);
        assertEquals(12, r.totalCost, "must go around the wall (2 up + 8 across + 2 down), not through the mud (64)");
        assertAllMatchDijkstra(detour, s, t, "mud corridor vs grass loop");

        Grid twoRoutes = MapLoader.parseAscii(List.of(
                "...",
                ".9.",
                "..."));
        PathResult tr = new DijkstraPathFinder().route(twoRoutes, new Cell(0, 0), new Cell(2, 2));
        assertEquals(4, tr.totalCost, "must walk along the border");
        assertAllMatchDijkstra(twoRoutes, new Cell(0, 0), new Cell(2, 2), "equal length, different cost");

        Grid ties = new Grid(6, 6);
        assertAllMatchDijkstra(ties, new Cell(0, 0), new Cell(5, 5), "many equal-cost routes");

        Grid gate = MapLoader.parseAscii(List.of(
                ".....",
                ".###.",
                "..9..",
                ".###.",
                "....."));
        assertAllMatchDijkstra(gate, new Cell(0, 2), new Cell(4, 2), "expensive gate vs long loop");

        for (MapGenerator.Type type : new MapGenerator.Type[]{MapGenerator.Type.TERRAIN, MapGenerator.Type.MIXED}) {
            for (long seed = 0; seed < 5; seed++) {
                MapGenerator.GeneratedMap m = MapGenerator.generate(type, 80, seed);
                assertAllMatchDijkstra(m.grid(), m.start(), m.goal(), m.describe());
            }
        }
    }

    @Test
    @DisplayName("Obstacle changes: block / open / re-cost cells between queries")
    void obstacleChanges() {
        Grid wall = MapLoader.parseAscii(List.of(
                "..#..",
                "..#..",
                "..#.."));
        Cell s = new Cell(0, 0);
        Cell t = new Cell(4, 0);
        for (Map.Entry<String, Supplier<PathFinder>> e : algorithms().entrySet()) {
            Grid g = copy(wall);
            PathFinder f = e.getValue().get();
            String label = e.getKey();

            checkAgainstDijkstra(label + " (no path)", f, g, s, t);

            change(f, g, new Cell(2, 1), 1);
            checkAgainstDijkstra(label + " (door opened)", f, g, s, t);

            change(f, g, new Cell(2, 1), Grid.BLOCKED);
            checkAgainstDijkstra(label + " (door closed again)", f, g, s, t);

            change(f, g, new Cell(2, 0), 5); 
            checkAgainstDijkstra(label + " (expensive door)", f, g, s, t);

            change(f, g, new Cell(2, 2), 1); 
            checkAgainstDijkstra(label + " (cheaper door)", f, g, s, t);

            change(f, g, new Cell(2, 2), 9); 
            checkAgainstDijkstra(label + " (door became expensive)", f, g, s, t);

            change(f, g, new Cell(0, 0), 1); 
            checkAgainstDijkstra(label + " (start cell re-set)", f, g, s, t);

            change(f, g, new Cell(1, 0), Grid.BLOCKED); 
            checkAgainstDijkstra(label + " (block on route)", f, g, s, t);
        }
    }

    @Test
    @DisplayName("start == goal: cost 0, single-cell route")
    void startEqualsGoal() {
        Grid g = new Grid(5, 5);
        Cell c = new Cell(2, 2);
        PathResult ref = new DijkstraPathFinder().route(g, c, c);
        assertTrue(ref.found);
        assertEquals(0, ref.totalCost);
        assertEquals(1, ref.path.size());
        assertAllMatchDijkstra(g, c, c, "open map");

        g.unblock(2, 2, 9);
        assertEquals(0, new DijkstraPathFinder().route(g, c, c).totalCost);
        assertAllMatchDijkstra(g, c, c, "swamp cell");

        Grid corridor = MapLoader.parseAscii(List.of("....."));
        assertAllMatchDijkstra(corridor, new Cell(0, 0), new Cell(0, 0), "corridor corner");
        assertAllMatchDijkstra(corridor, new Cell(4, 0), new Cell(4, 0), "corridor far corner");

        for (MapGenerator.Type type : MapGenerator.Type.values()) {
            MapGenerator.GeneratedMap m = MapGenerator.generate(type, 50, 1);
            assertAllMatchDijkstra(m.grid(), m.start(), m.start(), m.describe() + " (start=goal)");
        }
    }

    @Test
    @DisplayName("100 consecutive changes: results stay equal to Dijkstra after every change")
    void hundredConsecutiveChanges() {
        for (MapGenerator.Type type : new MapGenerator.Type[]{
                MapGenerator.Type.RANDOM, MapGenerator.Type.MIXED, MapGenerator.Type.TERRAIN}) {
            for (Map.Entry<String, Supplier<PathFinder>> e : algorithms().entrySet()) {
                MapGenerator.GeneratedMap m = MapGenerator.generate(type, 40, 11);
                Grid g = m.grid();
                PathFinder f = e.getValue().get();
                Random rnd = new Random(2024);
                String label = e.getKey() + " on " + m.describe();

                checkAgainstDijkstra(label + " (initial)", f, g, m.start(), m.goal());
                for (int step = 1; step <= 100; step++) {
                    Cell c = new Cell(rnd.nextInt(g.width), rnd.nextInt(g.height));
                    int roll = rnd.nextInt(3);
                    int newCost = roll == 0 ? Grid.BLOCKED : (roll == 1 ? 1 : 1 + rnd.nextInt(9));
                    change(f, g, c, newCost);
                    checkAgainstDijkstra(label + " change #" + step + " at " + c + " -> " + newCost,
                            f, g, m.start(), m.goal());
                }
            }
        }
    }

    @Test
    @DisplayName("100 changes while the start moves along the route (replanning with reuse)")
    void hundredChangesWhileWalking() {
        for (Map.Entry<String, Supplier<PathFinder>> e : algorithms().entrySet()) {
            MapGenerator.GeneratedMap m = MapGenerator.generate(MapGenerator.Type.RANDOM, 40, 5);
            Grid g = m.grid();
            PathFinder f = e.getValue().get();
            Random rnd = new Random(99);
            Cell start = m.start();
            Cell goal = m.goal();
            String label = e.getKey() + " walking";

            for (int step = 1; step <= 100; step++) {
                PathResult r = checkAgainstDijkstra(label + " step #" + step, f, g, start, goal);
                if (r.found && r.path.size() > 1 && !start.equals(goal)) {
                    start = r.path.get(1); 
                }
                if (rnd.nextInt(10) < 7) { 
                    Cell c = new Cell(rnd.nextInt(g.width), rnd.nextInt(g.height));
                    if (!c.equals(start) && !c.equals(goal)) {
                        int roll = rnd.nextInt(3);
                        change(f, g, c, roll == 0 ? Grid.BLOCKED : 1 + rnd.nextInt(5));
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Generated maps 50x50 .. 500x500, all map types, several seeds")
    void generatedMapsAllSizes() {
        int[] sizes = {50, 100, 200, 300, 500};
        for (MapGenerator.Type type : MapGenerator.Type.values()) {
            for (int size : sizes) {
                int seeds = size >= 300 ? 1 : 3;
                for (long seed = 0; seed < seeds; seed++) {
                    MapGenerator.GeneratedMap m = MapGenerator.generate(type, size, seed);
                    assertAllMatchDijkstra(m.grid(), m.start(), m.goal(), m.describe());
                }
            }
        }
    }

    @Test
    @DisplayName("Random start/goal pairs on random-obstacle maps")
    void randomPairs() {
        Random rnd = new Random(7);
        for (int trial = 0; trial < 200; trial++) {
            int w = 5 + rnd.nextInt(40);
            int h = 5 + rnd.nextInt(40);
            Grid g = new Grid(w, h);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int roll = rnd.nextInt(100);
                    g.cost[y][x] = roll < 25 ? Grid.BLOCKED : (roll < 45 ? 1 + rnd.nextInt(9) : 1);
                }
            }
            Cell s = new Cell(rnd.nextInt(w), rnd.nextInt(h));
            Cell t = new Cell(rnd.nextInt(w), rnd.nextInt(h));
            assertAllMatchDijkstra(g, s, t, "trial " + trial + " " + w + "x" + h);
        }
    }

    @Test
    @DisplayName("Maze: exactly one route, all algorithms find it")
    void maze() {
        for (long seed = 0; seed < 5; seed++) {
            MapGenerator.GeneratedMap m = MapGenerator.generate(MapGenerator.Type.MAZE, 51, 51, seed);
            PathResult ref = new DijkstraPathFinder().route(m.grid(), m.start(), m.goal());
            assertTrue(ref.found, "maze must be solvable: " + m.describe());
            assertAllMatchDijkstra(m.grid(), m.start(), m.goal(), m.describe());
        }
        MapGenerator.GeneratedMap even = MapGenerator.generate(MapGenerator.Type.MAZE, 50, 50, 3);
        assertTrue(new DijkstraPathFinder().route(even.grid(), even.start(), even.goal()).found);
    }

    @Test
    @DisplayName("Map files in /maps are solved identically")
    void sampleMapFiles() throws Exception {
        java.nio.file.Path dir = java.nio.file.Path.of("maps");
        if (!java.nio.file.Files.isDirectory(dir)) {
            dir = java.nio.file.Path.of("..", "maps");
        }
        if (!java.nio.file.Files.isDirectory(dir)) {
            return; 
        }
        try (var files = java.nio.file.Files.list(dir)) {
            for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) files::iterator) {
                String n = p.getFileName().toString().toLowerCase();
                if (!n.endsWith(".txt") && !n.endsWith(".csv")) {
                    continue;
                }
                Grid g = MapLoader.load(p);
                assertAllMatchDijkstra(g, new Cell(0, 0), new Cell(g.width - 1, g.height - 1), p.getFileName().toString());
            }
        }
    }

    private static void assertAllMatchDijkstra(Grid g, Cell start, Cell goal, String label) {
        PathResult ref = new DijkstraPathFinder().route(g, start, goal);
        for (Map.Entry<String, Supplier<PathFinder>> e : algorithms().entrySet()) {
            PathResult r = e.getValue().get().route(g, start, goal);
            assertSameAs(ref, r, g, start, goal, e.getKey() + " | " + label);
        }
    }

    private static PathResult checkAgainstDijkstra(String label, PathFinder f, Grid g, Cell start, Cell goal) {
        PathResult ref = new DijkstraPathFinder().route(g, start, goal);
        PathResult r = f.route(g, start, goal);
        assertSameAs(ref, r, g, start, goal, label);
        return r;
    }

    private static void change(PathFinder f, Grid g, Cell c, int cost) {
        if (cost == Grid.BLOCKED) {
            g.block(c.x(), c.y());
        } else {
            g.unblock(c.x(), c.y(), cost);
        }
        f.onCellChanged(g, c);
    }

    private static void assertSameAs(PathResult ref, PathResult r, Grid g, Cell start, Cell goal, String label) {
        assertEquals(ref.found, r.found, label + ": found flag differs from Dijkstra");
        assertEquals(ref.totalCost, r.totalCost, label + ": total cost differs from Dijkstra");
        if (!r.found) {
            assertTrue(r.path.isEmpty(), label + ": route must be empty when no path exists");
            return;
        }
        assertValidRoute(r, g, start, goal, label);
    }

    private static void assertValidRoute(PathResult r, Grid g, Cell start, Cell goal, String label) {
        assertFalse(r.path.isEmpty(), label + ": found but route is empty");
        assertEquals(start, r.path.get(0), label + ": route must start at start");
        assertEquals(goal, r.path.get(r.path.size() - 1), label + ": route must end at goal");
        long sum = 0;
        for (int i = 1; i < r.path.size(); i++) {
            Cell a = r.path.get(i - 1);
            Cell b = r.path.get(i);
            int step = Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
            assertEquals(1, step, label + ": cells " + a + " -> " + b + " are not adjacent");
            assertFalse(g.isBlocked(b.x(), b.y()), label + ": route walks through wall at " + b);
            sum += g.cost[b.y()][b.x()];
        }
        assertEquals(r.totalCost, sum, label + ": cost of the route cells does not add up to totalCost");
    }

    private static Grid copy(Grid src) {
        Grid g = new Grid(src.width, src.height);
        for (int y = 0; y < src.height; y++) {
            System.arraycopy(src.cost[y], 0, g.cost[y], 0, src.width);
        }
        return g;
    }
}
