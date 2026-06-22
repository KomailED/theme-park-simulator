package ir.ac.kharazmi.ds.linked_list;

import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * LinkedList — custom singly-linked list of Visitors.
 *
 * Used as the backing structure for the ride Queue.
 * Maintains both head and tail pointers for O(1) append.
 *
 * Operations:
 *   addFirst / addLast       : O(1) insert at front or back
 *   addChainFirst/Last       : O(1) bulk-insert a pre-built node chain
 *   insertChainAfter         : O(1) insert chain after a given node
 *   deleteFirst              : O(1) remove from front
 *   deleteLast               : O(n) remove from back (no prev pointer)
 *   deleteById               : O(n) remove by visitor id
 */
public class LinkedList {

    private Node head;
    private Node tail;

    // Creates an empty list
    public LinkedList() {
        this.head = null;
        this.tail = null;
    }

    // --- Basic accessors ---

    public Node getHead() { return head; }
    public Node getTail() { return tail; }

    public boolean isEmpty() { return head == null; }

    // --- Insert operations ---

    // Inserts a new node at the front — O(1)
    public void addFirst(Visitor v) {
        Node node = new Node(v);
        if (isEmpty()) {
            head = tail = node;
            return;
        }
        node.setNext(head);
        head = node;
    }

    // Appends a new node at the back — O(1)
    public void addLast(Visitor v) {
        Node node = new Node(v);
        if (isEmpty()) {
            head = tail = node;
            return;
        }
        tail.setNext(node);
        tail = node;
    }

    // Prepends an already-built node chain at the front — O(1)
    public void addChainFirst(Node chainHead, Node chainTail) {
        if (chainHead == null) return;
        if (isEmpty()) {
            head = chainHead;
            tail = (chainTail != null) ? chainTail : chainHead;
            return;
        }
        chainTail.setNext(head);
        head = chainHead;
    }

    // Appends an already-built node chain at the back — O(1)
    public void addChainLast(Node chainHead, Node chainTail) {
        if (chainHead == null) return;
        if (isEmpty()) {
            head = chainHead;
            tail = (chainTail != null) ? chainTail : chainHead;
            return;
        }
        tail.setNext(chainHead);
        tail = (chainTail != null) ? chainTail : chainHead;
    }

    // Inserts a node chain immediately after 'prev' — O(1)
    // 'prev' must already be a node in this list
    public void insertChainAfter(Node prev, Node chainHead, Node chainTail) {
        if (prev == null || chainHead == null) return;
        Node after = prev.getNext();
        prev.setNext(chainHead);
        chainTail.setNext(after);
        if (prev == tail) tail = chainTail;
    }

    // --- Remove operations ---

    // Removes and returns the front visitor — O(1)
    public Visitor deleteFirst() {
        if (isEmpty()) return null;
        Visitor v = head.getData();
        head = (head == tail) ? null : head.getNext();
        if (head == null) tail = null;
        return v;
    }

    // Removes and returns the back visitor — O(n)
    public Visitor deleteLast() {
        if (isEmpty()) return null;
        Visitor v = tail.getData();
        if (head == tail) { head = tail = null; return v; }
        Node node = head;
        while (node.getNext() != tail) node = node.getNext();
        node.setNext(null);
        tail = node;
        return v;
    }

    // Removes the first node whose visitor id matches — O(n)
    // Returns true if a node was removed
    public boolean deleteById(int id) {
        if (isEmpty()) return false;
        if (head.getData().getId() == id) { deleteFirst(); return true; }
        Node prev = head;
        Node curr = head.getNext();
        while (curr != null) {
            if (curr.getData().getId() == id) {
                if (curr == tail) deleteLast();
                else prev.setNext(curr.getNext());
                return true;
            }
            prev = curr;
            curr = curr.getNext();
        }
        return false;
    }
}
