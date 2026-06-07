package MultiThreading.ATOMIC;

public class MetricsPrinter extends Thread {

    private Metrics metrics ;
    MetricsPrinter(Metrics metrics){
          this.metrics = metrics ;
    }

    @Override
    public void run() {

        while(true){
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }

            double currentAverage = metrics.getAverage();
            System.out.println("Current average is "+ currentAverage);

        }
    }
}
