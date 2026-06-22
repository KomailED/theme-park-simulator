package ir.ac.kharazmi.ds.avl;

import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * AvlNode — single node of the AVL tree.
 *
 * Fields:
 *   data   : reference to the Visitor object (not a copy; changes propagate everywhere)
 *   left   : left child  (id < this.data.id)
 *   right  : right child (id > this.data.id)
 *   height : height of this subtree; used to compute balance factors
 */
public class AvlNode {

    private Visitor data;
    private AvlNode left;
    private AvlNode right;
    private int     height;

    // Creates a leaf node with height 1
    public AvlNode(Visitor data) {
        this.data   = data;
        this.left   = null;
        this.right  = null;
        this.height = 1;
    }

    // --- Getters / Setters ---

    public Visitor getData()  { return data; }
    public AvlNode getLeft()  { return left; }
    public AvlNode getRight() { return right; }
    public int     getHeight(){ return height; }

    public void setData(Visitor data)   { this.data   = data; }
    public void setLeft(AvlNode left)   { this.left   = left; }
    public void setRight(AvlNode right) { this.right  = right; }
    public void setHeight(int height)   { this.height = height; }
}
