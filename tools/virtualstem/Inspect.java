import java.io.BufferedReader;
import java.io.InputStreamReader;
import org.plotback.lab.virtualstem.Board;

/** Optional JVM-only readout of the actual debug compiler output. */
class Inspect {
    public static void main(String[] args) throws Exception {
        try (var input = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = input.readLine()) != null) {
                var solution = Board.Companion.decode(line).solve();
                if (solution.getFault() != null) {
                    throw new AssertionError(solution.getFault());
                }
                System.out.print(solution.getCurrent());
                for (var meter : solution.getReadings()) {
                    System.out.print(" " + meter.getAmps());
                }
                System.out.println();
            }
        }
    }
}
