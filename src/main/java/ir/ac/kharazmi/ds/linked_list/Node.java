package ir.ac.kharazmi.ds.linked_list;

import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * Node — single element of the singly-linked list.
 *
 * Fields:
 *   data : Visitor reference stored in this node
 *   next : pointer to the next node (null if tail)
 */
public class Node {

    private Visitor data;
    private Node next;

    // Creates a node holding the given visitor; next is null
    public Node(Visitor data) {
        this.data = data;
        this.next = null;
    }

    // --- Getters / Setters ---

    public Visitor getData() { return data; }

    public Node getNext()    { return next; }

    public void setNext(Node next) { this.next = next; }
}
