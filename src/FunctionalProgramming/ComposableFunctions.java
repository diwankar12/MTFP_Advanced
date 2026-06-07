package FunctionalProgramming;

import java.util.function.Function;

public class ComposableFunctions {

    public static void main(String[] args) {

        String name = " shghdgfsd   " ;
        Function<String,String> trimLeading = String::stripLeading;

        String finalStr = trimLeading
                    .andThen(String::stripTrailing)
                    .andThen(String::toUpperCase)
                    .apply(name);
        System.out.println(finalStr);
    }
}
