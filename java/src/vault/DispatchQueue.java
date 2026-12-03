package vault;

/** CO3: circular queue of ticket ids waiting for dispatch (first in, first out). */
public class DispatchQueue {
    private final int[] data;
    private int front;
    private int size;

    public DispatchQueue(int capacity) { data = new int[capacity]; }

    public boolean enqueue(int ticketId) {
        if (size == data.length) return false;
        data[(front + size) % data.length] = ticketId;
        size++;
        return true;
    }

    /** Returns -1 when the queue is empty. */
    public int dequeue() {
        if (size == 0) return -1;
        int id = data[front];
        front = (front + 1) % data.length;
        size--;
        return id;
    }

    public void clear() { front = 0; size = 0; }
    public boolean isEmpty() { return size == 0; }
    public int size() { return size; }
}
