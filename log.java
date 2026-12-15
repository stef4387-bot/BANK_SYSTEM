package BANK_SYSTEM;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class log {

    public enum Level {
        DEBUG,
        INFO,
        WARN,
        ERROR
    }

    public enum Event {
        ACCOUNT_CREATED,
        ACCOUNT_OPENED,
        DEPOSIT,
        WITHDRAWAL,
        INTEREST,
        BALANCE_INQUIRY,
        SYSTEM_EVENT,
        SYSTEM_ERROR
    }

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final String PREFIX = "bank-";
    private static final String SUFFIX = ".log";
    private static final String NONE = "-";
    private static final Object LOCK = new Object();

    private static volatile Path directory = Paths.get("logs");
    private static volatile Level minimum = Level.INFO;

    private log() {
    }

    public static void configure(Path logDirectory, Level minimumLevel) {
        directory = Objects.requireNonNull(logDirectory, "logDirectory");
        minimum = Objects.requireNonNull(minimumLevel, "minimumLevel");
    }

    public static void transaction(Event event, String owner, String type, long amount, long balance) {
        entry(Level.INFO, event, owner, type, String.valueOf(amount), String.valueOf(balance), "OK");
    }

    public static void rejected(Event event, String owner, String type, long amount, String reason) {
        entry(Level.WARN, event, owner, type, String.valueOf(amount), NONE, "REJECTED: " + reason);
    }

    public static void rejected(Event event, String owner, String type, String reason) {
        entry(Level.WARN, event, owner, type, NONE, NONE, "REJECTED: " + reason);
    }

    public static void accountCreated(String owner) {
        entry(Level.INFO, Event.ACCOUNT_CREATED, owner, NONE, NONE, NONE, "OK");
    }

    public static void accountOpened(String owner, String type) {
        entry(Level.INFO, Event.ACCOUNT_OPENED, owner, type, "0", "0", "OK");
    }

    public static void event(String message) {
        entry(Level.INFO, Event.SYSTEM_EVENT, null, null, NONE, NONE, message);
    }

    public static void error(String context, Throwable throwable) {
        error(context, null, null, throwable);
    }

    public static void error(String context, String owner, String type, Throwable throwable) {
        String detail = throwable == null
                ? "no exception"
                : throwable.getClass().getName() + ": " + throwable.getMessage();
        entry(Level.ERROR, Event.SYSTEM_ERROR, owner, type, NONE, NONE, context + " -> " + detail);
    }

    public static List<String> read(LocalDate date) {
        Path file = fileFor(date);
        synchronized (LOCK) {
            try {
                if (!Files.exists(file)) {
                    return new ArrayList<>();
                }
                return Files.readAllLines(file, StandardCharsets.UTF_8);
            } catch (IOException e) {
                internalFailure(e);
                return new ArrayList<>();
            }
        }
    }

    public static List<String> search(LocalDate date, String keyword) {
        String needle = keyword.toLowerCase();
        return read(date).stream()
                .filter(line -> line.toLowerCase().contains(needle))
                .collect(Collectors.toList());
    }

    public static List<String> filterByLevel(LocalDate date, Level level) {
        String marker = " | " + String.format("%-5s", level) + " | ";
        return read(date).stream()
                .filter(line -> line.contains(marker))
                .collect(Collectors.toList());
    }

    public static List<String> history(String owner, String type, int days) {
        String ownerMarker = " | owner=" + clean(owner) + " | ";
        String typeMarker = type == null ? null : " | account=" + clean(type) + " | ";
        List<String> result = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = days - 1; i >= 0; i--) {
            for (String line : read(today.minusDays(i))) {
                if (line.contains(ownerMarker) && (typeMarker == null || line.contains(typeMarker))) {
                    result.add(line);
                }
            }
        }
        return result;
    }

    public static int purgeOlderThan(int days) {
        LocalDate cutoff = LocalDate.now().minusDays(days);
        int deleted = 0;
        synchronized (LOCK) {
            Path dir = directory;
            if (!Files.isDirectory(dir)) {
                return 0;
            }
            try {
                List<Path> files;
                try (Stream<Path> stream = Files.list(dir)) {
                    files = stream.collect(Collectors.toList());
                }
                for (Path file : files) {
                    LocalDate fileDate = parseDate(file.getFileName().toString());
                    if (fileDate != null && fileDate.isBefore(cutoff)) {
                        Files.deleteIfExists(file);
                        deleted++;
                    }
                }
            } catch (IOException e) {
                internalFailure(e);
            }
        }
        return deleted;
    }

    private static void entry(Level level, Event event, String owner, String type,
                              String amount, String balance, String note) {
        if (level.ordinal() < minimum.ordinal()) {
            return;
        }
        String line = String.format(
                "%s | %-5s | %-15s | %s | owner=%s | account=%s | amount=%s | balance=%s | %s",
                LocalDateTime.now().format(TIME_FORMAT),
                level,
                event,
                clean(Thread.currentThread().getName()),
                owner == null ? NONE : clean(owner),
                type == null ? NONE : clean(type),
                amount,
                balance,
                clean(note)
        );
        write(line);
    }

    private static void write(String line) {
        synchronized (LOCK) {
            try {
                Files.createDirectories(directory);
                try (BufferedWriter writer = Files.newBufferedWriter(
                        fileFor(LocalDate.now()),
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND)) {
                    writer.write(line);
                    writer.newLine();
                }
            } catch (IOException e) {
                internalFailure(e);
            }
        }
    }

    private static Path fileFor(LocalDate date) {
        return directory.resolve(PREFIX + date.format(DATE_FORMAT) + SUFFIX);
    }

    private static LocalDate parseDate(String fileName) {
        if (!fileName.startsWith(PREFIX) || !fileName.endsWith(SUFFIX)) {
            return null;
        }
        String datePart = fileName.substring(PREFIX.length(), fileName.length() - SUFFIX.length());
        try {
            return LocalDate.parse(datePart, DATE_FORMAT);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\r", " ").replace("\n", " ").replace("|", "/");
    }

    private static void internalFailure(IOException e) {
        System.err.println("log internal failure: " + e.getMessage());
    }
}