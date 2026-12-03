package by.bsu.bioinfo.file.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class FastaIndexer {

    public record Entry(String id, String description, long length) {
    }

    private FastaIndexer() {
    }

    public static List<Entry> index(Path file) throws IOException {
        List<Entry> entries = new ArrayList<>();
        String header = null;
        long length = 0;
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith(">")) {
                    if (header != null) {
                        entries.add(entry(header, length));
                    }
                    header = line.substring(1).trim();
                    length = 0;
                } else {
                    length += line.strip().length();
                }
            }
        }
        if (header != null) {
            entries.add(entry(header, length));
        }
        return entries;
    }

    private static Entry entry(String header, long length) {
        int space = header.indexOf(' ');
        String id = space < 0 ? header : header.substring(0, space);
        String description = space < 0 ? "" : header.substring(space + 1);
        return new Entry(id, description.length() > 500 ? description.substring(0, 500) : description, length);
    }
}
