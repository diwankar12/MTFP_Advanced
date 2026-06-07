package MultiThreading.Stack.StudentLibraryProblem;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class Book {

    private int id;
    private Lock lock;

    public Book(int id) {
        this.id = id;
        lock = new ReentrantLock();
    }

    public boolean pickBook(Student student) throws InterruptedException {
        if (lock.tryLock(100, TimeUnit.MILLISECONDS)) {
            System.out.println(student + " picked up " + this);
            return true;
        }
        return false;
    }

    public void putDown(Student student) {
        lock.unlock();
        System.out.println(student + " put down " + this);
    }

    public int getId() {
        return id;
    }

    @Override
    public String toString() {
        return "Book " + id;
    }
}
