package com.limnj.media.storage;

import com.limnj.media.exception.StorageException;
import com.limnj.media.photo.dto.StoredPhotoDto;
import com.limnj.media.photo.exception.InvalidUploadException;
import net.coobird.thumbnailator.Thumbnails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final int MAX_FILE_BYTES = 10 * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 25_000_000;
    private static final int THUMBNAIL_SIZE = 400; // 긴 변 기준, 비율 유지
    private final Path rootPath;

    public FileStorageService(@Value("${media.storage.root-path}") String rootPath) {
        this.rootPath = Path.of(rootPath).toAbsolutePath().normalize();
    }

    public StoredPhotoDto uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidUploadException("빈 파일은 업로드할 수 없습니다.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new InvalidUploadException("사진 한 장은 10MB 이하여야 합니다.");
        }

        Path createdFile = null;
        try {
            String format = validateImage(file);
            String extension = format.equals("jpeg") ? "jpg" : "png";
            String name = UUID.randomUUID().toString();
            String relativePath = "originals/" + name + "." + extension;
            Path target = resolve(relativePath);
            Files.createDirectories(target.getParent());
            createdFile = Files.createFile(target); // 같은 경로에 파일이 이미 있으면 생성 단계에서 실패
            file.transferTo(target.toFile());
            String thumbnailPath = createThumbnail(target, name, extension);

            return new StoredPhotoDto(originalName(file.getOriginalFilename()), relativePath,
                    thumbnailPath, "image/" + format, Files.size(target));
        } catch (IOException | IllegalStateException e) {
            StorageException failure = new StorageException("파일 업로드에 실패했습니다.", e);
            if (createdFile != null) { // 업로드 실패 시, 빈 파일이나 일부만 저장된 파일을 지우는 상황
                try {
                    Files.deleteIfExists(createdFile);
                } catch (IOException cleanupFailure) {
                    failure.addSuppressed(cleanupFailure);
                }
            }
            throw failure;
        }
    }

    // 저장된 파일의 절대 경로를 반환, 없으면 null 반환
    public Path findFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        Path path = resolve(relativePath);
        return Files.isRegularFile(path) ? path : null;
    }

    // 원본을 저장한 뒤 호출합니다. 실패해도 업로드는 성공시키고 썸네일 없이 원본만 사용합니다.
    // 원본과 같은 형식으로 만들어 투명 PNG를 JPEG로 바꿀 때의 색 문제를 피합니다.
    private String createThumbnail(Path original, String name, String extension) {
        String relativePath = "thumbnails/" + name + "." + extension;
        Path target = resolve(relativePath);
        try {
            Files.createDirectories(target.getParent());
            Thumbnails.of(original.toFile())
                    .size(THUMBNAIL_SIZE, THUMBNAIL_SIZE)
                    .useExifOrientation(true) // 휴대폰 사진의 회전 정보 반영
                    .outputFormat(extension)
                    .toFile(target.toFile());
            return relativePath;
        } catch (IOException | RuntimeException e) {
            log.warn("썸네일 생성에 실패해 원본만 저장합니다: {}", original.getFileName(), e);
            try {
                Files.deleteIfExists(target);
            } catch (IOException cleanupFailure) {
                log.warn("실패한 썸네일 파일을 지우지 못했습니다: {}", target.getFileName(), cleanupFailure);
            }
            return null;
        }
    }

    public void deleteFile(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            throw new StorageException("파일 삭제에 실패했습니다.", e);
        }
    }

    // 경로를 조작해서 지정된 폴더 밖에 접근하는 것을 막는 용도
    private Path resolve(String relativePath) {
        Path path = rootPath.resolve(relativePath).normalize();
        if (!path.startsWith(rootPath) || path.equals(rootPath)) {
            throw new InvalidUploadException("저장 디렉터리 밖의 경로는 사용할 수 없습니다.");
        }
        return path;
    }

    // (Optional) 업로드한 파일이 실제로 읽을 수 있는 JPEG,PNG 이미지인지 확인
    private String validateImage(MultipartFile file) {
        try (InputStream source = file.getInputStream();
            var input = new MemoryCacheImageInputStream(source)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InvalidUploadException("JPEG 또는 PNG 이미지만 업로드할 수 있습니다.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                if (!format.equals("jpeg") && !format.equals("png")) {
                    throw new InvalidUploadException("JPEG 또는 PNG 이미지만 업로드할 수 있습니다.");
                }
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width <= 0 || height <= 0 || (long) width * height > MAX_IMAGE_PIXELS) {
                    throw new InvalidUploadException("이미지는 2,500만 픽셀 이하여야 합니다.");
                }
                if (reader.read(0) == null) {
                    throw new InvalidUploadException("이미지를 읽을 수 없습니다.");
                }
                return format;
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            throw new InvalidUploadException("손상되었거나 읽을 수 없는 이미지입니다.");
        }
    }

    private String originalName(String filename) {
        if (filename == null || filename.isBlank()) {
            return "image";
        }
        String name = filename.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "");
        return name.isBlank() ? "image" : name.substring(0, Math.min(name.length(), 255));
    }
}
