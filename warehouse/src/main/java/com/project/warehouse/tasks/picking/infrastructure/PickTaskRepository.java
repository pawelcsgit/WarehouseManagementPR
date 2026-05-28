package com.project.warehouse.tasks.picking.infrastructure;

import com.project.warehouse.tasks.picking.domain.PickTask;
import com.project.warehouse.tasks.picking.domain.PickTaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PickTaskRepository extends JpaRepository<PickTask, Long> {
    boolean existsByTaskNo(String taskNo);
    boolean existsByOrderIdAndStatusIn(Long orderId, Collection<PickTaskStatus> statuses);
    Page<PickTask> findByStatus(PickTaskStatus status, Pageable pageable);
    Page<PickTask> findByOrderId(Long orderId, Pageable pageable);
    Page<PickTask> findByOrderIdAndStatus(Long orderId, PickTaskStatus status, Pageable pageable);
    List<PickTask> findByOrderIdOrderByIdAsc(Long orderId);
    List<PickTask> findByOrderIdAndStatusIn(Long orderId, Collection<PickTaskStatus> statuses);
}