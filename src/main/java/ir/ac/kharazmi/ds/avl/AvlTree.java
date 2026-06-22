package ir.ac.kharazmi.ds.avl;

import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * AvlTree — self-balancing binary search tree keyed on Visitor.id.
 *
 * Provides O(log n) insert, search and delete.
 * Nodes store references to Visitor objects, not copies, so any
 * in-place mutation (e.g. MAKE_VIP) is visible everywhere.
 *
 * Public API:
 *   insert(Visitor)     : add a visitor; returns false on duplicate id
 *   delete(int id)      : remove a visitor by id; returns false if not found
 *   findVisitor(int id) : return the Visitor, or null if not found
 *   contains(int id)    : true if the id exists in the tree
 *
 * Rotations and balance helpers are private implementation details.
 */
public class AvlTree {

    private AvlNode root;
    private boolean inserted;  // set by recursive insert to signal success/duplicate
    private boolean deleted;   // set by recursive delete to signal success/not-found

    public AvlTree() {
        this.root     = null;
        this.inserted = false;
        this.deleted  = false;
    }

    // --- Public API ---

    // Inserts a visitor; returns true on success, false if id already exists
    public boolean insert(Visitor v) {
        this.inserted = false;
        this.root     = insert(this.root, v);
        return this.inserted;
    }

    // Deletes the visitor with the given id; returns true on success
    public boolean delete(int id) {
        this.deleted = false;
        this.root    = delete(this.root, id);
        return this.deleted;
    }

    // Returns the Visitor with the given id, or null if not found — O(log n)
    public Visitor findVisitor(int id) {
        AvlNode n = search(this.root, id);
        return (n == null) ? null : n.getData();
    }

    // Returns true if a visitor with the given id exists in the tree — O(log n)
    public boolean contains(int id) {
        return search(this.root, id) != null;
    }

    // --- Private recursive helpers ---

    // Recursive BST insert with AVL rebalancing
    private AvlNode insert(AvlNode node, Visitor v) {
        if (node == null) {
            this.inserted = true;
            return new AvlNode(v);
        }
        if (v.getId() < node.getData().getId()) {
            node.setLeft(insert(node.getLeft(), v));
        } else if (v.getId() > node.getData().getId()) {
            node.setRight(insert(node.getRight(), v));
        } else {
            this.inserted = false;  // duplicate id
            return node;
        }
        updateHeight(node);
        return rebalance(node, v.getId());
    }

    // Recursive BST delete with AVL rebalancing
    private AvlNode delete(AvlNode node, int id) {
        if (node == null) return null;
        if (id < node.getData().getId()) {
            node.setLeft(delete(node.getLeft(), id));
        } else if (id > node.getData().getId()) {
            node.setRight(delete(node.getRight(), id));
        } else {
            this.deleted = true;
            if (node.getLeft() == null || node.getRight() == null) {
                // 0 or 1 child
                node = (node.getLeft() != null) ? node.getLeft() : node.getRight();
            } else {
                // 2 children: replace with in-order successor
                AvlNode successor = minNode(node.getRight());
                node.setData(successor.getData());
                node.setRight(delete(node.getRight(), successor.getData().getId()));
            }
        }
        if (node == null) return null;
        updateHeight(node);
        return rebalanceAfterDelete(node);
    }

    // Recursive search by id; returns the matching AvlNode or null
    private AvlNode search(AvlNode node, int id) {
        if (node == null)                      return null;
        if (id < node.getData().getId())       return search(node.getLeft(),  id);
        else if (id > node.getData().getId())  return search(node.getRight(), id);
        else                                   return node;
    }

    // --- Rebalancing ---

    // Rebalances after insert (uses inserted key to determine rotation case)
    private AvlNode rebalance(AvlNode node, int insertedId) {
        int balance = getBalance(node);
        if (balance > 1) {
            if (insertedId < node.getLeft().getData().getId()) return rightRotate(node); // LL
            node.setLeft(leftRotate(node.getLeft()));                                    // LR
            return rightRotate(node);
        }
        if (balance < -1) {
            if (insertedId > node.getRight().getData().getId()) return leftRotate(node); // RR
            node.setRight(rightRotate(node.getRight()));                                 // RL
            return leftRotate(node);
        }
        return node;
    }

    // Rebalances after delete (uses balance factors to determine rotation case)
    private AvlNode rebalanceAfterDelete(AvlNode node) {
        int balance = getBalance(node);
        if (balance > 1) {
            if (getBalance(node.getLeft()) >= 0) return rightRotate(node);   // LL
            node.setLeft(leftRotate(node.getLeft()));                         // LR
            return rightRotate(node);
        }
        if (balance < -1) {
            if (getBalance(node.getRight()) <= 0) return leftRotate(node);   // RR
            node.setRight(rightRotate(node.getRight()));                      // RL
            return leftRotate(node);
        }
        return node;
    }

    // Right rotation: makes node's left child the new root of this subtree
    private AvlNode rightRotate(AvlNode node) {
        AvlNode newRoot = node.getLeft();
        node.setLeft(newRoot.getRight());
        newRoot.setRight(node);
        updateHeight(node);
        updateHeight(newRoot);
        return newRoot;
    }

    // Left rotation: makes node's right child the new root of this subtree
    private AvlNode leftRotate(AvlNode node) {
        AvlNode newRoot = node.getRight();
        node.setRight(newRoot.getLeft());
        newRoot.setLeft(node);
        updateHeight(node);
        updateHeight(newRoot);
        return newRoot;
    }

    // --- Utility ---

    // Returns the height of a node (0 if null)
    private int height(AvlNode node) {
        return (node == null) ? 0 : node.getHeight();
    }

    // Returns balance factor = height(left) - height(right)
    private int getBalance(AvlNode node) {
        return height(node.getLeft()) - height(node.getRight());
    }

    // Recalculates and sets the height of a node from its children
    private void updateHeight(AvlNode node) {
        node.setHeight(1 + Math.max(height(node.getLeft()), height(node.getRight())));
    }

    // Returns the leftmost (minimum) node in the given subtree
    private AvlNode minNode(AvlNode node) {
        while (node != null && node.getLeft() != null) node = node.getLeft();
        return node;
    }
}
