import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

class HeapCompare {
    private static final com.sun.management.ThreadMXBean MX =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static long comparisons;

    public static void main(String[] args) {
        MX.setThreadAllocatedMemoryEnabled(true);
        rawQueues();
        astarQueues();
    }

    private static int countingCompare(Integer a, Integer b) {
        comparisons++;
        return Integer.compare(a, b);
    }

    private static void rawQueues() {
        System.out.println("== Raw queue: add n random ints, then poll all ==");
        System.out.println("n,queue,time_ms,comparisons,alloc_mb");
        Comparator<Integer> cmp = HeapCompare::countingCompare;
        for (int n : new int[] {10_000, 100_000, 1_000_000}) {
            Integer[] data = new Integer[n];
            Random rnd = new Random(1);
            for (int i = 0; i < n; i++) {
                data[i] = rnd.nextInt();
            }
            for (int round = 0; round < 2; round++) {
                for (boolean java : new boolean[] {false, true}) {
                    comparisons = 0;
                    long mem0 = MX.getCurrentThreadAllocatedBytes();
                    long t0 = System.nanoTime();
                    OpenList<Integer> q = java ? new JavaOpenList<Integer>(cmp) : new MinHeap<Integer>(cmp);
                    for (Integer v : data) {
                        q.add(v);
                    }
                    long sum = 0;
                    while (!q.isEmpty()) {
                        sum += q.poll();
                    }
                    long elapsed = System.nanoTime() - t0;
                    long mem = MX.getCurrentThreadAllocatedBytes() - mem0;
                    if (round == 1) {
                        System.out.printf(Locale.ROOT, "%d,%s,%.2f,%d,%.2f%n", n,
                                java ? "PriorityQueue" : "MinHeap", elapsed / 1e6, comparisons, mem / 1048576.0);
                    }
                }
            }
        }
    }

    private static void astarQueues() {
        System.out.println();
        System.out.println("== A* on mixed maps, same algorithm, different open list ==");
        System.out.println("size,queue,avg_expanded,avg_comparisons,avg_ms,avg_alloc_kb,cost_mismatches");
        int reps = 5;
        int maps = 5;
        for (int size : new int[] {50, 100, 200, 500}) {
            List<MapGenerator.GeneratedMap> list = new ArrayList<>();
            for (int seed = 0; seed < maps; seed++) {
                list.add(MapGenerator.generate(MapGenerator.Type.MIXED, size, seed));
            }
            int[] reference = new int[maps];
            boolean[] referenceFound = new boolean[maps];
            for (boolean java : new boolean[] {false, true}) {
                AStarPathFinder f = new AStarPathFinder();
                f.recordExplored = false;
                f.useJavaQueue = java;
                for (MapGenerator.GeneratedMap m : list) {
                    f.route(m.grid(), m.start(), m.goal());
                }
                double ms = 0;
                double alloc = 0;
                long expanded = 0;
                long cmps = 0;
                int mismatches = 0;
                int runs = 0;
                for (int i = 0; i < maps; i++) {
                    MapGenerator.GeneratedMap m = list.get(i);
                    for (int r = 0; r < reps; r++) {
                        f.comparisons = 0;
                        long mem0 = MX.getCurrentThreadAllocatedBytes();
                        PathResult res = f.route(m.grid(), m.start(), m.goal());
                        alloc += MX.getCurrentThreadAllocatedBytes() - mem0;
                        ms += res.nanos / 1e6;
                        expanded += res.expanded;
                        cmps += f.comparisons;
                        runs++;
                        if (!java && r == 0) {
                            reference[i] = res.totalCost;
                            referenceFound[i] = res.found;
                        } else if (java && (res.found != referenceFound[i] || res.totalCost != reference[i])) {
                            mismatches++;
                        }
                    }
                }
                System.out.printf(Locale.ROOT, "%dx%d,%s,%.0f,%.0f,%.3f,%.1f,%d%n", size, size,
                        java ? "PriorityQueue" : "MinHeap", expanded / (double) runs, cmps / (double) runs,
                        ms / runs, alloc / runs / 1024.0, mismatches);
            }
        }
    }
}
