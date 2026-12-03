package vault;

import java.util.Iterator;
import java.util.NoSuchElementException;

/** CO2: singly linked list that stores the full complaint / repair history in the order it happened. */
public class TicketList implements Iterable<Ticket> {

    private static class Node {
        final Ticket data;
        Node next;
        Node(Ticket data) { this.data = data; }
    }

    private Node head;
    private Node tail;
    private int size;

    public void add(Ticket t) {
        Node node = new Node(t);
        if (head == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    /** CO4: linear search by ticket id. */
    public Ticket find(int id) {
        for (Node n = head; n != null; n = n.next) {
            if (n.data.getId() == id) return n.data;
        }
        return null;
    }

    public int size() { return size; }

    @Override
    public Iterator<Ticket> iterator() {
        return new Iterator<Ticket>() {
            private Node current = head;

            @Override public boolean hasNext() { return current != null; }

            @Override public Ticket next() {
                if (current == null) throw new NoSuchElementException();
                Ticket t = current.data;
                current = current.next;
                return t;
            }
        };
    }
}
