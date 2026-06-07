package MultiThreading.Stack.StudentLibraryProblem;

import java.util.Random;

public class Student implements Runnable {

    private int id;
    private Book book;
    private volatile boolean read;
    private int readCounter;
    private Random random;

    public Student(int id, Book book) {
        this.id = id;
        this.book = book;
        random = new Random();
    }

    @Override
    public void run() {
        while (!read) {
            try {
                think();
                if (book.pickBook(this)) {
                    reading();
                    book.putDown(this);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void reading() throws InterruptedException {
        System.out.println(this + " is reading " + book);
        readCounter++;
        Thread.sleep(random.nextInt(1000));
    }

    public void think() throws InterruptedException {
        System.out.println(this + " is thinking ........");
        Thread.sleep(random.nextInt(1000));
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public int getReadCounter() {
        return readCounter;
    }

    @Override
    public String toString() {
        return "Student " + id;
    }
}
