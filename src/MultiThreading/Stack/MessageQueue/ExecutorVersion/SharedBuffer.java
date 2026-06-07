package MultiThreading.Stack.MessageQueue.ExecutorVersion;

import java.util.Queue;

public class SharedBuffer {

    private final Queue<Integer> ls;
    private final int capacity;

    public SharedBuffer(Queue<Integer> ls, int capacity) {
        this.ls = ls;
        this.capacity = capacity;
    }

    public synchronized void produce(int item) throws InterruptedException {
        while (ls.size() == capacity) {
            System.out.println("Buffer full, producer waiting .....");
            wait();
        }

        ls.add(item);
        System.out.println("Producer adds " + item + " (size=" + ls.size() + ")");

        notifyAll();
    }

    public synchronized int consume() throws InterruptedException {
        while (ls.isEmpty()) {
            System.out.println("Buffer empty, consumer waiting .....");
            wait();
        }

        int item = ls.poll();
        System.out.println("Consumer removes " + item + " (size=" + ls.size() + ")");

        notifyAll();
        return item;
    }
}
