import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

class FrameScheduler {
    private record Request(Cell start, Cell goal, long frame) {}

    static class FrameReport {
        final Map<Integer, PathResult> results = new LinkedHashMap<>();
        int deferred;
        long usedNanos;
        boolean overBudget;
        long longestWait;
    }

    private final PathFinder finder;
    private final long budgetNanos;
    private final LongSupplier clock;
    private final LinkedHashMap<Integer, Request> queue = new LinkedHashMap<>();
    private final Map<Integer, PathResult> cache = new HashMap<>();
    private long frame;

    FrameScheduler(PathFinder finder, long budgetNanos) {
        this(finder, budgetNanos, System::nanoTime);
    }

    FrameScheduler(PathFinder finder, long budgetNanos, LongSupplier clock) {
        if (budgetNanos <= 0) {
            throw new IllegalArgumentException("Ngân sách phải > 0: " + budgetNanos);
        }
        this.finder = finder;
        this.budgetNanos = budgetNanos;
        this.clock = clock;
    }

    void request(int agentId, Cell start, Cell goal) {
        Request old = queue.get(agentId);
        long since = (old == null) ? frame : old.frame();
        queue.put(agentId, new Request(start, goal, since));
    }

    FrameReport runFrame(Grid g) {
        FrameReport report = new FrameReport();
        long begin = clock.getAsLong();

        Iterator<Map.Entry<Integer, Request>> it = queue.entrySet().iterator();
        while (it.hasNext()) {
            if (!report.results.isEmpty() && clock.getAsLong() - begin >= budgetNanos) {
                break;
            }
            Map.Entry<Integer, Request> entry = it.next();
            Request r = entry.getValue();
            PathResult result = finder.route(g, r.start(), r.goal());
            report.results.put(entry.getKey(), result);
            cache.put(entry.getKey(), result);
            report.longestWait = Math.max(report.longestWait, frame - r.frame());
            it.remove();
        }

        report.usedNanos = clock.getAsLong() - begin;
        report.deferred = queue.size();
        report.overBudget = report.deferred > 0 || report.usedNanos > budgetNanos;
        frame++;
        return report;
    }

    PathResult lastResult(int agentId) {
        return cache.get(agentId);
    }

    int pending() {
        return queue.size();
    }

    void remove(int agentId) {
        queue.remove(agentId);
        cache.remove(agentId);
    }

    void clear() {
        queue.clear();
        cache.clear();
    }
}
