package com.EcomProjectBackend.service;

import com.EcomProjectBackend.dto.OrderDashboardDTO;
import com.EcomProjectBackend.dto.OrderItemDTO;
import com.EcomProjectBackend.dto.OrderRequestDTO;
import com.EcomProjectBackend.entity.*;
import com.EcomProjectBackend.repository.*;
import com.stripe.model.checkout.Session;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {
    private final OrderRepository orderRepo;
    private final ProductRepository productRepo;
    private final CartItemRepository cartRepo;
    private final CustomerRepository customerRepo;
    private final PaymentRepository paymentRepo;
    private final StripeService stripeService;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, CartItemRepository cartRepo, CustomerRepository customerRepo, PaymentRepository paymentRepo, StripeService stripeService){
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.cartRepo = cartRepo;
        this.customerRepo = customerRepo;
        this.paymentRepo=paymentRepo;
        this.stripeService = stripeService;
    }

    @Transactional
    public Map<String, Object> placeOrder(OrderRequestDTO request) throws Exception {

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

        Order savedOrder = orderRepo.save(order);

        // ===== PAYMENT =====
        Payment payment = new Payment();
        payment.setOrder(savedOrder);
        payment.setTotalAmount(total);

        double gstPercent = request.getGstPercent() != null ? request.getGstPercent() : 0;
        double discountPercent = request.getDiscountPercent() != null ? request.getDiscountPercent() : 0;

        double gst = total * gstPercent / 100;
        double discount = total * discountPercent / 100;

        payment.setGstPercent(gstPercent);
        payment.setDiscountPercent(discountPercent);

        payment.setGstAmount(gst);
        payment.setDiscountAmount(discount);

        double netAmount = total + gst - discount;
        payment.setNetAmount(netAmount);

        payment.setStatus("PENDING");

        paymentRepo.save(payment);

        Map<String, Object> response = new HashMap<>();
        response.put("order", savedOrder);

        return response;
    }

    public Map<String, Object> retryPayment(Long orderId) throws Exception {

        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        Payment payment = paymentRepo.findByOrder_Id(orderId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));

        if ("SUCCESS".equals(payment.getStatus())) {
            throw new RuntimeException("Already paid");
        }

        Session session = stripeService.createCheckoutSession(
                payment.getNetAmount(),
                order.getId()
        );

        payment.setTransactionRef(session.getId());
        paymentRepo.save(payment);

        Map<String, Object> res = new HashMap<>();
        res.put("url", session.getUrl());

        return res;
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

    public List<Order> filterOrders(String fromDate, String toDate, String city) {
        List<Order> orders = orderRepo.findAll();
        return orders.stream().filter(order -> {

            boolean match = true;

            // ✅ Date filter (independent)
            if (fromDate != null && !fromDate.isEmpty()) {
                LocalDateTime from = LocalDate.parse(fromDate).atStartOfDay();
                match = match && order.getOrderDate().isAfter(from);
            }

            if (toDate != null && !toDate.isEmpty()) {
                LocalDateTime to = LocalDate.parse(toDate).atTime(23, 59, 59);
                match = match && order.getOrderDate().isBefore(to);
            }

            // ✅ City filter
            if (city != null && !city.isEmpty()) {
                match = match && order.getShipping().getCity().equalsIgnoreCase(city);
            }


            return match;

        }).toList();
    }

    public List<String> getAllCities() {
        return orderRepo.findDistinctCities();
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
        data.put("confirmed", orders.stream().filter(o -> o.getStatus().equals("CONFIRMED")).count());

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
