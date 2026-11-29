/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.nvp.ledger.repository;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.User;
import com.nvp.ledger.dto.AdminUserSummaryResponse;
import com.nvp.ledger.model.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// data access for users, spring data generates the implementation at startup
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email); // finds an account by its unique email, empty if none exists

    long countByRole(Role role);

    // Select only fields intended for the admin directory; the password hash is never loaded
    @Query(value = "SELECT new com.nvp.ledger.dto.AdminUserSummaryResponse(" +
            "u.id, u.fullName, u.email, u.role, u.createdAt) " +
            "FROM User u " +
            "WHERE (:search IS NULL OR " +
            "LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:role IS NULL OR u.role = :role)",
            countQuery = "SELECT COUNT(u) FROM User u " +
                    "WHERE (:search IS NULL OR " +
                    "LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                    "LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))) " +
                    "AND (:role IS NULL OR u.role = :role)")
    Page<AdminUserSummaryResponse> findAdminUserSummaries(
            @Param("search") String search,
            @Param("role") Role role,
            Pageable pageable);
}
