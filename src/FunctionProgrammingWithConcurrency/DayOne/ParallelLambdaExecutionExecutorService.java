package FunctionProgrammingWithConcurrency.DayOne;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;

public class ParallelLambdaExecutionExecutorService {



    public static <T> List<Result<T>> runParallel(List<Supplier<T>> tasks,ExecutorService executorService){

        List<Future<T>> futures = new ArrayList<>();

        for(Supplier<T> task : tasks){

            Future<T> future =  executorService.submit(task::get);
            futures.add(future) ;
        }

        List<Result<T>> results = new ArrayList<>();

        for (Future<T> future : futures) {
            try {
                T value = future.get(); // blocks until THIS task done
                results.add(new Result<>(value));
            } catch (Exception e) {
                // task threw exception — capture it, don't crash
                results.add(new Result<>((Exception) e.getCause()));
            }
        }

        return results;





    }


   public static void main(String[] args) {


        List<Supplier<Integer>> tasks  = List.of(

                ()->{
                    try {
                        Thread.sleep(3000);
                        return 10 ;
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }

                } ,

                ()->{
                    try {
                        Thread.sleep(3000);
                        return 42 ;
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }

                } ,

                ()->{
                    try {
                        Thread.sleep(3000);
                        return 27 ;
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }

                }
        ) ;

        try(ExecutorService executorService = Executors.newFixedThreadPool(4)){
            long start = System.currentTimeMillis();
            List<Result<Integer>> results = runParallel(tasks, executorService);
            long elapsed = System.currentTimeMillis() - start;
            System.out.println("All done in " + elapsed + "ms\n");

            for (int i = 0; i < results.size(); i++) {
                System.out.println("Result[" + i + "] = " + results.get(i));
            }


        }








    }









}
