package com.EcomProjectBackend.service;

import com.EcomProjectBackend.dto.OrderDashboardDTO;
import com.EcomProjectBackend.dto.OrderItemDTO;
import com.EcomProjectBackend.dto.OrderRequestDTO;
import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CartItemRepository cartRepo;
    private final CustomerRepository customerRepo;
    private final PaymentRepository paymentRepo;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, CartItemRepository cartRepo, CustomerRepository customerRepo,PaymentRepository paymentRepo){
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.cartRepo = cartRepo;
        this.customerRepo = customerRepo;
        this.paymentRepo=paymentRepo;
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
        order.setStatus("IN_PROCESS");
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

    public Order updateOrderStatus(Long id, String status) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        order.setStatus(status);
        return orderRepo.save(order);
    }

    public List<Order> getAllOrders() {
        return orderRepo.findAll();
    }

    public List<Order> getOrdersByCustomer(Long customerId) {
        List<Order> orders = orderRepo.findAll()
                .stream()
                .filter(o -> o.getCustomer().getId().equals(customerId))
                .toList();

        orders.forEach(o ->
                paymentRepo.findByOrder_Id(o.getId())
                        .ifPresent(o::setPayment)
        );

        return orders;
    }

    public Order cancelOrder(Long id) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (!order.getStatus().equals("IN_PROCESS")) {
            throw new RuntimeException("Order cannot be cancelled");
        }

        order.setStatus("REJECT");
        return orderRepo.save(order);
    }

    public Map<String, Object> getDashboardData() {

        List<Order> orders = orderRepo.findAll();
        List<Customer> customers = customerRepo.findAll();
        List<Payment> payments = paymentRepo.findAll();

        Map<String, Object> data = new HashMap<>();

        // 📦 Total Orders
        data.put("totalOrders", orders.size());

        // 👤 Total Customers
        data.put("totalCustomers", customers.size());

        // 💰 Total Revenue (from payments)
        double revenue = payments.stream()
                .mapToDouble(p -> p.getNetAmount())
                .sum();
        data.put("totalRevenue", revenue);

        // 📦 Pending Orders
        long pendingOrders = orders.stream()
                .filter(o -> o.getStatus().equals("IN_PROCESS"))
                .count();
        data.put("pendingOrders", pendingOrders);

        // 📊 Status Count
        data.put("inProcess", orders.stream().filter(o -> o.getStatus().equals("IN_PROCESS")).count());
        data.put("dispatch", orders.stream().filter(o -> o.getStatus().equals("DISPATCH")).count());
        data.put("delivered", orders.stream().filter(o -> o.getStatus().equals("DELIVERED")).count());
        data.put("rejected", orders.stream().filter(o -> o.getStatus().equals("REJECT")).count());

        // 💳 Payment Status
        data.put("paid", payments.size());
        data.put("pendingPayments", orders.size() - payments.size());

        // 🕒 Recent Orders
        List<OrderDashboardDTO> recentOrders = orderRepo.findAll()
                .stream()
                .sorted((a, b) -> b.getOrderDate().compareTo(a.getOrderDate()))
                .limit(5)
                .map(o -> new OrderDashboardDTO(
                        o.getId(),
                        o.getCustomer().getName(),
                        o.getTotalAmount(),
                        o.getStatus()
                ))
                .toList();

        data.put("recentOrders", recentOrders);

        return data;
    }
}
