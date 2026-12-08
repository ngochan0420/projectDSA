interface PathFinder {
    String name();

    PathResult route(Grid g, Cell start, Cell goal);

    void onCellChanged(Grid g, Cell c);
}
