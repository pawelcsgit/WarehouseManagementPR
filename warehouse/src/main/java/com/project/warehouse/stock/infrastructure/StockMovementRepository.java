package com.project.warehouse.stock.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import com.project.warehouse.stock.domain.MovementType;
import com.project.warehouse.stock.domain.StockMovement;


public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findByProductIdOrderByMovedAtDesc(Long productId);
    Page<StockMovement> findByProductId(Long productId, Pageable pageable);
    boolean existsByStockEntryId(Long stockEntryId);
    List<StockMovement> findByStockEntryIdOrderByMovedAtAscIdAsc(Long stockEntryId);

    @Query("""
        select sm from StockMovement sm
        where (:productId is null or sm.product.id = :productId)
          and (:stockEntryId is null or sm.stockEntry.id = :stockEntryId)
          and (:movementType is null or sm.movementType = :movementType)
          and (:movedFrom is null or sm.movedAt >= :movedFrom)
          and (:movedTo is null or sm.movedAt <= :movedTo)
          and (:reason is null or lower(sm.reason) like lower(concat('%', :reason, '%')))
        """)
    Page<StockMovement> searchMovements(@Param("productId") Long productId,
                                        @Param("stockEntryId") Long stockEntryId,
                                        @Param("movementType") MovementType movementType,
                                        @Param("movedFrom") LocalDateTime movedFrom,
                                        @Param("movedTo") LocalDateTime movedTo,
                                        @Param("reason") String reason,
                                        Pageable pageable);
}
