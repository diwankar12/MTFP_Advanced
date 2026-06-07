package MultiThreading.ATOMIC;

import java.util.Random;

public class BussinessLogic extends Thread{

      private Metrics metrics ;
      private Random random = new Random();

      BussinessLogic(Metrics metrics){
           this.metrics = metrics ;
      }

    @Override
    public void run() {
        while (true) {

            long start = System.currentTimeMillis();

            try {
                Thread.sleep(random.nextInt(10));
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            long end = System.currentTimeMillis();

            metrics.addSample(end - start);
        }
    }
}

