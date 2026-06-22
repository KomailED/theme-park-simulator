package ir.ac.kharazmi.ds.ride;

import ir.ac.kharazmi.ds.queue.Queue;
import ir.ac.kharazmi.ds.visitor.Visitor;

/**
 * Ride — a single attraction in the theme park.
 *
 * State:
 *   IDLE    : serving[] is empty; ready to accept visitors from the queue
 *   RUNNING : serving[] holds the current batch; waiting for the END_SERVICE event
 *
 * Key operations:
 *   joinQueue / leaveQueue             : manage the waiting queue
 *   startServiceAndGetServing          : dequeues up to capacity visitors and starts a round
 *   finishServiceAndGetFinished        : clears serving[], increments totalServed, returns batch
 *
 * Fields:
 *   name           : ride name (used as a key throughout the system)
 *   capacity       : max visitors served per round
 *   duration       : length of one round in simulation minutes
 *   queue          : priority-aware waiting queue (VIP visitors get earlier positions)
 *   serving        : visitors currently on the ride
 *   servingCount   : number of visitors in serving[]
 *   totalServed    : cumulative count of visitors who have completed a full round
 *   serviceEndTime : simulation time when the current round ends
 */
public class Ride {

    private final String  name;
    private final int     capacity;
    private final int     duration;
    private final Queue   queue;
    private final Visitor[] serving;
    private int           servingCount;
    private int           totalServed;
    private int           serviceEndTime;

    // Creates a ride; all state starts at zero/empty
    public Ride(String name, int capacity, int duration) {
        this.name           = name;
        this.capacity       = capacity;
        this.duration       = duration;
        this.queue          = new Queue();
        this.serving        = new Visitor[capacity];
        this.servingCount   = 0;
        this.totalServed    = 0;
        this.serviceEndTime = 0;
    }

    // --- Getters ---

    public String getName()         { return name; }
    public int    getCapacity()     { return capacity; }
    public int    getDuration()     { return duration; }
    public Queue  getQueue()        { return queue; }
    public int    getServingCount() { return servingCount; }
    public int    getTotalServed()  { return totalServed; }
    public int    getServiceEndTime(){ return serviceEndTime; }

    // --- Queue management ---

    // Adds a visitor to the waiting queue (VIP ordering handled inside Queue)
    public void joinQueue(Visitor v) {
        this.queue.enqueue(v);
    }

    // Adds a group to the waiting queue as a contiguous block
    public void joinGroupQueue(Visitor[] group) {
        this.queue.enqueueGroup(group);
    }

    // Removes a visitor from any position in the queue — O(n)
    // Returns true if the visitor was found and removed
    public boolean leaveQueue(Visitor v) {
        return this.queue.leave(v.getId());
    }

    // --- Service lifecycle ---

    // Starts a new round if the ride is idle and the queue is full enough.
    // Dequeues up to capacity visitors, sets serviceEndTime, and returns the batch.
    // Returns null if the ride is already running or the queue has too few visitors.
    public Visitor[] startServiceAndGetServing(int currentTime) {
        if (!isIdle()) return null;
        if (this.queue.size() < this.capacity) return null;

        this.servingCount = 0;
        for (int i = 0; i < capacity && !this.queue.isEmpty(); i++) {
            Visitor v = this.queue.dequeue();
            if (v != null) this.serving[this.servingCount++] = v;
        }

        this.serviceEndTime = currentTime + duration;

        Visitor[] started = new Visitor[this.servingCount];
        for (int i = 0; i < this.servingCount; i++) started[i] = this.serving[i];
        return started;
    }

    // Ends the current round, updates totalServed, clears serving[], and returns the batch.
    public Visitor[] finishServiceAndGetFinished() {
        Visitor[] finished = new Visitor[this.servingCount];
        for (int i = 0; i < this.servingCount; i++) {
            finished[i] = this.serving[i];
            this.serving[i] = null;
        }
        this.totalServed    += this.servingCount;
        this.servingCount    = 0;
        this.serviceEndTime  = 0;
        return finished;
    }

    // --- Status helpers ---

    // Returns true when no visitors are currently on the ride
    public boolean isIdle() {
        return servingCount == 0;
    }

    // Returns minutes remaining in the current round (0 if idle)
    public int remainingTime(int currentTime) {
        return isIdle() ? 0 : Math.max(0, serviceEndTime - currentTime - 1);
    }

    // Returns "[id, id, ...]" of visitors currently on the ride
    public String servingToString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < servingCount; i++) {
            sb.append(serving[i].getId());
            if (i < servingCount - 1) sb.append(", ");
        }
        sb.append("]");
        return sb.toString();
    }
}
