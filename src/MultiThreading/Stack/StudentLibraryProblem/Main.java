package MultiThreading.Stack.StudentLibraryProblem;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {

    public static void main(String[] args) throws InterruptedException {

        Student[] students = new Student[Constant.NUMBER_OF_STUDENTS];
        Book[] books = new Book[Constant.NUMBER_OF_BOOKS];

        try (ExecutorService executorService = Executors.newFixedThreadPool(Constant.NUMBER_OF_STUDENTS)) {

            for (int i = 0; i < Constant.NUMBER_OF_BOOKS; i++) {
                books[i] = new Book(i + 1);
            }

            for (int i = 0; i < Constant.NUMBER_OF_STUDENTS; i++) {
                students[i] = new Student(i + 1, books[i % Constant.NUMBER_OF_BOOKS]);
                executorService.execute(students[i]);
            }

            Thread.sleep(Constant.NUMBER_OF_SIMULATIONS);

            for (Student student : students) {
                student.setRead(true);
            }

        } finally {
            for (Student student : students) {
                System.out.println(student + " read # " + student.getReadCounter());
            }
        }
    }
}
