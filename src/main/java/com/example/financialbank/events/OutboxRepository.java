package com.example.financialbank.events;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxEvent, Long> {

    // Pendentes na ordem em que aconteceram, pulando as que esperam a próxima tentativa.
    @Query("""
        select o from OutboxEvent o
        where o.publishedAt is null and o.failedAt is null
          and (o.nextAttemptAt is null or o.nextAttemptAt <= :now)
        order by o.id
        """)
    List<OutboxEvent> findPending(@Param("now") LocalDateTime now, Pageable limit);

    long countByPublishedAtIsNullAndFailedAtIsNull();

    // Exclusão de conta (LGPD): os eventos guardam o id e os valores da pessoa e não têm
    // chave estrangeira para users, então não saem na cascata.
    @Modifying
    @Query("delete from OutboxEvent o where o.userId = :userId")
    int deleteByUserId(@Param("userId") Long userId);
}
