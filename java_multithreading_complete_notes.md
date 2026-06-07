# Java Multithreading & Concurrency — Complete Revision Notes

> A consolidated reference from an in-depth revision session. Topics are ordered roughly as they were discussed, building from fundamentals to system design.

---

## Table of Contents

1. [CPU-bound vs I/O-bound — The Foundation](#1-cpu-bound-vs-io-bound)
2. [Why `extends Thread` Is Bad — Tasks vs Threads](#2-tasks-vs-threads)
3. [Runnable vs Callable](#3-runnable-vs-callable)
4. [`ExecutorService` Basics](#4-executorservice-basics)
5. [`invokeAny` and Cooperative Cancellation](#5-invokeany-and-cancellation)
6. [Fixed Pool vs Virtual Threads](#6-fixed-pool-vs-virtual-threads)
7. [`Semaphore` — All Three Modes](#7-semaphore)
8. [`CountDownLatch`](#8-countdownlatch)
9. [`CyclicBarrier` and Barriers](#9-barriers)
10. [Inter-thread Communication & Passing Values](#10-inter-thread-communication)
11. [`wait`/`notify`/`notifyAll` — and Why You Don't Use Them](#11-waitnotify)
12. [`Condition` (Lock + Condition) — The Modern Replacement](#12-condition)
13. [`BlockingQueue`](#13-blockingqueue)
14. [Lock vs tryLock](#14-lock-vs-trylock)
15. [Producer-Consumer — Full Picture](#15-producer-consumer)
16. [Race Conditions, `volatile`, `synchronized`, `Atomic*`](#16-race-conditions)
17. [`join()` vs `awaitTermination()` vs `future.get()`](#17-waiting-for-completion)
18. [`Future` vs `CompletableFuture`](#18-future-vs-completablefuture)
19. [Modern Java File I/O (NIO.2)](#19-file-io)
20. [try-with-resources](#20-try-with-resources)
21. [Streams vs `Iterator`/`hasNext`](#21-streams-vs-iterator)
22. [`TreeMap`, `NavigableMap`, `subMap`](#22-treemap-navigablemap)
23. [System Design: Capacity Planning](#23-system-design-capacity)
24. [The Decision Trees — Quick Reference](#24-decision-trees)

---

<a id="1-cpu-bound-vs-io-bound"></a>
## 1. CPU-bound vs I/O-bound — The Foundation

Everything downstream depends on this distinction.

**The question is: when a task is slow, what is it slow *because of*?**

- **CPU-bound** = slow because the CPU is doing actual work the whole time. Hashing, sorting, computing, ML inference. The CPU is pinned at 100%.
- **I/O-bound** = slow because it's *waiting* for something external. Database calls, HTTP requests, disk reads. The CPU is mostly idle.

**Mental test:** would a faster CPU finish it sooner? Yes → CPU-bound. No, it'd wait exactly as long → I/O-bound.

**Waiter analogy:** a waiter standing at the kitchen window waiting for food = I/O-bound (waiting). A chef chopping vegetables = CPU-bound (doing). One waiter can juggle many tables because they're mostly waiting; you can't make chopping faster with more chefs than cutting boards.

**Why it matters for threading:**
- **I/O-bound** → threads are great. While one thread waits on the network, the CPU runs another. Thousands of tasks can be in flight because almost all are waiting.
- **CPU-bound** → extra threads beyond core count don't help. 8 cores can compute 8 things in parallel; a 9th thread just waits.

**Python diverges here (the GIL):** Python's `threading` only allows one thread to run Python bytecode at a time. Great for I/O-bound (GIL released during I/O), useless for CPU-bound — for CPU work, Python needs `multiprocessing` (separate processes = separate GILs).

**Decision matrix:**

| Work type | Java | Python |
|---|---|---|
| I/O-bound | Virtual threads (one per task) | `threading` or `asyncio` |
| CPU-bound | Fixed pool sized ≈ core count | `multiprocessing` |

---

<a id="2-tasks-vs-threads"></a>
## 2. Why `extends Thread` Is Bad — Tasks vs Threads

**Default to: "everything is a task."** A thread you write yourself is a code smell.

Problems with `extends Thread` / `new Thread().start()`:

1. **Couples task to worker.** Your business logic *is* the thread. Can't run it on a pool, retry, test, or schedule it without spinning a real OS thread.
2. **Unbounded thread creation = production outage.** Each platform thread = ~1MB stack + OS overhead. 10,000 requests → 10,000 threads → ~10GB → `OutOfMemoryError`.
3. **No lifecycle management.** No clean shutdown, no backpressure, no queue, no rejection policy.

**The hierarchy of how to ask "is this work or a worker?":**

- **Real work** (returns a value, has a beginning and end) → `Runnable`/`Callable` task → submit to executor.
- **Coordination/infrastructure** (timeouts, "wait for all", "wait for first") → use a framework feature (`invokeAny` timeout, `CountDownLatch`, `CompletableFuture`), don't write a thread.
- **Genuinely long-lived dedicated worker** → still launch via executor, just don't await a result. Rare.

---

<a id="3-runnable-vs-callable"></a>
## 3. Runnable vs Callable

Both are **functional interfaces** (single abstract method) → satisfiable by a lambda.

| | `Runnable` | `Callable<T>` |
|---|---|---|
| Method | `void run()` | `T call() throws Exception` |
| Returns a value? | No | Yes |
| Can throw checked exception? | No | Yes |
| Use when | Side effect only, no result needed | Task produces a value or might throw |

The compiler decides which one a lambda is based on **whether it returns a value**:
```java
executor.submit(() -> doWork());      // void return -> Runnable
executor.submit(() -> compute());     // value return -> Callable<Integer>
```

For the `ExecutorService` framework: tasks **must** implement `Runnable` or `Callable` (explicitly or as a lambda). The executor literally cannot accept anything else.

---

<a id="4-executorservice-basics"></a>
## 4. ExecutorService Basics

Creating an executor:
```java
ExecutorService executor = Executors.newFixedThreadPool(8);     // 8 platform threads
ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();  // virtual, one per task (JDK 21+)
ExecutorService executor = Executors.newCachedThreadPool();    // grows as needed (avoid for production)
```

Submitting work:
- **`execute(Runnable)`** — fire-and-forget, no return.
- **`submit(Runnable | Callable)`** — returns a `Future` so you can wait/get result.

Waiting for completion:
- `future.get()` — wait for one task.
- `shutdown()` + `awaitTermination(timeout)` — wait for all.
- **try-with-resources** (Java 19+) — `}` automatically waits. *Use this.*

```java
try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
    executor.submit(() -> doWork());
}   // close() automatically waits for all tasks here
```

---

<a id="5-invokeany-and-cancellation"></a>
## 5. `invokeAny` and Cooperative Cancellation

`invokeAny(tasks, timeout, unit)` runs all tasks, returns the **first successful result**, **cancels the losers** via interruption, and has a **built-in timeout**. One line replaces hand-rolled "first-to-finish" logic.

```java
Integer result = executor.invokeAny(List.of(task1, task2), 10, TimeUnit.SECONDS);
```

**Cooperative cancellation is universal:**
> **You cannot forcibly kill a running thread safely. You can only ASK it to stop, and rely on it to check.**

- Java: `invokeAny` sends interruption; your task must check `Thread.currentThread().isInterrupted()` in the loop.
- Python: `future.cancel()` only cancels tasks still in the queue, not running ones. You must use a `threading.Event` flag that workers check each iteration.

Real-world pattern: **hedged requests at Google** — send a request to two replicas, take whichever responds first, cancel the loser. Mitigates tail latency.

---

<a id="6-fixed-pool-vs-virtual-threads"></a>
## 6. Fixed Pool vs Virtual Threads

### Fixed pool (platform threads)
- Real OS threads, ~1MB each.
- Bounded — `newFixedThreadPool(N)` means **exactly N threads, always**. Extra requests queue.
- 100 requests on 8-thread pool ≠ 100 threads; it's 8 working + 92 queued.
- Use for: CPU-bound work (size ≈ core count).

### Virtual threads (JDK 21+)
- Ultra-cheap (~hundreds of bytes), scheduled by the JVM onto a small pool of carrier (OS) threads.
- Use for: I/O-bound work. One per task, **don't pool them** (anti-pattern).
- Lets you write simple **blocking** code that scales like async.

### Creating virtual threads
```java
// The normal way — executor:
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) { ... }

// A single virtual thread:
Thread.ofVirtual().start(() -> doWork());

// One-liner shortcut:
Thread.startVirtualThread(() -> doWork());
```

### Pinning gotcha
Avoid blocking inside `synchronized` blocks on a virtual thread — it can pin to its carrier OS thread (defeating cheapness). Prefer `ReentrantLock` around blocking I/O. (Largely fixed in JDK 24.)

### Number-of-threads-proportional-to-requests is WRONG
With platform threads, you **never** have one thread per request — that's the original anti-pattern. Pools bound threads; requests queue. Virtual threads revived "one-per-request" *only because* they're cheap enough to make it safe.

---

<a id="7-semaphore"></a>
## 7. Semaphore — All Three Modes

> **A semaphore is just a counter of permits. `acquire()` waits until count > 0 then decrements; `release()` increments and wakes a waiter.**

Key properties (different from a lock):
1. **A lock = 1 thread at a time. A semaphore = N threads at a time.** A lock with N=1 is a binary semaphore.
2. **A semaphore has NO ownership.** Thread A can acquire, thread B can release. Locks have ownership; semaphores don't.
3. **The starting count is just the initial inventory. It moves up and down.** `Semaphore(0)` doesn't mean "forbidden" — it means 0 permits *right now*, so acquirers will block until someone releases.

### Mode 1 — Limit to N (the classic case)
"At most N threads may use this resource at once." Same thread acquires *and* releases.

```java
Semaphore dbConnections = new Semaphore(10);  // 10 DB slots
dbConnections.acquire();
try { queryDatabase(); }
finally { dbConnections.release(); }
```

Use for: DB connection pool, rate limiting, bounding concurrent uploads.

### Mode 2 — Signaling (producer-consumer)
Producer **releases** an `items` permit (started at 0); consumer **acquires** it. Different threads — only possible because semaphores are ownerless.

Two semaphores, mirror images:
- `items` starts at 0 — consumer waits until producer produces.
- `spaces` starts at CAPACITY — producer waits until consumer consumes.

This pattern *is* backpressure: a bounded buffer forces the fast side to wait for the slow side. Unbounded buffers grow until they crash. Bounded queues, `CallerRunsPolicy`, reactive streams, TCP windows, Kafka quotas — all the same idea.

### Mode 3 — Barrier signaling
N-1 threads `acquire()` and park; the Nth thread `release(N-1)` to wake them all at once. Used in the homemade barrier.

### How threads "pile up" on `Semaphore(0)`
`acquire()` when count is 0 → the **thread is parked** in the semaphore's wait queue. The count stays at 0; the *threads* accumulate in the queue. `release(N)` adds N permits AND wakes N parked threads.

### Unifying view
| Use case | Start count | Who acquires | Who releases | Count means |
|---|---|---|---|---|
| Limit to N | N | every thread | the *same* thread | free slots |
| Producer-consumer (items) | 0 | consumer | producer | items available |
| Barrier | 0 | early threads | the last thread | "go" signals |

---

<a id="8-countdownlatch"></a>
## 8. CountDownLatch

A **one-time gate** that opens when a counter reaches zero, and stays open forever.

```java
CountDownLatch latch = new CountDownLatch(3);

// each of 3 worker threads when done:
latch.countDown();

// thread that waits for all to finish:
latch.await();    // blocks until count hits 0
```

### Two methods
- `countDown()` — subtract 1.
- `await()` — wait until 0.

### Classic uses
1. "Wait for N services to start up before accepting traffic."
2. "Start N threads at the same moment" — latch initialized to 1, threads await, main fires `countDown()`.

### Semaphore vs CountDownLatch

| | Semaphore | CountDownLatch |
|---|---|---|
| Count meaning | permits available | things remaining to finish |
| Direction | up AND down | only down |
| Reusable? | yes, forever | NO — one-shot |
| Mental picture | parking lot | rocket countdown |

**Pick by what you wait for:**
- "Wait for a free slot/permit" → Semaphore.
- "Wait for a set of tasks to all finish" → CountDownLatch.

---

<a id="9-barriers"></a>
## 9. CyclicBarrier and Barriers

A barrier = "all threads must arrive here before any may continue." Like a hiking group regrouping at the summit before heading down.

### CyclicBarrier
N threads rendezvous; the barrier **resets** automatically so it can be reused. Used in iterative algorithms where each phase must complete before the next begins.

### Hand-built barrier (semaphore + lock + counter)
```java
class Barrier {
    private final int numberOfWorkers;
    private final Semaphore semaphore = new Semaphore(0);
    private int counter = 0;
    private final Lock lock = new ReentrantLock();

    void waitForOthers() throws InterruptedException {
        lock.lock();
        boolean isLast = false;
        try {
            counter++;
            if (counter == numberOfWorkers) isLast = true;
        } finally { lock.unlock(); }

        if (isLast) {
            semaphore.release(numberOfWorkers - 1);   // wake N-1 waiters
        } else {
            semaphore.acquire();
        }
    }
}
```

The lock protects the counter (race on `counter++`). The semaphore does the waiting/signaling. **Counting protection ≠ coordination — you need both.**

### Coordination tools — pick the right one
- **Lock** — only one at a time (mutual exclusion).
- **Semaphore** — at most N at a time, or signaling across threads.
- **CountDownLatch** — wait until N things happen, once (never resets).
- **CyclicBarrier** — N threads rendezvous repeatedly (resets each round).
- **Phaser** — like `CyclicBarrier` but the number of parties can change dynamically.

---

<a id="10-inter-thread-communication"></a>
## 10. Inter-thread Communication & Passing Values

**The unbreakable rule:** A running thread is **not callable**. You can never pass an object thread-to-thread like a method argument. Every cross-thread value goes **through a shared object**.

Signal and value are **separate jobs**:
- **Shared memory** holds the *value*.
- **The signal** (condition/semaphore/queue) tells when to look + provides visibility.

### Tools for passing values between threads

| You want… | Use |
|---|---|
| One-off computation result | `Future` / `CompletableFuture` (`.get()`) |
| Continuous stream of items | `BlockingQueue` |
| Direct hand-off, no buffer | `SynchronousQueue` |
| Two-way swap | `Exchanger` |
| Custom signaling | `Condition` + shared field (rarely) |

**Note on `Exchanger`:** both threads call `exchange()` on the *same shared `Exchanger` object* — values cross between threads **through the exchanger**, not thread-to-thread. The rule holds: shared intermediary in the middle. Same as `SynchronousQueue`, just two-way.

**Visibility safety:** the signaling mechanism is also what makes the value safely visible (happens-before). You can't write to a plain field and assume the other thread sees it.

---

<a id="11-waitnotify"></a>
## 11. wait / notify / notifyAll — and Why You Don't Use Them

In production: **almost never write these directly.** They're the lowest-level monitor primitives, built into `Object`. Notoriously error-prone:

1. **Lost wakeups** — if `notify()` is called before the other thread `wait()`s, the signal is gone forever.
2. **`notify` wakes one arbitrary thread** — can wake the wrong one. People defensively use `notifyAll()`, causing thundering herd.
3. **Must use `while`-loop, never `if`** — spurious wakeups and stolen values.
4. **Single wait-set per object** — can't have separate "waiting for A" vs "waiting for B" on the same lock.

### Why you must still UNDERSTAND them
- Interview questions sometimes require implementing producer-consumer with raw `wait`/`notify`.
- Legacy code uses them everywhere.
- Knowing them is how you understand `Condition`, `BlockingQueue`, etc. internally.

### The interview one-liner
"I understand them, but in production I'd use `java.util.concurrent` — `Condition` or `BlockingQueue` — because raw `wait`/`notify` has lost-wakeup bugs and a single wait-set."

---

<a id="12-condition"></a>
## 12. Condition (Lock + Condition) — The Modern Replacement

`Condition` is `wait`/`notify` for the `Lock` world. Same ideas, but:
- **Multiple conditions per lock** — can express separate "not full" / "not empty" wait conditions.
- Integrates with `Lock` (`tryLock`, `tryLock(timeout)`, interruptible, fairness).

```java
private final Lock lock = new ReentrantLock();
private final Condition notFull  = lock.newCondition();
private final Condition notEmpty = lock.newCondition();

void put(T item) throws InterruptedException {
    lock.lock();
    try {
        while (items.size() == capacity) notFull.await();  // always WHILE, never if
        items.add(item);
        notEmpty.signal();          // wake a CONSUMER (waiting on notEmpty)
    } finally { lock.unlock(); }
}

T take() throws InterruptedException {
    lock.lock();
    try {
        while (items.isEmpty()) notEmpty.await();
        T item = items.remove();
        notFull.signal();           // wake a PRODUCER
        return item;
    } finally { lock.unlock(); }
}
```

**Producers wait on `notFull`; consumers wait on `notEmpty`.** A producer can never accidentally wake another producer — they're on different conditions. This *structurally fixes* the `notify`-wakes-the-wrong-thread bug of raw `wait`/`notify`.

### The two non-negotiable rules
1. **Always wait in a `while` loop** (spurious wakeups + stolen values).
2. **Always `lock.lock()` / `lock.unlock()` in try/finally.**

### Semaphore vs Condition — when to use which
- **Semaphore** when your wait rule is a **COUNT** ("free slot", "10 connections available").
- **Condition** when your wait rule is a **PREDICATE** ("queue empty AND not terminated", "this flag flipped"). Conditions can express any boolean; semaphores only counts.

### Why `BlockingQueue` uses Condition, not semaphores
- Termination logic (`isEmpty && !isTerminate`) is a predicate, not a count.
- Two semaphores must mirror the queue state — extra fragile invariant.
- Semaphores split the lock from the signal; `Condition` bind them atomically (the `await()` release-and-wait is atomic).

---

<a id="13-blockingqueue"></a>
## 13. BlockingQueue

A thread-safe box with a fixed number of slots. The production answer for producer-consumer.

```java
BlockingQueue<String> queue = new ArrayBlockingQueue<>(5);
queue.put(item);    // blocks if full
String x = queue.take();  // blocks if empty
```

**Two magic behaviors (both built-in):**
- `put` when **full** → blocks until space appears.
- `take` when **empty** → blocks until something arrives.

Internally uses `ReentrantLock` + two `Condition`s — the exact pattern from §12.

### Termination pattern: poison pill
Instead of a flag, use a unique sentinel object:
```java
private static final Item POISON_PILL = new Item();
// producer when done:
queue.put(POISON_PILL);
// consumer:
Item item = queue.take();
if (item == POISON_PILL) {
    queue.put(POISON_PILL);  // pass it on for other consumers
    break;
}
```

### "Array" + "Blocking"
- **Array** = fixed-size array → bounded → backpressure for free.
- **Blocking** = makes threads wait when full/empty instead of failing.

---

<a id="14-lock-vs-trylock"></a>
## 14. Lock vs tryLock

- **`lock.lock()`** — wait as long as it takes.
- **`lock.tryLock()`** — try right now; if busy, return `false` immediately.
- **`lock.tryLock(timeout)`** — wait up to N seconds, then give up.

### When to use which

| Situation | Use |
|---|---|
| I must do this work; waiting is the only sensible option | `lock()` |
| I have something else useful to do if blocked (skip, serve stale) | `tryLock()` |
| Avoiding deadlock by backing off | `tryLock()` |
| I want to wait, but not forever | `tryLock(timeout)` |

**Production tip:** prefer `tryLock(timeout)` over bare `lock()` for safety. A bare `lock()` can wait forever if a holder hangs/crashes. A timeout turns "frozen forever, undebuggable" into "failed after 2 seconds, logged, alertable."

---

<a id="15-producer-consumer"></a>
## 15. Producer-Consumer — Full Picture

The same problem, four different ways, in order of preference:

### 1. `BlockingQueue` (use this)
```java
BlockingQueue<T> queue = new ArrayBlockingQueue<>(5);
// producer: queue.put(item);
// consumer: T x = queue.take();
```
One line replaces everything. Production answer.

### 2. Lock + two Conditions (the "see the mechanics" version)
See §12. What `BlockingQueue` does internally. Use when implementing a custom queue.

### 3. Semaphores (two, mirror images)
```java
Semaphore items = new Semaphore(0);
Semaphore spaces = new Semaphore(5);
Object lock = new Object();  // still needed for queue mutation
```
Valid but more moving parts. Semaphores count; conditions predicate-check. Semaphores fit a pure-count problem better than this one.

### 4. Raw `wait`/`notify` (the course version)
Don't use in production. Has lost-wakeup bugs, single wait-set, etc.

### Interview answer
If asked to **implement** producer-consumer, write the **Lock + two Conditions** version (option 2). It shows you understand the machinery. Then *mention* that production code would just use `BlockingQueue` — recognizing the abstraction is the senior-level signal.

---

<a id="16-race-conditions"></a>
## 16. Race Conditions, `volatile`, `synchronized`, `Atomic*`

### The classic race: `counter++` is NOT atomic
`counter++` is three operations:
1. READ counter
2. ADD 1
3. WRITE back

Two threads can interleave between these steps → lost updates.

### Concurrency bugs are PROBABILISTIC
Getting the right answer a few times **does not** mean the code is correct. With 100 iterations a race might never trigger. With 1,000,000 iterations it suddenly does. **You cannot test correctness by running it — you reason about correctness by analyzing interleavings.**

### Three tools, what each gives you

| Tool | Atomicity (read-modify-write)? | Visibility? | Use for |
|---|---|---|---|
| `volatile` | ❌ No | ✅ Yes | A simple flag/value: write-once-read-many, no compound ops |
| `synchronized` | ✅ Yes | ✅ Yes | Compound operations, protecting multiple fields |
| `AtomicInteger` (CAS) | ✅ Yes | ✅ Yes | Single counter/value, lock-free, ideal for counters |

### Critical: `volatile` is NOT atomicity
`volatile counter++` is STILL BROKEN. `volatile` makes individual reads/writes visible but doesn't make the read-add-write sequence atomic. For counters, you need `synchronized` or `AtomicInteger`.

### The long/double special case
A single read/write of `int`/`boolean`/etc. is atomic (no torn values). For `long`/`double`, a plain assignment may be split into two 32-bit halves — another thread could see a torn value. `volatile long` fixes this.

But **this only fixes single assignment** — it does NOT make `long++` safe. For any read-modify-write, no primitive is safe; use `AtomicLong` or `synchronized`.

### Decision tree
```
Q1: Compound operation (++, --, +=, check-then-act)?
    YES -> AtomicInteger/AtomicLong or synchronized
           volatile NEVER suffices, regardless of type
    NO  -> go to Q2

Q2: Single shared read/write?
    -> volatile for visibility
    -> for long/double, volatile is REQUIRED (tearing)
    -> for other primitives, volatile only adds visibility
```

### `synchronized` gives BOTH atomicity AND visibility
`synchronized` releasing the lock flushes to main memory; acquiring refreshes from main memory (happens-before). So `volatile` is **redundant** when you already have `synchronized` on the same field. People wrongly think "volatile = visibility, synchronized = atomicity" — actually `synchronized` does both.

---

<a id="17-waiting-for-completion"></a>
## 17. join() vs awaitTermination() vs future.get()

These are all "wait for the work to finish before reading the result." Forgetting this step is the #1 multithreading bug — `start()` returns immediately; the work isn't done yet.

| Raw threads | Executor |
|---|---|
| `thread.join()` — wait for one thread | `future.get()` — wait for one task |
| (manual: join each one) | `executor.shutdown()` + `awaitTermination()` — wait for all |
| | try-with-resources `}` — automatic wait (Java 19+) |

### `shutdown()` vs `shutdownNow()` vs `awaitTermination()`
- **`shutdown()`** — "no new tasks accepted, finish current ones." Returns immediately.
- **`shutdownNow()`** — try to cancel running tasks (interrupts them).
- **`awaitTermination(timeout)`** — block until all tasks finish or timeout. *This* is the actual wait.

### Modern way (Java 19+)
```java
try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
    executor.submit(task1);
    executor.submit(task2);
}   // close() automatically does shutdown + wait
```

### `Future` "creates happens-before"
After `future.get()` returns, all the work done inside the task is visible to the calling thread. Same with `join()` and `awaitTermination()`. This is why your final read after `join()` is correct even without `volatile`.

---

<a id="18-future-vs-completablefuture"></a>
## 18. Future vs CompletableFuture

`CompletableFuture` did **not** "replace" `Future`. `CompletableFuture` *implements* `Future` and adds chaining/combining/callbacks.

### Plain `Future`
- From `executor.submit(...)`.
- Three operations: `get()`, `cancel()`, `isDone()`.
- A **read-only handle** to a result being computed.
- Only way to retrieve result is `get()` — which **blocks**.

### `CompletableFuture`
Adds:
- **Chaining:** `thenApply`, `thenCompose` — "when done, do X with the result."
- **Combining:** `thenCombine`, `allOf`, `anyOf`.
- **Callbacks:** `thenAccept`, `whenComplete` — non-blocking.
- **Error handling:** `exceptionally`, `handle`.
- **Manual completion:** complete it from anywhere.

### When to use which

| Need | Use |
|---|---|
| Submit task, wait, get result | **plain `Future`** — simpler |
| Just wait for completion (no result) | plain `Future` or try-with-resources |
| Chain "when done, do X with result" | **`CompletableFuture`** |
| Combine multiple async results | **`CompletableFuture`** |
| Non-blocking callbacks | **`CompletableFuture`** |
| Handle errors in async pipeline | **`CompletableFuture`** |

### Virtual threads change the picture
`CompletableFuture` dominated "modern async" code because plain `Future.get()` blocks a thread — wasteful on platform threads. With virtual threads, blocking is cheap, so `Future.get()` on a virtual thread is fine again. You can write simple blocking code with virtual threads and skip the callback pipelines.

### Structured concurrency (`StructuredTaskScope`, JDK 21+ preview)
The modern replacement for `CompletableFuture.allOf` — lets you fan out parallel work in clean blocking style on virtual threads:
```java
try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
    Supplier<User> user = scope.fork(() -> fetchUser(id));
    Supplier<Order> order = scope.fork(() -> fetchOrders(id));
    scope.join().throwIfFailed();
    return combine(user.get(), order.get());
}
```

### CPU-bound vs I/O-bound axis is INDEPENDENT of Future/CompletableFuture
- "Future or not?" is about: does the task return a value / how do you wait?
- "CPU vs I/O" is about: pool type (fixed vs virtual), and whether async/non-blocking helps.

CPU-bound work doesn't benefit from async — there's no waiting to optimize. You'd still use a `Future` if it returns a value.

### "CPU non-blocking" doesn't exist
Non-blocking only applies to I/O — it avoids wasted *waiting*. CPU work has no waiting; the thread IS doing the work. For CPU speed, the only lever is **parallelism** (more cores via parallel streams / `ForkJoinPool`), not async.

| Work type | Tool |
|---|---|
| I/O-bound | Non-blocking/async OR virtual threads (avoid wasted waiting) |
| CPU-bound | Fixed pool ≈ cores OR parallel streams (use more cores) |

---

<a id="19-file-io"></a>
## 19. Modern Java File I/O (NIO.2)

**The rule:** use `java.nio.file.Path` + `java.nio.file.Files`. Everything older (`File`, `FileReader`, `FileWriter`) is legacy.

### The cheat sheet

| Situation | Read | Write |
|---|---|---|
| **Small text file** (default) | `Files.readString(path)` | `Files.writeString(path, text)` |
| **Small text, as lines** | `Files.readAllLines(path)` | `Files.write(path, lines)` |
| **Large text file** | `Files.lines(path)` *(try-with-resources!)* | `Files.newBufferedWriter(path)` |
| **Small binary** | `Files.readAllBytes(path)` | `Files.write(path, bytes)` |
| **Large binary** | `Files.newInputStream(path)` | `Files.newOutputStream(path)` |

### Decision: does it fit in memory?
- **Yes** → read/write whole (`Files.readString`, `Files.writeString`).
- **No** → stream lazily (`Files.lines`).

### Production rules
1. **Always try-with-resources** anything returning an open resource (`Files.lines`, `newBufferedWriter`, streams). Leaked file handles → "too many open files" → crash.
2. **UTF-8 by default** in the `Files` methods (since Java 18). Old `FileReader` used platform default — classic "works on my machine" bug.

### Useful one-liners
```java
Files.exists(path);
Files.createDirectories(Path.of("a/b/c"));
Files.copy(src, dst);
Files.move(src, dst);
Files.delete(path);
Files.deleteIfExists(path);
Files.size(path);

// Append:
Files.writeString(path, "more\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);

// Walk a directory tree lazily:
try (Stream<Path> paths = Files.walk(Path.of("src"))) {
    paths.filter(p -> p.toString().endsWith(".java")).forEach(System.out::println);
}
```

---

<a id="20-try-with-resources"></a>
## 20. try-with-resources

Automatically closes anything that implements `AutoCloseable` (single method: `close()`) — even if an exception is thrown.

```java
try (BufferedReader r = Files.newBufferedReader(path);
     BufferedWriter w = Files.newBufferedWriter(out)) {
    // use them
}   // both closed in REVERSE order, guaranteed, even on exception
```

### Why it matters
1. **Resource leak prevention.** Without it, exceptions skip cleanup → leaked handles/connections → outages.
2. **Database connections** — leaked DB connections exhaust the pool → service down. Try-with-resources eliminated a whole category of Java outages.

### Rules
- If you opened it and it has `close()`, it goes in try-with-resources.
- **Never call `.close()` manually in new code.**
- Methods that take a writer as a parameter should NOT close it — caller owns the close.

### Self-closing methods (no try-with-resources needed)
`readString`, `writeString`, `readAllLines`, `readAllBytes`, `Files.write`.

### Must be in try-with-resources
`Files.lines`, `newBufferedWriter`, `newBufferedReader`, `newInputStream`, `newOutputStream`, anything returning a stream/reader/writer.

### Python equivalent
`with open(...) as f:` is exact equivalent. `with` ⇄ try-with-resources, context manager (`__enter__`/`__exit__`) ⇄ `AutoCloseable`.

---

<a id="21-streams-vs-iterator"></a>
## 21. Streams vs Iterator/hasNext

### For files: use Streams
```java
// OLD: hasNextLine() loop
Scanner sc = new Scanner(file);
while (sc.hasNextLine()) process(sc.nextLine());

// MODERN: no hasNext, no manual loop
try (Stream<String> lines = Files.lines(path)) {
    lines.filter(l -> l.contains("ERROR")).forEach(this::process);
}
```

### But Iterator is NOT obsolete

| Situation | Use |
|---|---|
| Iterate a file's lines | Stream (no hasNext) |
| Iterate a collection, just reading | **for-each** (hidden iterator) |
| Transform/filter/aggregate | Stream |
| **Remove/modify while iterating** | **explicit `Iterator` + `it.remove()`** — REQUIRED |

```java
Iterator<String> it = list.iterator();
while (it.hasNext()) {
    if (shouldRemove(it.next())) it.remove();  // for-each here -> ConcurrentModificationException
}
```

### Joining with delimiter — the three eras
```java
// Era 1 (pre-Java 8): StringBuilder + manual delimiter
StringBuilder sb = new StringBuilder();
for (int c = 0; c < N; c++) {
    if (c > 0) sb.append(", ");
    sb.append(value(c));
}

// Era 2 (Java 8+): StringJoiner — handles delimiter
StringJoiner sj = new StringJoiner(", ");
for (int c = 0; c < N; c++) sj.add(value(c));

// Era 3 (Java 8+ streams): IntStream.range + Collectors.joining
String result = IntStream.range(0, N)
    .mapToObj(c -> value(c))
    .collect(Collectors.joining(", "));
```

For array-by-index, **StringJoiner is cleanest** (don't force a stream). For mapping over a collection of objects, the stream `joining` is the cleanest.

Python equivalent: `", ".join(...)` — one-liner that does the same.

---

<a id="22-treemap-navigablemap"></a>
## 22. TreeMap, NavigableMap, subMap

### The hierarchy
```
Map                  -> key/value, no order
 └─ SortedMap        -> keys sorted, firstKey/lastKey/ranges
     └─ NavigableMap -> adds floor/ceiling/lower/higher navigation
         (TreeMap is the concrete class you actually use)
```

`NavigableMap` is an *interface* (contract). `TreeMap` is the *class* that implements it. There's exactly one collection class for sorted keys in standard Java: **`TreeMap`**.

### Declaration convention
"Program to the interface":
```java
NavigableMap<Integer, String> map = new TreeMap<>();  // preferred
```
Same as `ExecutorService executor = Executors.newFixedThreadPool(2)`.

### "Ordering" can mean two things

| Meaning | Use |
|---|---|
| **Sorted** by key (10, 20, 30…) | `TreeMap` |
| **Insertion order** (the order added) | `LinkedHashMap` |
| **No order** (fastest) | `HashMap` |

### Navigation methods
```java
map.floorKey(25);     // largest key <= 25 (inclusive)
map.ceilingKey(25);   // smallest key >= 25 (inclusive)
map.lowerKey(20);     // largest key STRICTLY < 20 (exclusive)
map.higherKey(20);    // smallest key STRICTLY > 20 (exclusive)
```

Pattern: floor/ceiling = at-or-below/at-or-above (inclusive). lower/higher = strictly below/above (exclusive).

### subMap, headMap, tailMap — range views
```java
map.subMap(20, 40);   // [20, 40)  - inclusive low, exclusive high
map.subMap(20, true, 40, true);   // [20, 40] - both inclusive
map.headMap(30);      // everything BEFORE 30
map.tailMap(30);      // everything FROM 30 onward
```

These are **views**, not copies — modifying the slice modifies the original.

### Use cases
- **Grade buckets** — `grades.floorEntry(score).getValue()`.
- **Pricing tiers / rate-limit buckets.**
- **Time-range lookups** — keys are timestamps.
- **Routing tables, pagination by key.**

### Concurrent version
`ConcurrentSkipListMap` implements `NavigableMap` for concurrent access without locking the whole thing.

---

<a id="23-system-design-capacity"></a>
## 23. System Design: Capacity Planning

### The foundational formula — Little's Law
```
L = λ × W

L = concurrency (how many in flight at once)
λ = throughput (requests/sec)
W = average latency per request
```

Rearrange for what you need. Works for queues, connection pools, thread pools, everything.

### Two models, two formulas

**Model 1: Blocking IO** (each request holds a thread the whole time):
```
max concurrent requests = thread count
throughput = threads / latency
```
8 threads × 200ms latency → 40 req/s. Threads ARE the cap.

**Model 2: Non-blocking IO** (request doesn't hold a thread while waiting):
```
max throughput ≈ cores / CPU-time-per-request
```
Use **CPU time** (not total latency). E.g. 8 cores / 2ms CPU = 4,000 req/s.

A request might have 200ms total latency but only 2ms of actual CPU — the other 198ms uses no CPU.

### Step-by-step capacity calculation (the interview procedure)
1. **Identify the model.** Blocking → threads are the limit. Non-blocking → CPU/downstream is the limit.
2. **Get per-request CPU cost** (NOT total latency — for non-blocking).
3. **Apply the formula.**
4. **Check OTHER limits:**
   - *Downstream:* can it handle this many concurrent calls?
   - *Memory:* in-flight requests × state per request.
   - *Connection pool to downstream.*
5. **State the binding constraint.** "X req/s limited by Y, real bottleneck is Z."

### The shared-pool starvation trap
Don't share one bounded pool between the server (handling incoming) and the client (making outgoing) — creates a circular wait → deadlock. Use **separate pools**.

### Backpressure
Bounded queue/buffer ≡ backpressure. The slow side reaches back through the bound and forces the fast side to slow down. Unbounded queues → silent failure (memory grows, latency explodes, OOM).

Same idea everywhere: bounded thread-pool queues, `CallerRunsPolicy`, reactive streams, TCP windows, Kafka quotas.

---

<a id="24-decision-trees"></a>
## 24. The Decision Trees — Quick Reference

### Which concurrency tool?
- "Only one at a time" → **Lock**
- "At most N at a time" or "signal across threads" → **Semaphore**
- "Wait until N things happen, once" → **CountDownLatch**
- "N threads rendezvous repeatedly" → **CyclicBarrier**
- "Pass values between threads (stream)" → **BlockingQueue**
- "Pass a value (one-off result)" → **Future / CompletableFuture**
- "Direct hand-off, no buffer" → **SynchronousQueue**
- "Two threads swap values" → **Exchanger**

### Which executor?
- **CPU-bound** → `newFixedThreadPool(~cores)`
- **I/O-bound, many concurrent** → `newVirtualThreadPerTaskExecutor()` (JDK 21+)
- **I/O-bound, modest concurrency** → fixed pool sized higher (50-200)
- **Never:** `newCachedThreadPool` in production (unbounded growth).

### Which atomicity tool?
- Compound op (`++`, `+=`, check-then-act) → **`AtomicInteger`/`AtomicLong`** or **`synchronized`**
- Single read/write of a flag → **`volatile`**
- Long/double single read/write → **`volatile` is REQUIRED** (or `AtomicLong`)
- Multiple fields together → **`synchronized`** or **`Lock`**

### Which "wait for completion"?
- Raw thread → **`thread.join()`**
- One task on executor → **`future.get()`**
- All tasks on executor → **`shutdown()` + `awaitTermination()`**
- Modern (Java 19+) → **try-with-resources on the executor**

### Which `Future`?
- Submit and just get/wait → **plain `Future`** (simpler)
- Pipeline / chain / combine / non-blocking callback → **`CompletableFuture`**
- Parallel fan-out with virtual threads → **`StructuredTaskScope`** (JDK 21+)

### Which file I/O?
- Small file (text) → **`Files.readString`** / **`Files.writeString`**
- Large file (text) → **`Files.lines`** + **`Files.newBufferedWriter`** in try-with-resources
- Binary → **`Files.readAllBytes`** / **`Files.newInputStream`**

### Which map?
- Sorted keys → **`TreeMap`** (declared as `NavigableMap`)
- Insertion order → **`LinkedHashMap`**
- No order, fastest → **`HashMap`**
- Sorted + concurrent → **`ConcurrentSkipListMap`**

---

## Universal Lessons

1. **You cannot forcibly stop a thread — only ask it to stop.** Cooperative cancellation is universal. Java's `isInterrupted()` is just a built-in flag; Python makes you build one with `threading.Event`. Same underlying truth.

2. **A running thread is not callable.** Every cross-thread value goes through a shared object (queue, future, exchanger, condition + field). "Thread-to-thread direct" is impossible.

3. **Tasks ≠ threads.** Modern Java: you write tasks, executors run threads. `extends Thread` is almost always a code smell.

4. **Concurrency bugs are probabilistic.** Passing a few test runs proves nothing. Reason about interleavings, not behavior.

5. **`synchronized` provides BOTH atomicity AND visibility.** `volatile` provides ONLY visibility. For counters you need atomicity → use `Atomic*` or `synchronized`, never `volatile` alone.

6. **CPU vs I/O drives almost every threading decision.** Pool size, virtual threads, async — all flow from this.

7. **Async/non-blocking exists to avoid wasted waiting on I/O.** It does NOTHING for CPU work. CPU speed comes from parallelism (more cores), not async.

8. **Bounded resources = backpressure.** Unbounded queues are the most common cause of silent capacity failures.

9. **Recognize JDK abstractions hiding inside hand-rolled code.** `ThreadSafeQueue` was a `BlockingQueue`. The senior-level skill is naming the abstraction, not reinventing it.

10. **Production rules:** try-with-resources, never swallow `InterruptedException` (restore it: `Thread.currentThread().interrupt()`), bound your pools, use timeouts on locks/futures.

---

## Python Equivalents — Quick Reference

| Java | Python |
|---|---|
| `synchronized` / `ReentrantLock` | `threading.Lock` |
| `Condition` | `threading.Condition` |
| `Semaphore` | `threading.Semaphore` |
| `CountDownLatch` | `threading.Event` (manual) or implement |
| `BlockingQueue` | `queue.Queue(maxsize=N)` |
| `Future` / `CompletableFuture` | `concurrent.futures.Future` |
| `ExecutorService` (fixed pool) | `concurrent.futures.ThreadPoolExecutor` |
| Virtual threads | (no equivalent; use `asyncio`) |
| `multiprocessing` for CPU work | `concurrent.futures.ProcessPoolExecutor` |
| try-with-resources | `with` statement |
| `AutoCloseable.close()` | context manager `__enter__` / `__exit__` |
| `Files.lines(path)` (lazy) | `for line in file:` |
| `AtomicInteger` | `threading.Lock` + counter (no native equivalent) |

**The big difference: the GIL.** Python `threading` handles I/O-bound work fine but gives no CPU parallelism. For CPU-bound, use `multiprocessing`.

---

*End of notes. Refer back to specific sections as needed during revision.*
