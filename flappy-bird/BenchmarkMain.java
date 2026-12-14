import java.io.IOException;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

class BenchmarkMain {

    static final int[] SIZES = {50, 100, 150, 200, 250, 300, 400, 500};
    static final int WARMUP_RUNS = 300;

    private static List<Supplier<PathFinder>> algorithms() {
        List<Supplier<PathFinder>> list = new ArrayList<>();
        list.add(() -> {
            DijkstraPathFinder f = new DijkstraPathFinder();
            f.recordExplored = false; 
            return f;
        });
        list.add(() -> {
            AStarPathFinder f = new AStarPathFinder();
            f.recordExplored = false;
            return f;
        });
        return list;
    }

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args.length > 0 ? args[0] : "benchmark_results.csv");
        int mapsPerCell = args.length > 1 ? Integer.parseInt(args[1]) : 5;
        int reps = args.length > 2 ? Integer.parseInt(args[2]) : 10;
        int maxSize = args.length > 3 ? Integer.parseInt(args[3]) : 500;

        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        boolean canMeasureMemory = mx.isThreadAllocatedMemorySupported();
        if (canMeasureMemory) {
            mx.setThreadAllocatedMemoryEnabled(true);
        }
        long threadId = Thread.currentThread().threadId();

        warmUp();

        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
            csv.println("map_type,size,algorithm,maps,runs,found_pct,avg_expanded,avg_ms,p95_ms,max_ms,avg_alloc_kb,avg_path_cost");

            for (MapGenerator.Type type : MapGenerator.Type.values()) {
                for (int size : SIZES) {
                    if (size > maxSize) {
                        continue;
                    }
                    List<MapGenerator.GeneratedMap> maps = new ArrayList<>();
                    for (int seed = 0; seed < mapsPerCell; seed++) {
                        maps.add(MapGenerator.generate(type, size, seed));
                    }

                    List<Supplier<PathFinder>> algos = algorithms();
                    Double[] firstCost = new Double[maps.size()]; 

                    for (Supplier<PathFinder> supplier : algos) {
                        PathFinder finder = supplier.get();
                        int runs = maps.size() * reps;
                        double[] ms = new double[runs];
                        long expandedSum = 0;
                        long allocSum = 0;
                        long foundCount = 0;
                        double costSum = 0;
                        int idx = 0;

                        for (int m = 0; m < maps.size(); m++) {
                            MapGenerator.GeneratedMap map = maps.get(m);
                            for (int r = 0; r < reps; r++) {
                                System.gc(); 
                                long memBefore = canMeasureMemory ? mx.getThreadAllocatedBytes(threadId) : 0;
                                long t0 = System.nanoTime();
                                PathResult res = finder.route(map.grid(), map.start(), map.goal());
                                long elapsed = System.nanoTime() - t0;
                                long memAfter = canMeasureMemory ? mx.getThreadAllocatedBytes(threadId) : 0;

                                ms[idx++] = elapsed / 1e6;
                                expandedSum += res.expanded;
                                allocSum += memAfter - memBefore;
                                if (res.found) {
                                    foundCount++;
                                    costSum += res.totalCost;
                                }
                                if (r == 0) {
                                    double c = res.found ? res.totalCost : -1;
                                    if (firstCost[m] == null) {
                                        firstCost[m] = c;
                                    } else if (firstCost[m] != c) {
                                        System.err.println("WARNING: cost mismatch on " + map.describe()
                                                + " (" + finder.name() + " = " + c + ", expected " + firstCost[m] + ")");
                                    }
                                }
                            }
                        }

                        Arrays.sort(ms);
                        double avg = Arrays.stream(ms).average().orElse(0);
                        double p95 = percentile(ms, 95);
                        double max = ms[ms.length - 1];
                        csv.printf(Locale.ROOT, "%s,%d,%s,%d,%d,%.1f,%.1f,%.4f,%.4f,%.4f,%.1f,%.1f%n",
                                type.label, size, finder.name(), maps.size(), runs,
                                100.0 * foundCount / runs,
                                expandedSum / (double) runs,
                                avg, p95, max,
                                canMeasureMemory ? allocSum / (double) runs / 1024.0 : -1,
                                foundCount == 0 ? -1 : costSum / foundCount);
                        csv.flush();
                        System.out.printf(Locale.ROOT, "%-8s %3dx%-3d %-9s expanded=%9.0f  avg=%8.3f ms  p95=%8.3f ms  alloc=%9.1f KB%n",
                                type.label, size, size, finder.name(),
                                expandedSum / (double) runs, avg, p95,
                                canMeasureMemory ? allocSum / (double) runs / 1024.0 : -1);
                    }
                }
            }
        }
        System.out.println("Results written to " + out.toAbsolutePath());
    }

    static double percentile(double[] sorted, double p) {
        if (sorted.length == 0) {
            return 0;
        }
        int rank = (int) Math.ceil(p / 100.0 * sorted.length);
        return sorted[Math.max(0, Math.min(sorted.length - 1, rank - 1))];
    }

    private static void warmUp() {
        MapGenerator.GeneratedMap a = MapGenerator.generate(MapGenerator.Type.MIXED, 200, 99);
        MapGenerator.GeneratedMap b = MapGenerator.generate(MapGenerator.Type.MAZE, 101, 99);
        for (Supplier<PathFinder> s : algorithms()) {
            PathFinder f = s.get();
            for (int i = 0; i < WARMUP_RUNS; i++) {
                f.route(a.grid(), a.start(), a.goal());
                f.route(b.grid(), b.start(), b.goal());
            }
        }
    }
}
