/** Giao diện chung cho Dijkstra, A*, các cách tìm lại đường. */
interface PathFinder {
    String name();

    PathResult route(Grid g, Cell start, Cell goal);

    /** Báo một ô vừa bị chặn/mở. Bản incremental dùng, bản khác để trống. */
    void onCellChanged(Grid g, Cell c);
}
