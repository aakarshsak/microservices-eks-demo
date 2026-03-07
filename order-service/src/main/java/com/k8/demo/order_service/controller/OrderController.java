package com.k8.demo.order_service.controller;

import com.k8.demo.order_service.entity.Order;
import com.k8.demo.order_service.repository.OrderRepository;
import com.k8.demo.order_service.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;
    private final OrderRepository repository;

    @PostMapping
    public Order createOrder(@RequestBody Order order) {
        return service.createOrder(order);
    }

    @GetMapping
    public List<Order> getOrders() {
        return repository.findAll();
    }
}