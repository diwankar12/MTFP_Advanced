package FunctionalProgramming;


import java.time.LocalDateTime;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

public class LambdaComposibility {


    public static void operationLogger(UnaryOperator<Integer> operator){

        System.out.println("Start " + LocalDateTime.now());
        operator.apply(10);
        System.out.println("End " + LocalDateTime.now()) ;
    }

    public static void main(String[] args) {

        // step 1
      //LambdaComposibility.operationLogger(()-> System.out.println("Hello World"));

        // step 2
        UnaryOperator<Integer> increment2 = x -> x+1 ;
        LambdaComposibility.operationLogger(increment2);

        Consumer<String> logMessage = msg -> System.out.println(msg + ":" + LocalDateTime.now()) ;
        Runnable start = ()-> logMessage.accept("Start ");
        Runnable end = () ->  logMessage.accept("End  ");
        BiConsumer<UnaryOperator<Integer>,Integer> logger = (increment,number)->{
            start.run();
            increment.apply(number);
            end.run();
        } ;

        logger.accept(x -> x+1,20);
        logger.accept(x -> x*100,42);





    }



}

@FunctionalInterface
interface Task{
   void run();
}
