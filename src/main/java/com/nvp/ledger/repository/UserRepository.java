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
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// data access for users, spring data generates the implementation at startup
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email); // finds an account by its unique email, empty if none exists
}
