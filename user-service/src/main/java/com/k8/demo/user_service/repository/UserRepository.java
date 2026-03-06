package com.k8.demo.user_service.repository;


import com.k8.demo.user_service.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}