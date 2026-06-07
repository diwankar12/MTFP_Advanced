package MultiThreading.Hacker.threadway;

public abstract class HackerThread extends Thread {

    protected Vault vault ;

    HackerThread(Vault vault){
          this.vault = vault ;
          this.setName(this.getClass().getSimpleName());
          this.setPriority(Thread.MAX_PRIORITY);
    }

    @Override
    public void start() {
        System.out.println("Starting Thread "+this.getName());
        super.start();
    }




}
