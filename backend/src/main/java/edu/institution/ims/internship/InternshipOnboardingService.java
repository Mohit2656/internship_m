package edu.institution.ims.internship;

import edu.institution.ims.internship.dto.*;
import edu.institution.ims.internship.storage.*;
import edu.institution.ims.security.UserPrincipal;
import edu.institution.ims.mentor.MentorStudentAssignmentRepository;
import edu.institution.ims.studentprofile.StudentProfileRepository;
import edu.institution.ims.user.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InternshipOnboardingService {
    public static final int REQUIRED_DOCUMENTS = DocumentType.values().length;
    private final InternshipOnboardingRepository onboardings;
    private final InternshipDocumentRepository documents;
    private final StudentProfileRepository profiles;
    private final UserRepository users;
    private final FileStorageService storage;
    private final DocumentFileValidator validator;
    private final MentorStudentAssignmentRepository assignments;
    private final JdbcTemplate jdbc;

    public InternshipOnboardingService(InternshipOnboardingRepository onboardings, InternshipDocumentRepository documents,
            StudentProfileRepository profiles, UserRepository users, FileStorageService storage, DocumentFileValidator validator,
            MentorStudentAssignmentRepository assignments, JdbcTemplate jdbc) {
        this.onboardings = onboardings; this.documents = documents; this.profiles = profiles; this.users = users; this.storage = storage;
        this.validator = validator; this.assignments = assignments;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true) public OnboardingResponse getOwn(UserPrincipal principal) { return getOwn(principal, null); }
    @Transactional(readOnly = true) public OnboardingResponse getOwn(UserPrincipal principal, Integer internshipNumber) {
        if (internshipNumber != null && internshipNumber == 2) {
            return onboardings.findByStudentIdAndInternshipNumber(principal.id(), (short)2)
                    .map(this::response).orElseGet(InternshipOnboardingService::notSecuredResponse);
        }
        return getForStudent(principal.id());
    }

    @Transactional public OnboardingResponse secure(UserPrincipal principal) {
        return secure(principal, null);
    }
    @Transactional public OnboardingResponse secure(UserPrincipal principal, Integer internshipNumber) {
        if (!profiles.existsByUserId(principal.id())) throw conflict("PROFILE_INCOMPLETE", "Complete your student profile before registering an internship");
        short num = (short) (internshipNumber != null && internshipNumber == 2 ? 2 : 1);
        if (num == 2) {
            // Preserve legitimate/legacy slot-2 records and make repeated setup calls idempotent.
            var existing = onboardings.findByStudentIdAndInternshipNumber(principal.id(), num);
            if (existing.isPresent()) return response(existing.get());
            if (!WorkflowUserLocks.student(jdbc, principal.id(), true))
                throw conflict("STUDENT_ACCOUNT_INACTIVE", "Deactivated students cannot start Internship 2");
            existing = onboardings.findByStudentIdAndInternshipNumber(principal.id(), num);
            if (existing.isPresent()) return response(existing.get());
            Integer approved = jdbc.queryForObject("select count(*) from second_internship_requests where student_user_id=? and status='APPROVED'",
                    Integer.class, principal.id());
            if (approved == null || approved != 1)
                throw conflict("SECOND_INTERNSHIP_NOT_APPROVED", "III Cell approval is required before starting Internship 2");
        }
        InternshipOnboarding onboarding = onboardings.findByStudentIdAndInternshipNumber(principal.id(), num).orElseGet(() -> {
            User student = users.findById(principal.id()).filter(u -> u.getRole() == Role.STUDENT)
                    .orElseThrow(() -> notFound("STUDENT_NOT_FOUND", "Student account was not found"));
            return onboardings.saveAndFlush(new InternshipOnboarding(student, num));
        });
        return response(onboarding);
    }

    @Transactional public OnboardingResponse selectSource(UserPrincipal principal, InternshipSource source) {
        return selectSource(principal, source, null);
    }
    @Transactional public OnboardingResponse selectSource(UserPrincipal principal, InternshipSource source, Integer internshipNumber) {
        InternshipOnboarding onboarding = ownOnboarding(principal.id(), internshipNumber);
        onboarding.selectSource(Objects.requireNonNull(source));
        return response(onboardings.saveAndFlush(onboarding));
    }

    @Transactional public OnboardingResponse upload(UserPrincipal principal, DocumentType type, MultipartFile file) {
        return upload(principal, type, file, null);
    }
    @Transactional public OnboardingResponse upload(UserPrincipal principal, DocumentType type, MultipartFile file, Integer internshipNumber) {
        InternshipOnboarding onboarding = ownOnboarding(principal.id(), internshipNumber);
        if (onboarding.getSource() == null) throw conflict("SOURCE_REQUIRED", "Select the internship source before uploading documents");
        ValidatedFile valid = validator.validate(file);
        String newKey;
        try { newKey = storage.store(file.getInputStream(), valid.extension()); }
        catch (IOException e) { throw new OnboardingException(HttpStatus.BAD_REQUEST, "DOCUMENT_READ_FAILED", "The uploaded document could not be read"); }
        InternshipDocument document = documents.findByOnboardingIdAndDocumentType(onboarding.getId(), type)
                .orElseGet(() -> new InternshipDocument(onboarding, type));
        String oldKey = document.getStorageKey();
        document.replace(valid.originalFileName(), newKey, valid.contentType(), file.getSize());
        try { documents.saveAndFlush(document); }
        catch (RuntimeException e) { storage.delete(newKey); throw e; }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { if (oldKey != null && !oldKey.equals(newKey)) storage.delete(oldKey); }
            @Override public void afterCompletion(int status) { if (status != STATUS_COMMITTED) storage.delete(newKey); }
        });
        if (documents.countByOnboardingId(onboarding.getId()) == REQUIRED_DOCUMENTS) onboarding.markDocumentsComplete();
        onboarding.markStudentUpdated();
        return response(onboardings.saveAndFlush(onboarding));
    }

    @Transactional public OnboardingResponse confirmDiary(UserPrincipal principal) {
        return confirmDiary(principal, null);
    }
    @Transactional public OnboardingResponse confirmDiary(UserPrincipal principal, Integer internshipNumber) {
        InternshipOnboarding onboarding = ownOnboarding(principal.id(), internshipNumber);
        if (documents.countByOnboardingId(onboarding.getId()) == REQUIRED_DOCUMENTS) {
            onboarding.markDocumentsComplete();
        }
        onboarding.confirmDiary();
        onboarding.markStudentUpdated();
        return response(onboardings.saveAndFlush(onboarding));
    }

    @Transactional(readOnly = true) public DocumentDownload downloadOwn(UserPrincipal principal, Long documentId) {
        InternshipDocument document = documents.findById(documentId)
                .filter(d -> d.getOnboarding().getStudent().getId().equals(principal.id()))
                .orElseThrow(() -> notFound("DOCUMENT_NOT_FOUND", "Document was not found"));
        return download(document);
    }

    @Transactional(readOnly = true) public DocumentDownload downloadForAdmin(Long studentId, Long documentId) {
        InternshipDocument document = documents.findById(documentId)
                .filter(d -> d.getOnboarding().getStudent().getId().equals(studentId))
                .orElseThrow(() -> notFound("DOCUMENT_NOT_FOUND", "Document was not found"));
        return download(document);
    }

    @Transactional(readOnly = true) public OnboardingResponse getForMentor(UserPrincipal principal, Long studentId) {
        return getForMentor(principal, studentId, null);
    }
    @Transactional(readOnly = true) public OnboardingResponse getForMentor(UserPrincipal principal, Long studentId, Integer internshipNumber) {
        requireActiveAssignment(principal.id(), studentId);
        if (internshipNumber != null && internshipNumber == 2) {
            return onboardings.findByStudentIdAndInternshipNumber(studentId, (short)2)
                    .map(this::response).orElseGet(InternshipOnboardingService::notSecuredResponse);
        }
        return getForStudent(studentId);
    }

    @Transactional(readOnly = true) public DocumentDownload downloadForMentor(UserPrincipal principal, Long studentId, Long documentId) {
        requireActiveAssignment(principal.id(), studentId);
        InternshipDocument document = documents.findById(documentId)
                .filter(d -> d.getOnboarding().getStudent().getId().equals(studentId))
                .orElseThrow(() -> notFound("DOCUMENT_NOT_FOUND", "Document was not found"));
        return download(document);
    }

    @Transactional(readOnly = true) public OnboardingResponse getForStudent(Long studentId) {
        return onboardings.findByStudentId(studentId).map(this::response).orElseGet(InternshipOnboardingService::notSecuredResponse);
    }

    public Map<Long, OnboardingResponse> responsesByStudentId(Collection<Long> studentIds) {
        if (studentIds == null || studentIds.isEmpty()) return Map.of();
        List<InternshipOnboarding> list = onboardings.findAllByStudentIdInAndInternshipNumber(studentIds, (short) 1);
        if (list.isEmpty()) return Map.of();
        List<Long> onboardingIds = list.stream().map(InternshipOnboarding::getId).toList();
        Map<Long, Map<DocumentType, InternshipDocument>> docsByOnboarding = documents
                .findAllByOnboardingIdInOrderByDocumentType(onboardingIds).stream()
                .collect(Collectors.groupingBy(d -> d.getOnboarding().getId(),
                        Collectors.toMap(InternshipDocument::getDocumentType, Function.identity(), (a, b) -> a)));
        Map<Long, OnboardingResponse> result = new HashMap<>();
        for (InternshipOnboarding onboarding : list) {
            result.put(onboarding.getStudent().getId(),
                    toResponse(onboarding, docsByOnboarding.getOrDefault(onboarding.getId(), Map.of())));
        }
        return result;
    }

    public OnboardingResponse response(InternshipOnboarding onboarding) {
        Map<DocumentType, InternshipDocument> uploaded = documents.findAllByOnboardingIdOrderByDocumentType(onboarding.getId()).stream()
                .collect(Collectors.toMap(InternshipDocument::getDocumentType, Function.identity()));
        return toResponse(onboarding, uploaded);
    }

    private OnboardingResponse toResponse(InternshipOnboarding onboarding, Map<DocumentType, InternshipDocument> uploaded) {
        List<DocumentResponse> documentResponses = Arrays.stream(DocumentType.values()).map(type -> documentResponse(type, uploaded.get(type))).toList();
        // Document replacements have their own student timestamp, including legacy uploads
        // that did not change the onboarding workflow status.
        java.time.Instant lastStudentUpdatedAt = java.util.stream.Stream.concat(
                java.util.stream.Stream.of(onboarding.getUpdatedAt(), onboarding.getCreatedAt()),
                uploaded.values().stream().map(InternshipDocument::getUploadedAt))
                .filter(Objects::nonNull).max(java.time.Instant::compareTo).orElse(null);
        return new OnboardingResponse(onboarding.getId(), onboarding.getWorkflowStatus().name(),
                onboarding.getSource() == null ? null : onboarding.getSource().name(), onboarding.getSource() == null ? null : onboarding.getSource().getLabel(),
                uploaded.size(), REQUIRED_DOCUMENTS, documentResponses, onboarding.isDiaryIssued(), onboarding.getSecuredAt(),
                onboarding.getDocumentsCompletedAt(), onboarding.getDiaryIssuedAt(), onboarding.getCreatedAt(), onboarding.getUpdatedAt(), lastStudentUpdatedAt);
    }

    public static OnboardingResponse notSecuredResponse() {
        List<DocumentResponse> placeholders = Arrays.stream(DocumentType.values()).map(type -> documentResponse(type, null)).toList();
        return new OnboardingResponse(null, WorkflowStatus.NOT_SECURED.name(), null, null, 0, REQUIRED_DOCUMENTS, placeholders, false,
                null, null, null, null, null, null);
    }

    private InternshipOnboarding ownOnboarding(Long studentId) {
        return ownOnboarding(studentId, null);
    }
    private InternshipOnboarding ownOnboarding(Long studentId, Integer internshipNumber) {
        short num = (short) (internshipNumber != null && internshipNumber == 2 ? 2 : 1);
        return onboardings.findByStudentIdAndInternshipNumber(studentId, num)
                .orElseThrow(() -> conflict("ONBOARDING_NOT_STARTED", "Mark the internship as secured before continuing"));
    }
    private void requireActiveAssignment(Long mentorId, Long studentId) {
        assignments.findByStudentIdAndActiveTrue(studentId)
                .filter(assignment -> assignment.getMentor().getId().equals(mentorId))
                .orElseThrow(() -> notFound("STUDENT_NOT_ASSIGNED", "Student was not found in your active assignments"));
    }
    private DocumentDownload download(InternshipDocument document) {
        StoredFile file = storage.load(document.getStorageKey());
        return new DocumentDownload(file.resource(), document.getOriginalFileName(), document.getContentType(), file.size());
    }
    private static DocumentResponse documentResponse(DocumentType type, InternshipDocument document) {
        return new DocumentResponse(document == null ? null : document.getId(), type.name(), type.getLabel(), document != null,
                document == null ? null : document.getOriginalFileName(), document == null ? null : document.getContentType(),
                document == null ? null : document.getFileSize(), document == null ? null : document.getUploadedAt());
    }
    private static OnboardingException conflict(String code, String message) { return new OnboardingException(HttpStatus.CONFLICT, code, message); }
    private static OnboardingException notFound(String code, String message) { return new OnboardingException(HttpStatus.NOT_FOUND, code, message); }
}
