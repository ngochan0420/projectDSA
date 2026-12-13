class ReplanCheckPathFinder extends ReplanFullPathFinder {
    @Override
    public String name() {
        return "Replan Check (A*)";
    }

    @Override
    public void onCellChanged(Grid g, Cell c) {
        if (dirty || lastStart == null || g != lastGrid) {
            dirty = true;
            return;
        }
        boolean blocked = g.isBlocked(c.x(), c.y());

        if (!found) {
            if (!blocked) {
                dirty = true;
            }
            return;
        }

        int i = positionOf(c);
        if (i >= 0) {
            if (blocked) {
                dirty = true;
                return;
            }
            if (i == head) {
                return;
            }
            int newCost = g.cost[c.y()][c.x()];
            if (newCost > stepCost[i]) {
                dirty = true;
            } else {
                remainingCost -= stepCost[i] - newCost;
                stepCost[i] = newCost;
            }
            return;
        }

        if (blocked) {
            return;
        }
        int lowerBound = manhattan(lastStart, c) - 1 + g.cost[c.y()][c.x()] + manhattan(c, lastGoal);
        if (lowerBound < remainingCost) {
            dirty = true;
        }
    }

    private static int manhattan(Cell a, Cell b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }
}
