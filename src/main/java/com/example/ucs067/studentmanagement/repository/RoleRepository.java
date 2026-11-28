package com.example.ucs067.studentmanagement.repository;

import java.util.Optional;

import com.example.ucs067.studentmanagement.entity.Role;
import com.example.ucs067.studentmanagement.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Integer> {
    Optional<Role> findByName(RoleName name);
}
