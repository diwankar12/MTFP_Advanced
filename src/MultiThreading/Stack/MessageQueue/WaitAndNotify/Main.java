package MultiThreading.Stack.MessageQueue.WaitAndNotify;

import java.util.LinkedList;

public class Main {

    public static void main(String[] args) {

        SharedBuffer sharedBuffer = new SharedBuffer(new LinkedList<>(), 5);

        int items = 10;
        Thread producerThread = new Thread(new Producer(sharedBuffer, items));
        Thread consumerThread = new Thread(new Consumer(sharedBuffer, items));

        producerThread.start();
        consumerThread.start();
    }
}
