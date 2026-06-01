package com.project.warehouse.disposal.infrastructure;

import com.project.warehouse.disposal.domain.Disposal;
import com.project.warehouse.disposal.domain.DisposalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface DisposalRepository extends JpaRepository<Disposal, Long> {

    Optional<Disposal> findByStockEntryIdAndStatusIn(Long stockEntryId, Collection<DisposalStatus> statuses);

    boolean existsByStockEntryIdAndStatusIn(Long stockEntryId, Collection<DisposalStatus> statuses);

    boolean existsByDisposalNo(String disposalNo);

    @Query("""
        select d from Disposal d
        join fetch d.stockEntry se
        join fetch d.product p
        where d.id = :id
    """)
    Optional<Disposal> findByIdWithDetails(@Param("id") Long id);

    @Query(
            value = """
                select d from Disposal d
                join fetch d.stockEntry se
                join fetch d.product p
                where (:status is null or d.status = :status)
            """,
            countQuery = "select count(d) from Disposal d where (:status is null or d.status = :status)"
    )
    Page<Disposal> findByStatusWithDetails(@Param("status") DisposalStatus status, Pageable pageable);
}