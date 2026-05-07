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
    private final EmailService emailService;
    private final CustomerRepository customerRepo;
    private final PaymentRepository paymentRepo;
    private final StripeService stripeService;

    public OrderService(OrderRepository orderRepo, ProductRepository productRepo, CartItemRepository cartRepo, EmailService emailService, CustomerRepository customerRepo, PaymentRepository paymentRepo, StripeService stripeService){
        this.orderRepo = orderRepo;
        this.productRepo = productRepo;
        this.cartRepo = cartRepo;
        this.emailService = emailService;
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
            oi.setImageUrl(p.getImages().get(0).getImageUrl());

            orderItems.add(oi);

            if (p.getStock() == null || p.getStock() < it.getQuantity()) {
                throw new RuntimeException("Insufficient stock for product: " + p.getName());
            }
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

        payment.setTransactionRef(session.getPaymentIntent());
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
        Payment payment = order.getPayment();
        if(status.equalsIgnoreCase("Delivered") && payment.getPaymentMethod().equalsIgnoreCase("COD")){
            order.setStatus(status);
            payment.setStatus("SUCCESS");
            paymentRepo.save(payment);
        }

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

    @Transactional
    public Order cancelOrder(Long id) {

        Order order = orderRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        if (
                order.getStatus().equals("DISPATCH") ||
                        order.getStatus().equals("DELIVERED")
        ) {
            throw new RuntimeException("Order cannot be cancelled");
        }

        Payment payment = paymentRepo.findByOrder_Id(id).orElse(null);

        // restore stock
        for (OrderItem item : order.getItems()) {
            Product p = productRepo.findById(item.getProductId())
                    .orElseThrow();

            p.setStock(p.getStock() + item.getQuantity());

            productRepo.save(p);
        }

        String email = order.getCustomer().getEmail();
        String subject;
        String body;

        // CARD REFUND
        if (
                payment != null &&
                        "SUCCESS".equals(payment.getStatus()) &&
                        "Card".equalsIgnoreCase(payment.getPaymentMethod())
        ) {

            try {
                stripeService.refundPayment(payment.getTransactionRef());
                payment.setStatus("REFUNDED");
                paymentRepo.save(payment);

            } catch (Exception e) {
                throw new RuntimeException("Refund failed");
            }

            subject = "Order Cancelled & Refund Initiated";
            body =
                    "Hello " + order.getCustomer().getName() + ",\n\n" +
                            "Your order #" + order.getId() + " has been cancelled.\n\n" +
                            " Since you paid via Card, your refund has been initiated.\n" +
                            "It will be credited within 2-3 business days.\n\n" +
                            "Thank you for shopping with us.";

            emailService.sendSimpleEmail(email, subject, body);
        }

//  COD PAYMENT
        if (
                payment != null &&
                        "COD".equalsIgnoreCase(payment.getPaymentMethod())
        ) {

            payment.setStatus("CANCELLED");
            paymentRepo.save(payment);

            subject = "Order Cancelled";
            body =
                    "Hello " + order.getCustomer().getName() + ",\n\n" +
                            "Your order #" + order.getId() + " has been cancelled successfully.\n\n" +
                            " Since this was Cash on Delivery, no payment was charged.\n\n" +
                            "We hope to serve you again.";

            emailService.sendSimpleEmail(email, subject, body);
        }

        order.setStatus("CANCELLED");

        return orderRepo.save(order);
    }

    public List<Order> filterOrders(String fromDate, String toDate, String city) {

        LocalDateTime from = null;
        LocalDateTime to = null;

        if (fromDate != null && !fromDate.isBlank()) {
            from = LocalDate.parse(fromDate).atStartOfDay();
        }

        if (toDate != null && !toDate.isBlank()) {
            to = LocalDate.parse(toDate).atTime(23, 59, 59);
        }

        boolean hasDate = from != null && to != null;
        boolean hasCity = city != null && !city.isBlank();

        if (hasDate && hasCity) {
            return orderRepo.findByOrderDateBetweenAndShippingCityIgnoreCase(from, to, city);
        }

        if (hasDate) {
            return orderRepo.findByOrderDateBetween(from, to);
        }

        if (hasCity) {
            return orderRepo.findByShippingCityIgnoreCase(city);
        }

        return orderRepo.findAll();
    }

//    public List<Order> filterOrders(String fromDate, String toDate, String city) {
//        List<Order> orders = orderRepo.findAll();
//        return orders.stream().filter(order -> {
//
//            boolean match = true;
//
//            //  Date filter (independent)
//            if (fromDate != null && !fromDate.isEmpty()) {
//                LocalDateTime from = LocalDate.parse(fromDate).atStartOfDay();
//                match = match && order.getOrderDate().isAfter(from);
//            }
//
//            if (toDate != null && !toDate.isEmpty()) {
//                LocalDateTime to = LocalDate.parse(toDate).atTime(23, 59, 59);
//                match = match && order.getOrderDate().isBefore(to);
//            }
//
//            //  City filter
//            if (city != null && !city.isEmpty()) {
//                match = match && order.getShipping().getCity().equalsIgnoreCase(city);
//            }
//
//
//            return match;
//
//        }).toList();
//    }

    public List<String> getAllCities() {
        return orderRepo.findDistinctCities();
    }

    public Map<String, Object> getDashboardData() {

        List<Order> orders = orderRepo.findAll();
        List<Customer> customers = customerRepo.findAll();
        List<Payment> payments = paymentRepo.findAll();

        Map<String, Object> data = new HashMap<>();

        //  Total Orders
        data.put("totalOrders", orders.size());

        //  Total Customers
        data.put("totalCustomers", customers.size());

        //  Total Revenue (from payments)
        double revenue = payments.stream()
                .filter(p -> "SUCCESS".equals(p.getStatus()))
                .mapToDouble(Payment::getNetAmount)
                .sum();
        data.put("totalRevenue", revenue);

        //  Pending Orders
        long pendingOrders = orders.stream()
                .filter(o -> o.getStatus().equals("IN_PROCESS") )
                .count();
        data.put("pendingOrders", pendingOrders);

        //  Status Count
        data.put("inProcess", orders.stream().filter(o -> o.getStatus().equals("IN_PROCESS")).count());
        data.put("dispatch", orders.stream().filter(o -> o.getStatus().equals("DISPATCH")).count());
        data.put("delivered", orders.stream().filter(o -> o.getStatus().equals("DELIVERED")).count());
        data.put("rejected", orders.stream().filter(o -> o.getStatus().equals("REJECT")).count());
        data.put("cancelled", orders.stream().filter(o -> o.getStatus().equals("CANCELLED")).count());
        data.put("confirmed", orders.stream().filter(o -> o.getStatus().equals("CONFIRMED")).count());

        //  Payment Status
        data.put("paid", payments.stream().filter(p->p.getStatus().equals("SUCCESS")).count());
        data.put("pendingPayments", payments.stream().filter(p->p.getStatus().equals("PENDING")).count());
        data.put("refundedPayments", payments.stream().filter(p->p.getStatus().equals("REFUNDED")).count());

        //  Recent Orders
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

        Map<String, Double> revenueTrend = new LinkedHashMap<>();

        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);

            double dailyRevenue = payments.stream()
                    .filter(p -> p.getPaymentTime() != null)
                    .filter(p -> p.getPaymentTime().toLocalDate().equals(date))
                    .filter(p -> "SUCCESS".equals(p.getStatus()))
                    .mapToDouble(Payment::getNetAmount)
                    .sum();


            revenueTrend.put(date.toString(), dailyRevenue);
        }

        data.put("revenueTrend", revenueTrend);



        return data;
    }
}
