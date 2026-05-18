import java.nio.file.*;
import java.util.List;

public class LogParser {
    public static void main(String[] args) throws Exception {
        Path path = Paths.get("data/sheba_core_local.trace.db");
        if (!Files.exists(path)) {
            System.out.println("Trace file not found.");
            return;
        }
        List<String> lines = Files.readAllLines(path);
        int start = Math.max(0, lines.size() - 200);
        System.out.println("--- Last 200 lines of trace.db ---");
        for (int i = start; i < lines.size(); i++) {
            System.out.println(lines.get(i));
        }
    }
}
