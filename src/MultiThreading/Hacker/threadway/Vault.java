package MultiThreading.Hacker.threadway;

public class Vault {

     private final int password ;
     Vault(int password){
         this.password = password ;
     }

     public boolean isCorrectPassword(int guessPassword){

         try {
             Thread.sleep(1);
         } catch (InterruptedException e) {
             throw new RuntimeException(e);
         }
         return guessPassword == this.password ;
     }
}
