package FunctionProgrammingWithConcurrency.DayOne;
/*

Write the same task (print thread name + timestamp) as:
(1) anonymous class,
(2) named class,
(3) lambda,
(4) method reference,
(5) Callable. Show bytecode difference with javap.
💡 () -> System.out.println(Thread.currentThread().getName()) is the lambda form
 */


import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

public class ImplementRunnableAsLambda {

    static void printTask(){
        System.out.println(Thread.currentThread().getName() + "|" + System.currentTimeMillis());
    }



    public static void main(String[] args) throws ExecutionException, InterruptedException {

         // using named class
         Thread t1 = new Thread(new Task());

         // using anonymous class,
         Thread t2 = new Thread(new Runnable() {
             @Override
             public void run() {
                 System.out.println(Thread.currentThread().getName() + "|" + System.currentTimeMillis());
             }
         }) ;

         // using lambda function
         Thread t3 = new Thread(()->System.out.println(Thread.currentThread().getName() + "|" + System.currentTimeMillis()));

         //method reference
         Thread t4 = new Thread(ImplementRunnableAsLambda::printTask);

         // using callable
         Callable<String> callable = () ->{
          return  Thread.currentThread().getName() + "|" + System.currentTimeMillis() ;
             //System.out.println(msg);

         } ;

         FutureTask<String> futureTask = new FutureTask<>(callable);
         Thread t5 = new Thread(futureTask);

         t1.start();
         t2.start();
         t3.start();
         t4.start();
         t5.start();

        System.out.println("Callable returned "+ futureTask.get());
    }
}

class Task implements Runnable{


    @Override
    public void run() {
        System.out.println(Thread.currentThread().getName() + "|" + System.currentTimeMillis());
    }
}