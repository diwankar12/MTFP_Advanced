package MultiThreading.BackPressure;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.StringJoiner;
import java.util.concurrent.*;
import java.util.stream.Stream;


public class MatrixMultiplierBlockingQueue {
    private static final String INPUT_FILE  = "./out/matrices";
    private static final String OUTPUT_FILE = "./out/matrices_results.txt";
    private static final int N = 10;
    private static final int CAPACITY = 5;
    private static final MatricesPair POISON_PILL = new MatricesPair(null, null);
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<MatricesPair> queue = new ArrayBlockingQueue<>(CAPACITY);

        // Plain platform threads via a fixed pool of 2 (one producer, one consumer).
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            executor.submit(() -> produce(queue));
            executor.submit(() -> consume(queue));
        } finally {
            executor.shutdown();                          // no new tasks accepted
            executor.awaitTermination(5, TimeUnit.MINUTES); // wait for both to finish
        }
        System.out.println("Done.");
    }


    private static void consume(BlockingQueue<MatricesPair> queue) {
        Path output = Path.of(OUTPUT_FILE);
        try (BufferedWriter writer = Files.newBufferedWriter(output)) {
            while (true) {
                MatricesPair pair = queue.take();       // blocks if empty
                if (pair == POISON_PILL) {
                    System.out.println("Consumer saw poison pill; terminating.");
                    break;
                }
                saveMatrixToFile(writer, multiply(pair.matrix1(), pair.matrix2()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed writing results", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void produce(BlockingQueue<MatricesPair> queue) {
        Path input = Path.of(INPUT_FILE);
        try (Stream<String> lineStream = Files.lines(input)) {
            Iterator<String> lines = lineStream.iterator();
            while (true) {
                float[][] m1 = readMatrix(lines);
                float[][] m2 = readMatrix(lines);
                if (m1 == null || m2 == null) {
                    break;
                }
                queue.put(new MatricesPair(m1, m2));   // blocks if full -> backpressure
            }
            queue.put(POISON_PILL);                     // signal "no more data"
            System.out.println("Producer finished; poison pill sent.");
        } catch (IOException e) {
            throw new UncheckedIOException("Failed reading matrices", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static float[][] readMatrix(Iterator<String> lines) {
        float[][] matrix = new float[N][N];
        for (int r = 0; r < N; r++) {
            if (!lines.hasNext()) {
                return null;
            }
            String[] cells = lines.next().split(",");
            for (int c = 0; c < N; c++) {
                matrix[r][c] = Float.parseFloat(cells[c].trim());
            }
        }
        if (lines.hasNext()) {
            lines.next();   // skip blank separator line
        }
        return matrix;
    }

    private static float[][] multiply(float[][] m1, float[][] m2) {
        float[][] result = new float[N][N];
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                for (int k = 0; k < N; k++) {
                    result[r][c] += m1[r][k] * m2[k][c];
                }
            }
        }
        return result;
    }

    private static void saveMatrixToFile(BufferedWriter writer, float[][] matrix) throws IOException {
        for (int r = 0; r < N; r++) {
            StringJoiner row = new StringJoiner(", ");
            for (int c = 0; c < N; c++) {
                row.add(String.format("%.2f", matrix[r][c]));
            }
            writer.write(row.toString());
            writer.newLine();
        }
        writer.newLine();
    }
    private record MatricesPair(float[][] matrix1, float[][] matrix2) {}
}
