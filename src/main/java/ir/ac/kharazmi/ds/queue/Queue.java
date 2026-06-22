package ir.ac.kharazmi.ds.queue;

import ir.ac.kharazmi.ds.linked_list.LinkedList;
import ir.ac.kharazmi.ds.linked_list.Node;
import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * Queue — priority-aware FIFO queue backed by a custom LinkedList.
 *
 * Insertion rules:
 *   NORMAL visitor  → appended at the tail (standard FIFO)
 *   VIP    visitor  → inserted after the last existing VIP node,
 *                     or at the head if no VIP is currently in the queue
 *
 * Group enqueue preserves relative order of the group and honours
 * the same VIP-prefix rule for the group as a whole.
 *
 * Operations:
 *   enqueue / enqueueGroup : O(n) worst-case (scan VIP prefix)
 *   dequeue                : O(1)
 *   leave                  : O(n) — mid-list removal by id
 *   size                   : O(n) — linear scan (no counter field)
 *   isEmpty                : O(1)
 */
public class Queue {

    private final LinkedList list;

    public Queue() {
        this.list = new LinkedList();
    }

    // --- Enqueue ---

    // Inserts a single visitor following the VIP-priority rule
    public void enqueue(Visitor v) {
        if (list.isEmpty()) {
            list.addFirst(v);
        } else if (v.getType() == Visitor.Type.NORMAL) {
            list.addLast(v);
        } else if (!hasVip()) {
            list.addFirst(v);
        } else {
            // Walk to the last VIP node, then insert after it
            Node node = list.getHead();
            while (node.getNext() != null &&
                   node.getNext().getData().getType() == Visitor.Type.VIP) {
                node = node.getNext();
            }
            if (node.getNext() == null) {
                list.addLast(v);
            } else {
                Node newNode = new Node(v);
                newNode.setNext(node.getNext());
                node.setNext(newNode);
            }
        }
    }

    // Inserts a group of visitors as a contiguous block
    // If the group contains any VIP, the block is placed after the
    // last existing VIP in the queue; otherwise it goes to the tail
    public void enqueueGroup(Visitor[] group) {
        if (group == null || group.length == 0) return;

        // Build the node chain and detect if any member is VIP
        Node chainHead = null;
        Node chainTail = null;
        boolean groupHasVip = false;

        for (Visitor v : group) {
            if (v == null) continue;
            if (v.getType() == Visitor.Type.VIP) groupHasVip = true;
            Node n = new Node(v);
            if (chainHead == null) { chainHead = chainTail = n; }
            else { chainTail.setNext(n); chainTail = n; }
        }

        if (chainHead == null) return;

        if (list.isEmpty()) {
            list.addChainFirst(chainHead, chainTail);
            return;
        }

        if (!groupHasVip) {
            list.addChainLast(chainHead, chainTail);
            return;
        }

        // Find the end of the current VIP prefix and insert after it
        Node head = list.getHead();
        if (head.getData().getType() != Visitor.Type.VIP) {
            list.addChainFirst(chainHead, chainTail);
            return;
        }
        Node lastVip = head;
        while (lastVip.getNext() != null &&
               lastVip.getNext().getData().getType() == Visitor.Type.VIP) {
            lastVip = lastVip.getNext();
        }
        list.insertChainAfter(lastVip, chainHead, chainTail);
    }

    // --- Dequeue / Leave ---

    // Removes and returns the front visitor — O(1)
    public Visitor dequeue() {
        return list.deleteFirst();
    }

    // Removes a visitor by id from any position in the queue — O(n)
    public boolean leave(int id) {
        return list.deleteById(id);
    }

    // --- Utility ---

    // Returns the number of visitors currently in the queue — O(n)
    public int size() {
        int count = 0;
        Node node = this.list.getHead();
        while (node != null) { count++; node = node.getNext(); }
        return count;
    }

    public boolean isEmpty() {
        return list.isEmpty();
    }

    // Returns "[id(VIP), id, ...]" representation
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        Node cur = list.getHead();
        while (cur != null) {
            Visitor v = cur.getData();
            sb.append(v.getId());
            if (v.getType() == Visitor.Type.VIP) sb.append("(VIP)");
            if (cur.getNext() != null) sb.append(", ");
            cur = cur.getNext();
        }
        sb.append("]");
        return sb.toString();
    }

    // --- Private helpers ---

    // Returns true if at least one VIP is in the queue
    private boolean hasVip() {
        Node node = list.getHead();
        while (node != null) {
            if (node.getData().getType() == Visitor.Type.VIP) return true;
            node = node.getNext();
        }
        return false;
    }
}
