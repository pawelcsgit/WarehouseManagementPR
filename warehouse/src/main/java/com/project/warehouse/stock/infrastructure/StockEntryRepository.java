package com.project.warehouse.stock.infrastructure;

import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.location.infrastructure.LocationCapacityUsage;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StockEntryRepository extends JpaRepository<StockEntry, Long> {

    boolean existsByProductIdAndBatchNo(Long productId, String batchNo);
    Optional<StockEntry> findByProductIdAndBatchNo(Long productId, String batchNo);

    @Query("""
        select se.product.id,
               coalesce(sum(coalesce(se.quantityCurrent, 0)), 0),
               coalesce(sum(coalesce(se.quantityReserved, 0)), 0),
               coalesce(sum(coalesce(se.quantityCurrent, 0)), 0) - coalesce(sum(coalesce(se.quantityReserved, 0)), 0)
        from StockEntry se
        where se.product.id in :productIds
        group by se.product.id
    """)
    List<Object[]> sumQuantitiesByProductIds(@Param("productIds") Collection<Long> productIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select se from StockEntry se
        where se.product.id = :productId
          and se.quantityCurrent > coalesce(se.quantityReserved, 0)
          and se.expiryDate >= :today
          and se.status in (com.project.warehouse.stock.domain.BatchStatus.ACTIVE, com.project.warehouse.stock.domain.BatchStatus.RESERVED)
        order by se.expiryDate asc, se.receivedDate asc, se.id asc
    """)
    List<StockEntry> findFifoEntriesForUpdate(@Param("productId") Long productId, @Param("today") LocalDate today);

    List<StockEntry> findByProductIdOrderByExpiryDateAscReceivedDateAscIdAsc(Long productId);

    Page<StockEntry> findByProductId(Long productId, Pageable pageable);

    Page<StockEntry> findBySupplierEntityId(Long supplierId, Pageable pageable);

    Page<StockEntry> findByLocationId(Long locationId, Pageable pageable);

    List<StockEntry> findAllByOrderByExpiryDateAscReceivedDateAscIdAsc();

    @Query("""
        select se from StockEntry se
        join fetch se.product p
        join fetch p.category
        left join fetch se.supplierEntity
        left join fetch se.location
    """)
    List<StockEntry> findAllWithProductAndCategory();

    @Query("""
        select se from StockEntry se
        where (:productId is null or se.product.id = :productId)
          and (:supplierId is null or se.supplierEntity.id = :supplierId)
          and (:locationId is null or se.location.id = :locationId)
          and (:status is null or se.status = :status)
    """)
    Page<StockEntry> searchEntries(@Param("productId") Long productId,
                                   @Param("supplierId") Long supplierId,
                                   @Param("locationId") Long locationId,
                                   @Param("status") BatchStatus status,
                                   Pageable pageable);

    @Query("""
        select count(se) from StockEntry se
        where se.quantityCurrent > 0
          and se.expiryDate >= :today
          and se.expiryDate <= :threshold
    """)
    long countExpiringBetween(@Param("today") LocalDate today, @Param("threshold") LocalDate threshold);


    @Query("""
        select se from StockEntry se
        join fetch se.product p
        where se.quantityCurrent > 0
          and se.expiryDate < :today
          and se.status <> com.project.warehouse.stock.domain.BatchStatus.DISPOSED
        order by se.expiryDate asc, se.receivedDate asc, se.id asc
    """)
    List<StockEntry> findExpiredEntriesForDisposal(@Param("today") LocalDate today);

    @Query("""
        select se.location.id as locationId,
               coalesce(sum(coalesce(se.quantityCurrent, 0)), 0) as usedQuantity,
               coalesce(sum(coalesce(se.quantityReserved, 0)), 0) as reservedQuantity,
               coalesce(sum(coalesce(se.quantityCurrent, 0) * coalesce(se.product.itemWidthCm, 0) * coalesce(se.product.itemLengthCm, 0)), 0) as usedAreaCm2,
               coalesce(sum(coalesce(se.quantityReserved, 0) * coalesce(se.product.itemWidthCm, 0) * coalesce(se.product.itemLengthCm, 0)), 0) as reservedAreaCm2
        from StockEntry se
        where se.location is not null
        group by se.location.id
    """)
    List<LocationCapacityUsage> findLocationCapacityUsage();

    @Query("""
        select coalesce(sum(coalesce(se.quantityCurrent, 0)), 0)
        from StockEntry se
        where se.location.id = :locationId
          and (:excludedEntryId is null or se.id <> :excludedEntryId)
    """)
    long sumCurrentQuantityByLocationIdExcludingEntry(@Param("locationId") Long locationId,
                                                      @Param("excludedEntryId") Long excludedEntryId);

    @Query("""
        select coalesce(sum(coalesce(se.quantityReserved, 0)), 0)
        from StockEntry se
        where se.location.id = :locationId
    """)
    long sumReservedQuantityByLocationId(@Param("locationId") Long locationId);

    @Query("""
        select coalesce(sum(coalesce(se.quantityCurrent, 0) * coalesce(se.product.itemWidthCm, 0) * coalesce(se.product.itemLengthCm, 0)), 0)
        from StockEntry se
        where se.location.id = :locationId
          and (:excludedEntryId is null or se.id <> :excludedEntryId)
    """)
    long sumCurrentAreaByLocationIdExcludingEntry(@Param("locationId") Long locationId,
                                                  @Param("excludedEntryId") Long excludedEntryId);
}
