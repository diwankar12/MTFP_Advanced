package MultiThreading.Stack;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {


    public static void main() throws InterruptedException {

        Item item = new Item();
//        Thread thread1 = new Thread(new Runnable() {
//            @Override
//            public  void run() {
//                 for(int i=0;i<1_000_000;i++) item.incrementCounter();
//            }
//        }) ;
//
//        Thread thread2 = new Thread(new Runnable() {
//            @Override
//            public void run() {
//                for(int i=0;i<1_000_000;i++) item.decrementCounter();
//            }
//        }) ;


        try(ExecutorService executorService = Executors.newFixedThreadPool(2)){
              executorService.submit(new Runnable() {
                  @Override
                  public void run() {
                      for(int i=0;i<1_000_000;i++) item.incrementCounter();
                  }
              }) ;
              executorService.submit(new Runnable() {
                  @Override
                  public void run() {
                      for(int i=0;i<1_000_000;i++) item.decrementCounter();
                  }
              }) ;

        }

//        thread1.start();
//        thread2.start();
//
//        thread1.join();
//        thread2.join() ;

        System.out.println("Final count " +item.getCounter());

    }



}

class Item{
       private  int counter = 0 ;


       public synchronized void incrementCounter(){
              counter++ ;
       }

       public synchronized void decrementCounter(){
             counter--;
       }


       public int getCounter() {
           return counter ;
       }
}


