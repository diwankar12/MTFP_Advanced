package MultiThreading.Hacker.threadway;

import static MultiThreading.Hacker.threadway.Properties.MAX_PASSWORD;

public class DescendingHackerThread extends HackerThread {

    DescendingHackerThread(Vault vault) {
        super(vault);
    }

    @Override
    public void run() {
        for(int guess=MAX_PASSWORD;guess>=0;guess--){
            if(vault.isCorrectPassword(guess)){
                System.out.println(this.getName() + " guessed the password "+ guess);
                System.exit(0);
            }
        }
    }
}