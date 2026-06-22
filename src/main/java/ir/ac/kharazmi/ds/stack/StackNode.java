package ir.ac.kharazmi.ds.stack;

/**
 * StackNode — single node of the linked-list-based UndoStack.
 *
 * Fields:
 *   data : the UndoAction stored at this position
 *   next : pointer to the node below (null at the bottom of the stack)
 */
public class StackNode {

    private UndoAction data;
    private StackNode  next;

    // Creates a node with the given action; next is null
    public StackNode(UndoAction data) {
        this.data = data;
        this.next = null;
    }

    // --- Getters / Setters ---

    public UndoAction getData()         { return data; }
    public StackNode  getNext()         { return next; }
    public void       setNext(StackNode next) { this.next = next; }
}
