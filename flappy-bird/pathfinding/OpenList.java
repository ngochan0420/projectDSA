interface OpenList<T> {
    void add(T item);

    T poll();

    boolean isEmpty();
}
