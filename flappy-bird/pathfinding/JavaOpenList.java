import java.util.Comparator;
import java.util.PriorityQueue;

class JavaOpenList<T> implements OpenList<T> {
    private final PriorityQueue<T> queue;

    JavaOpenList(Comparator<? super T> order) {
        this.queue = new PriorityQueue<>(order);
    }

    @Override
    public void add(T item) {
        queue.add(item);
    }

    @Override
    public T poll() {
        return queue.poll();
    }

    @Override
    public boolean isEmpty() {
        return queue.isEmpty();
    }
}
