import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * Bộ lập lịch tìm đường theo batch cho nhiều agent.
 * Mỗi frame xử lý hàng đợi cho tới khi hết ngân sách thời gian, phần còn lại để frame sau.
 *
 * Hàng đợi là LinkedHashMap (agentId -> yêu cầu), giữ thứ tự chèn nên agent đợi lâu nhất
 * luôn đứng đầu. Agent gửi lại yêu cầu khi đang chờ thì chỉ cập nhật đích, KHÔNG mất chỗ.
 */
class FrameScheduler {
    private record Request(Cell start, Cell goal, long frame) {}

    /** Báo cáo của một frame. */
    static class FrameReport {
        final Map<Integer, PathResult> results = new LinkedHashMap<>();   // agentId -> đường mới
        int deferred;           // số yêu cầu bị hoãn sang frame sau
        long usedNanos;         // thời gian đã dùng trong frame
        boolean overBudget;     // true nếu dùng quá ngân sách hoặc còn yêu cầu phải hoãn
        long longestWait;       // trong các yêu cầu vừa xử lý, đợi lâu nhất bao nhiêu frame
    }

    private final PathFinder finder;
    private final long budgetNanos;
    private final LongSupplier clock;    // đồng hồ; test có thể thay bằng đồng hồ giả
    private final LinkedHashMap<Integer, Request> queue = new LinkedHashMap<>();
    private final Map<Integer, PathResult> cache = new HashMap<>();   // đường gần nhất của mỗi agent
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

    /** Agent xin tìm đường (hoặc đổi đích khi vẫn đang chờ). */
    void request(int agentId, Cell start, Cell goal) {
        Request old = queue.get(agentId);
        long since = (old == null) ? frame : old.frame();
        queue.put(agentId, new Request(start, goal, since));   // put lại khóa cũ giữ nguyên vị trí
    }

    /** Gọi đúng một lần mỗi frame. */
    FrameReport runFrame(Grid g) {
        FrameReport report = new FrameReport();
        long begin = clock.getAsLong();

        Iterator<Map.Entry<Integer, Request>> it = queue.entrySet().iterator();
        while (it.hasNext()) {
            // Luôn làm ít nhất 1 yêu cầu, để ngân sách quá nhỏ cũng không bị kẹt mãi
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

    /** Đường gần nhất đã tính cho agent (null nếu chưa có). Dùng trong lúc đang chờ lượt. */
    PathResult lastResult(int agentId) {
        return cache.get(agentId);
    }

    int pending() {
        return queue.size();
    }

    /** Bỏ một agent (ví dụ khi giảm số diều hâu). */
    void remove(int agentId) {
        queue.remove(agentId);
        cache.remove(agentId);
    }

    /** Xóa hết, dùng khi chơi lại. */
    void clear() {
        queue.clear();
        cache.clear();
    }
}
