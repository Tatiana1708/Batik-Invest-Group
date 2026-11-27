package cm.batikinvest.group.repository;

import cm.batikinvest.group.domain.CustomerRequest;
import cm.batikinvest.group.domain.enums.RequestPriority;
import cm.batikinvest.group.domain.enums.RequestStatus;
import cm.batikinvest.group.domain.enums.RequestType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRequestRepository extends JpaRepository<CustomerRequest, Long> {

    Optional<CustomerRequest> findByReference(String reference);

    boolean existsByReference(String reference);

    List<CustomerRequest> findByPhoneAndCreatedAtAfter(String phone, Instant after);

    List<CustomerRequest> findByEmailIgnoreCaseAndCreatedAtAfter(String email, Instant after);

    long countByStatus(RequestStatus status);

    long countByType(RequestType type);

    long countByPriority(RequestPriority priority);

    long countByAssignedToIsNullAndStatusNot(RequestStatus status);

    long countByStatusNotAndFirstResponseAtIsNull(RequestStatus status);

    @Query("""
            select r from CustomerRequest r
            where (:status is null or r.status = :status)
              and (:type is null or r.type = :type)
              and (:priority is null or r.priority = :priority)
              and (:assignedTo is null or r.assignedTo.id = :assignedTo)
              and (coalesce(cast(:q as string), '') = ''
                   or lower(r.reference) like lower(concat('%', cast(:q as string), '%'))
                   or lower(r.fullName) like lower(concat('%', cast(:q as string), '%'))
                   or lower(r.phone) like lower(concat('%', cast(:q as string), '%'))
                   or lower(r.email) like lower(concat('%', cast(:q as string), '%')))
              and r.createdAt >= coalesce(:from, r.createdAt)
              and r.createdAt <= coalesce(:to, r.createdAt)
            order by
              case when r.priority = cm.batikinvest.group.domain.enums.RequestPriority.URGENT then 0
                   when r.priority = cm.batikinvest.group.domain.enums.RequestPriority.ELEVE then 1
                   else 2 end,
              r.createdAt desc
            """)
    Page<CustomerRequest> search(@Param("status") RequestStatus status,
                                 @Param("type") RequestType type,
                                 @Param("priority") RequestPriority priority,
                                 @Param("assignedTo") Long assignedTo,
                                 @Param("q") String q,
                                 @Param("from") Instant from,
                                 @Param("to") Instant to,
                                 Pageable pageable);

    @Query("""
            select r from CustomerRequest r
            where (:status is null or r.status = :status)
              and (:type is null or r.type = :type)
              and r.createdAt >= coalesce(:from, r.createdAt)
              and r.createdAt <= coalesce(:to, r.createdAt)
            order by r.createdAt desc
            """)
    List<CustomerRequest> findForExport(@Param("status") RequestStatus status,
                                        @Param("type") RequestType type,
                                        @Param("from") Instant from,
                                        @Param("to") Instant to);

    @Query("select count(r) from CustomerRequest r where r.serviceCategory = :category")
    long countByServiceCategory(@Param("category") cm.batikinvest.group.domain.enums.ServiceCategory category);

    long countByCreatedAtAfter(Instant since);

    /** Demandes ouvertes sans premiere reponse au-dela du delai de service. */
    @Query("""
            select count(r) from CustomerRequest r
            where r.firstResponseAt is null
              and r.createdAt < :threshold
              and r.status <> cm.batikinvest.group.domain.enums.RequestStatus.TERMINEE_CLOTUREE
              and r.status <> cm.batikinvest.group.domain.enums.RequestStatus.REFUSEE_PERDUE
            """)
    long countOverdue(@Param("threshold") Instant threshold);
}
