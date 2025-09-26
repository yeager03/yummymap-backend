package com.yeager.yummymap.image;

import com.yeager.yummymap.exception.BadRequestException;
import com.yeager.yummymap.exception.ImageStorageException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.Formatter;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

@RequiredArgsConstructor
public class LocalFsImageStorage implements ImageStorage {
    private final StorageProperties storageProperties;
    private final WebClient webClient;

    @Override
    public StoredImage downloadAndStore(String url) throws ImageStorageException {
        validateBasePath();

        Path temp = null;

        try {
            ClientResponse response = webClient.get()
                    .uri(URI.create(url))
                    .exchange()
                    .block();

            if (response == null) {
                throw new ImageStorageException("Не удалось получить ответ при загрузке: " + url);
            }

            if (!response.statusCode().is2xxSuccessful()) {
                throw new ImageStorageException("Ошибка HTTP " + response.statusCode().value() + " при загрузке: " + url);
            }

            String contentType = response.headers().asHttpHeaders().getFirst(HttpHeaders.CONTENT_TYPE);

            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            contentType = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);

            Set<String> allowedMimeSet = storageProperties.allowedMimeSet();
            String normalizedContentType = contentType.trim().toLowerCase(Locale.ROOT);

            if (!allowedMimeSet.contains(normalizedContentType)) {
                String allowed = String.join(", ", allowedMimeSet);

                throw new ImageStorageException("Неподдерживаемый MIME-тип: " + normalizedContentType + ". Разрешены: " + allowed);
            }

            Long contentLength = null;
            String cl = response.headers().asHttpHeaders().getFirst(HttpHeaders.CONTENT_LENGTH);

            if (cl != null) {
                try {
                    contentLength = Long.parseLong(cl);
                } catch (NumberFormatException ignored) {
                }
            }

            if (contentLength != null && contentLength.longValue() > storageProperties.getMaxSizeBytes()) {
                throw new ImageStorageException("Слишком большой размер файла: " + contentLength + " байт (допустимо не более " + storageProperties.getMaxSizeBytes() + " байт)");
            }

            temp = Files.createTempFile("img_", ".bin");
            final Path tmpFile = temp;

            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            final long[] total = new long[]{0L};

            Flux<DataBuffer> body = response.bodyToFlux(DataBuffer.class)
                    .doOnNext(db -> {
                        ByteBuffer bb = db.asByteBuffer().asReadOnlyBuffer();
                        int remaining = bb.remaining();

                        total[0] += remaining;

                        if (total[0] > storageProperties.getMaxSizeBytes()) {
                            throw new BadRequestException("Превышен максимальный размер изображения при потоковой загрузке: " + total[0] + " байт (лимит " + storageProperties.getMaxSizeBytes() + " байт)");
                        }

                        sha.update(bb);
                    });

            DataBufferUtils.write(body, tmpFile,
                            StandardOpenOption.TRUNCATE_EXISTING,
                            StandardOpenOption.WRITE)
                    .block();

            long size = Files.size(tmpFile);

            if (size <= 0L) {
                throw new ImageStorageException("Загружено пустое изображение: " + url);
            }

            String shaHex = toHex(sha.digest());
            String extension = extensionFor(contentType);
            String storageKey = buildStorageKey(shaHex, extension);
            Path finalPath = resolveStorageKey(storageKey);

            if (!Files.exists(finalPath)) {
                Files.createDirectories(finalPath.getParent());
                try {
                    Files.move(tmpFile, finalPath, StandardCopyOption.ATOMIC_MOVE);
                    temp = null;
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmpFile, finalPath, StandardCopyOption.REPLACE_EXISTING);
                    temp = null;
                }
            }

            int[] wh = probeDimensions(finalPath);
            int width = wh[0];
            int height = wh[1];

            return new StoredImage(storageKey, contentType, width, height, Files.size(finalPath), shaHex);
        } catch (ImageStorageException e) {
            throw e;
        } catch (Exception e) {
            throw new ImageStorageException("Не удалось загрузить/сохранить изображение: " + url, e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public StoredImage store(MultipartFile file) throws ImageStorageException {
        validateBasePath();

        Path temp = null;
        try {
            if (file == null || file.isEmpty()) {
                throw new ImageStorageException("Пустой файл изображения");
            }

            String contentType = file.getContentType();

            if (contentType == null || contentType.isBlank()) {
                contentType = "application/octet-stream";
            }

            contentType = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);

            Set<String> allowedMimeSet = storageProperties.allowedMimeSet();
            String normalizedContentType = contentType.trim().toLowerCase(Locale.ROOT);

            if (!allowedMimeSet.contains(normalizedContentType)) {
                String allowed = String.join(", ", allowedMimeSet);

                throw new ImageStorageException("Неподдерживаемый MIME-тип: " + normalizedContentType + ". Разрешены: " + allowed);
            }

            long knownSize = file.getSize();

            if (knownSize > 0 && knownSize > storageProperties.getMaxSizeBytes()) {
                throw new ImageStorageException("Слишком большой размер изображения: " + knownSize + " байт (лимит " + storageProperties.getMaxSizeBytes() + " байт)");
            }

            temp = Files.createTempFile("img_upload_", ".bin");
            final Path tmpFile = temp;

            MessageDigest sha = MessageDigest.getInstance("SHA-256");

            try (InputStream in = file.getInputStream();
                 OutputStream out = Files.newOutputStream(tmpFile, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
                byte[] buf = new byte[8192];
                long total = 0L;
                int r;
                while ((r = in.read(buf)) != -1) {
                    sha.update(buf, 0, r);
                    out.write(buf, 0, r);
                    total += r;

                    if (total > storageProperties.getMaxSizeBytes()) {
                        throw new ImageStorageException("Превышен максимальный размер изображения при потоковой загрузке: " + total + " байт (лимит " + storageProperties.getMaxSizeBytes() + " байт)");
                    }
                }
            }

            long size = Files.size(tmpFile);
            if (size <= 0L) {
                throw new ImageStorageException("Загружено пустое изображение");
            }

            String shaHex = toHex(sha.digest());
            String extension = extensionFor(contentType);
            String storageKey = buildStorageKey(shaHex, extension);
            Path finalPath = resolveStorageKey(storageKey);

            if (!Files.exists(finalPath)) {
                Files.createDirectories(finalPath.getParent());
                try {
                    Files.move(tmpFile, finalPath, StandardCopyOption.ATOMIC_MOVE);
                    temp = null;
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmpFile, finalPath, StandardCopyOption.REPLACE_EXISTING);
                    temp = null;
                }
            }

            int[] wh = probeDimensions(finalPath);
            int width = wh[0];
            int height = wh[1];

            return new StoredImage(storageKey, contentType, width, height, Files.size(finalPath), shaHex);
        } catch (ImageStorageException e) {
            throw e;
        } catch (Exception e) {
            throw new ImageStorageException("Не удалось сохранить загруженное изображение", e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
        }
    }

    @Override
    public void deleteByStorageKey(String storageKey) throws ImageStorageException {
        try {
            Path base = basePath();
            Path file = resolveStorageKey(storageKey).normalize().toAbsolutePath();

            if (!file.startsWith(base)) {
                throw new ImageStorageException("Неверный storageKey: путь выходит за пределы базового каталога хранилища");
            }

            Files.deleteIfExists(file);

            Path dir = file.getParent();
            while (dir != null && !samePath(dir, base)) {
                if (Files.isSymbolicLink(dir)) {
                    break;
                }

                try {
                    if (isEmptyDir(dir)) {
                        Files.delete(dir);
                        dir = dir.getParent();
                    } else {
                        break;
                    }
                } catch (DirectoryNotEmptyException e) {
                    break;
                } catch (IOException e) {
                    // log.warn("Не удалось удалить директорию {}: {}", dir, e.toString());
                    break;
                }
            }
        } catch (ImageStorageException e) {
            throw e;
        } catch (IOException e) {
            throw new ImageStorageException("Не удалось удалить изображение: " + storageKey, e);
        }
    }

    private Path basePath() {
        return Paths.get(storageProperties.getBasePath())
                .normalize()
                .toAbsolutePath();
    }

    private boolean isEmptyDir(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return false;
        }

        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
            return !ds.iterator().hasNext();
        }
    }

    private boolean samePath(Path a, Path b) {
        return a.normalize().toAbsolutePath().equals(b.normalize().toAbsolutePath());
    }

    private void validateBasePath() throws ImageStorageException {
        if (storageProperties.getBasePath() == null || storageProperties.getBasePath().isEmpty()) {
            throw new ImageStorageException("Параметр storage.images.base-path не задан");
        }

        Path base = Paths.get(storageProperties.getBasePath());

        if (!Files.exists(base)) {
            throw new ImageStorageException("Базовый путь не существует: " + base);
        }

        if (!Files.isDirectory(base)) {
            throw new ImageStorageException("Базовый путь не является директорией: " + base);
        }

        if (!Files.isWritable(base)) {
            throw new ImageStorageException("Базовый путь недоступен для записи: " + base);
        }
    }

    private String toHex(byte[] bytes) {
        Formatter formatter = new Formatter();

        for (byte b : bytes) {
            formatter.format("%02x", b);
        }

        String string = formatter.toString();

        formatter.close();

        return string;
    }

    private String extensionFor(String mime) {
        if ("image/jpg".equals(mime)) {
            return ".jpg";
        }

        if ("image/jpeg".equals(mime)) {
            return ".jpg";
        }

        if ("image/png".equals(mime)) {
            return ".png";
        }

        if ("image/webp".equals(mime)) {
            return ".webp";
        }

        MimeType mimeType = MimeTypeUtils.parseMimeType(mime);
        String subtype = mimeType.getSubtype();

        if (subtype != null) {
            return "." + subtype.replace("+xml", "").replace("+json", "");
        }

        return ".bin";
    }

    private String buildStorageKey(String shaHex, String extension) {
        String a = shaHex.substring(0, 2);
        String b = shaHex.substring(2, 4);

        return a + "/" + b + "/" + shaHex + extension;
    }

    private Path resolveStorageKey(String storageKey) {
        return Paths.get(storageProperties.getBasePath()).resolve(storageKey).normalize();
    }

    private int[] probeDimensions(Path file) throws IOException {
        try (InputStream is = Files.newInputStream(file);
             ImageInputStream iis = ImageIO.createImageInputStream(is)) {

            if (iis != null) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
                if (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    try {
                        reader.setInput(iis, true, true);
                        return new int[]{reader.getWidth(0), reader.getHeight(0)};
                    } finally {
                        reader.dispose();
                    }
                }
            }
        }

        BufferedImage img = ImageIO.read(file.toFile());

        if (img != null) {
            return new int[]{img.getWidth(), img.getHeight()};
        }

        return new int[]{0, 0};
    }

}
