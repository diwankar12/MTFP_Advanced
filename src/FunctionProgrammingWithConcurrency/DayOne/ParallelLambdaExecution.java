package FunctionProgrammingWithConcurrency.DayOne;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.Supplier;

public class ParallelLambdaExecution  {


    public static <T> List<Result<T>> runParallel(List<Supplier<T>> tasks) throws InterruptedException {

        int n = tasks.size();
        Result<T>[] result = new Result[n] ;
        Thread[] threads = new Thread[n] ;

        for(int i=0;i<n;i++){
              int index = i ;
              threads[index] = new Thread(()->{
                   try{
                       T value  =  tasks.get(index).get();
                       result[index] = new Result<>(value);
                   } catch (Exception ex){
                        result[index] = new Result<>(ex);
                   }

              }) ;
              threads[index].start();
        }

        for (Thread thread : threads) {
            thread.join(); // blocks until this thread is done
        }

        // STEP 3 — Return results in submission order
        return Arrays.asList(result);

    }





    public static void main(String[] args) throws InterruptedException{

        List<Supplier<Integer>> tasks = List.of(
                ()->{
                    try {
                        Thread.sleep(3000) ;
                        return 10;
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                       }

                    },
                ()->{
                    try {
                        Thread.sleep(1000) ;
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    return 11;
                },
                ()->{
                    try {
                        Thread.sleep(2000) ;
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    return 12;
                }
        ) ;
        System.out.println("Starting all tasks...");
        long start = System.currentTimeMillis();
        List<Result<Integer>> results = runParallel(tasks);

        long elapsed = System.currentTimeMillis() - start;
        System.out.println("All done in " + elapsed + "ms");

        for (int i = 0; i < results.size(); i++) {
            System.out.println("Result[" + i + "] = " + results.get(i));
        }



    }

}



