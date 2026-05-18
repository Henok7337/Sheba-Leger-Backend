package com.shebaledger.core.service;

import com.shebaledger.core.dto.response.LoanDocumentResponse;
import com.shebaledger.core.dto.response.LoanDocumentDownloadResponse;
import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.LoanDocument;
import com.shebaledger.core.repository.LoanDocumentRepository;
import com.shebaledger.core.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoanDocumentService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/jpg"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg");

    private final LoanRepository loanRepository;
    private final LoanDocumentRepository loanDocumentRepository;

    @Value("${loan-document.storage.local-path:${LOAN_DOCUMENT_STORAGE_LOCAL_PATH:/var/lib/sheba-ledger/loan-documents}}")
    private String storagePath;

    @Transactional
    public LoanDocumentResponse uploadAgreement(UUID loanId, MultipartFile file) {
        return uploadDocument(loanId, LoanDocument.DocumentType.AGREEMENT, file);
    }

    @Transactional
    public LoanDocumentResponse uploadHomePlan(UUID loanId, MultipartFile file) {
        return uploadDocument(loanId, LoanDocument.DocumentType.HOME_PLAN, file);
    }

    @Transactional
    public LoanDocumentResponse reuploadAgreement(UUID loanId, MultipartFile file) {
        return uploadAgreement(loanId, file);
    }

    @Transactional
    public LoanDocumentResponse reuploadHomePlan(UUID loanId, MultipartFile file) {
        return uploadHomePlan(loanId, file);
    }

    @Transactional(readOnly = true)
    public List<LoanDocumentResponse> listDocuments(UUID loanId) {
        findLoan(loanId);
        return loanDocumentRepository.findByLoanId(loanId).stream()
                .sorted(Comparator.comparing(doc -> doc.getDocumentType().name()))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanDocumentResponse getAgreement(UUID loanId) {
        return getDocument(loanId, LoanDocument.DocumentType.AGREEMENT);
    }

    @Transactional(readOnly = true)
    public LoanDocumentResponse getHomePlan(UUID loanId) {
        return getDocument(loanId, LoanDocument.DocumentType.HOME_PLAN);
    }

    @Transactional(readOnly = true)
    public LoanDocumentDownloadResponse downloadAgreement(UUID loanId) {
        return downloadDocument(loanId, LoanDocument.DocumentType.AGREEMENT);
    }

    @Transactional(readOnly = true)
    public LoanDocumentDownloadResponse downloadHomePlan(UUID loanId) {
        return downloadDocument(loanId, LoanDocument.DocumentType.HOME_PLAN);
    }

    @Transactional
    public void deleteAgreement(UUID loanId) {
        deleteDocument(loanId, LoanDocument.DocumentType.AGREEMENT);
    }

    @Transactional
    public void deleteHomePlan(UUID loanId) {
        deleteDocument(loanId, LoanDocument.DocumentType.HOME_PLAN);
    }

    @Transactional(readOnly = true)
    public LoanDocumentResponse getDocument(UUID loanId, LoanDocument.DocumentType documentType) {
        LoanDocument document = findDocument(loanId, documentType);
        return toResponse(document);
    }

    @Transactional
    public LoanDocumentResponse uploadDocument(UUID loanId, LoanDocument.DocumentType documentType, MultipartFile file) {
        Loan loan = findLoan(loanId);
        validateFile(file, documentType);

        Path storageDir = resolveStorageDirectory();
        String fileName = buildFileName(loan.getId(), documentType, file.getContentType(), file.getOriginalFilename());
        Path finalPath = storageDir.resolve(fileName).normalize();
        Path tempPath = null;

        try {
            tempPath = Files.createTempFile(storageDir, loan.getId().toString() + "-", ".uploading");
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, tempPath, StandardCopyOption.REPLACE_EXISTING);
            }
            Files.move(tempPath, finalPath, StandardCopyOption.REPLACE_EXISTING);
            cleanupPreviousFiles(storageDir, loan.getId(), documentType, fileName);

            LoanDocument metadata = loanDocumentRepository.findByLoanIdAndDocumentType(loan.getId(), documentType)
                    .orElseGet(LoanDocument::new);
            metadata.setLoanId(loan.getId());
            metadata.setDocumentType(documentType);
            metadata.setFileName(fileName);
            metadata.setContentType(file.getContentType());
            metadata.setOriginalFilename(safeOriginalFilename(file.getOriginalFilename(), fileName));

            LoanDocument saved = loanDocumentRepository.save(metadata);
            return toResponse(saved);
        } catch (IOException ex) {
            deleteQuietly(tempPath);
            deleteQuietly(finalPath);
            throw new IllegalStateException("Could not store loan document", ex);
        }
    }

    private Loan findLoan(UUID loanId) {
        if (loanId == null) {
            throw new IllegalArgumentException("Loan id is required");
        }
        return loanRepository.findById(loanId)
                .orElseThrow(() -> new NoSuchElementException("Loan not found: " + loanId));
    }

    private LoanDocument findDocument(UUID loanId, LoanDocument.DocumentType documentType) {
        findLoan(loanId);
        return loanDocumentRepository.findByLoanIdAndDocumentType(loanId, documentType)
                .orElseThrow(() -> new NoSuchElementException(documentType.name() + " not found for loan: " + loanId));
    }

    private void validateFile(MultipartFile file, LoanDocument.DocumentType documentType) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(documentType.name() + " file is required");
        }

        String normalizedContentType = normalizeContentType(file.getContentType());
        if (!ALLOWED_CONTENT_TYPES.contains(normalizedContentType)) {
            throw new IllegalArgumentException(documentType.name() + " must be a PDF, PNG, or JPEG file");
        }

        String extension = extractExtension(file.getOriginalFilename());
        if (extension != null && !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(documentType.name() + " must be a PDF, PNG, or JPEG file");
        }
    }

    private Path resolveStorageDirectory() {
        try {
            Path dir = Path.of(storagePath).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            return dir;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize loan document storage directory", ex);
        }
    }

    private String buildFileName(UUID loanId, LoanDocument.DocumentType documentType, String contentType, String originalFilename) {
        return loanId + "-" + documentType.getStorageKey() + resolveExtension(contentType, originalFilename);
    }

    private String resolveExtension(String contentType, String originalFilename) {
        String normalizedContentType = normalizeContentType(contentType);
        if ("application/pdf".equals(normalizedContentType)) {
            return ".pdf";
        }
        if ("image/png".equals(normalizedContentType)) {
            return ".png";
        }
        if ("image/jpeg".equals(normalizedContentType) || "image/jpg".equals(normalizedContentType)) {
            return ".jpeg";
        }

        String extension = extractExtension(originalFilename);
        if ("pdf".equals(extension)) {
            return ".pdf";
        }
        if ("png".equals(extension)) {
            return ".png";
        }
        if ("jpg".equals(extension) || "jpeg".equals(extension)) {
            return ".jpeg";
        }

        throw new IllegalArgumentException("Unsupported loan document file type");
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

    private void cleanupPreviousFiles(Path storageDir, UUID loanId, LoanDocument.DocumentType documentType, String keepFileName) {
        String prefix = loanId + "-" + documentType.getStorageKey() + ".*";
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageDir, prefix)) {
            for (Path path : stream) {
                if (!path.getFileName().toString().equals(keepFileName)) {
                    deleteQuietly(path);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Could not clean previous loan documents", ex);
        }
    }

    private LoanDocumentDownloadResponse downloadDocument(UUID loanId, LoanDocument.DocumentType documentType) {
        LoanDocument document = findDocument(loanId, documentType);
        Path filePath = resolveStorageDirectory().resolve(document.getFileName()).normalize();
        if (!Files.exists(filePath)) {
            throw new IllegalStateException("Stored loan document file is missing: " + document.getFileName());
        }

        Resource resource = new PathResource(filePath);
        String downloadFilename = safeOriginalFilename(document.getOriginalFilename(), document.getFileName());
        return new LoanDocumentDownloadResponse(resource, document.getContentType(), downloadFilename);
    }

    private void deleteDocument(UUID loanId, LoanDocument.DocumentType documentType) {
        LoanDocument document = findDocument(loanId, documentType);
        Path filePath = resolveStorageDirectory().resolve(document.getFileName()).normalize();
        deleteQuietly(filePath);
        loanDocumentRepository.delete(document);
    }

    private LoanDocumentResponse toResponse(LoanDocument document) {
        return new LoanDocumentResponse(
                document.getId(),
                document.getLoanId(),
                document.getDocumentType().name(),
                document.getFileName(),
                document.getContentType(),
                document.getOriginalFilename(),
                document.getUploadedAt()
        );
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Could not delete loan document file {}: {}", path, ex.getMessage());
        }
    }
}
