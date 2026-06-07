package MultiThreading.BackPressure;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.StringJoiner;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class MatricsGenerator {
    private static final int N = 10;
    private static final int NUMBER_OF_MATRIX_PAIRS = 100000;
    private static final String OUTPUT_FILE = "./out/matrices";
   public  static void main(String[] args) {
       Path path = Path.of(OUTPUT_FILE);
       try (BufferedWriter writer = Files.newBufferedWriter(path)) {
           createMatrices(writer);
       } catch (IOException e) {
           throw new RuntimeException(e);
       }
   }

    public static float[] createRow(Random random){

       float[] row = new float[N] ;
        for(int i=0;i<N;i++){
              row[i] = random.nextFloat() * random.nextInt(100);
        }
        return row ;
    }

    public static float[][] createMatrics(Random random){
          float[][] matrics = new float[N][N] ;
          for(int i=0;i<N;i++){
                matrics[i] = createRow(random);
          }

          return matrics ;

    }

    public static void saveMatricsToFile(BufferedWriter writer, float[][] matrix) throws IOException {

          for(float[] row : matrix){
               String line = IntStream.range(0,N)
                       .mapToObj(c->String.format("%2f",row[c]))
                       .collect(Collectors.joining(", "));
               writer.write(line);
               writer.newLine();
          }
       writer.newLine();

    }

    private static void saveMatrixToFile(BufferedWriter writer, float[][] matrix) throws IOException {
        for (int r = 0; r < N; r++) {
            StringJoiner stringJoiner = new StringJoiner(", ");
            for (int c = 0; c < N; c++) {
                stringJoiner.add(String.format("%.2f", matrix[r][c]));
            }
            writer.write(stringJoiner.toString());
            writer.newLine();
        }
        writer.newLine();
    }

    private static void createMatrices(BufferedWriter writer) throws IOException {
        Random random = new Random();
        for (int i = 0; i < NUMBER_OF_MATRIX_PAIRS * 2; i++) {
            float[][] matrix = createMatrics(random);
            saveMatrixToFile(writer, matrix);
        }
    }


}
