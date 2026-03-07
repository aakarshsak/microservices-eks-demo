package com.k8.demo.order_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class UserClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${USER_SERVICE_URL:http://localhost:8081}")
    private String userServiceUrl;

    public boolean userExists(Long userId) {

        try {
            String url = userServiceUrl + "/users/" + userId;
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