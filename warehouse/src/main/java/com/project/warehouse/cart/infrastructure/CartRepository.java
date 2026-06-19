package com.project.warehouse.cart.infrastructure;

import com.project.warehouse.cart.domain.Cart;
import com.project.warehouse.cart.domain.CartStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUserUsernameAndStatus(String username, CartStatus status);
}
