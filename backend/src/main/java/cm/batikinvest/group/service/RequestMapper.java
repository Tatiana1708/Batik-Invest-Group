package cm.batikinvest.group.service;

import cm.batikinvest.group.domain.CustomerRequest;
import cm.batikinvest.group.domain.RequestAttachment;
import cm.batikinvest.group.domain.RequestNote;
import cm.batikinvest.group.domain.RequestStatusHistory;
import cm.batikinvest.group.web.dto.RequestDtos;

/** Conversions partagees entre la couche publique et le back-office. */
public final class RequestMapper {

    private RequestMapper() {
    }

    public static String subject(CustomerRequest request) {
        if (request.getSnapshotLabel() != null && !request.getSnapshotLabel().isBlank()) {
            return request.getSnapshotLabel();
        }
        if (request.getServiceCategory() != null) {
            return request.getServiceCategory().name();
        }
        if (request.getMessage() != null && !request.getMessage().isBlank()) {
            String text = request.getMessage().strip();
            return text.length() > 90 ? text.substring(0, 90) + "..." : text;
        }
        return request.getType().name();
    }

    public static RequestDtos.RequestSummary summary(CustomerRequest request) {
        return new RequestDtos.RequestSummary(
                request.getId(),
                request.getReference(),
                request.getType(),
                request.getStatus(),
                request.getPriority(),
                request.getFullName(),
                request.getPhone(),
                request.getEmail(),
                subject(request),
                request.getCity(),
                request.getDistrict(),
                request.getCreatedAt(),
                request.getFirstResponseAt(),
                request.getAssignedTo() == null ? null : request.getAssignedTo().getId(),
                request.getAssignedTo() == null ? null : request.getAssignedTo().getFullName());
    }

    public static RequestDtos.NoteDto note(RequestNote note) {
        return new RequestDtos.NoteDto(note.getId(), note.getAuthorName(), note.getBody(), note.isInternal(),
                note.getCreatedAt());
    }

    public static RequestDtos.HistoryDto history(RequestStatusHistory entry) {
        return new RequestDtos.HistoryDto(entry.getFromStatus(), entry.getToStatus(), entry.getChangedBy(),
                entry.getNote(), entry.getCreatedAt());
    }

    public static RequestDtos.AttachmentDto attachment(RequestAttachment attachment) {
        return new RequestDtos.AttachmentDto(attachment.getId(), attachment.getFileName(),
                attachment.getContentType(), attachment.getSizeBytes(), attachment.getCreatedAt());
    }
}
