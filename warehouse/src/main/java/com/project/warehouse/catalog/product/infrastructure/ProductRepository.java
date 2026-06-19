package com.project.warehouse.catalog.product.infrastructure;

import com.project.warehouse.catalog.product.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByBarcode(String barcode);
    Optional<Product> findFirstByNameIgnoreCaseOrderByIdAsc(String name);
    boolean existsByBarcode(String barcode);

    @Query("""
        select p from Product p
        join fetch p.category
        where p.active = true
          and p.minStockLevel > 0
        order by p.name asc
    """)
    List<Product> findActiveProductsWithMinStockAndCategory();
}
