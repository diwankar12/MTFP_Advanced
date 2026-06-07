package MultiThreading.Hacker.threadway;

import static MultiThreading.Hacker.threadway.Properties.MAX_PASSWORD;

public class AscendingHackerThread extends HackerThread {

    AscendingHackerThread(Vault vault) {
        super(vault);
    }

    @Override
    public void run() {
        for(int guess=0;guess<=MAX_PASSWORD;guess++){
               if(vault.isCorrectPassword(guess)){
                   System.out.println(this.getName() + " guessed the password "+ guess);
                   System.exit(0);
               }
        }
    }
}
