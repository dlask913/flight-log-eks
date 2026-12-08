package com.limnj.media.storage;

import com.limnj.media.photo.exception.InvalidUploadException;
import com.limnj.media.exception.StorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {
    @TempDir Path root;

    @Test
    void usesConfiguredRootAndDetectsTypeInsteadOfTrustingFilenameOrHeader() throws Exception {
        byte[] bytes = image("png");
        Path configuredRoot = root.resolve("mounted-media");
        var storage = new FileStorageService(configuredRoot.toString());
        var result = storage.uploadFile(new MockMultipartFile(
                "imageFiles", "../../photo.exe", "text/plain", bytes));

        assertEquals("photo.exe", result.originalName());
        assertTrue(result.originalPath().matches("originals/[a-f0-9-]+\\.png"));
        assertFalse(Path.of(result.originalPath()).isAbsolute());
        assertArrayEquals(bytes, Files.readAllBytes(configuredRoot.resolve(result.originalPath())));
        assertEquals("image/png", result.contentType());
        assertEquals(bytes.length, result.fileSize());
        String name = Path.of(result.originalPath()).getFileName().toString();
        assertEquals("thumbnails/" + name, result.thumbnailPath());
        assertTrue(Files.isRegularFile(configuredRoot.resolve(result.thumbnailPath())));
        assertEquals(configuredRoot.resolve(result.thumbnailPath()), storage.findFile(result.thumbnailPath()));
        assertNull(storage.findFile("thumbnails/missing.png"));
    }

    @Test
    void storesJpegWithUniqueNamesAndDeletesUsingRelativePath() throws Exception {
        var storage = new FileStorageService(root.toString());
        var file = new MockMultipartFile("imageFiles", "same.jpg", "image/jpeg", image("jpeg"));
        var first = storage.uploadFile(file);
        var second = storage.uploadFile(file);
        assertEquals("image/jpeg", first.contentType());
        assertTrue(first.originalPath().endsWith(".jpg"));
        assertNotEquals(first.originalPath(), second.originalPath());
        storage.deleteFile(first.originalPath());
        assertFalse(Files.exists(root.resolve(first.originalPath())));
        assertTrue(Files.exists(root.resolve(second.originalPath())));
        assertThrows(InvalidUploadException.class, () -> storage.deleteFile("../outside.jpg"));
    }

    @Test
    void rejectsNonImageWithoutWritingFiles() throws Exception {
        var storage = new FileStorageService(root.toString());
        assertThrows(InvalidUploadException.class, () -> storage.uploadFile(
                new MockMultipartFile("imageFiles", "fake.png", "image/png", new byte[]{1, 2, 3})));
        try (var files = Files.list(root)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void rejectsEmptyAndOversizedFiles() {
        var storage = new FileStorageService(root.toString());
        assertThrows(InvalidUploadException.class,
                () -> storage.uploadFile(new MockMultipartFile("imageFiles", new byte[0])));
        assertThrows(InvalidUploadException.class,
                () -> storage.uploadFile(new MockMultipartFile("imageFiles", new byte[10 * 1024 * 1024 + 1])));
    }

    @Test
    void closesValidationStreamBeforeTransferringFile() throws Exception {
        var file = new MockMultipartFile("imageFiles", "photo.png", "image/png", image("png")) {
            private boolean validationStreamClosed;

            @Override
            public InputStream getInputStream() throws IOException {
                return new FilterInputStream(super.getInputStream()) {
                    @Override
                    public void close() throws IOException {
                        super.close();
                        validationStreamClosed = true;
                    }
                };
            }

            @Override
            public void transferTo(File destination) throws IOException {
                assertTrue(validationStreamClosed);
                super.transferTo(destination);
            }
        };
        var stored = new FileStorageService(root.toString()).uploadFile(file);
        assertEquals(file.getSize(), Files.size(root.resolve(stored.originalPath())));
    }

    @Test
    void removesPartiallyWrittenFileWhenTransferFails() throws Exception {
        var file = new MockMultipartFile("imageFiles", "photo.png", "image/png", image("png")) {
            @Override
            public void transferTo(File destination) throws IOException {
                Files.write(destination.toPath(), new byte[]{1});
                throw new IllegalStateException("transfer failed");
            }
        };
        assertThrows(StorageException.class, () -> new FileStorageService(root.toString()).uploadFile(file));
        try (var paths = Files.walk(root)) {
            assertEquals(0, paths.filter(Files::isRegularFile).count());
        }
    }

    private byte[] image(String format) throws Exception {
        var output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB), format, output);
        return output.toByteArray();
    }
}
