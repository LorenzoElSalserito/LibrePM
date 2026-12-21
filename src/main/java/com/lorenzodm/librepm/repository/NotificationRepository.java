package com.lorenzodm.librepm.repository;

import com.lorenzodm.librepm.core.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {

    /**
     * The notifications of a person that they may still see: with no project, or of a project in {@code readable}
     * (never empty: callers pass a placeholder). {@code types} and {@code projectId} narrow it when given. The sender
     * comes in the same query: the center shows it on every row.
     */
    @Query(value = """
            select n from Notification n left join fetch n.sender where n.recipient.id = :recipient
              and (n.projectId is null or n.projectId in :readable)
              and (:unreadOnly = false or n.read = false)
              and (:anyType = true or n.type in :types)
              and (:projectId is null or n.projectId = :projectId)
            order by n.createdAt desc, n.id desc""",
            countQuery = """
            select count(n) from Notification n where n.recipient.id = :recipient
              and (n.projectId is null or n.projectId in :readable)
              and (:unreadOnly = false or n.read = false)
              and (:anyType = true or n.type in :types)
              and (:projectId is null or n.projectId = :projectId)""")
    Page<Notification> findVisible(@Param("recipient") String recipient, @Param("readable") Collection<String> readable,
                                   @Param("unreadOnly") boolean unreadOnly, @Param("anyType") boolean anyType,
                                   @Param("types") Collection<Notification.NotificationType> types,
                                   @Param("projectId") String projectId, Pageable page);

    /** As {@link #findVisible}, only those after the one created at {@code at} with id {@code id}, in the same order. */
    @Query("""
            select n from Notification n left join fetch n.sender where n.recipient.id = :recipient
              and (n.projectId is null or n.projectId in :readable)
              and (:unreadOnly = false or n.read = false)
              and (:anyType = true or n.type in :types)
              and (:projectId is null or n.projectId = :projectId)
              and (n.createdAt < :at or (n.createdAt = :at and n.id < :id))
            order by n.createdAt desc, n.id desc""")
    List<Notification> findVisibleAfter(@Param("recipient") String recipient, @Param("readable") Collection<String> readable,
                                        @Param("unreadOnly") boolean unreadOnly, @Param("anyType") boolean anyType,
                                        @Param("types") Collection<Notification.NotificationType> types,
                                        @Param("projectId") String projectId, @Param("at") Instant at, @Param("id") String id,
                                        Pageable limit);

    Optional<Notification> findFirstByRecipientIdAndTypeAndReferenceTypeAndReferenceIdAndReadFalse(
            String recipientId, Notification.NotificationType type, String referenceType, String referenceId);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient.id = :recipient and n.read = false")
    int markAllRead(@Param("recipient") String recipient);

    @Modifying
    @Query("delete from Notification n where n.projectId = :projectId")
    int deleteByProjectId(@Param("projectId") String projectId);

    @Modifying
    @Query("delete from Notification n where n.referenceType = :type and n.referenceId = :id")
    int deleteByReference(@Param("type") String referenceType, @Param("id") String referenceId);
}
