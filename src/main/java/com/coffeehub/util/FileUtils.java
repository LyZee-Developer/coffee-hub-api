package com.coffeehub.util;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * File name, size and extension helpers.
 *
 * <p>Nothing uploads files yet. When a feature does: never trust the client's file name (use
 * {@link #toSafeFileName}), check the size and extension on the server, and also check the real content type.
 *
 * <pre>{@code
 * FileUtils.getExtension("Menu.PDF");                        // "pdf"
 * FileUtils.hasAllowedExtension("logo.png", Set.of("png", "jpg"));   // true
 * FileUtils.isWithinSize(file.getSize(), FileUtils.megabytesToBytes(5));
 * FileUtils.formatSize(1_572_864);                           // "1.5 MB"
 * FileUtils.toSafeFileName("../../my menu (1).pdf");          // "my_menu__1_.pdf"
 * }</pre>
 */
public final class FileUtils {

    /** Bytes in one kilobyte. */
    public static final long KILOBYTE = 1024;

    /** Bytes in one megabyte. */
    public static final long MEGABYTE = 1024 * KILOBYTE;

    /** Longest safe file name we keep; longer names are cut. */
    public static final int MAX_FILE_NAME_LENGTH = 100;

    private static final String[] SIZE_UNITS = {"B", "KB", "MB", "GB", "TB"};
    private static final Pattern UNSAFE_CHARACTERS = Pattern.compile("[^A-Za-z0-9._-]");
    private static final String FALLBACK_FILE_NAME = "file";
    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");
    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("pdf", "application/pdf"),
            Map.entry("csv", "text/csv"),
            Map.entry("txt", "text/plain"),
            Map.entry("json", "application/json"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));

    private FileUtils() {
    }

    /**
     * The extension in lower case, without the dot: "Menu.PDF" gives "pdf". A name with no extension, or a hidden
     * file like ".env", gives "".
     */
    public static String getExtension(String fileName) {
        String name = lastPathPart(fileName);
        int lastDot = name.lastIndexOf('.');
        if (lastDot <= 0 || lastDot == name.length() - 1) {
            return "";
        }
        return name.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    /** {@code true} when the extension is in {@code allowedExtensions} (write them lower case, without dots). */
    public static boolean hasAllowedExtension(String fileName, Set<String> allowedExtensions) {
        return allowedExtensions.contains(getExtension(fileName));
    }

    /** {@code true} when {@code 0 <= sizeInBytes <= maxBytes}. */
    public static boolean isWithinSize(long sizeInBytes, long maxBytes) {
        return sizeInBytes >= 0 && sizeInBytes <= maxBytes;
    }

    /** Megabytes to bytes: {@code megabytesToBytes(5)} is 5,242,880. */
    public static long megabytesToBytes(long megabytes) {
        return megabytes * MEGABYTE;
    }

    /** A size people can read: 512 gives "512 B", 1,572,864 gives "1.5 MB". */
    public static String formatSize(long bytes) {
        if (bytes < KILOBYTE) {
            return bytes + " B";
        }
        double size = bytes;
        int unitIndex = 0;
        while (size >= KILOBYTE && unitIndex < SIZE_UNITS.length - 1) {
            size = size / KILOBYTE;
            unitIndex++;
        }
        return String.format(Locale.ROOT, "%.1f %s", size, SIZE_UNITS[unitIndex]);
    }

    /**
     * A file name that is safe to save on disk. Why: a client can send names like "../../config.txt" to write
     * outside the upload folder. This keeps only the last part of the path, replaces anything except letters,
     * digits, dot, dash and underscore with "_", removes leading dots and cuts the name to
     * {@link #MAX_FILE_NAME_LENGTH}. Blank names become "file".
     */
    public static String toSafeFileName(String originalName) {
        String name = UNSAFE_CHARACTERS.matcher(lastPathPart(originalName)).replaceAll("_");
        while (name.startsWith(".")) {
            name = name.substring(1);
        }
        if (name.isEmpty()) {
            return FALLBACK_FILE_NAME;
        }
        return name.length() > MAX_FILE_NAME_LENGTH ? name.substring(0, MAX_FILE_NAME_LENGTH) : name;
    }

    /**
     * Deletes the file if it is there.
     *
     * @return {@code true} when a file was deleted
     * @throws UncheckedIOException when the file exists but cannot be deleted
     */
    public static boolean deleteIfExists(Path path) {
        try {
            return Files.deleteIfExists(path);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not delete a file.", ex);
        }
    }

    /** The text after the last "/" or "\" (works for Windows and Linux paths). {@code null} gives "". */
    private static String lastPathPart(String fileName) {
        if (fileName == null) {
            return "";
        }
        int lastSeparator = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
        return fileName.substring(lastSeparator + 1).strip();
    }

    /** The name without folder and extension: "docs/Menu.pdf" gives "Menu". */
    public static String getBaseName(String fileName) {
        String name = lastPathPart(fileName);
        int lastDot = name.lastIndexOf('.');
        return lastDot <= 0 ? name : name.substring(0, lastDot);
    }

    /** The content type for the extension, e.g. "image/png"; unknown ones give "application/octet-stream". */
    public static String contentTypeOf(String fileName) {
        return CONTENT_TYPES.getOrDefault(getExtension(fileName), DEFAULT_CONTENT_TYPE);
    }

    /** {@code true} when the extension is png, jpg, jpeg, gif or webp (the name only; check the content too). */
    public static boolean isImage(String fileName) {
        return IMAGE_EXTENSIONS.contains(getExtension(fileName));
    }

    /** Kilobytes to bytes: {@code kilobytesToBytes(500)} is 512,000. */
    public static long kilobytesToBytes(long kilobytes) {
        return kilobytes * KILOBYTE;
    }

    /**
     * A safe name that will not clash with another upload: a random UUID, a dash and the safe original name,
     * e.g. "3f1c...-menu.pdf".
     */
    public static String uniqueFileName(String originalName) {
        return UUID.randomUUID() + "-" + toSafeFileName(originalName);
    }

    /**
     * The path for a file inside {@code baseDirectory}, using {@link #toSafeFileName}. The extra check that the
     * result is still inside the folder is defence in depth against path tricks like "../".
     *
     * @throws IllegalArgumentException when the result would be outside {@code baseDirectory}
     */
    public static Path resolveInside(Path baseDirectory, String fileName) {
        Path base = baseDirectory.toAbsolutePath().normalize();
        Path target = base.resolve(toSafeFileName(fileName)).normalize();
        if (!target.startsWith(base)) {
            throw new IllegalArgumentException("File name points outside the folder.");
        }
        return target;
    }

    /**
     * Creates the folder and any missing parent folders.
     *
     * @throws UncheckedIOException when the folder cannot be created
     */
    public static Path createDirectories(Path directory) {
        try {
            return Files.createDirectories(directory);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not create a folder.", ex);
        }
    }

    /**
     * Reads a whole text file as UTF-8 (only for small files).
     *
     * @throws UncheckedIOException when the file cannot be read
     */
    public static String readString(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read a file.", ex);
        }
    }

    /**
     * Writes text to a file as UTF-8, replacing what was there.
     *
     * @throws UncheckedIOException when the file cannot be written
     */
    public static void writeString(Path path, String content) {
        try {
            Files.writeString(path, content, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not write a file.", ex);
        }
    }

    /**
     * The file's size in bytes.
     *
     * @throws UncheckedIOException when the size cannot be read (for example the file does not exist)
     */
    public static long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read a file size.", ex);
        }
    }
}
