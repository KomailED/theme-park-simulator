package ir.ac.kharazmi.ds.min_heap;

import ir.ac.kharazmi.ds.event.Event;

/**
 * MinHeap — array-based binary min-heap of Events, ordered by event time.
 *
 * Serves as the simulation's event queue: the next event to process is
 * always the one with the smallest time (the root).
 *
 * Operations:
 *   insert      : O(log n) — append + sift up
 *   extractMin  : O(log n) — swap root with last, shrink, sift down
 *   peek        : O(1)
 *   isEmpty     : O(1)
 */
public class MinHeap {

    private final Event[] heap;
    private int           size;
    private static final int DEFAULT_CAPACITY = 1000;

    // Creates an empty heap with default capacity
    public MinHeap() {
        this.heap = new Event[DEFAULT_CAPACITY];
        this.size = 0;
    }

    // Inserts a new event and restores the heap property — O(log n)
    public void insert(Event e) {
        heap[size++] = e;
        siftUp();
    }

    // Removes and returns the event with the smallest time — O(log n)
    // Returns null if the heap is empty
    public Event extractMin() {
        if (isEmpty()) return null;
        Event min = heap[0];
        heap[0] = heap[--size];
        if (size > 1) siftDown();
        return min;
    }

    // Returns the minimum-time event without removing it — O(1)
    public Event peek() {
        return isEmpty() ? null : heap[0];
    }

    public boolean isEmpty() { return size == 0; }

    // --- Private heap helpers ---

    // Moves the last element up until the heap property is restored
    private void siftUp() {
        int i = size - 1;
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (heap[i].compareTo(heap[parent]) < 0) {
                swap(i, parent);
                i = parent;
            } else break;
        }
    }

    // Moves the root element down until the heap property is restored
    private void siftDown() {
        int parent = 0;
        while (2 * parent + 1 < size) {
            int left     = 2 * parent + 1;
            int right    = 2 * parent + 2;
            int smallest = (right < size && heap[right].compareTo(heap[left]) < 0) ? right : left;
            if (heap[parent].compareTo(heap[smallest]) <= 0) break;
            swap(parent, smallest);
            parent = smallest;
        }
    }

    private void swap(int i, int j) {
        Event tmp = heap[i];
        heap[i]   = heap[j];
        heap[j]   = tmp;
    }
}
