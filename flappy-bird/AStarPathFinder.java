/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package lab1;

/**
 *
 * @author PC
 */


import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
 
public class AStarPathFinder {
    public enum QueueType { MIN_HEAP, JAVA_PRIORITY_QUEUE }
    public enum Algorithm { A_STAR, DIJKSTRA }
    private static final int[] DR = {-1, 1, 0, 0};
    private static final int[] DC = {0, 0, -1, 1};   
    private static final int NODE_BYTES = 40;
    private static final int REF_BYTES = 8;
    private final int rows;
    private final int cols;
    private boolean[][] blocked;
    static final class Node {
        final int r, c;
        final int g;      
        final int f;     
        final int seq;    

        Node(int r, int c, int g, int f, int seq) {
            this.r = r; this.c = c; this.g = g; this.f = f; this.seq = seq;
        }
    }

    
    private static final Comparator<Node> NODE_ORDER = (a, b) -> {
        if (a.f != b.f) return Integer.compare(a.f, b.f);
        if (a.g != b.g) return Integer.compare(b.g, a.g);
        return Integer.compare(a.seq, b.seq);
    };

    
    public static final class Result {
        public final Algorithm algorithm;
        public final QueueType queueType;
        public final boolean found;
       
        public final List<int[]> path;
      
        public final int cost;
       
        public final List<int[]> expandedOrder;

        
        public final long pushCount;
        public final long popCount;
        public final long comparisons;
        public final int peakQueueSize;
        public final long timeNanos;
        public final long estimatedQueueBytes;

        Result(Algorithm algorithm, QueueType queueType, boolean found, List<int[]> path, int cost,
               List<int[]> expandedOrder, long pushCount, long popCount, long comparisons,
               int peakQueueSize, long timeNanos) {
            this.algorithm = algorithm;
            this.queueType = queueType;
            this.found = found;
            this.path = Collections.unmodifiableList(path);
            this.cost = cost;
            this.expandedOrder = Collections.unmodifiableList(expandedOrder);
            this.pushCount = pushCount;
            this.popCount = popCount;
            this.comparisons = comparisons;
            this.peakQueueSize = peakQueueSize;
            this.timeNanos = timeNanos;
            this.estimatedQueueBytes = (long) peakQueueSize * (NODE_BYTES + REF_BYTES);
        }

        public int getExpandedCount() { return expandedOrder.size(); }

    
        public int[] nextStep() {
            return path.size() >= 2 ? path.get(1) : null;
        }

       
        public List<int[]> expandedUntil(int step) {
            int end = Math.max(0, Math.min(step, expandedOrder.size()));
            return expandedOrder.subList(0, end);
        }

        @Override
        public String toString() {
            return String.format("%-8s | %-19s | found=%-5s cost=%-4d expanded=%-5d push=%-5d pop=%-5d "
                            + "cmp=%-6d peak=%-5d mem~%-7dB time=%.3f ms",
                    algorithm, queueType, found, cost, getExpandedCount(), pushCount, popCount,
                    comparisons, peakQueueSize, estimatedQueueBytes, timeNanos / 1_000_000.0);
        }
    }

    
    public AStarPathFinder(boolean[][] blocked) {
        if (blocked == null || blocked.length == 0 || blocked[0].length == 0)
            throw new IllegalArgumentException("Lưới rỗng");
        this.rows = blocked.length;
        this.cols = blocked[0].length;
        setGrid(blocked);
    }

    
    public void setGrid(boolean[][] newBlocked) {
        if (newBlocked.length != rows || newBlocked[0].length != cols)
            throw new IllegalArgumentException("Kích thước lưới thay đổi");
        this.blocked = newBlocked;
    }

    public int getRows() { return rows; }
    public int getCols() { return cols; }

  
    public static int toCell(double pixel, int cellSize) {
        return (int) Math.floor(pixel / cellSize);
    }

   
    public Result findPath(int startR, int startC, int goalR, int goalC) {
        return findPath(startR, startC, goalR, goalC, Algorithm.A_STAR, QueueType.MIN_HEAP);
    }

    public Result findPath(int startR, int startC, int goalR, int goalC,
                           Algorithm algorithm, QueueType queueType) {
        long t0 = System.nanoTime();

        List<int[]> expanded = new ArrayList<>();
        if (!inBounds(startR, startC) || !inBounds(goalR, goalC)
                || blocked[startR][startC] || blocked[goalR][goalC]) {
            return new Result(algorithm, queueType, false, new ArrayList<>(), -1, expanded,
                    0, 0, 0, 0, System.nanoTime() - t0);
        }

        final boolean useHeuristic = (algorithm == Algorithm.A_STAR);

       
        int[][] bestG = new int[rows][cols];
        for (int[] row : bestG) Arrays.fill(row, Integer.MAX_VALUE);
        int[][] parent = new int[rows][cols];         
        for (int[] row : parent) Arrays.fill(row, -1);
        boolean[][] closed = new boolean[rows][cols];

        OpenSet open = (queueType == QueueType.MIN_HEAP)
                ? new HeapOpenSet() : new JavaPQOpenSet();

        int seq = 0;
        bestG[startR][startC] = 0;
        int h0 = useHeuristic ? manhattan(startR, startC, goalR, goalC) : 0;
        open.add(new Node(startR, startC, 0, h0, seq++));

        boolean found = false;
        while (!open.isEmpty()) {
            Node cur = open.poll();

          
            if (closed[cur.r][cur.c] || cur.g > bestG[cur.r][cur.c]) continue;

            closed[cur.r][cur.c] = true;
            expanded.add(new int[]{cur.r, cur.c});      

            if (cur.r == goalR && cur.c == goalC) {
                found = true;
                break;
            }

            for (int d = 0; d < 4; d++) {
                int nr = cur.r + DR[d];
                int nc = cur.c + DC[d];
                if (!inBounds(nr, nc) || blocked[nr][nc] || closed[nr][nc]) continue;

                int ng = cur.g + 1;                    
                if (ng < bestG[nr][nc]) {
                    bestG[nr][nc] = ng;
                    parent[nr][nc] = cur.r * cols + cur.c;
                    int h = useHeuristic ? manhattan(nr, nc, goalR, goalC) : 0;
                    open.add(new Node(nr, nc, ng, ng + h, seq++));
                }
            }
        }

        List<int[]> path = new ArrayList<>();
        int cost = -1;
        if (found) {
            cost = bestG[goalR][goalC];
            int r = goalR, c = goalC;
            while (true) {
                path.add(new int[]{r, c});
                int p = parent[r][c];
                if (p < 0) break;
                r = p / cols;
                c = p % cols;
            }
            Collections.reverse(path);
        }

        long elapsed = System.nanoTime() - t0;
        return new Result(algorithm, queueType, found, path, cost, expanded,
                open.pushes(), open.pops(), open.comparisons(), open.peakSize(), elapsed);
    }

    
    static int manhattan(int r1, int c1, int r2, int c2) {
        return Math.abs(r1 - r2) + Math.abs(c1 - c2);
    }

    private boolean inBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

   
    private interface OpenSet {
        void add(Node n);
        Node poll();
        boolean isEmpty();
        long pushes();
        long pops();
        long comparisons();
        int peakSize();
    }

    
    private static final class HeapOpenSet implements OpenSet {
        private final MinHeap<Node> heap = new MinHeap<>(NODE_ORDER);
        public void add(Node n)       { heap.add(n); }
        public Node poll()            { return heap.poll(); }
        public boolean isEmpty()      { return heap.isEmpty(); }
        public long pushes()          { return heap.getAddCount(); }
        public long pops()            { return heap.getPollCount(); }
        public long comparisons()     { return heap.getComparisons(); }
        public int peakSize()         { return heap.getPeakSize(); }
    }

 
    private static final class JavaPQOpenSet implements OpenSet {
        private long cmp, push, pop;
        private int peak;
        private final PriorityQueue<Node> pq = new PriorityQueue<>((a, b) -> {
            cmp++;
            return NODE_ORDER.compare(a, b);
        });
        public void add(Node n) {
            pq.add(n);
            push++;
            if (pq.size() > peak) peak = pq.size();
        }
        public Node poll()            { pop++; return pq.poll(); }
        public boolean isEmpty()      { return pq.isEmpty(); }
        public long pushes()          { return push; }
        public long pops()            { return pop; }
        public long comparisons()     { return cmp; }
        public int peakSize()         { return peak; }
    }

    
    public List<Result> compareAll(int sr, int sc, int gr, int gc, boolean print) {
        List<Result> results = new ArrayList<>();
        for (Algorithm alg : Algorithm.values())
            for (QueueType q : QueueType.values())
                results.add(findPath(sr, sc, gr, gc, alg, q));

        if (print) {
            System.out.println("=== So sánh A* vs Dijkstra, MinHeap vs PriorityQueue ===");
            for (Result r : results) System.out.println(r);
            int aStarCost = results.get(0).cost;
            int dijkstraCost = results.get(2).cost;
            System.out.println("Chi phí A* = " + aStarCost + ", Dijkstra = " + dijkstraCost
                    + " -> " + (aStarCost == dijkstraCost ? "BẰNG NHAU (đúng)" : "KHÁC NHAU (sai!)"));
        }
        return results;
    }

   
    public void benchmark(int sr, int sc, int gr, int gc, int runs) {
        System.out.println("=== Benchmark A* (" + runs + " lần, sau warm-up) ===");
        for (QueueType q : QueueType.values()) {
            for (int i = 0; i < 200; i++) findPath(sr, sc, gr, gc, Algorithm.A_STAR, q); // warm-up

            Runtime rt = Runtime.getRuntime();
            System.gc();
            long memBefore = rt.totalMemory() - rt.freeMemory();
            long total = 0;
            Result last = null;
            for (int i = 0; i < runs; i++) {
                last = findPath(sr, sc, gr, gc, Algorithm.A_STAR, q);
                total += last.timeNanos;
            }
            long memAfter = rt.totalMemory() - rt.freeMemory();

            System.out.printf("%-19s | avg time = %.4f ms | push=%d pop=%d cmp=%d | "
                            + "peak queue=%d (~%d B) | heap JVM tăng ~%d KB%n",
                    q, total / (double) runs / 1_000_000.0, last.pushCount, last.popCount,
                    last.comparisons, last.peakQueueSize, last.estimatedQueueBytes,
                    Math.max(0, memAfter - memBefore) / 1024);
        }
    }

    
    public String render(Result res, int sr, int sc, int gr, int gc) {
        char[][] g = new char[rows][cols];
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                g[r][c] = blocked[r][c] ? '#' : '.';
        for (int[] e : res.expandedOrder) g[e[0]][e[1]] = 'o';
        for (int[] p : res.path) g[p[0]][p[1]] = '*';
        g[sr][sc] = 'H';
        g[gr][gc] = 'B';
        StringBuilder sb = new StringBuilder();
        for (char[] row : g) sb.append(row).append('\n');
        return sb.toString();
    }

    public static void main(String[] args) {
       
        int rows = 20, cols = 40;
        boolean[][] grid = new boolean[rows][cols];
        int[][] pipes = { {8, 4}, {16, 12}, {24, 6}, {32, 13} }; 
        for (int[] p : pipes) {
            for (int r = 0; r < rows; r++) {
                boolean inGap = r >= p[1] && r < p[1] + 4;      
                if (!inGap) { grid[r][p[0]] = true; grid[r][p[0] + 1] = true; }
            }
        }
        for (int c = 0; c < cols; c++) grid[rows - 1][c] = true;

        int hawkR = 2, hawkC = 1;    
        int birdR = 15, birdC = 38;   

        AStarPathFinder finder = new AStarPathFinder(grid);

        Result aStar = finder.findPath(hawkR, hawkC, birdR, birdC, Algorithm.A_STAR, QueueType.MIN_HEAP);
        Result dij = finder.findPath(hawkR, hawkC, birdR, birdC, Algorithm.DIJKSTRA, QueueType.MIN_HEAP);

        System.out.println("A* (o = ô đã xét, * = đường đi):");
        System.out.println(finder.render(aStar, hawkR, hawkC, birdR, birdC));
        System.out.println("Dijkstra:");
        System.out.println(finder.render(dij, hawkR, hawkC, birdR, birdC));

        finder.compareAll(hawkR, hawkC, birdR, birdC, true);
        System.out.println();
        finder.benchmark(hawkR, hawkC, birdR, birdC, 1000);

        int[] next = aStar.nextStep();
        if (next != null)
            System.out.println("\nDiều hâu bay tới ô kế tiếp: (" + next[0] + ", " + next[1] + ")");
    }
}
