package MultiThreading.Hacker.threadway;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static MultiThreading.Hacker.threadway.Properties.MAX_PASSWORD;

public class Main {

    public static void main(String[] args) {

        List<Thread> threads = new ArrayList<>() ;
        Random random = new Random();
        Vault vault = new Vault(random.nextInt(MAX_PASSWORD)) ;
        threads.add(new DescendingHackerThread(vault)) ;
        threads.add(new AscendingHackerThread(vault)) ;
        threads.add(new PoliceThread());

        for(Thread thread:threads) thread.start();
    }
}
