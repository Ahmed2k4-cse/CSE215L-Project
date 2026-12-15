import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

// STAND-IN for Person 2's class. Delete this file when their real FileStorage arrives.
public class FileStorage {
    private final String folder;

    public FileStorage(String folder) {
        this.folder = folder;
    }

    public List<String> readLines(String fileName) throws DataFileException {
        Path path = Paths.get(folder, fileName);
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        try {
            return new ArrayList<>(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new DataFileException("Could not read " + fileName + ": " + e.getMessage());
        }
    }

    public void writeLines(String fileName, List<String> lines) throws DataFileException {
        try {
            Files.createDirectories(Paths.get(folder));
            Path target = Paths.get(folder, fileName);
            Path temp = Paths.get(folder, fileName + ".tmp");
            Files.write(temp, lines, StandardCharsets.UTF_8);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new DataFileException("Could not write " + fileName + ": " + e.getMessage());
        }
    }

    public boolean exists(String fileName) {
        return Files.exists(Paths.get(folder, fileName));
    }
}