package ir.ac.kharazmi.ds.visitor;

/**
 * Visitor — represents a single park guest.
 *
 * Fields:
 *   id             : unique integer identifier
 *   name           : display name
 *   type           : NORMAL | VIP
 *   status         : FREE | IN_QUEUE | IN_RIDE  (runtime state)
 *   activeRideName : name of the ride the visitor is queued/riding (null if FREE)
 *   queueEnterTime : simulation time when visitor joined a queue (-1 if not queued)
 *   arrivalTime    : simulation time when visitor was added to the park
 *   patience       : max wait-time in minutes; ≤0 means patience feature disabled
 *   groupId        : bonus group id (-1 means not part of a group)
 *
 * Note: AVL tree nodes store a reference to this object, not a copy,
 *       so status/type changes are visible system-wide immediately.
 */
public class Visitor {

    private int    id;
    private String name;
    public  enum Type   { NORMAL, VIP }
    private Type   type;
    public  enum Status { FREE, IN_QUEUE, IN_RIDE }
    private Status status         = Status.FREE;
    private String activeRideName = null;
    private int    queueEnterTime = -1;
    private int    arrivalTime;
    private int    patience;
    private int    groupId        = -1;

    // Creates a visitor with all required attributes
    public Visitor(int id, String name, Type type, int arrivalTime, int patience) {
        this.id          = id;
        this.name        = name;
        this.type        = type;
        this.arrivalTime = arrivalTime;
        this.patience    = patience;
    }

    // --- Getters ---

    public int    getId()            { return id; }
    public String getName()          { return name; }
    public Type   getType()          { return type; }
    public Status getStatus()        { return status; }
    public String getActiveRideName(){ return activeRideName; }
    public int    getQueueEnterTime(){ return queueEnterTime; }
    public int    getArrivalTime()   { return arrivalTime; }
    public int    getPatience()      { return patience; }
    public int    getGroupId()       { return groupId; }

    // --- Setters ---

    public void setType(Type type)                     { this.type = type; }
    public void setStatus(Status status)               { this.status = status; }
    public void setActiveRideName(String activeRideName){ this.activeRideName = activeRideName; }
    public void setQueueEnterTime(int queueEnterTime)  { this.queueEnterTime = queueEnterTime; }
    public void setPatience(int patience)              { this.patience = patience; }
    public void setGroupId(int groupId)                { this.groupId = groupId; }

    // Returns a multi-line summary (used by VISITOR_INFO command)
    @Override
    public String toString() {
        return "Visitor Information\n"
             + "-------------------\n"
             + "ID: "           + id           + "\n"
             + "Name: "         + name         + "\n"
             + "Type: "         + type         + "\n"
             + "Status: "       + status       + "\n"
             + "Location: "     + (activeRideName != null ? activeRideName : "Park (free)") + "\n"
             + "Arrival Time: " + arrivalTime  + "\n"
             + "Patience: "     + patience     + "\n";
    }
}
