package com.EcomProjectBackend.service;

import com.EcomProjectBackend.dto.OrderItemDTO;
import com.EcomProjectBackend.dto.OrderRequestDTO;
import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CartItemRepository cartRepo;
    private final CustomerRepository customerRepo;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, CartItemRepository cartRepo, CustomerRepository customerRepo){
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.cartRepo = cartRepo;
        this.customerRepo = customerRepo;
    }

    @Transactional
    public Order placeOrder(OrderRequestDTO request) {
        if (request.getCustomerId() == null) {
            throw new RuntimeException("Customer must be logged in to place order");
        }

        Customer customer = customerRepo.findById(request.getCustomerId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        List<OrderItem> orderItems = new ArrayList<>();
        double total = 0.0;

        for (OrderItemDTO it : request.getItems()) {
            Product p = productRepo.findById(it.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            OrderItem oi = new OrderItem();
            oi.setProductId(p.getId());
            oi.setProductName(p.getName());
            oi.setBrand(p.getCompany() != null ? p.getCompany().getName() : null);
            oi.setQuantity(it.getQuantity());
            oi.setPrice(p.getPrice());
            oi.setTotal(p.getPrice() * it.getQuantity());
            orderItems.add(oi);

            // reduce stock
            p.setStock(p.getStock() - it.getQuantity());
            productRepo.save(p);

            total += oi.getTotal();
        }

        Order order = new Order();
        order.setCustomer(customer);
        order.setTotalAmount(total);

        ShippingInfo s = new ShippingInfo();
        if (request.getShipping() != null) {
            s.setName(request.getShipping().getName());
            s.setAddress(request.getShipping().getAddress());
            s.setCity(request.getShipping().getCity());
            s.setPinCode(request.getShipping().getPinCode());
            s.setContact(request.getShipping().getContact());
        }
        order.setShipping(s);
        order.setItems(orderItems);

        Order saved = orderRepo.save(order);

        // clear cart items for customer
        cartRepo.findByCustomer_Id(customer.getId()).forEach(cartRepo::delete);

        return saved;
    }

    public Order findById(Long id){
        return orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));
    }
}
