package ir.ac.kharazmi.ds.event;

import ir.ac.kharazmi.ds.ride.Ride;

/**
 * Event — a time-stamped simulation event stored in the MinHeap.
 *
 * Types:
 *   END_SERVICE          : a ride finishes its current round
 *   LEAVE_DUE_TO_PATIENCE: a visitor auto-exits a queue after exceeding patience
 *
 * Fields:
 *   time                  : simulation minute when the event fires
 *   type                  : event category (see Type enum)
 *   ride                  : the ride this event belongs to
 *   visitorId             : visitor affected (used for LEAVE_DUE_TO_PATIENCE; -1 otherwise)
 *   expectedQueueEnterTime: timestamp when the visitor joined the queue;
 *                           used to discard stale patience events after re-join (-1 otherwise)
 *
 * Implements Comparable so MinHeap orders events by ascending time.
 */
public class Event implements Comparable<Event> {

    private final int  time;
    private final Type type;
    private final Ride ride;
    private final int  visitorId;
    private final int  expectedQueueEnterTime;

    public enum Type { END_SERVICE, LEAVE_DUE_TO_PATIENCE }

    // Constructor for END_SERVICE events
    public Event(int time, Type type, Ride ride) {
        this.time                  = time;
        this.type                  = type;
        this.ride                  = ride;
        this.visitorId             = -1;
        this.expectedQueueEnterTime = -1;
    }

    // Constructor for LEAVE_DUE_TO_PATIENCE events
    public Event(int time, Type type, Ride ride, int visitorId, int expectedQueueEnterTime) {
        this.time                  = time;
        this.type                  = type;
        this.ride                  = ride;
        this.visitorId             = visitorId;
        this.expectedQueueEnterTime = expectedQueueEnterTime;
    }

    // --- Getters ---

    public int  getTime()                  { return time; }
    public Type getType()                  { return type; }
    public Ride getRide()                  { return ride; }
    public int  getVisitorId()             { return visitorId; }
    public int  getExpectedQueueEnterTime(){ return expectedQueueEnterTime; }

    // Orders events by time ascending (required by MinHeap)
    @Override
    public int compareTo(Event other) {
        return Integer.compare(this.time, other.time);
    }
}
