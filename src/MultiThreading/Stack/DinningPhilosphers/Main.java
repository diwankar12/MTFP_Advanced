package MultiThreading.Stack.DinningPhilosphers;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {


    public static void main(String[] args) throws InterruptedException {


        Philosopher[] philosophers = null ;
        Chopsticks[] chopsticks = null ;

        try(ExecutorService executorService =Executors.newFixedThreadPool(Constants.NUMBER_OF_PHILOSOPHERS)){
               philosophers = new Philosopher[Constants.NUMBER_OF_PHILOSOPHERS] ;
               chopsticks = new Chopsticks[Constants.NUMBER_OF_CHOPSTICKS] ;

            for(int i=0;i<Constants.NUMBER_OF_CHOPSTICKS;i++){
                chopsticks[i] = new Chopsticks(i) ;
            }

               for(int i=0;i<Constants.NUMBER_OF_PHILOSOPHERS;i++){
                     philosophers[i] = new Philosopher(i,chopsticks[i],chopsticks[(i+1) % Constants.NUMBER_OF_PHILOSOPHERS]) ;
                     executorService.execute(philosophers[i]);
               }

               Thread.sleep(Constants.SIMULATION_RUNNING_TIME);

               for (Philosopher philosopher: philosophers){
                    philosopher.setFull(true);
               }

        } finally {

            for(Philosopher philosopher :philosophers){
                System.out.println(philosopher + " eat # "+philosopher.getEatingCounter());
            }
        }
    }
}
