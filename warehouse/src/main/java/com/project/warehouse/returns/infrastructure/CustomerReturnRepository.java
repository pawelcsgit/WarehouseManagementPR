package com.project.warehouse.returns.infrastructure;

import com.project.warehouse.returns.domain.CustomerReturn;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerReturnRepository extends JpaRepository<CustomerReturn, Long> {
}