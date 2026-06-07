package FunctionProgrammingWithConcurrency.DayOne;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public  class PrintInOrder {
    CountDownLatch firstDone = new  CountDownLatch(1);
    CountDownLatch secondDone = new  CountDownLatch(1);

    public PrintInOrder() {

    }

    public  void first(Runnable printFirst) throws InterruptedException {

        // printFirst.run() outputs "first". Do not change or remove this line.

        printFirst.run();
        firstDone.countDown();

    }

    public  void second(Runnable printSecond) throws InterruptedException {

        // printSecond.run() outputs "second". Do not change or remove this line.
        firstDone.await();
        printSecond.run();
        secondDone.countDown();
    }

    public  void third(Runnable printThird) throws InterruptedException {

        // printThird.run() outputs "third". Do not change or remove this line.
        secondDone.await();
        printThird.run();

    }

    public static void main() throws InterruptedException {

        // when we have to make the caller changes , we get freedom to make the changes in main class

        Runnable printFirst = ()-> System.out.println("first") ;
        Runnable printSecond = ()-> System.out.println("second") ;
        Runnable printThird = ()-> System.out.println("Third") ;
        PrintInOrder printInOrder = new PrintInOrder();


//        Thread t1 = new Thread(()->{
//            try {
//                printInOrder.first(printFirst);
//            } catch (InterruptedException e) {
//                throw new RuntimeException(e);
//            }
//        });
//
//        Thread t2 = new Thread(() -> {
//            try { printInOrder.second(printSecond); }
//            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
//        });
//
//        Thread t3 = new Thread(() -> {
//            try { printInOrder.third(printThird); }
//            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
//        });
//
//        // Start all 3 simultaneously — order enforced by latches, not by start order
//        t1.start();
//        t2.start();
//        t3.start();  // starts first intentionally — to prove ordering works
//

        try(ExecutorService executorService = Executors.newFixedThreadPool(3)){

                executorService.submit(()->{
                    try {
                        printInOrder.first(printFirst);

                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                });

            executorService.submit(()->{
                try {
                    printInOrder.second(printSecond);

                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });

            executorService.submit(()->{
                try {
                    printInOrder.third(printFirst);

                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            });
        }

   }

}



