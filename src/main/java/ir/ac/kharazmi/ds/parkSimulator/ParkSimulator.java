package ir.ac.kharazmi.ds.parkSimulator;

import ir.ac.kharazmi.ds.avl.AvlTree;
import ir.ac.kharazmi.ds.event.Event;
import ir.ac.kharazmi.ds.min_heap.MinHeap;
import ir.ac.kharazmi.ds.ride.Ride;
import ir.ac.kharazmi.ds.stack.StackNode;
import ir.ac.kharazmi.ds.stack.UndoAction;
import ir.ac.kharazmi.ds.stack.UndoAction.UndoType;
import ir.ac.kharazmi.ds.stack.UndoStack;
import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * ParkSimulator — central controller of the theme-park simulation.
 *
 * Manages the four core data structures:
 *   AvlTree  : visitor registry (keyed on id; O(log n) search/insert/delete)
 *   MinHeap  : event queue (ordered by simulation time)
 *   UndoStack: reverse-command stack for UNDO support
 *   Ride[]   : fixed-size array of all rides in the park
 *
 * Time model:
 *   Time advances only via the TICK command.
 *   The simulator processes all MinHeap events whose time ≤ targetTime,
 *   then gives every idle ride a chance to start a new round.
 *
 * Undo model:
 *   Every user command that changes state pushes its reverse onto undoStack.
 *   TICK is not undoable. isUndoMode prevents recursive undo-push during replay.
 *
 * Command set (parsed by processCommand):
 *   ADD_VISITOR id name [patience]
 *   DELETE_VISITOR id
 *   VISITOR_INFO id
 *   MAKE_VIP id
 *   JOIN_QUEUE id rideName
 *   JOIN_GROUP_QUEUE rideName id1 id2 ...
 *   LEAVE_QUEUE id rideName
 *   TICK t
 *   UNDO
 *   STATUS
 *   REPORT
 */
public class ParkSimulator {

    // --- State ---

    private int      currentTime;
    private Ride[]   rides;
    private int      rideCount;
    private MinHeap  minHeap;
    private AvlTree  visitors;
    private UndoStack undoStack;

    // When true we are replaying an undo action; no new undo entries are pushed
    private boolean isUndoMode;

    // Auto-incrementing id for JOIN_GROUP_QUEUE (bonus feature)
    private int nextGroupId = 1;

    // --- Constants / accumulators ---

    private static final int MAX_RIDES = 100;

    private String[] eventLog      = new String[10000];
    private int      eventLogCount = 0;

    private long totalWaitTime       = 0;
    private int  totalStartedService = 0;

    // Guards against UNDO being applied immediately after TICK
    private boolean lastCommandWasTick = false;

    // Cache of ids from the last finished batch (displayed in STATUS)
    private String lastFinished = "";

    // --- Constructor ---

    public ParkSimulator() {
        this.currentTime = 0;
        this.rides       = new Ride[MAX_RIDES];
        this.rideCount   = 0;
        this.minHeap     = new MinHeap();
        this.visitors    = new AvlTree();
        this.undoStack   = new UndoStack();
        this.isUndoMode  = false;
    }

    // --- Setup ---

    // Registers a ride with the simulator (call before the command loop)
    public void addRide(Ride ride) {
        rides[rideCount++] = ride;
    }

    // Finds a ride by name; returns null if not found — O(n) linear scan
    public Ride findRideByName(String name) {
        for (int i = 0; i < rideCount; i++) {
            if (rides[i].getName().equals(name)) return rides[i];
        }
        return null;
    }

    // --- TICK (time advancement) ---

    // Advances simulation time by t minutes.
    // Processes all due MinHeap events in chronological order,
    // then lets every idle ride start a new round at targetTime.
    private void tick(int t) {
        if (t <= 0) return;
        int targetTime = this.currentTime + t;

        while (!this.minHeap.isEmpty() && this.minHeap.peek().getTime() <= targetTime) {
            Event event = this.minHeap.extractMin();
            this.currentTime = event.getTime();

            if (event.getType() == Event.Type.END_SERVICE) {
                Ride ride = event.getRide();

                // Finish current round and collect the batch
                Visitor[] finished = ride.finishServiceAndGetFinished();
                if (finished != null && finished.length > 0) {
                    lastFinished = idsList(finished);
                    for (Visitor v : finished) {
                        v.setStatus(Visitor.Status.FREE);
                        v.setActiveRideName(null);
                    }
                    logEvent("T=" + currentTime + ": " + ride.getName()
                             + " Finished (Visitors: " + idsList(finished) + ")");
                }

                // Immediately try to start the next round at the same time
                startRideIfPossible(ride);

            } else if (event.getType() == Event.Type.LEAVE_DUE_TO_PATIENCE) {
                // Patience auto-exit: validate that the event is still relevant
                Ride ride    = event.getRide();
                int  vid     = event.getVisitorId();
                int  stamp   = event.getExpectedQueueEnterTime();

                Visitor v = this.visitors.findVisitor(vid);
                if (v == null) continue;
                if (v.getStatus() != Visitor.Status.IN_QUEUE) continue;
                if (v.getActiveRideName() == null) continue;
                if (!v.getActiveRideName().equals(ride.getName())) continue;
                if (v.getQueueEnterTime() != stamp) continue;  // stale event; visitor re-joined

                boolean removed = ride.leaveQueue(v);
                if (removed) {
                    v.setStatus(Visitor.Status.FREE);
                    v.setActiveRideName(null);
                    v.setQueueEnterTime(-1);
                    logEvent("T=" + currentTime + ": " + ride.getName()
                             + " Visitor " + vid + " left due to patience");
                }
            }
        }

        // After processing all events, advance to the final target time
        // and let idle rides start if any were just filled
        this.currentTime = targetTime;
        for (int i = 0; i < rideCount; i++) startRideIfPossible(rides[i]);
    }

    // --- Visitor management ---

    // Adds a visitor to the AVL tree; pushes DELETE_VISITOR onto undo stack
    public boolean addVisitor(Visitor v) {
        boolean success = this.visitors.insert(v);
        if (success && !this.isUndoMode) {
            undoStack.push(new UndoAction(UndoType.DELETE_VISITOR, v, null));
        }
        return success;
    }

    // Removes a visitor from the AVL tree; pushes ADD_VISITOR onto undo stack
    public boolean deleteVisitor(int id) {
        Visitor v       = this.visitors.findVisitor(id);
        boolean success = this.visitors.delete(id);
        if (v != null && success && !this.isUndoMode) {
            undoStack.push(new UndoAction(UndoType.ADD_VISITOR, v, null));
        }
        return success;
    }

    // Prints visitor information via VISITOR_INFO command
    public void visitorInfo(int id) {
        Visitor v = this.visitors.findVisitor(id);
        if (v != null) System.out.println(v.toString());
        else           System.out.println("Visitor not found!");
    }

    // Upgrades a visitor to VIP and repositions them in their current queue
    public void makeVip(int id) {
        Visitor v = this.visitors.findVisitor(id);
        if (v == null)                          { System.out.println("Visitor not found!");    return; }
        if (v.getType() == Visitor.Type.VIP)    { System.out.println("Visitor is already VIP!"); return; }

        v.setType(Visitor.Type.VIP);

        // If in a queue, reposition according to VIP-insert rule
        if (v.getStatus() == Visitor.Status.IN_QUEUE && v.getActiveRideName() != null) {
            Ride r = findRideByName(v.getActiveRideName());
            if (r != null) { r.leaveQueue(v); r.joinQueue(v); }
        }
    }

    // --- Queue operations ---

    // Enqueues a visitor into a ride's waiting queue.
    // The visitor must be FREE; the ride must exist.
    // Pushes LEAVE_QUEUE onto undo stack.
    public boolean joinQueue(String rideName, int id) {
        Visitor v    = this.visitors.findVisitor(id);
        if (v == null || v.getStatus() != Visitor.Status.FREE) return false;

        Ride ride = findRideByName(rideName);
        if (ride == null) return false;

        ride.joinQueue(v);
        v.setStatus(Visitor.Status.IN_QUEUE);
        v.setActiveRideName(rideName);
        v.setQueueEnterTime(currentTime);
        schedulePatienceIfNeeded(v, ride);

        if (!this.isUndoMode) {
            undoStack.push(new UndoAction(UndoType.LEAVE_QUEUE, v, rideName));
        }
        return true;
    }

    // Enqueues a group of visitors as an atomic contiguous block.
    // All members must be FREE and distinct; aborts entirely if any check fails.
    // Pushes LEAVE_GROUP_QUEUE onto undo stack.
    public boolean joinGroupQueue(String rideName, int[] ids) {
        if (ids == null || ids.length == 0) return false;

        Ride ride = findRideByName(rideName);
        if (ride == null) return false;

        // Validate: no duplicates within the group
        for (int i = 0; i < ids.length; i++)
            for (int j = i + 1; j < ids.length; j++)
                if (ids[i] == ids[j]) return false;

        // Validate: all visitors exist and are free
        Visitor[] group = new Visitor[ids.length];
        for (int i = 0; i < ids.length; i++) {
            Visitor v = this.visitors.findVisitor(ids[i]);
            if (v == null || v.getStatus() != Visitor.Status.FREE) return false;
            group[i] = v;
        }

        // Assign a shared group id (bonus feature)
        int gid = nextGroupId++;
        for (Visitor v : group) v.setGroupId(gid);

        ride.joinGroupQueue(group);

        for (Visitor v : group) {
            v.setStatus(Visitor.Status.IN_QUEUE);
            v.setActiveRideName(rideName);
            v.setQueueEnterTime(currentTime);
            schedulePatienceIfNeeded(v, ride);
        }

        if (!this.isUndoMode) {
            undoStack.push(new UndoAction(UndoType.LEAVE_GROUP_QUEUE, ids, rideName));
        }
        return true;
    }

    // Removes a visitor from a ride's queue.
    // The visitor must be IN_QUEUE at the specified ride.
    // Pushes JOIN_QUEUE onto undo stack.
    public boolean leaveQueue(String rideName, int id) {
        Visitor v = this.visitors.findVisitor(id);
        if (v == null || v.getStatus() != Visitor.Status.IN_QUEUE) return false;
        if (!rideName.equals(v.getActiveRideName())) return false;

        Ride ride = findRideByName(rideName);
        if (ride == null) return false;

        boolean success = ride.leaveQueue(v);
        if (!success) return false;

        v.setStatus(Visitor.Status.FREE);
        v.setActiveRideName(null);
        v.setQueueEnterTime(-1);

        if (!this.isUndoMode) {
            undoStack.push(new UndoAction(UndoType.JOIN_QUEUE, v, rideName));
        }
        return true;
    }

    // --- UNDO ---

    // Pops the top undo action and executes its reverse command.
    // TICK cannot be undone; a guard flag (lastCommandWasTick) prevents that at call site.
    public void undo() {
        if (this.undoStack.isEmpty()) { System.out.println("UndoStack is empty"); return; }

        StackNode node = this.undoStack.pop();
        if (node == null || node.getData() == null) { System.out.println("Nothing to undo"); return; }

        this.isUndoMode = true;
        try {
            UndoType type = node.getData().getUndoType();
            switch (type) {
                case ADD_VISITOR     -> addVisitor(node.getData().getVisitor());
                case DELETE_VISITOR  -> deleteVisitor(node.getData().getVisitor().getId());
                case JOIN_QUEUE      -> joinQueue(node.getData().getRideName(),
                                                  node.getData().getVisitor().getId());
                case LEAVE_QUEUE     -> leaveQueue(node.getData().getRideName(),
                                                   node.getData().getVisitor().getId());
                case LEAVE_GROUP_QUEUE -> {
                    int[] ids = node.getData().getGroupIds();
                    if (ids != null)
                        for (int id : ids) leaveQueue(node.getData().getRideName(), id);
                }
                case JOIN_GROUP_QUEUE -> {
                    int[] ids = node.getData().getGroupIds();
                    if (ids != null) joinGroupQueue(node.getData().getRideName(), ids);
                }
            }
        } finally {
            this.isUndoMode = false;
        }
    }

    // --- STATUS / REPORT ---

    // Returns a formatted snapshot of every ride's current state and queue
    public String status() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== PARK STATUS ===\n");
        sb.append("Current time: ").append(currentTime).append("\n");
        sb.append("Rides: ").append(rideCount).append("\n\n");

        for (int i = 0; i < rideCount; i++) {
            Ride r = rides[i];
            sb.append("Ride: ").append(r.getName()).append("\n");
            sb.append("  State: ").append(r.isIdle() ? "IDLE" : "RUNNING").append("\n");
            sb.append("  Serving: ").append(r.getServingCount())
              .append(" / ").append(r.getCapacity()).append("\n");
            sb.append("  Queue ").append(r.getName()).append(": ")
              .append(r.getQueue().toString()).append("\n");
            sb.append("  Ride ").append(r.getName()).append(": Serving ")
              .append(r.servingToString());
            if (!r.isIdle())
                sb.append(" - Remains: ").append(r.remainingTime(currentTime)).append(" min\n");
            else
                sb.append(" - Remains: -\n");
            sb.append("\n");
        }

        if (!lastFinished.isEmpty())
            sb.append("Finished Visitors: ").append(lastFinished).append("\n");

        sb.append("===================\n");
        return sb.toString();
    }

    // Returns a final statistics report (totals, averages, event log)
    public String report() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== PARK REPORT ===\n");
        sb.append("Current time: ").append(currentTime).append("\n");
        sb.append("Rides: ").append(rideCount).append("\n\n");

        int grandTotal = 0;
        for (int i = 0; i < rideCount; i++) {
            Ride r = rides[i];
            grandTotal += r.getTotalServed();
            sb.append("Ride: ").append(r.getName()).append("\n");
            sb.append("  Capacity: ").append(r.getCapacity()).append("\n");
            sb.append("  Duration: ").append(r.getDuration()).append("\n");
            sb.append("  Total served: ").append(r.getTotalServed()).append("\n\n");
        }

        sb.append("Grand total served (all rides): ").append(grandTotal).append("\n");

        double avgWait = (totalStartedService == 0)
                ? 0.0
                : (1.0 * totalWaitTime / totalStartedService);
        sb.append("Average waiting time: ").append(avgWait).append("\n");

        sb.append("Final Queues:\n");
        for (int i = 0; i < rideCount; i++)
            sb.append("  ").append(rides[i].getName()).append(": ")
              .append(rides[i].getQueue().toString()).append("\n");

        sb.append("Event Log:\n");
        for (int i = 0; i < eventLogCount; i++)
            sb.append("  ").append(eventLog[i]).append("\n");

        sb.append("===================\n");
        return sb.toString();
    }

    // --- Command parser ---

    // Parses and dispatches a single text command line.
    // Returns false only for completely unrecognised commands.
    public boolean processCommand(String line) {
        if (line == null) return false;
        line = line.trim();
        if (line.isEmpty() || line.startsWith("#")) return false;

        String[] parts   = line.split("\\s+");
        String   command = parts[0];

        switch (command) {

            case "ADD_VISITOR": {
                // Format: ADD_VISITOR id name [patience]
                if (parts.length != 3 && parts.length != 4) {
                    System.out.println("Invalid command format: ADD_VISITOR id name [patience]");
                    return true;
                }
                int patience = -1;
                if (parts.length == 4) {
                    Integer p = tryParseInt(parts[3]);
                    if (p == null) { System.out.println("Invalid patience!"); return true; }
                    patience = p;
                }
                Integer id = tryParseInt(parts[1]);
                if (id == null) { System.out.println("Invalid id!"); return true; }
                if (this.visitors.contains(id)) { System.out.println("Visitor already exist!"); return true; }

                Visitor v = new Visitor(id, parts[2], Visitor.Type.NORMAL, this.currentTime, patience);
                addVisitor(v);
                lastCommandWasTick = false;
                return true;
            }

            case "DELETE_VISITOR": {
                // Format: DELETE_VISITOR id
                if (parts.length != 2) { System.out.println("Invalid command format: DELETE_VISITOR id"); return true; }
                Integer id = tryParseInt(parts[1]);
                if (id == null)                       { System.out.println("Invalid id!");        return true; }
                if (!this.visitors.contains(id))      { System.out.println("Visitor not found!"); return true; }
                deleteVisitor(id);
                lastCommandWasTick = false;
                return true;
            }

            case "VISITOR_INFO": {
                // Format: VISITOR_INFO id
                if (parts.length != 2) { System.out.println("Invalid command format: VISITOR_INFO id"); return true; }
                Integer id = tryParseInt(parts[1]);
                if (id == null) { System.out.println("Invalid id!"); return true; }
                visitorInfo(id);
                return true;
            }

            case "MAKE_VIP": {
                // Format: MAKE_VIP id
                if (parts.length != 2) { System.out.println("Invalid command format: MAKE_VIP id"); return true; }
                Integer id = tryParseInt(parts[1]);
                if (id == null) { System.out.println("Invalid id!"); return true; }
                makeVip(id);
                lastCommandWasTick = false;
                return true;
            }

            case "JOIN_QUEUE": {
                // Format: JOIN_QUEUE id rideName
                if (parts.length != 3) { System.out.println("Invalid command format: JOIN_QUEUE id rideName"); return true; }
                Integer id = tryParseInt(parts[1]);
                if (id == null) { System.out.println("Invalid id!"); return true; }
                boolean ok = joinQueue(parts[2], id);
                if (!ok) System.out.println("Join queue failed!");
                lastCommandWasTick = false;
                return true;
            }

            case "JOIN_GROUP_QUEUE": {
                // Format: JOIN_GROUP_QUEUE rideName id1 id2 ...
                if (parts.length < 3) { System.out.println("Invalid command format: JOIN_GROUP_QUEUE rideName id1 id2 ..."); return true; }
                int[] ids = new int[parts.length - 2];
                for (int i = 2; i < parts.length; i++) {
                    Integer id = tryParseInt(parts[i]);
                    if (id == null) { System.out.println("Invalid id!"); return true; }
                    ids[i - 2] = id;
                }
                boolean ok = joinGroupQueue(parts[1], ids);
                if (!ok) System.out.println("Join group queue failed!");
                lastCommandWasTick = false;
                return true;
            }

            case "LEAVE_QUEUE": {
                // Format: LEAVE_QUEUE id rideName
                if (parts.length != 3) { System.out.println("Invalid command format: LEAVE_QUEUE id rideName"); return true; }
                Integer id = tryParseInt(parts[1]);
                if (id == null) { System.out.println("Invalid id!"); return true; }
                boolean ok = leaveQueue(parts[2], id);
                if (!ok) System.out.println("Leave queue failed!");
                lastCommandWasTick = false;
                return true;
            }

            case "TICK": {
                // Format: TICK t
                if (parts.length != 2) { System.out.println("Invalid command format: TICK t"); return true; }
                Integer t = tryParseInt(parts[1]);
                if (t == null) { System.out.println("Invalid t!"); return true; }
                tick(t);
                lastCommandWasTick = true;
                return true;
            }

            case "UNDO": {
                if (parts.length != 1) { System.out.println("Invalid command format: UNDO"); return true; }
                if (lastCommandWasTick) { System.out.println("Cannot Undo TICK command"); return true; }
                undo();
                lastCommandWasTick = false;
                return true;
            }

            case "STATUS": {
                if (parts.length != 1) { System.out.println("Invalid command format: STATUS"); return true; }
                System.out.println(status());
                return true;
            }

            case "REPORT": {
                if (parts.length != 1) { System.out.println("Invalid command format: REPORT"); return true; }
                System.out.println(report());
                return true;
            }

            default:
                System.out.println("Unknown command!");
                return false;
        }
    }

    // --- Private helpers ---

    // Tries to start a ride round; updates visitor state and schedules END_SERVICE event
    private void startRideIfPossible(Ride ride) {
        if (ride == null) return;
        Visitor[] started = ride.startServiceAndGetServing(this.currentTime);
        if (started == null || started.length == 0) return;

        for (Visitor v : started) {
            totalWaitTime += (this.currentTime - v.getQueueEnterTime());
            totalStartedService++;
            v.setStatus(Visitor.Status.IN_RIDE);
            v.setQueueEnterTime(-1);
            v.setActiveRideName(ride.getName());
        }

        logEvent("T=" + currentTime + ": " + ride.getName()
                 + " Started (Visitors: " + idsList(started) + ")");
        this.minHeap.insert(new Event(ride.getServiceEndTime(), Event.Type.END_SERVICE, ride));
    }

    // Schedules a LEAVE_DUE_TO_PATIENCE event for a visitor if patience is set
    private void schedulePatienceIfNeeded(Visitor v, Ride ride) {
        if (v == null || ride == null || v.getPatience() <= 0) return;
        int eventTime = this.currentTime + v.getPatience();
        this.minHeap.insert(new Event(eventTime, Event.Type.LEAVE_DUE_TO_PATIENCE,
                                      ride, v.getId(), v.getQueueEnterTime()));
    }

    // Appends a message to the event log
    private void logEvent(String s) {
        eventLog[eventLogCount++] = s;
    }

    // Returns "id1, id2, ..." from a Visitor array
    private String idsList(Visitor[] arr) {
        if (arr == null || arr.length == 0) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length; i++) {
            sb.append(arr[i].getId());
            if (i < arr.length - 1) sb.append(", ");
        }
        return sb.toString();
    }

    // Safely parses an integer string; returns null on failure
    private Integer tryParseInt(String s) {
        try { return Integer.parseInt(s); }
        catch (Exception e) { return null; }
    }
}
