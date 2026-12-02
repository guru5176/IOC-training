package com.assignment.assignmentportal.service;

import com.assignment.assignmentportal.exception.InvalidSubmissionFileException;
import com.assignment.assignmentportal.exception.SubmissionFileStorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

@Service
public class SubmissionFileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf", ".doc", ".docx");
    private static final byte[] DOC_SIGNATURE = {
            (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1
    };

    private final Path uploadRoot;

    public SubmissionFileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDirectory) {
        this.uploadRoot = Paths.get(uploadDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new InvalidSubmissionFileException("A non-empty file is required");
        }
        if (upload.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new InvalidSubmissionFileException("File must not exceed 10 MB");
        }

        String extension = getAllowedExtension(upload.getOriginalFilename());
        String generatedName = UUID.randomUUID() + extension;
        Path temporaryPath = resolveInsideUploadRoot(generatedName + ".upload");
        Path destinationPath = resolveInsideUploadRoot(generatedName);

        try {
            Files.createDirectories(uploadRoot);
            try (InputStream input = upload.getInputStream()) {
                Files.copy(input, temporaryPath);
            }
            validateFileContents(temporaryPath, extension);

            try {
                Files.move(temporaryPath, destinationPath, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryPath, destinationPath);
            }
            return generatedName;
        } catch (InvalidSubmissionFileException exception) {
            deleteTemporaryFile(temporaryPath, exception);
            throw exception;
        } catch (IOException exception) {
            deleteTemporaryFile(temporaryPath, exception);
            throw new SubmissionFileStorageException("Could not store the uploaded file", exception);
        }
    }

    public void delete(String storedPath) {
        if (storedPath == null || storedPath.isBlank()
                || storedPath.contains("/") || storedPath.contains("\\")
                || Paths.get(storedPath).isAbsolute()) {
            throw new SubmissionFileStorageException("Stored file path is invalid");
        }

        Path file = resolveInsideUploadRoot(storedPath);
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            throw new SubmissionFileStorageException("Could not delete the stored submission file", exception);
        }
    }

    private String getAllowedExtension(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new InvalidSubmissionFileException("A file name is required");
        }

        int lastSeparator = Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\'));
        String basename = originalFilename.substring(lastSeparator + 1);
        int extensionIndex = basename.lastIndexOf('.');
        if (extensionIndex <= 0) {
            throw new InvalidSubmissionFileException("Only PDF, DOC, and DOCX files are allowed");
        }

        String extension = basename.substring(extensionIndex).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidSubmissionFileException("Only PDF, DOC, and DOCX files are allowed");
        }
        return extension;
    }

    private void validateFileContents(Path file, String extension) throws IOException {
        byte[] signature;
        try (InputStream input = Files.newInputStream(file)) {
            signature = input.readNBytes(8);
        }

        boolean valid = switch (extension) {
            case ".pdf" -> signature.length >= 5
                    && Arrays.equals(Arrays.copyOf(signature, 5), new byte[]{'%', 'P', 'D', 'F', '-'});
            case ".doc" -> Arrays.equals(signature, DOC_SIGNATURE);
            case ".docx" -> isWordDocumentArchive(file, signature);
            default -> false;
        };

        if (!valid) {
            throw new InvalidSubmissionFileException("File contents do not match the selected document type");
        }
    }

    private boolean isWordDocumentArchive(Path file, byte[] signature) throws IOException {
        if (signature.length < 4 || signature[0] != 'P' || signature[1] != 'K') {
            return false;
        }

        try (ZipFile archive = new ZipFile(file.toFile())) {
            return archive.getEntry("[Content_Types].xml") != null
                    && archive.getEntry("word/document.xml") != null;
        } catch (ZipException exception) {
            return false;
        }
    }

    private Path resolveInsideUploadRoot(String filename) {
        Path resolved = uploadRoot.resolve(filename).normalize();
        if (!resolved.startsWith(uploadRoot) || resolved.equals(uploadRoot)) {
            throw new SubmissionFileStorageException("Resolved file path is outside the upload directory");
        }
        return resolved;
    }

    private void deleteTemporaryFile(Path temporaryPath, Exception originalException) {
        try {
            Files.deleteIfExists(temporaryPath);
        } catch (IOException cleanupException) {
            originalException.addSuppressed(cleanupException);
        }
    }
}
