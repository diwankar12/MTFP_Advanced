package MultiThreading.ATOMIC;

public class Main {

    static void main() {

        Metrics metrics = new Metrics();

        BussinessLogic bussinessLogic1 = new BussinessLogic(metrics) ;
        BussinessLogic bussinessLogic2 = new BussinessLogic(metrics) ;
        MetricsPrinter metricsPrinter = new MetricsPrinter(metrics) ;

        bussinessLogic1.start();
        bussinessLogic2.start();
        metricsPrinter.start();

    }
}
