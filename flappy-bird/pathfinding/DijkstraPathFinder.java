import java.util.Arrays;
import java.util.Collections;
import java.util.PriorityQueue;

/**
 * Dijkstra 4 hướng trên lưới có chi phí nguyên dương. Dùng làm đáp án chuẩn.
 * Độ phức tạp O(V log V) với V = width * height (mỗi ô tối đa 4 cạnh).
 */
class DijkstraPathFinder implements PathFinder {
    private static final int[] DX = {0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0};

    boolean recordExplored = true;   // tắt khi benchmark

    /** Một phần tử trong hàng đợi: ô (đánh số y*width+x) và khoảng cách lúc đưa vào. */
    private record Node(int index, int dist) {}

    @Override
    public String name() {
        return "Dijkstra";
    }

    @Override
    public PathResult route(Grid g, Cell start, Cell goal) {
        long begin = System.nanoTime();
        PathResult result = new PathResult();

        // start hoặc goal nằm trong tường / ngoài bản đồ -> NO PATH
        if (g.isBlocked(start.x(), start.y()) || g.isBlocked(goal.x(), goal.y())) {
            result.nanos = System.nanoTime() - begin;
            return result;
        }

        int w = g.width;
        int[] dist = new int[w * g.height];     // chi phí nhỏ nhất đã biết từ start
        int[] parent = new int[w * g.height];   // ô đứng trước trên đường tốt nhất
        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);

        PriorityQueue<Node> queue = new PriorityQueue<>((a, b) -> Integer.compare(a.dist(), b.dist()));
        int startIndex = start.y() * w + start.x();
        int goalIndex = goal.y() * w + goal.x();
        dist[startIndex] = 0;
        queue.add(new Node(startIndex, 0));

        while (!queue.isEmpty()) {
            Node node = queue.poll();
            int u = node.index();
            if (node.dist() > dist[u]) {
                continue;   // bản cũ trong heap, ô này đã được xét với giá rẻ hơn
            }

            int x = u % w;
            int y = u / w;
            result.expanded++;
            if (recordExplored) {
                result.explored.add(new Cell(x, y));
            }

            if (u == goalIndex) {   // lấy goal ra khỏi heap thì dist đã là nhỏ nhất
                result.found = true;
                result.totalCost = dist[u];
                for (int i = u; i != -1; i = parent[i]) {
                    result.path.add(new Cell(i % w, i / w));
                }
                Collections.reverse(result.path);
                break;
            }

            for (int d = 0; d < 4; d++) {
                int nx = x + DX[d];
                int ny = y + DY[d];
                if (g.isBlocked(nx, ny)) {
                    continue;
                }
                int v = ny * w + nx;
                int newDist = dist[u] + g.cost[ny][nx];
                if (newDist < dist[v]) {
                    dist[v] = newDist;
                    parent[v] = u;
                    queue.add(new Node(v, newDist));
                }
            }
        }

        result.nanos = System.nanoTime() - begin;
        return result;
    }

    @Override
    public void onCellChanged(Grid g, Cell c) {
        // Dijkstra luôn tìm lại từ đầu nên không cần nhớ gì
    }
}
