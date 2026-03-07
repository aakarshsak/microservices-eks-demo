package com.k8.demo.order_service.service;

import com.k8.demo.order_service.client.ProductClient;
import com.k8.demo.order_service.client.UserClient;
import com.k8.demo.order_service.entity.Order;
import com.k8.demo.order_service.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository repository;
    private final UserClient userClient;
    private final ProductClient productClient;

    public Order createOrder(Order order) {

        System.out.println(order);

        boolean userExists = userClient.userExists(order.getUserId());
        boolean productExists = productClient.productExists(order.getProductId());

        if (!userExists) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User not found");
        }

        if (!productExists) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product not found");
        }

        return repository.save(order);
    }
}