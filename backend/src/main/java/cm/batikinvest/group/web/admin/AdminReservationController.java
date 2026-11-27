package cm.batikinvest.group.web.admin;

import cm.batikinvest.group.service.ReservationService;
import cm.batikinvest.group.web.dto.ReservationDtos;
import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('ADMIN','RENTAL_MANAGER','READONLY')")
public class AdminReservationController {

    private static final String WRITERS = "hasAnyRole('ADMIN','RENTAL_MANAGER')";

    private final ReservationService reservations;

    public AdminReservationController(ReservationService reservations) {
        this.reservations = reservations;
    }

    @GetMapping("/reservations")
    public List<ReservationDtos.ReservationDto> list() {
        return reservations.list();
    }

    @GetMapping("/reservations/calendar")
    public ReservationDtos.VehicleCalendar calendar(
            @RequestParam Long vehicleId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return reservations.calendar(vehicleId, from, to);
    }

    @PostMapping("/reservations")
    @PreAuthorize(WRITERS)
    public ReservationDtos.ReservationDto create(@Valid @RequestBody ReservationDtos.CreateReservation body) {
        return reservations.create(body);
    }

    @PatchMapping("/reservations/{id}/status")
    @PreAuthorize(WRITERS)
    public ReservationDtos.ReservationDto updateStatus(@PathVariable Long id,
                                                       @Valid @RequestBody ReservationDtos.UpdateStatus body) {
        return reservations.updateStatus(id, body);
    }

    @GetMapping("/reservations/unavailabilities")
    public List<ReservationDtos.UnavailabilityDto> unavailabilities() {
        return reservations.listUnavailabilities();
    }

    @PostMapping("/vehicles/{vehicleId}/unavailabilities")
    @PreAuthorize(WRITERS)
    public ReservationDtos.UnavailabilityDto createUnavailability(
            @PathVariable Long vehicleId,
            @Valid @RequestBody ReservationDtos.CreateUnavailability body) {
        return reservations.createUnavailability(vehicleId, body);
    }
}
