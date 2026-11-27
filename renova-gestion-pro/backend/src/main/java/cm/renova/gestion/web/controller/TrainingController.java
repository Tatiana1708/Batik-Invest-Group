package cm.renova.gestion.web.controller;

import cm.renova.gestion.domain.enums.TrainingStatus;
import cm.renova.gestion.service.TrainingService;
import cm.renova.gestion.web.dto.TrainingDtos;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/training")
@RequiredArgsConstructor
public class TrainingController {

    private final TrainingService trainingService;

    @GetMapping("/courses")
    public List<TrainingDtos.CourseDto> courses(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return trainingService.courses(activeOnly);
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.CourseDto createCourse(@Valid @RequestBody TrainingDtos.SaveCourseRequest request) {
        return trainingService.createCourse(request);
    }

    @PutMapping("/courses/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.CourseDto updateCourse(@PathVariable Long id,
                                              @Valid @RequestBody TrainingDtos.SaveCourseRequest request) {
        return trainingService.updateCourse(id, request);
    }

    @GetMapping("/sessions")
    public List<TrainingDtos.SessionDto> sessions(@RequestParam(required = false) String status) {
        return trainingService.sessions(status);
    }

    @GetMapping("/sessions/{id}")
    public TrainingDtos.SessionDetailDto session(@PathVariable Long id) {
        return trainingService.session(id);
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.SessionDto createSession(@Valid @RequestBody TrainingDtos.SaveSessionRequest request) {
        return trainingService.createSession(request);
    }

    @PostMapping("/sessions/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.SessionDto sessionStatus(@PathVariable Long id,
                                                 @RequestParam TrainingStatus status) {
        return trainingService.updateSessionStatus(id, status);
    }

    @PostMapping("/sessions/{id}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.EnrollmentDto enroll(@PathVariable Long id,
                                             @Valid @RequestBody TrainingDtos.CreateEnrollmentRequest request) {
        return trainingService.enroll(id, request);
    }

    @PostMapping("/enrollments/{id}/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.EnrollmentDto attendance(@PathVariable Long id,
                                                 @Valid @RequestBody TrainingDtos.AttendanceRequest request) {
        return trainingService.attendance(id, request);
    }

    @PostMapping("/enrollments/{id}/certificate")
    @PreAuthorize("hasAnyRole('ADMIN','RH')")
    public TrainingDtos.EnrollmentDto certificate(@PathVariable Long id) {
        return trainingService.issueCertificate(id);
    }

    @GetMapping("/learners")
    public List<TrainingDtos.EnrollmentDto> learner(@RequestParam String name) {
        return trainingService.learnerHistory(name);
    }
}
