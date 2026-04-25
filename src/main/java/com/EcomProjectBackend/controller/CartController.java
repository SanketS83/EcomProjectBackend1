package com.EcomProjectBackend.controller;

import com.EcomProjectBackend.entity.CartItem;
import com.EcomProjectBackend.entity.Customer;
import com.EcomProjectBackend.repository.CartItemRepository;
import com.EcomProjectBackend.repository.CustomerRepository;
import com.EcomProjectBackend.repository.ProductRepository;
import com.EcomProjectBackend.service.CartService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = "*")
public class CartController {

    private final CartItemRepository cartRepository;
    private final CartService cartService;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;

    public CartController(CartItemRepository cartRepository, CartService cartService,
                          ProductRepository productRepository,
                          CustomerRepository customerRepository) {
        this.cartRepository = cartRepository;
        this.cartService = cartService;
        this.productRepository = productRepository;
        this.customerRepository = customerRepository;
    }

    //  Add to cart
    @PostMapping
    public ResponseEntity<?> addToCart(@RequestParam Long productId,
                                       @RequestParam Integer qty,
                                       @RequestParam Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            return ResponseEntity.badRequest().body("Invalid customerId");
        }

        var productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            return ResponseEntity.badRequest().body("Invalid productId");
        }

        CartItem item = new CartItem();
        item.setCustomer(customerRepository.findById(customerId).get());
        item.setProduct(productOpt.get());
        item.setQuantity(qty);
        cartRepository.save(item);
        return ResponseEntity.ok(item);
    }

    //  Get cart for customer
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<CartItem>> getCart(@PathVariable Long customerId) {
        List<CartItem> items = cartRepository.findByCustomer_Id(customerId);
        return ResponseEntity.ok(items);
    }

    //  Remove
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable Long id) {
        cartRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    //  Update quantity
    @PutMapping("/{id}")
    public ResponseEntity<CartItem> update(@PathVariable Long id, @RequestBody CartItem item) {
        return cartRepository.findById(id).map(existing -> {
            existing.setQuantity(item.getQuantity());
            cartRepository.save(existing);
            return ResponseEntity.ok(existing);
        }).orElse(ResponseEntity.notFound().build());
    }

    //  Clear cart
    @DeleteMapping("/clear/customer/{customerId}")
    public ResponseEntity<Void> clearCart(@PathVariable Long customerId) {
        cartService.clearCartByCustomer(customerId);
        return ResponseEntity.ok().build();
    }
}
