package cm.renova.gestion.service;

import cm.renova.gestion.common.ApiException;
import cm.renova.gestion.common.Money;
import cm.renova.gestion.domain.Course;
import cm.renova.gestion.domain.Enrollment;
import cm.renova.gestion.domain.TrainingSession;
import cm.renova.gestion.domain.enums.EnrollmentStatus;
import cm.renova.gestion.domain.enums.TrainingStatus;
import cm.renova.gestion.repository.CourseRepository;
import cm.renova.gestion.repository.EnrollmentRepository;
import cm.renova.gestion.repository.TrainingSessionRepository;
import cm.renova.gestion.web.dto.TrainingDtos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** FOR-01 a FOR-05. */
@Service
@RequiredArgsConstructor
public class TrainingService {

    private final CourseRepository courseRepository;
    private final TrainingSessionRepository sessionRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final NumberingService numberingService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<TrainingDtos.CourseDto> courses(boolean activeOnly) {
        List<Course> courses = activeOnly ? courseRepository.findByActiveTrueOrderByTitleAsc()
                : courseRepository.findAllByOrderByTitleAsc();
        return courses.stream().map(this::toDto).toList();
    }

    @Transactional
    public TrainingDtos.CourseDto createCourse(TrainingDtos.SaveCourseRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? numberingService.nextReference("FOR", LocalDate.now().getYear(),
                        candidate -> courseRepository.existsByCodeIgnoreCase(candidate))
                : request.code().trim();
        if (courseRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Le code formation " + code + " existe deja.");
        }
        Course course = new Course();
        course.setCode(code);
        applyCourse(course, request);
        courseRepository.save(course);
        auditService.log("FORMATION_CREEE", "Course", course.getId(), course.getCode() + " / " + course.getTitle());
        return toDto(course);
    }

    @Transactional
    public TrainingDtos.CourseDto updateCourse(Long id, TrainingDtos.SaveCourseRequest request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Formation introuvable : " + id));
        applyCourse(course, request);
        courseRepository.save(course);
        auditService.log("FORMATION_MODIFIEE", "Course", course.getId(), course.getTitle());
        return toDto(course);
    }

    @Transactional(readOnly = true)
    public List<TrainingDtos.SessionDto> sessions(String status) {
        List<TrainingSession> sessions = (status == null || status.isBlank())
                ? sessionRepository.findAllByOrderByStartDateDescIdDesc()
                : sessionRepository.findByStatus(parse(status));
        return sessions.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public TrainingDtos.SessionDetailDto session(Long id) {
        TrainingSession session = requireSession(id);
        return new TrainingDtos.SessionDetailDto(toDto(session),
                enrollmentRepository.findBySessionIdOrderByLearnerNameAsc(id).stream()
                        .map(this::toDto).toList());
    }

    @Transactional
    public TrainingDtos.SessionDto createSession(TrainingDtos.SaveSessionRequest request) {
        Course course = courseRepository.findById(request.courseId())
                .orElseThrow(() -> ApiException.notFound("Formation introuvable : " + request.courseId()));
        if (request.endDate() != null && request.endDate().isBefore(request.startDate())) {
            throw ApiException.badRequest("La date de fin de session precede la date de debut.");
        }
        TrainingSession session = new TrainingSession();
        session.setCourse(course);
        session.setCode(numberingService.nextReference("SES", LocalDate.now().getYear(),
                candidate -> sessionRepository.existsByCodeIgnoreCase(candidate)));
        session.setStartDate(request.startDate());
        session.setEndDate(request.endDate());
        session.setLocation(request.location());
        session.setTrainer(request.trainer());
        session.setCapacity(request.capacity() == null ? 10 : request.capacity());
        session.setStatus(request.status() == null ? TrainingStatus.PLANIFIEE : request.status());
        sessionRepository.save(session);
        auditService.log("SESSION_FORMATION_CREEE", "TrainingSession", session.getId(), session.getCode());
        return toDto(session);
    }

    @Transactional
    public TrainingDtos.SessionDto updateSessionStatus(Long id, TrainingStatus status) {
        TrainingSession session = requireSession(id);
        session.setStatus(status);
        sessionRepository.save(session);
        auditService.log("SESSION_FORMATION_STATUT", "TrainingSession", session.getId(), status.name());
        return toDto(session);
    }

    /** FOR-03 : inscription avec controle de capacite. */
    @Transactional
    public TrainingDtos.EnrollmentDto enroll(Long sessionId, TrainingDtos.CreateEnrollmentRequest request) {
        TrainingSession session = requireSession(sessionId);
        if (session.getStatus() == TrainingStatus.TERMINEE || session.getStatus() == TrainingStatus.ANNULEE) {
            throw ApiException.conflict("Les inscriptions sont closes pour cette session.");
        }
        long active = enrollmentRepository.countActiveBySession(sessionId, EnrollmentStatus.ANNULE);
        if (active >= session.getCapacity()) {
            throw ApiException.conflict("Session complete (" + session.getCapacity() + " places).");
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setSession(session);
        enrollment.setLearnerName(request.learnerName());
        enrollment.setPhone(request.phone());
        enrollment.setEmail(request.email());
        enrollment.setNote(request.note());
        enrollment.setStatus(EnrollmentStatus.INSCRIT);
        enrollmentRepository.save(enrollment);
        auditService.log("INSCRIPTION_FORMATION", "Enrollment", enrollment.getId(),
                request.learnerName() + " -> " + session.getCode());
        return toDto(enrollment);
    }

    @Transactional
    public TrainingDtos.EnrollmentDto attendance(Long enrollmentId, TrainingDtos.AttendanceRequest request) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> ApiException.notFound("Inscription introuvable : " + enrollmentId));
        enrollment.setAttended(request.attended());
        if (request.status() != null) {
            enrollment.setStatus(request.status());
        }
        if (request.score() != null) {
            enrollment.setScore(request.score());
        }
        if (request.note() != null) {
            enrollment.setNote(request.note());
        }
        enrollmentRepository.save(enrollment);
        auditService.log("PRESENCE_FORMATION", "Enrollment", enrollment.getId(),
                enrollment.getLearnerName() + " present=" + enrollment.isAttended());
        return toDto(enrollment);
    }

    /** FOR-04 : attestation numerotee, uniquement pour un apprenant present. */
    @Transactional
    public TrainingDtos.EnrollmentDto issueCertificate(Long enrollmentId) {
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> ApiException.notFound("Inscription introuvable : " + enrollmentId));
        if (enrollment.getCertificateNumber() != null) {
            throw ApiException.conflict("Une attestation a deja ete emise : "
                    + enrollment.getCertificateNumber());
        }
        if (!enrollment.isAttended()) {
            throw ApiException.badRequest("L'attestation exige une presence enregistree.");
        }
        int year = LocalDate.now().getYear();
        enrollment.setCertificateNumber(numberingService.nextReference("ATT", year,
                candidate -> enrollmentRepository.existsByCertificateNumber(candidate)));
        enrollment.setCertificateIssuedAt(LocalDate.now());
        enrollment.setStatus(EnrollmentStatus.PRESENT);
        enrollmentRepository.save(enrollment);
        auditService.log("ATTESTATION_EMISE", "Enrollment", enrollment.getId(),
                enrollment.getCertificateNumber() + " / " + enrollment.getLearnerName());
        return toDto(enrollment);
    }

    @Transactional(readOnly = true)
    public List<TrainingDtos.EnrollmentDto> learnerHistory(String learnerName) {
        return enrollmentRepository.findByLearnerNameContainingIgnoreCaseOrderByLearnerNameAsc(learnerName)
                .stream().map(this::toDto).toList();
    }

    private TrainingSession requireSession(Long id) {
        return sessionRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Session de formation introuvable : " + id));
    }

    private TrainingStatus parse(String raw) {
        try {
            return TrainingStatus.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw ApiException.badRequest("Statut de session inconnu : " + raw);
        }
    }

    private void applyCourse(Course course, TrainingDtos.SaveCourseRequest request) {
        course.setTitle(request.title());
        course.setObjectives(request.objectives());
        course.setDurationHours(Money.nz(request.durationHours()));
        course.setPrerequisites(request.prerequisites());
        course.setPrice(Money.round(Money.nz(request.price())));
        if (request.active() != null) {
            course.setActive(request.active());
        }
    }

    public TrainingDtos.CourseDto toDto(Course course) {
        return new TrainingDtos.CourseDto(course.getId(), course.getCode(), course.getTitle(),
                course.getObjectives(), course.getDurationHours(), course.getPrerequisites(),
                course.getPrice(), course.isActive());
    }

    public TrainingDtos.SessionDto toDto(TrainingSession session) {
        long enrolled = enrollmentRepository.countActiveBySession(session.getId(), EnrollmentStatus.ANNULE);
        return new TrainingDtos.SessionDto(session.getId(), session.getCode(), session.getCourse().getId(),
                session.getCourse().getTitle(), session.getStartDate(), session.getEndDate(),
                session.getLocation(), session.getTrainer(), session.getCapacity(), enrolled,
                Math.max(0, session.getCapacity() - enrolled), session.getStatus().name());
    }

    public TrainingDtos.EnrollmentDto toDto(Enrollment enrollment) {
        return new TrainingDtos.EnrollmentDto(enrollment.getId(), enrollment.getSession().getId(),
                enrollment.getSession().getCode(), enrollment.getSession().getCourse().getTitle(),
                enrollment.getLearnerName(), enrollment.getPhone(), enrollment.getEmail(),
                enrollment.getStatus().name(), enrollment.isAttended(), enrollment.getScore(),
                enrollment.getCertificateNumber(), enrollment.getCertificateIssuedAt(),
                enrollment.getNote());
    }
}
