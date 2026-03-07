package com.k8.demo.order_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ProductClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${PRODUCT_SERVICE_URL:http://localhost:8083}")
    private String productServiceUrl;

    public boolean productExists(Long productId) {

        try {
            String url = productServiceUrl + "/products/" + productId;
            System.out.println(url);

            restTemplate.getForObject(
                    url,
                    Object.class
            );
            return true;

        } catch (Exception e) {
            return false;
        }
    }
}