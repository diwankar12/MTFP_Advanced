package MultiThreading.Stack.MessageQueue.ExecutorVersion;

public class Producer implements Runnable {

    private final SharedBuffer sharedBuffer;
    private final int count;

    public Producer(SharedBuffer sharedBuffer, int count) {
        this.sharedBuffer = sharedBuffer;
        this.count = count;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < count; i++) {
                sharedBuffer.produce(i);
                Thread.sleep(200);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
