package cm.batikinvest.group.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.batikinvest.group.common.ApiException;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.ReservationStatus;
import org.junit.jupiter.api.Test;

class WorkflowTest {

    @Test
    void requestWorkflowAllowsExpectedTransitions() {
        RequestWorkflow.assertTransition(RequestStatus.NOUVELLE, RequestStatus.A_QUALIFIER);
        RequestWorkflow.assertTransition(RequestStatus.NOUVELLE, RequestStatus.EN_COURS);
        RequestWorkflow.assertTransition(RequestStatus.DEVIS_TRANSMIS, RequestStatus.ACCEPTEE);
        RequestWorkflow.assertTransition(RequestStatus.ACCEPTEE, RequestStatus.TERMINEE_CLOTUREE);
        assertThat(RequestWorkflow.nextStatuses(RequestStatus.NOUVELLE))
                .containsExactlyInAnyOrder(RequestStatus.A_QUALIFIER, RequestStatus.EN_COURS,
                        RequestStatus.REFUSEE_PERDUE);
    }

    @Test
    void requestWorkflowRefusesInvalidTransitions() {
        assertThatThrownBy(() -> RequestWorkflow.assertTransition(RequestStatus.TERMINEE_CLOTUREE,
                RequestStatus.EN_COURS))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("non autorisee");
        assertThatThrownBy(() -> RequestWorkflow.assertTransition(RequestStatus.NOUVELLE, RequestStatus.ACCEPTEE))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RequestWorkflow.assertTransition(RequestStatus.NOUVELLE, RequestStatus.NOUVELLE))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("deja");
    }

    @Test
    void reservationWorkflowRequiresConfirmationBeforeRental() {
        ReservationWorkflow.assertTransition(ReservationStatus.DEMANDE_RECUE, ReservationStatus.CONFIRMEE);
        ReservationWorkflow.assertTransition(ReservationStatus.CONFIRMEE, ReservationStatus.EN_COURS);
        ReservationWorkflow.assertTransition(ReservationStatus.EN_COURS, ReservationStatus.RETOURNEE);
        assertThatThrownBy(() -> ReservationWorkflow.assertTransition(ReservationStatus.DEMANDE_RECUE,
                ReservationStatus.RETOURNEE))
                .isInstanceOf(ApiException.class);
        assertThat(ReservationStatus.CONFIRMEE.blocksCalendar()).isTrue();
        assertThat(ReservationStatus.OPTION_TEMPORAIRE.blocksCalendar()).isFalse();
    }
}
