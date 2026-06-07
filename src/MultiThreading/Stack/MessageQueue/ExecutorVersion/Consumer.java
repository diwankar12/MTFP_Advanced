package MultiThreading.Stack.MessageQueue.ExecutorVersion;

public class Consumer implements Runnable {

    private final SharedBuffer sharedBuffer;
    private final int count;

    public Consumer(SharedBuffer sharedBuffer, int count) {
        this.sharedBuffer = sharedBuffer;
        this.count = count;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < count; i++) {
                sharedBuffer.consume();
                Thread.sleep(300);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
