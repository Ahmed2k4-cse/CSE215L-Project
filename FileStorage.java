import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;


// Reads and writes text files in the application data folder.
public class FileStorage {

    private final String folder;

    // Uses this folder for all file operations.
    public FileStorage(String folder) {
        this.folder = folder;
    }

    // Reads a file one line at a time.
    public List<String> readLines(String fileName)
            throws DataFileException {

        ArrayList<String> lines = new ArrayList<>();

        File file = new File(folder, fileName);

        if (!file.exists()) {
            return lines;
        }

        try (BufferedReader reader =
                new BufferedReader(new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }

            return lines;

        } catch (IOException e) {
            throw new DataFileException("Unable to read file.");
        }
    }

    // Writes lines to a temporary file before replacing the saved file.
    public void writeLines(String fileName, List<String> lines)
            throws DataFileException {

        File directory = new File(folder);

        if (!directory.exists()) {
            directory.mkdirs();
        }

        File file = new File(directory, fileName);

        File tempFile = new File(directory, fileName + ".tmp");

        // Replace the old file with the new file
        try (FileWriter writer = new FileWriter(tempFile)) {

            for (String line : lines) {
                writer.write(line);
                writer.write(System.lineSeparator());
            }

        } catch (IOException e) {
            throw new DataFileException("Unable to save file.");
        }

        // Replace the old file with the new file
        try {

            Files.move(
                    tempFile.toPath(),
                    file.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );

        } catch (IOException e) {
            throw new DataFileException("Unable to replace old file.");
        }
    }

    // Checks whether the named file is present.
    public boolean exists(String fileName) {

        File file = new File(folder, fileName);

        return file.exists();
    }
}
