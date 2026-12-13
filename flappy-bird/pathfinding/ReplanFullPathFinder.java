import java.util.AbstractList;
import java.util.Arrays;
import java.util.List;

class ReplanFullPathFinder implements PathFinder {
    protected final AStarPathFinder astar = new AStarPathFinder();

    protected Grid lastGrid;
    protected int width;

    protected int[] pathIdx = new int[0];
    protected int[] stepCost = new int[0];
    protected int head;
    protected int len;
    protected int[] posOnPath = new int[0];

    protected boolean found;
    protected int remainingCost = -1;
    protected Cell lastStart;
    protected Cell lastGoal;
    protected boolean dirty = true;

    int replanCount;
    int reuseCount;

    void setRecordExplored(boolean on) {
        astar.recordExplored = on;
    }

    @Override
    public String name() {
        return "Replan Full (A*)";
    }

    @Override
    public PathResult route(Grid g, Cell start, Cell goal) {
        long begin = System.nanoTime();

        if (!dirty && g == lastGrid && goal.equals(lastGoal)) {
            if (start.equals(lastStart)) {
                return reuse(begin);
            }
            int i = found ? positionOf(start) : -1;
            if (i > head) {
                advanceTo(i);
                lastStart = start;
                return reuse(begin);
            }
        }
        return replan(g, start, goal);
    }

    @Override
    public void onCellChanged(Grid g, Cell c) {
        dirty = true;
    }

    void reset() {
        dirty = true;
        lastStart = null;
        lastGoal = null;
    }

    protected int positionOf(Cell c) {
        if (c.x() < 0 || c.x() >= width || c.y() < 0 || c.y() * width + c.x() >= posOnPath.length) {
            return -1;
        }
        int p = posOnPath[c.y() * width + c.x()];
        return (p >= head && p < len) ? p : -1;
    }

    private PathResult replan(Grid g, Cell start, Cell goal) {
        PathResult r = astar.route(g, start, goal);
        replanCount++;
        found = r.found;
        remainingCost = r.totalCost;
        lastStart = start;
        lastGoal = goal;
        dirty = false;
        storePath(g, r.path);
        return r;
    }

    private PathResult reuse(long begin) {
        reuseCount++;
        PathResult r = new PathResult();
        r.found = found;
        r.totalCost = remainingCost;
        r.path = new PathView(pathIdx, head, len, width);
        r.expanded = 0;
        r.nanos = System.nanoTime() - begin;
        return r;
    }

    private void storePath(Grid g, List<Cell> path) {
        if (g != lastGrid || posOnPath.length != g.width * g.height) {
            lastGrid = g;
            width = g.width;
            posOnPath = new int[g.width * g.height];
            Arrays.fill(posOnPath, -1);
        } else {
            for (int i = 0; i < len; i++) {
                posOnPath[pathIdx[i]] = -1;
            }
        }

        len = path.size();
        head = 0;
        pathIdx = new int[len];
        stepCost = new int[len];
        for (int i = 0; i < len; i++) {
            Cell c = path.get(i);
            int idx = c.y() * width + c.x();
            pathIdx[i] = idx;
            posOnPath[idx] = i;
            stepCost[i] = (i == 0) ? 0 : g.cost[c.y()][c.x()];
        }
    }

    private void advanceTo(int i) {
        for (int k = head + 1; k <= i; k++) {
            remainingCost -= stepCost[k];
        }
        head = i;
    }

    private static final class PathView extends AbstractList<Cell> {
        private final int[] idx;
        private final int from;
        private final int size;
        private final int width;

        PathView(int[] idx, int from, int to, int width) {
            this.idx = idx;
            this.from = from;
            this.size = Math.max(0, to - from);
            this.width = width;
        }

        @Override
        public Cell get(int i) {
            if (i < 0 || i >= size) {
                throw new IndexOutOfBoundsException(i);
            }
            int v = idx[from + i];
            return new Cell(v % width, v / width);
        }

        @Override
        public int size() {
            return size;
        }
    }
}
