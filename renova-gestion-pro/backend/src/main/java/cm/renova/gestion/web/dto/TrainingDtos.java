package cm.renova.gestion.web.dto;

import cm.renova.gestion.domain.enums.EnrollmentStatus;
import cm.renova.gestion.domain.enums.TrainingStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class TrainingDtos {

    private TrainingDtos() {
    }

    public record CourseDto(Long id, String code, String title, String objectives, BigDecimal durationHours,
                            String prerequisites, BigDecimal price, boolean active) {
    }

    public record SaveCourseRequest(@Size(max = 40) String code,
                                    @NotBlank @Size(max = 180) String title,
                                    @Size(max = 1200) String objectives,
                                    @PositiveOrZero BigDecimal durationHours,
                                    @Size(max = 600) String prerequisites,
                                    @PositiveOrZero BigDecimal price,
                                    Boolean active) {
    }

    public record SessionDto(Long id, String code, Long courseId, String courseTitle, LocalDate startDate,
                             LocalDate endDate, String location, String trainer, int capacity,
                             long enrolled, long seatsLeft, String status) {
    }

    public record SaveSessionRequest(@NotNull Long courseId,
                                     @NotNull LocalDate startDate,
                                     LocalDate endDate,
                                     @Size(max = 160) String location,
                                     @Size(max = 120) String trainer,
                                     @Positive Integer capacity,
                                     TrainingStatus status) {
    }

    public record EnrollmentDto(Long id, Long sessionId, String sessionCode, String courseTitle,
                                String learnerName, String phone, String email, String status,
                                boolean attended, BigDecimal score, String certificateNumber,
                                LocalDate certificateIssuedAt, String note) {
    }

    public record CreateEnrollmentRequest(@NotBlank @Size(max = 160) String learnerName,
                                          @Size(max = 40) String phone,
                                          @Email @Size(max = 140) String email,
                                          @Size(max = 500) String note) {
    }

    public record AttendanceRequest(boolean attended,
                                    EnrollmentStatus status,
                                    @PositiveOrZero BigDecimal score,
                                    @Size(max = 500) String note) {
    }

    public record SessionDetailDto(SessionDto session, List<EnrollmentDto> enrollments) {
    }
}
