package com.shebaledger.core.service;

import com.shebaledger.core.dto.response.ProfileImageResponse;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.MemberProfileImage;
import com.shebaledger.core.repository.MemberProfileImageRepository;
import com.shebaledger.core.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileImageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/png", "image/jpeg", "image/jpg");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg");

    private final MemberRepository memberRepository;
    private final MemberProfileImageRepository memberProfileImageRepository;

    @Value("${profile-image.storage.local-path:${PROFILE_IMAGE_LOCAL_PATH:/var/lib/sheba-ledger/profile-images}}")
    private String storagePath;

    @Transactional
    public ProfileImageResponse uploadProfileImage(String identityUserId, MultipartFile file) {
        UUID ownerId = resolveOwnerId(identityUserId);
        validateFile(file);

        Path storageDir = resolveStorageDirectory();
        String fileName = buildFileName(ownerId, file.getContentType(), file.getOriginalFilename());
        Path finalPath = storageDir.resolve(fileName).normalize();
        Path tempPath = null;

        try {
            tempPath = Files.createTempFile(storageDir, ownerId.toString() + "-", ".uploading");
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, tempPath, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(tempPath, finalPath, StandardCopyOption.REPLACE_EXISTING);
            cleanupPreviousFiles(storageDir, ownerId, fileName);

            MemberProfileImage metadata = memberProfileImageRepository.findByMemberId(ownerId)
                    .orElseGet(MemberProfileImage::new);
            metadata.setMemberId(ownerId);
            metadata.setFileName(fileName);
            metadata.setContentType(file.getContentType());
            metadata.setOriginalFilename(safeOriginalFilename(file.getOriginalFilename(), fileName));
            MemberProfileImage saved = memberProfileImageRepository.save(metadata);

            return new ProfileImageResponse(
                    ownerId,
                    saved.getFileName(),
                    saved.getContentType(),
                    saved.getOriginalFilename(),
                    saved.getUploadedAt()
            );
        } catch (IOException ex) {
            deleteQuietly(tempPath);
            deleteQuietly(finalPath);
            throw new IllegalStateException("Could not store profile image", ex);
        }
    }

    @Transactional
    public void deleteProfileImage(String identityUserId) {
        UUID ownerId = resolveOwnerId(identityUserId);
        MemberProfileImage profileImage = memberProfileImageRepository.findByMemberId(ownerId)
                .orElseThrow(() -> new NoSuchElementException("Profile image not found for member: " + ownerId));

        Path storageDir = resolveStorageDirectory();
        cleanupPreviousFiles(storageDir, ownerId, profileImage.getFileName());
        deleteQuietly(storageDir.resolve(profileImage.getFileName()));
        memberProfileImageRepository.delete(profileImage);
    }

    @Transactional(readOnly = true)
    public ProfileImageResponse getProfileImage(String identityUserId) {
        UUID ownerId = resolveOwnerId(identityUserId);
        MemberProfileImage profileImage = memberProfileImageRepository.findByMemberId(ownerId)
                .orElseThrow(() -> new NoSuchElementException("Profile image not found for member: " + ownerId));

        return new ProfileImageResponse(
                ownerId,
                profileImage.getFileName(),
                profileImage.getContentType(),
                profileImage.getOriginalFilename(),
                profileImage.getUploadedAt()
        );
    }

    /**
     * Profile images are keyed by the member id when the authenticated user has
     * a Member record. Admin users (e.g. SUPER_ADMIN) have no Member row, so a
     * stable UUID derived from their identity user id is used instead.
     */
    private UUID resolveOwnerId(String identityUserId) {
        if (identityUserId == null || identityUserId.isBlank()) {
            throw new IllegalArgumentException("Authenticated identity user id is required");
        }
        return memberRepository.findByIdentityUserId(identityUserId)
                .map(Member::getId)
                .orElseGet(() -> {
                    try {
                        return UUID.fromString(identityUserId);
                    } catch (IllegalArgumentException ex) {
                        return UUID.nameUUIDFromBytes(identityUserId.getBytes(StandardCharsets.UTF_8));
                    }
                });
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Profile image file is required");
        }
        String normalizedContentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_CONTENT_TYPES.contains(normalizedContentType)) {
            throw new IllegalArgumentException("Profile image must be PNG or JPEG");
        }

        String extension = extractExtension(file.getOriginalFilename());
        if (extension != null && !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Profile image must be PNG or JPEG");
        }
    }

    private Path resolveStorageDirectory() {
        try {
            Path dir = Path.of(storagePath).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            return dir;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize profile image storage directory", ex);
        }
    }

    private String buildFileName(UUID memberId, String contentType, String originalFilename) {
        String extension = resolveExtension(contentType, originalFilename);
        return memberId + extension;
    }

    private String resolveExtension(String contentType, String originalFilename) {
        String normalizedContentType = normalizeContentType(contentType);
        if ("image/png".equals(normalizedContentType)) {
            return ".png";
        }
        if ("image/jpeg".equals(normalizedContentType) || "image/jpg".equals(normalizedContentType)) {
            return ".jpg";
        }

        String extension = extractExtension(originalFilename);
        if ("png".equals(extension)) {
            return ".png";
        }
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            return ".jpg";
        }

        throw new IllegalArgumentException("Unsupported profile image file type");
    }

    private String normalizeContentType(String contentType) {
        if (contentType == null) {
            return "";
        }
        return contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null) {
            return null;
        }
        int idx = originalFilename.lastIndexOf('.');
        if (idx < 0 || idx == originalFilename.length() - 1) {
            return null;
        }
        String ext = originalFilename.substring(idx + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return ext.isBlank() ? null : ext;
    }

    private String safeOriginalFilename(String originalFilename, String fallback) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return fallback;
        }
        return originalFilename;
    }

    private void cleanupPreviousFiles(Path storageDir, UUID memberId, String keepFileName) {
        String prefix = memberId.toString() + ".";
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageDir, prefix + "*")) {
            for (Path path : stream) {
                if (!path.getFileName().toString().equals(keepFileName)) {
                    deleteQuietly(path);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not clean previous profile images", ex);
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Could not delete profile image file {}: {}", path, ex.getMessage());
        }
    }
}

