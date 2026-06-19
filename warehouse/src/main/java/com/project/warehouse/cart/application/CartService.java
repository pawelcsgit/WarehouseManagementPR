package com.project.warehouse.cart.application;

import com.project.warehouse.cart.domain.Cart;
import com.project.warehouse.cart.domain.CartItem;
import com.project.warehouse.cart.domain.CartStatus;
import com.project.warehouse.cart.dto.AddCartItemRequest;
import com.project.warehouse.cart.dto.CartItemResponse;
import com.project.warehouse.cart.dto.CartResponse;
import com.project.warehouse.cart.dto.UpdateCartItemRequest;
import com.project.warehouse.cart.infrastructure.CartItemRepository;
import com.project.warehouse.cart.infrastructure.CartRepository;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.identity.domain.User;
import com.project.warehouse.identity.infrastructure.UserRepository;
import com.project.warehouse.orders.customer.application.CustomerOrderService;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderItemRequest;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderRequest;
import com.project.warehouse.orders.customer.dto.CustomerOrderResponse;
import com.project.warehouse.shared.exception.BadRequestException;
import com.project.warehouse.shared.exception.ConflictException;
import com.project.warehouse.shared.exception.ResourceNotFoundException;
import com.project.warehouse.shared.idempotency.application.IdempotencyService;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CustomerOrderService customerOrderService;
    private final IdempotencyService idempotencyService;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ProductRepository productRepository,
                       UserRepository userRepository,
                       CustomerOrderService customerOrderService,
                       IdempotencyService idempotencyService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.customerOrderService = customerOrderService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional
    public CartResponse getCart(Authentication authentication) {
        return toResponse(getOrCreateActiveCart(authentication));
    }

    @Transactional
    public CartResponse addItem(Authentication authentication, AddCartItemRequest request) {
        Cart cart = getOrCreateActiveCart(authentication);
        Product product = findActiveProduct(request.productId());

        cart.getItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .ifPresentOrElse(
                        item -> item.setQuantity(item.getQuantity() + request.quantity()),
                        () -> {
                            CartItem item = new CartItem();
                            item.setProduct(product);
                            item.setQuantity(request.quantity());
                            cart.addItem(item);
                        }
                );

        return toResponse(cartRepository.save(cart));
    }

    @Transactional
    public CartResponse updateItem(Authentication authentication, Long itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateActiveCart(authentication);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found: " + itemId));
        item.setQuantity(request.quantity());
        return toResponse(cart);
    }

    @Transactional
    public CartResponse removeItem(Authentication authentication, Long itemId) {
        Cart cart = getOrCreateActiveCart(authentication);
        CartItem item = cartItemRepository.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found: " + itemId));
        cart.getItems().remove(item);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse clear(Authentication authentication) {
        Cart cart = getOrCreateActiveCart(authentication);
        cart.getItems().clear();
        return toResponse(cart);
    }

    @Transactional
    public CustomerOrderResponse checkout(Authentication authentication) {
        return checkoutOrder(authentication);
    }

    @Transactional
    public CustomerOrderResponse checkout(Authentication authentication, String idempotencyKey) {
        String username = currentUsername(authentication);

        return idempotencyService.executeRequired(
                "CART_CHECKOUT",
                idempotencyKey,
                username,
                CustomerOrderResponse.class,
                () -> checkoutOrder(authentication)
        );
    }

    private CustomerOrderResponse checkoutOrder(Authentication authentication) {
        Cart cart = getOrCreateActiveCart(authentication);
        if (cart.getItems().isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        String username = currentUsername(authentication);
        CustomerOrderResponse order = customerOrderService.create(new CreateCustomerOrderRequest(username, toOrderItems(cart)));
        cart.setStatus(CartStatus.ORDERED);
        return order;
    }

    private List<CreateCustomerOrderItemRequest> toOrderItems(Cart cart) {
        return cart.getItems().stream()
                .map(item -> new CreateCustomerOrderItemRequest(item.getProduct().getId(), item.getQuantity()))
                .toList();
    }

    private Cart getOrCreateActiveCart(Authentication authentication) {
        String username = currentUsername(authentication);
        return cartRepository.findByUserUsernameAndStatus(username, CartStatus.ACTIVE)
                .orElseGet(() -> createCart(username));
    }

    private Cart createCart(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        Cart cart = new Cart();
        cart.setUser(user);
        cart.setStatus(CartStatus.ACTIVE);
        return cartRepository.save(cart);
    }

    private Product findActiveProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        if (product.getActive() == null || !product.getActive()) {
            throw new ConflictException("Product is inactive: " + productId);
        }
        return product;
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = cart.getItems().stream()
                .map(this::toResponse)
                .toList();
        int totalQuantity = items.stream()
                .map(CartItemResponse::quantity)
                .mapToInt(Integer::intValue)
                .sum();
        return new CartResponse(
                cart.getId(),
                cart.getUser().getUsername(),
                cart.getStatus(),
                items,
                totalQuantity,
                cart.getCreatedAt(),
                cart.getUpdatedAt()
        );
    }

    private CartItemResponse toResponse(CartItem item) {
        Product product = item.getProduct();
        return new CartItemResponse(
                item.getId(),
                product.getId(),
                product.getName(),
                product.getBarcode(),
                product.getUnit(),
                item.getQuantity()
        );
    }

    private String currentUsername(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("Authentication is required");
        }
        return authentication.getName();
    }
}
