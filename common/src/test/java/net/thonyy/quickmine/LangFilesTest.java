package net.thonyy.quickmine;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LangFilesTest {

    // Minecraft reads "%" followed by a letter or "%" as a format specifier.
    private static final Pattern SPECIFIER = Pattern.compile("%[A-Za-z%]");

    @Test
    void everyLanguageHasTheSameKeysAndPlaceholdersAsEnglish() throws Exception {
        Path dir = langDir();
        JsonObject english = read(dir.resolve("en_us.json"));
        List<Path> files;
        try (Stream<Path> stream = Files.list(dir)) {
            files = stream.filter(path -> path.toString().endsWith(".json")).toList();
        }
        assertTrue(files.size() > 2, "expected translations besides en_us and pt_br");

        for (Path file : files) {
            JsonObject lang = read(file);
            String name = file.getFileName().toString();
            assertEquals(english.keySet(), lang.keySet(), name + " keys");
            for (String key : english.keySet()) {
                assertEquals(specifiers(english.get(key).getAsString()), specifiers(lang.get(key).getAsString()),
                        name + " placeholders in " + key);
            }
        }
    }

    private static List<String> specifiers(String text) {
        Matcher matcher = SPECIFIER.matcher(text);
        return matcher.results().map(result -> result.group()).sorted().toList();
    }

    private static Path langDir() throws URISyntaxException {
        return Path.of(LangFilesTest.class.getResource("/assets/quickmine/lang/en_us.json").toURI()).getParent();
    }

    private static JsonObject read(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
