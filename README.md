# 🎢 Theme Park Simulator

A discrete-event simulation engine for a theme park, built as a final project for the **Data Structures & Algorithms** course at **Kharazmi University**.

The system manages visitors, ride queues, and a time-stepped event loop — all powered by four hand-implemented data structures: **AVL Tree**, **Min-Heap**, **Linked-List Queue**, and **Stack**.

> No built-in Java collections (`java.util.*`) were used for any core data structure.

---

## 📋 Table of Contents

- [Overview](#-overview)
- [Data Structures](#-data-structures)
- [Project Structure](#-project-structure)
- [Commands](#-commands)
- [How to Run](#-how-to-run)
- [Sample Session](#-sample-session)
- [Time Complexity](#-time-complexity)
- [Course Info](#-course-info)

---

## 🧩 Overview

The simulator models a theme park with multiple rides. Visitors arrive, join queues, and ride attractions. Time advances in discrete minutes via the `TICK` command; all scheduled events (ride completions, patience timeouts) fire in chronological order from a Min-Heap event queue.

Key capabilities:

- **VIP priority queuing** — VIP visitors are always placed ahead of normal visitors
- **Undo system** — any user command (except `TICK`) can be reversed
- **Patience system** — visitors automatically leave a queue if they wait too long
- **Group entry** — a family/group can join a queue together as a contiguous block
- **Real-time status** — snapshot of all queues and ride states at any moment
- **Final report** — total served, average wait time, and full event log

---

## 🏗 Data Structures

### 1 · Linked-List Queue (`linked_list/`, `queue/`)

Each ride maintains a **singly linked-list-based queue** with special VIP insertion logic.

| Operation | Complexity |
|-----------|-----------|
| Enqueue (NORMAL) | O(1) |
| Enqueue (VIP) | O(k) — k = number of VIPs already in queue |
| Dequeue | O(1) |
| Leave (mid-queue) | O(n) |

**VIP Rule:** A VIP visitor is inserted immediately after the last existing VIP in the queue. If no VIPs are present, they go to the front.

---

### 2 · Stack for Undo (`stack/`)

A **linked-list-based LIFO stack** stores the _reverse_ of every user command.

| Operation | Complexity |
|-----------|-----------|
| Push / Pop | O(1) |

**Strategy:** The stack never stores the original command — it stores its mirror:

| Command executed | What is pushed |
|---|---|
| `ADD_VISITOR` | `DELETE_VISITOR` |
| `DELETE_VISITOR` | `ADD_VISITOR` |
| `JOIN_QUEUE` | `LEAVE_QUEUE` |
| `LEAVE_QUEUE` | `JOIN_QUEUE` |

`TICK` is **not undoable** — time cannot go backwards.

---

### 3 · Min-Heap (`min_heap/`)

An **array-based binary min-heap** ordered by event time. It is the heart of the simulation engine.

| Operation | Complexity |
|-----------|-----------|
| Insert | O(log n) |
| Extract-Min | O(log n) |
| Peek | O(1) |

When a ride starts, an `END_SERVICE` event is inserted at `currentTime + duration`. The `TICK` command drains all events whose time has arrived, then immediately starts new ride rounds.

---

### 4 · AVL Tree (`avl/`)

A **self-balancing BST** keyed on visitor ID for O(log n) lookup across potentially thousands of visitors.

| Operation | Complexity |
|-----------|-----------|
| Insert / Delete / Search | O(log n) |

Nodes store **references** to `Visitor` objects — not copies — so mutations like `MAKE_VIP` propagate everywhere instantly.

All four rotation cases (LL, RR, LR, RL) are implemented from scratch.

---

## 📁 Project Structure

```
park_simulator_project/
├── pom.xml
└── src/main/java/ir/ac/kharazmi/
    ├── Main.java                          # Entry point — sets up rides & reads commands
    └── ds/
        ├── avl/
        │   ├── AvlNode.java               # AVL tree node (holds Visitor reference)
        │   └── AvlTree.java               # Self-balancing BST — insert, delete, search
        ├── event/
        │   └── Event.java                 # Simulation event (END_SERVICE / LEAVE_DUE_TO_PATIENCE)
        ├── linked_list/
        │   ├── Node.java                  # Singly-linked list node
        │   └── LinkedList.java            # Custom linked list with chain-insert support
        ├── min_heap/
        │   └── MinHeap.java               # Array-based min-heap of Events
        ├── parkSimulator/
        │   └── ParkSimulator.java         # Central controller — commands, TICK, UNDO, STATUS, REPORT
        ├── queue/
        │   └── Queue.java                 # VIP-priority queue backed by LinkedList
        ├── ride/
        │   └── Ride.java                  # Ride entity — queue, serving array, service lifecycle
        ├── stack/
        │   ├── StackNode.java             # Stack node
        │   ├── UndoAction.java            # Immutable record of a reverse operation
        │   └── UndoStack.java             # LIFO undo stack
        └── visitor/
            └── Visitor.java               # Visitor entity — id, name, type, status, patience
```

---

## 💻 Commands

All commands are entered line by line via **stdin**.

| Command | Format | Description |
|---------|--------|-------------|
| `ADD_VISITOR` | `ADD_VISITOR id name [patience]` | Add a visitor to the park. Optional patience (minutes). |
| `DELETE_VISITOR` | `DELETE_VISITOR id` | Remove a visitor from the system. |
| `VISITOR_INFO` | `VISITOR_INFO id` | Print visitor details (name, type, status, location). |
| `MAKE_VIP` | `MAKE_VIP id` | Upgrade visitor to VIP; reposition in queue if needed. |
| `JOIN_QUEUE` | `JOIN_QUEUE id rideName` | Visitor joins a ride's queue. |
| `JOIN_GROUP_QUEUE` | `JOIN_GROUP_QUEUE rideName id1 id2 ...` | Group joins as a contiguous block. |
| `LEAVE_QUEUE` | `LEAVE_QUEUE id rideName` | Visitor leaves a queue voluntarily. |
| `TICK` | `TICK t` | Advance simulation by t minutes; fires all due events. |
| `UNDO` | `UNDO` | Reverse the last user command (not applicable to TICK). |
| `STATUS` | `STATUS` | Print current state of all rides and queues. |
| `REPORT` | `REPORT` | Print final statistics and event log. |

---

## ▶ How to Run

### Prerequisites

- Java 17+
- Maven 3.6+

### Build & Run

```bash
# 1. Clone the repository
git clone https://github.com/KomailED/theme-park-simulator.git
cd theme-park-simulator

# 2. Compile
mvn compile

# 3. Run (type commands interactively, then press Ctrl+Z on Windows / Ctrl+D on Mac/Linux)
mvn exec:java -Dexec.mainClass="ir.ac.kharazmi.Main"
```

### Or run directly from VS Code

Open the project folder in VS Code with the **Extension Pack for Java** installed, then click the **Run** button on `Main.java`.

### Default rides

The simulator starts with two pre-configured rides (defined in `Main.java`):

| Ride | Capacity | Duration |
|------|----------|----------|
| Jet  | 2 visitors | 5 minutes |
| Wheel | 3 visitors | 10 minutes |

---

## 🧪 Sample Session

```
ADD_VISITOR 10 Ali
ADD_VISITOR 20 Reza
ADD_VISITOR 30 Sara
ADD_VISITOR 15 Mina
MAKE_VIP 30
MAKE_VIP 15
JOIN_QUEUE 10 Jet
JOIN_QUEUE 20 Jet
JOIN_QUEUE 30 Jet
JOIN_QUEUE 15 Jet
STATUS
```

**Output:**
```
=== PARK STATUS ===
Current time: 0
Ride: Jet
  State: IDLE
  Queue Jet: [30(VIP), 15(VIP), 10, 20]
  Ride Jet: Serving [] - Remains: -
===================
```

```
TICK 1
STATUS
```

**Output:**
```
=== PARK STATUS ===
Current time: 1
Ride: Jet
  State: RUNNING
  Queue Jet: [10, 20]
  Ride Jet: Serving [30, 15] - Remains: 4 min
===================
```

---

## ⏱ Time Complexity

| Command | Complexity | Bottleneck |
|---------|-----------|------------|
| `ADD_VISITOR` | O(log n) | AVL insert |
| `DELETE_VISITOR` | O(log n) | AVL delete |
| `VISITOR_INFO` | O(log n) | AVL search |
| `MAKE_VIP` | O(log n + k) | AVL search + queue reorder |
| `JOIN_QUEUE` | O(k) | Scan VIP prefix in queue |
| `LEAVE_QUEUE` | O(q) | Linked-list scan |
| `TICK t` | O(e · log e) | e events extracted from heap |
| `UNDO` | O(1) pop + cost of reverse command |
| `STATUS` | O(r · q) | r rides × q queue size |

> n = total visitors in AVL tree · k = VIPs in queue · q = queue length · e = events fired

---

## 📚 Course Info

| | |
|---|---|
| **University** | Kharazmi University |
| **Faculty** | Faculty of Engineering |
| **Course** | Data Structures & Algorithms |