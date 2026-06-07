package MultiThreading;

public class ThreadingFundamentals {

    public static void main(String[] args) {

        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                System.out.println("running the thread " + Thread.currentThread().getName());
            }
        }) ;



        // catch the exception
        thread.setUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                System.out.println("Exception found " +e.getMessage());
            }
        });

        thread.start();

    }
}
