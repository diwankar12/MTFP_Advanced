package MultiThreading.Stack.DinningPhilosphers;

import java.util.Random;

public class Philosopher implements Runnable{

    private int id ;
    private Chopsticks leftChopsticks ;
    private Chopsticks rightChopsticks ;
    private boolean full ;
    private Random random ;
    private int eatingCounter ;

    public Philosopher(int id ,Chopsticks leftChopsticks,Chopsticks rightChopsticks){
            this.id = id ;
            this.leftChopsticks = leftChopsticks ;
            this.rightChopsticks = rightChopsticks ;
            random = new Random() ;
    }



    @Override
    public void run() {

        try{
            while(!full){
                  think();

                  if(leftChopsticks.pickUp(this,State.LEFT)){
                        if(rightChopsticks.pickUp(this,State.RIGHT)){
                              eat();
                              rightChopsticks.putDown(this,State.RIGHT);
                        }
                        leftChopsticks.putDown(this,State.LEFT);
                  }
            }

        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public void eat() throws InterruptedException {
        System.out.println(this + " is eating ........" );
        eatingCounter++;
        Thread.sleep(random.nextInt(1000));

    }

    public void think() throws InterruptedException {
        System.out.println(this + " is thinking ........" );
        Thread.sleep(random.nextInt(1000));
    }


    public boolean isFull() {
        return full;
    }

    @Override
    public String toString() {
        return "Philosopher "+ id ;
    }

    public void setFull(boolean full) {
        this.full = full;
    }

    public int getEatingCounter() {
        return eatingCounter;
    }

    public void setEatingCounter(int eatingCounter) {
        this.eatingCounter = eatingCounter;
    }

}
