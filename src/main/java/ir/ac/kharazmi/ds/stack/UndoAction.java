package ir.ac.kharazmi.ds.stack;

import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * UndoAction — immutable record of a reverse operation stored on the UndoStack.
 *
 * Each user command pushes its mirror operation so that UNDO can replay it:
 *   ADD_VISITOR     → pushes DELETE_VISITOR
 *   DELETE_VISITOR  → pushes ADD_VISITOR
 *   JOIN_QUEUE      → pushes LEAVE_QUEUE
 *   LEAVE_QUEUE     → pushes JOIN_QUEUE
 *   JOIN_GROUP_QUEUE  → pushes LEAVE_GROUP_QUEUE
 *   LEAVE_GROUP_QUEUE → pushes JOIN_GROUP_QUEUE
 *
 * Fields:
 *   undoType : which reverse operation to execute
 *   visitor  : affected visitor (null for group operations)
 *   rideName : target ride (null for visitor-only operations)
 *   groupIds : array of visitor ids for group operations (null otherwise)
 */
public class UndoAction {

    public enum UndoType {
        ADD_VISITOR, DELETE_VISITOR,
        JOIN_QUEUE,  LEAVE_QUEUE,
        JOIN_GROUP_QUEUE, LEAVE_GROUP_QUEUE
    }

    private final UndoType undoType;
    private final Visitor  visitor;
    private final String   rideName;
    private final int[]    groupIds;

    // Constructor for single-visitor operations
    public UndoAction(UndoType undoType, Visitor visitor, String rideName) {
        this.undoType = undoType;
        this.visitor  = visitor;
        this.rideName = rideName;
        this.groupIds = null;
    }

    // Constructor for group operations
    public UndoAction(UndoType undoType, int[] groupIds, String rideName) {
        this.undoType = undoType;
        this.visitor  = null;
        this.rideName = rideName;
        if (groupIds != null) {
            this.groupIds = new int[groupIds.length];
            System.arraycopy(groupIds, 0, this.groupIds, 0, groupIds.length);
        } else {
            this.groupIds = null;
        }
    }

    // --- Getters ---

    public UndoType getUndoType() { return undoType; }
    public Visitor  getVisitor()  { return visitor; }
    public String   getRideName() { return rideName; }
    public int[]    getGroupIds() { return groupIds; }
}
