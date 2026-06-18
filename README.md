# ThreadScheduler

A concurrent CPU scheduler built in Java that coordinates heterogeneous compute resources under contention. The scheduler uses a custom monitor with `ReentrantLock` and `Condition` variables to safely assign CPU and IO cores to multi-burst processes, supporting both **FCFS** and **SJF** scheduling policies.

This is not a toy single-queue scheduler. Processes can require multiple cores of different types at once, cores and processes can arrive in any order, and every scheduling decision runs inside a lock-protected critical section designed to avoid race conditions and missed wakeups.

---

## Why This Project Matters

Operating systems and distributed systems both depend on correct concurrency under unpredictable timing. A scheduler must decide *who runs*, *on what*, and *when*, while dozens of threads compete for shared state.

ThreadScheduler demonstrates that level of systems thinking:

- **Heterogeneous resource matching**: a process is not scheduled until *all* required core types are available (e.g. 3 CPU cores + 1 IO core).
- **Arbitrary arrival ordering**: processes may be submitted before cores come online, cores may register before workloads arrive, or both may be interleaved.
- **Policy-driven scheduling**: switch between strict FCFS ordering and SJF optimization without changing the synchronization core.
- **Low-level concurrency primitives**: synchronization is implemented manually with locks and condition variables, not delegated to high-level executor frameworks.

---

## Technical Highlights

| Area | What was built |
|------|----------------|
| **Monitor pattern** | Central `CpuScheduler` owns all shared state and exposes synchronized entry points |
| **Per-core condition variables** | Each waiting core blocks on its own `Condition`, enabling precise signal/wakeup |
| **Multi-resource allocation** | Processes declare a burst sequence; the scheduler counts per-type core demand before release |
| **Head-of-line blocking (FCFS)** | Later processes cannot run while an earlier process is waiting for resources |
| **Shortest Job First (SJF)** | Among runnable processes, the one with the lowest total burst time is selected |
| **Safe lock discipline** | `lock` / `unlock` wrapped in `try/finally`; interrupts handled without leaking lock ownership |
| **Concurrent integration tests** | Six multi-threaded scenarios with 16 assertions covering ordering edge cases |

---

## How Scheduling Works

### Process model

A `ScheduledProcess` is a named workload made up of ordered `Burst` entries. Each burst specifies a core type (`CPU` or `IO`) and a burst duration used by SJF. The class is named `ScheduledProcess` rather than `Process` to avoid clashing with `java.lang.Process`.

```java
ScheduledProcess processA = new ScheduledProcess(
    "process-a",
    List.of(
        new Burst("CPU", 5),
        new Burst("CPU", 3),
        new Burst("CPU", 3),
        new Burst("IO", 3)
    )
);
```

This process needs **3 CPU cores and 1 IO core** available simultaneously before it can be scheduled.

### Core registration

Each `CoreThread` represents an idle core that calls `coreAvailable(coreType, coreId)` on the scheduler. The scheduler adds the core to a per-type wait queue, attempts to schedule runnable processes, then blocks the thread until it is assigned work.

### Scheduling loop

```
Process submitted  -->  added to process queue
Core becomes idle  -->  added to per-type wait queue
                              |
                              v
                   find next runnable process
                   (FCFS or SJF policy)
                              |
                              v
                   release exact cores needed
                   signal waiting core threads
```

### FCFS vs SJF

| Policy | Behavior |
|--------|----------|
| **FCFS** | Only the front of the queue is considered. If it cannot run yet, nothing behind it runs either. |
| **SJF** | Scans the full queue and picks the runnable process with the smallest total burst time. |

---

## Architecture

```mermaid
flowchart LR
    subgraph threads [Concurrent Threads]
        CT1[CoreThread CPU-1]
        CT2[CoreThread CPU-2]
        CT3[CoreThread IO-1]
        PS[Process Submitter]
    end

    subgraph monitor [CpuScheduler Monitor]
        L[ReentrantLock]
        PQ[Process Queue]
        WQ[Per-Type Core Wait Queues]
        SP[Scheduling Policy FCFS or SJF]
    end

    PS -->|submitProcesses| L
    CT1 -->|coreAvailable| L
    CT2 -->|coreAvailable| L
    CT3 -->|coreAvailable| L
    L --> PQ
    L --> WQ
    PQ --> SP
    WQ --> SP
    SP -->|signal| CT1
    SP -->|signal| CT2
    SP -->|signal| CT3
```

---

## Project Structure

```
ThreadScheduler/
├── src/
│   ├── App.java                      # Entry point
│   ├── CpuScheduler.java             # Monitor-based scheduler (core implementation)
│   ├── SchedulerInterface.java       # Scheduler contract
│   ├── ScheduledProcess.java         # Workload definition
│   ├── Burst.java                    # Single burst (core type + duration)
│   ├── CoreThread.java               # Simulated core thread
│   └── SchedulerIntegrationTest.java # Multi-threaded test scenarios
└── README.md
```

---

## Getting Started

### Prerequisites

- Java 17+ (tested with JDK 20)

### Build and run

```bash
cd ThreadScheduler
javac src/*.java -d out
java -cp out App
```

### Expected output

The integration suite runs six concurrent scenarios and prints pass/fail results:

```
ThreadScheduler: CPU scheduler integration tests
=================================================

FCFS: single process, cores register first
  [PASS] cores scheduled: 2

FCFS: interleaved registration with process assignment checks
  [PASS] cores scheduled: 8
  [PASS] process-a assignments: 4
  [PASS] process-b assignments: 2
  [PASS] process-c assignments: 2

SJF: shortest runnable process preferred under partial availability
  [PASS] process-c assignments (partial): 1
  [PASS] process-b assignments (final): 2

Summary: 16 passed, 0 failed
```

---

## Test Coverage

| Scenario | What it validates |
|----------|-------------------|
| Single process, cores first | Correct core count released for a simple workload |
| Two processes, cores first | FCFS schedules multiple processes against a full core pool |
| Processes before cores | Scheduler handles workloads submitted before hardware is ready |
| Interleaved FCFS | Mixed submission order does not break scheduling correctness |
| Process assignment | Each core receives the correct label (`process-a`, `process-b`, `process-c`) after scheduling |
| SJF under contention | Shortest runnable process is preferred when cores are scarce |

---

## Skills Demonstrated

- Concurrent programming with `ReentrantLock` and `Condition`
- Monitor design and critical section management
- Resource allocation across multiple resource types
- Scheduling algorithm implementation (FCFS, SJF)
- Thread lifecycle coordination and happens-before reasoning
- Designing tests that expose race-prone ordering bugs

---

## Tech Stack

- **Language**: Java
- **Concurrency**: `java.util.concurrent.locks` (`ReentrantLock`, `Condition`)
- **Collections**: `LinkedList`, `HashMap` for queue management

---

## Possible Extensions

- Additional policies (priority scheduling, round-robin preemption)
- Metrics output (wait time, turnaround time, core utilization)
- REST or CLI interface for submitting workloads at runtime
- Visualization of core assignment over time
