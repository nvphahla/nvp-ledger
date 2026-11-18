/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.nvp.ledger.repository;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.Transaction;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// data access for transactions, every query is scoped to the owning user
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByUser_Id(Long userId); // all transactions for one user
    
    List<Transaction> findByUser_IdOrderByTransactionDateDesc(Long userId); // same list, newest first
    
    Optional<Transaction> findByIdAndUser_Id(Long transactionId, Long userId); // only returns it if the user owns it
    
    boolean existsByCategory_IdAndUser_Id(Long categoryId, Long userId);// checks whether this user's transactions are using a specific category
}
