package com.shebaledger.core.repository;

import com.shebaledger.core.entity.LoanDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LoanDocumentRepository extends JpaRepository<LoanDocument, UUID> {
    Optional<LoanDocument> findByLoanIdAndDocumentType(UUID loanId, LoanDocument.DocumentType documentType);

    List<LoanDocument> findByLoanId(UUID loanId);
}
