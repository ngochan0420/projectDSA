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
import java.util.Comparator;
import java.util.NoSuchElementException;

class MinHeap<T> {
    private static final int DEFAULT_CAPACITY = 16;

    private final Comparator<? super T> order;
    private Object[] items;
    private int size;

    MinHeap(Comparator<? super T> order) {
        this(order, DEFAULT_CAPACITY);
    }

    MinHeap(Comparator<? super T> order, int capacity) {
        if (order == null) {
            throw new IllegalArgumentException("Comparator không được null");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Sức chứa phải > 0: " + capacity);
        }
        this.order = order;
        this.items = new Object[capacity];
    }

    void add(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Không thêm phần tử null vào heap");
        }
        if (size == items.length) {
            items = Arrays.copyOf(items, items.length * 2);
        }
        items[size] = item;
        siftUp(size);
        size++;
    }

    T peek() {
        if (size == 0) {
            throw new NoSuchElementException("Heap rỗng");
        }
        return get(0);
    }

    T poll() {
        T top = peek();
        size--;
        items[0] = items[size];
        items[size] = null;
        if (size > 0) {
            siftDown(0);
        }
        return top;
    }

    int size() {
        return size;
    }

    boolean isEmpty() {
        return size == 0;
    }

    void clear() {
        Arrays.fill(items, 0, size, null);
        size = 0;
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (!less(i, parent)) {
                break;
            }
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        while (true) {
            int left = 2 * i + 1;
            if (left >= size) {
                break;
            }
            int right = left + 1;
            int smallest = (right < size && less(right, left)) ? right : left;
            if (!less(smallest, i)) {
                break;
            }
            swap(i, smallest);
            i = smallest;
        }
    }

    private boolean less(int a, int b) {
        return order.compare(get(a), get(b)) < 0;
    }

    private void swap(int a, int b) {
        Object tmp = items[a];
        items[a] = items[b];
        items[b] = tmp;
    }

    @SuppressWarnings("unchecked")
    private T get(int i) {
        return (T) items[i];
    }
}
