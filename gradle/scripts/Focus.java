import java.nio.file.Path;
import java.nio.file.Files;
import java.io.IOException;
import java.util.Arrays;
import java.util.stream.Collectors;

void main(String[] args) throws IOException {
    var file = Path.of("focus.txt");
    if (args.length == 0) {
        Files.deleteIfExists(file);
        IO.println("Focus cleared");
        return;
    }
    String text = Arrays.stream(args).distinct().collect(Collectors.joining("\n"));
    Files.writeString(file, text);
    IO.print("Focus: %s%n".formatted(text));
}