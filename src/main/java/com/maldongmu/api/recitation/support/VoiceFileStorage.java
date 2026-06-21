package com.maldongmu.api.recitation.support;

import com.maldongmu.api.global.config.VoiceUploadProperties;
import com.maldongmu.api.global.exception.BusinessException;
import com.maldongmu.api.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Stores voice check-in files on the local filesystem and returns a {@code voiceFileUrl}
 * for MVP playback via {@link UploadResourceConfig} static serving.
 * <p>The returned URL is publicly reachable if known. E-15 feed API will gate URL exposure
 * to active room members; a secure streaming API is deferred to a later iteration.
 */
@Component
@RequiredArgsConstructor
public class VoiceFileStorage {

    private static final DateTimeFormatter DATE_DIR_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("webm", "mp3", "m4a", "wav");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "audio/webm",
            "audio/mpeg",
            "audio/mp4",
            "audio/x-m4a",
            "audio/wav",
            "audio/wave"
    );

    private final VoiceUploadProperties voiceUploadProperties;

    public String store(Long roomId, Long memberId, LocalDate checkInDate, MultipartFile voiceFile) {
        validateVoiceFile(voiceFile);

        String extension = resolveExtension(voiceFile);
        String dateDirectory = checkInDate.format(DATE_DIR_FORMAT);
        String storedFileName = UUID.randomUUID() + "." + extension;

        Path targetDirectory = Paths.get(
                voiceUploadProperties.getVoiceDir(),
                String.valueOf(roomId),
                String.valueOf(memberId),
                dateDirectory
        );

        try {
            Files.createDirectories(targetDirectory);
            Path targetFile = targetDirectory.resolve(storedFileName);
            voiceFile.transferTo(targetFile);
        } catch (IOException exception) {
            throw new BusinessException(ErrorCode.CHECK_IN_FILE_SAVE_FAILED);
        }

        return normalizeUrlPrefix(voiceUploadProperties.getVoiceUrlPrefix())
                + "/"
                + roomId
                + "/"
                + memberId
                + "/"
                + dateDirectory
                + "/"
                + storedFileName;
    }

    private void validateVoiceFile(MultipartFile voiceFile) {
        if (voiceFile == null || voiceFile.isEmpty()) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        if (voiceFile.getSize() > voiceUploadProperties.getMaxVoiceFileSize().toBytes()) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        String extension = resolveExtension(voiceFile);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }

        String contentType = voiceFile.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
    }

    private String resolveExtension(MultipartFile voiceFile) {
        String fromFilename = extractExtensionFromFilename(voiceFile.getOriginalFilename());
        if (fromFilename != null) {
            return fromFilename;
        }
        return extensionFromContentType(voiceFile.getContentType());
    }

    private String extractExtensionFromFilename(String originalFilename) {
        if (!StringUtils.hasText(originalFilename) || !originalFilename.contains(".")) {
            return null;
        }
        return originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    private String extensionFromContentType(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        }
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "audio/webm" -> "webm";
            case "audio/mpeg" -> "mp3";
            case "audio/mp4", "audio/x-m4a" -> "m4a";
            case "audio/wav", "audio/wave" -> "wav";
            default -> throw new BusinessException(ErrorCode.CHECK_IN_INVALID_REQUEST);
        };
    }

    private String normalizeUrlPrefix(String urlPrefix) {
        if (urlPrefix.endsWith("/")) {
            return urlPrefix.substring(0, urlPrefix.length() - 1);
        }
        return urlPrefix;
    }
}
