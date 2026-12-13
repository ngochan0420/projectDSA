class ReplanWalkBench {
    public static void main(String[] args) {
        int n = args.length > 0 ? Integer.parseInt(args[0]) : 150;
        Grid g = new Grid(n, n);
        for (int y = 1; y < n - 1; y += 2) {
            int from = (y % 4 == 1) ? 0 : 1;
            for (int x = from; x < n - 1 + from && x < n; x++) {
                g.block(x, y);
            }
        }
        long best = Long.MAX_VALUE;
        int length = 0;
        for (int rep = 0; rep < 3; rep++) {
            ReplanCheckPathFinder f = new ReplanCheckPathFinder();
            f.setRecordExplored(false);
            Cell goal = new Cell(n - 1, n - 1);
            Cell start = new Cell(0, 0);
            PathResult r = f.route(g, start, goal);
            length = r.path.size();
            long t0 = System.nanoTime();
            for (int i = 1; i < length; i++) {
                start = r.path.get(1);
                r = f.route(g, start, goal);
            }
            best = Math.min(best, System.nanoTime() - t0);
        }
        System.out.printf("%dx%d: path length %d cells, walking the whole path took %.2f ms (best of 3)%n",
                n, n, length, best / 1e6);
    }
}
