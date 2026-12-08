/** Bản đồ lưới. cost[y][x] là chi phí để BƯỚC VÀO ô (số nguyên dương), BLOCKED = tường. */
class Grid {
    static final int BLOCKED = -1;

    int width, height;
    int[][] cost;

    /** Tạo lưới trống, mọi ô chi phí 1. */
    Grid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Kích thước lưới phải > 0: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.cost = new int[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cost[y][x] = 1;
            }
        }
    }

    boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    /** Ô ngoài bản đồ cũng coi như bị chặn. */
    boolean isBlocked(int x, int y) {
        return !inBounds(x, y) || cost[y][x] == BLOCKED;
    }

    void block(int x, int y) {
        checkBounds(x, y);
        cost[y][x] = BLOCKED;
    }

    void unblock(int x, int y, int cost) {
        checkBounds(x, y);
        if (cost <= 0) {
            throw new IllegalArgumentException("Chi phí phải là số nguyên dương: " + cost);
        }
        this.cost[y][x] = cost;
    }

    private void checkBounds(int x, int y) {
        if (!inBounds(x, y)) {
            throw new IllegalArgumentException("Ô (" + x + "," + y + ") nằm ngoài bản đồ");
        }
    }
}
