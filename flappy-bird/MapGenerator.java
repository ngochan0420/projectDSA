import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

class MapGenerator {

    enum Type {
        RANDOM("random"),
        MAZE("maze"),
        TERRAIN("terrain"),
        MIXED("mixed"),
        NO_PATH("no_path");

        final String label;

        Type(String label) {
            this.label = label;
        }
    }

    record GeneratedMap(Grid grid, Cell start, Cell goal, Type type, long seed) {
        String describe() {
            return type.label + " " + grid.width + "x" + grid.height + " seed=" + seed;
        }
    }

    private static final int[] DX = {0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0};

    static final double RANDOM_OBSTACLE_DENSITY = 0.25;

    private MapGenerator() {
    }

    static GeneratedMap generate(Type type, int width, int height, long seed) {
        if (width < 3 || height < 3 || width > MapLoader.MAX_SIZE || height > MapLoader.MAX_SIZE) {
            throw new IllegalArgumentException("Map size must be 3.." + MapLoader.MAX_SIZE + ": " + width + "x" + height);
        }
        Random rnd = new Random(seed * 31 + type.ordinal() * 1_000_003L + width * 7919L + height);
        return switch (type) {
            case RANDOM -> random(width, height, seed, rnd);
            case MAZE -> maze(width, height, seed, rnd);
            case TERRAIN -> terrain(width, height, seed, rnd);
            case MIXED -> mixed(width, height, seed, rnd);
            case NO_PATH -> noPath(width, height, seed, rnd);
        };
    }

    static GeneratedMap generate(Type type, int size, long seed) {
        return generate(type, size, size, seed);
    }

    static void saveAscii(Grid g, Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        for (int y = 0; y < g.height; y++) {
            StringBuilder sb = new StringBuilder(g.width);
            for (int x = 0; x < g.width; x++) {
                int c = g.cost[y][x];
                sb.append(c == Grid.BLOCKED ? '#' : (c >= 1 && c <= 9 ? (char) ('0' + c) : '9'));
            }
            lines.add(sb.toString());
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    static void saveCsv(Grid g, Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        for (int y = 0; y < g.height; y++) {
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < g.width; x++) {
                if (x > 0) {
                    sb.append(',');
                }
                sb.append(g.cost[y][x]);
            }
            lines.add(sb.toString());
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private static GeneratedMap random(int w, int h, long seed, Random rnd) {
        Grid g = new Grid(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (rnd.nextDouble() < RANDOM_OBSTACLE_DENSITY) {
                    g.cost[y][x] = Grid.BLOCKED;
                }
            }
        }
        Cell start = new Cell(0, 0);
        Cell goal = new Cell(w - 1, h - 1);
        carveStaircase(g, start, goal, rnd, 1);
        return new GeneratedMap(g, start, goal, Type.RANDOM, seed);
    }

    private static GeneratedMap maze(int w, int h, long seed, Random rnd) {
        Grid g = new Grid(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                g.cost[y][x] = Grid.BLOCKED;
            }
        }
        boolean[][] seen = new boolean[h][w];
        int[] stack = new int[w * h];
        int sp = 0;
        stack[sp++] = 0;
        seen[0][0] = true;
        g.cost[0][0] = 1;
        while (sp > 0) {
            int cur = stack[sp - 1];
            int cx = cur % w;
            int cy = cur / w;
            int[] order = shuffledDirections(rnd);
            boolean moved = false;
            for (int d : order) {
                int nx = cx + DX[d] * 2;
                int ny = cy + DY[d] * 2;
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && !seen[ny][nx]) {
                    seen[ny][nx] = true;
                    g.cost[cy + DY[d]][cx + DX[d]] = 1;
                    g.cost[ny][nx] = 1;
                    stack[sp++] = ny * w + nx;
                    moved = true;
                    break;
                }
            }
            if (!moved) {
                sp--;
            }
        }
        Cell goal = new Cell((w - 1) / 2 * 2, (h - 1) / 2 * 2);
        return new GeneratedMap(g, new Cell(0, 0), goal, Type.MAZE, seed);
    }

    private static GeneratedMap terrain(int w, int h, long seed, Random rnd) {
        Grid g = new Grid(w, h);
        double[][] field = smoothNoise(w, h, rnd);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double v = field[y][x];
                g.cost[y][x] = v < 0.35 ? 1 : v < 0.55 ? 2 : v < 0.75 ? 4 : v < 0.92 ? 7 : Grid.BLOCKED;
            }
        }
        Cell start = new Cell(0, 0);
        Cell goal = new Cell(w - 1, h - 1);
        g.cost[start.y()][start.x()] = 1;
        g.cost[goal.y()][goal.x()] = 1;
        carveStaircaseIfUnreachable(g, start, goal, rnd, 2);
        return new GeneratedMap(g, start, goal, Type.TERRAIN, seed);
    }

    private static GeneratedMap mixed(int w, int h, long seed, Random rnd) {
        Grid g = new Grid(w, h);
        double[][] field = smoothNoise(w, h, rnd);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (rnd.nextDouble() < 0.15) {
                    g.cost[y][x] = Grid.BLOCKED;
                } else {
                    double v = field[y][x];
                    g.cost[y][x] = v < 0.40 ? 1 : v < 0.65 ? 3 : v < 0.85 ? 6 : 9;
                }
            }
        }
        Cell start = new Cell(0, 0);
        Cell goal = new Cell(w - 1, h - 1);
        g.cost[start.y()][start.x()] = 1;
        g.cost[goal.y()][goal.x()] = 1;
        carveStaircaseIfUnreachable(g, start, goal, rnd, 3);
        return new GeneratedMap(g, start, goal, Type.MIXED, seed);
    }

    private static GeneratedMap noPath(int w, int h, long seed, Random rnd) {
        Grid g = new Grid(w, h);
        double[][] field = smoothNoise(w, h, rnd);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double v = field[y][x];
                g.cost[y][x] = v < 0.5 ? 1 : v < 0.8 ? 2 : 4;
            }
        }
        Cell start = new Cell(0, 0);
        Cell goal = new Cell(w - 1, h - 1);
        if (seed % 2 == 0) {
            int wallX = w / 4 + rnd.nextInt(w / 2);
            wallX = Math.max(1, Math.min(w - 2, wallX));
            for (int y = 0; y < h; y++) {
                g.cost[y][wallX] = Grid.BLOCKED;
            }
        } else {
            for (int d = 0; d < 4; d++) {
                int nx = goal.x() + DX[d];
                int ny = goal.y() + DY[d];
                if (g.inBounds(nx, ny)) {
                    g.cost[ny][nx] = Grid.BLOCKED;
                }
            }
        }
        g.cost[start.y()][start.x()] = 1;
        g.cost[goal.y()][goal.x()] = 1;
        return new GeneratedMap(g, start, goal, Type.NO_PATH, seed);
    }

    private static double[][] smoothNoise(int w, int h, Random rnd) {
        int step = Math.max(4, Math.min(w, h) / 10);
        int gw = w / step + 2;
        int gh = h / step + 2;
        double[][] lattice = new double[gh][gw];
        for (double[] row : lattice) {
            for (int i = 0; i < gw; i++) {
                row[i] = rnd.nextDouble();
            }
        }
        double[][] out = new double[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int gx = x / step;
                int gy = y / step;
                double fx = (x % step) / (double) step;
                double fy = (y % step) / (double) step;
                double top = lattice[gy][gx] * (1 - fx) + lattice[gy][gx + 1] * fx;
                double bottom = lattice[gy + 1][gx] * (1 - fx) + lattice[gy + 1][gx + 1] * fx;
                double v = top * (1 - fy) + bottom * fy;
                v = 0.85 * v + 0.15 * rnd.nextDouble();
                out[y][x] = Math.min(0.999999, Math.max(0, v));
            }
        }
        return out;
    }

    private static int[] shuffledDirections(Random rnd) {
        int[] order = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        return order;
    }

    private static void carveStaircase(Grid g, Cell start, Cell goal, Random rnd, int cost) {
        int x = start.x();
        int y = start.y();
        g.cost[y][x] = cost;
        while (x != goal.x() || y != goal.y()) {
            boolean moveX = y == goal.y() || (x != goal.x() && rnd.nextBoolean());
            if (moveX) {
                x += Integer.signum(goal.x() - x);
            } else {
                y += Integer.signum(goal.y() - y);
            }
            g.cost[y][x] = cost;
        }
    }

    private static void carveStaircaseIfUnreachable(Grid g, Cell start, Cell goal, Random rnd, int cost) {
        if (!reachable(g, start, goal)) {
            carveStaircase(g, start, goal, rnd, cost);
        }
    }

    static boolean reachable(Grid g, Cell start, Cell goal) {
        if (g.isBlocked(start.x(), start.y()) || g.isBlocked(goal.x(), goal.y())) {
            return false;
        }
        boolean[] seen = new boolean[g.width * g.height];
        int[] queue = new int[g.width * g.height];
        int head = 0;
        int tail = 0;
        int s = start.y() * g.width + start.x();
        queue[tail++] = s;
        seen[s] = true;
        int target = goal.y() * g.width + goal.x();
        while (head < tail) {
            int u = queue[head++];
            if (u == target) {
                return true;
            }
            int x = u % g.width;
            int y = u / g.width;
            for (int d = 0; d < 4; d++) {
                int nx = x + DX[d];
                int ny = y + DY[d];
                if (g.isBlocked(nx, ny)) {
                    continue;
                }
                int v = ny * g.width + nx;
                if (!seen[v]) {
                    seen[v] = true;
                    queue[tail++] = v;
                }
            }
        }
        return false;
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 4) {
            System.out.println("Usage: java MapGenerator <random|maze|terrain|mixed|no_path> <size> <seed> <out.txt|out.csv>");
            return;
        }
        Type type = Type.valueOf(args[0].toUpperCase());
        GeneratedMap m = generate(type, Integer.parseInt(args[1]), Long.parseLong(args[2]));
        Path out = Path.of(args[3]);
        if (args[3].toLowerCase().endsWith(".csv")) {
            saveCsv(m.grid(), out);
        } else {
            saveAscii(m.grid(), out);
        }
        System.out.println("Saved " + m.describe() + " -> " + out + "  start=" + m.start() + " goal=" + m.goal());
    }
}
