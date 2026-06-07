package MultiThreading.Stack.MessageQueue.ExecutorVersion;

import java.util.LinkedList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {

    public static void main(String[] args) throws InterruptedException {

        SharedBuffer sharedBuffer = new SharedBuffer(new LinkedList<>(), 5);
        int items = 10;

        // A pool sized for our two tasks. The executor owns the threads
        // and their lifecycle, so we never call new Thread(...) ourselves.
        ExecutorService executor = Executors.newFixedThreadPool(2);

        // Tasks are still Runnable; we submit them instead of wrapping in Thread.
        executor.submit(new Producer(sharedBuffer, items));
        executor.submit(new Consumer(sharedBuffer, items));

        // Initiate an orderly shutdown: no new tasks accepted, existing ones finish.
        executor.shutdown();
        if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }

        System.out.println("Done.");
    }
}
