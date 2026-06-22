package ir.ac.kharazmi.ds.stack;

/**
 * UndoStack — LIFO stack for undo operations, backed by a linked list.
 *
 * Each node holds one UndoAction (the reverse of the last user command).
 * Only PUSH and POP are needed; no random-access or peek required.
 *
 * Operations:
 *   push    : O(1) — prepend to front
 *   pop     : O(1) — remove from front
 *   isEmpty : O(1)
 */
public class UndoStack {

    private StackNode top;  // top of the stack (most recently pushed node)

    public UndoStack() {
        this.top = null;
    }

    // Pushes a new undo action onto the top of the stack — O(1)
    public void push(UndoAction data) {
        StackNode node = new StackNode(data);
        node.setNext(this.top);
        this.top = node;
    }

    // Removes and returns the top node; returns null if empty — O(1)
    public StackNode pop() {
        if (isEmpty()) return null;
        StackNode node = this.top;
        this.top = this.top.getNext();
        return node;
    }

    // Returns true if the stack contains no elements
    public boolean isEmpty() {
        return this.top == null;
    }
}
