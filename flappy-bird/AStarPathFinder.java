/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package lab1;

/**
 *
 * @author PC
 */



import java.util.Arrays;
import java.util.Collections;

class AStarPathFinder implements PathFinder {
    private static final int[] DX = {0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0};

    boolean recordExplored = true;

    private record Node(int index, int g, int f) {}

    // f nhỏ hơn đi trước; nếu bằng nhau thì ưu tiên g lớn hơn (gần đích hơn)
    private static int compare(Node a, Node b) {
        if (a.f() != b.f()) {
            return Integer.compare(a.f(), b.f());
        }
        return Integer.compare(b.g(), a.g());
    }

    @Override
    public String name() {
        return "A*";
    }

    @Override
    public PathResult route(Grid g, Cell start, Cell goal) {
        long begin = System.nanoTime();
        PathResult result = new PathResult();

        if (g.isBlocked(start.x(), start.y()) || g.isBlocked(goal.x(), goal.y())) {
            result.nanos = System.nanoTime() - begin;
            return result;
        }

        int w = g.width;
        int[] dist = new int[w * g.height];
        int[] parent = new int[w * g.height];
        Arrays.fill(dist, Integer.MAX_VALUE);
        Arrays.fill(parent, -1);

        MinHeap<Node> open = new MinHeap<>(AStarPathFinder::compare);
        int startIndex = start.y() * w + start.x();
        int goalIndex = goal.y() * w + goal.x();
        dist[startIndex] = 0;
        open.add(new Node(startIndex, 0, heuristic(start.x(), start.y(), goal)));

        while (!open.isEmpty()) {
            Node node = open.poll();
            int u = node.index();
            if (node.g() > dist[u]) {
                continue;
            }

            int x = u % w;
            int y = u / w;
            result.expanded++;
            if (recordExplored) {
                result.explored.add(new Cell(x, y));
            }

            if (u == goalIndex) {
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
                    open.add(new Node(v, newDist, newDist + heuristic(nx, ny, goal)));
                }
            }
        }

        result.nanos = System.nanoTime() - begin;
        return result;
    }

   
    static int heuristic(int x, int y, Cell goal) {
        return Math.abs(x - goal.x()) + Math.abs(y - goal.y());
    }

    @Override
    public void onCellChanged(Grid g, Cell c) {
    }
}
