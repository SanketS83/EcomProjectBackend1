package com.EcomProjectBackend.service;

import com.EcomProjectBackend.entity.CartItem;
import com.EcomProjectBackend.entity.Customer;
import com.EcomProjectBackend.entity.Product;
import com.EcomProjectBackend.repository.CartItemRepository;
import com.EcomProjectBackend.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CartService {
    private final CartItemRepository cartRepo;
    private final ProductRepository productRepo;

    public CartService(CartItemRepository cartRepo, ProductRepository productRepo){
        this.cartRepo = cartRepo;
        this.productRepo = productRepo;
    }

    // Get cart items for a customer
    public List<CartItem> getCartByCustomer(Long customerId){
        return cartRepo.findByCustomer_Id(customerId);
    }

    @Transactional
    public CartItem addToCart(Long productId, Integer qty, Long customerId){
        if (customerId == null) throw new RuntimeException("Customer must be logged in");

        Product p = productRepo.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        CartItem item = new CartItem();
        Customer c = new Customer();
        c.setId(customerId);
        item.setCustomer(c);
        item.setProduct(p);
        item.setQuantity(qty == null ? 1 : qty);
        return cartRepo.save(item);
    }

    @Transactional
    public void removeCartItem(Long id){
        cartRepo.deleteById(id);
    }

    @Transactional
    public void clearCartByCustomer(Long customerId){
        cartRepo.findByCustomer_Id(customerId)
                .forEach(cartRepo::delete);
    }
}
