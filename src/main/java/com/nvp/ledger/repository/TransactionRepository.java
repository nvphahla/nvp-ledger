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
import com.nvp.ledger.model.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// data access for transactions, every query is scoped to the owning user
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByUser_Id(Long userId); // all transactions for one user

    List<Transaction> findByUser_IdOrderByTransactionDateDesc(Long userId); // newest first

    Optional<Transaction> findByIdAndUser_Id(Long transactionId, Long userId); // checks ownership

    boolean existsByCategory_IdAndUser_Id(Long categoryId, Long userId); // checks category usage

    // retrieves transactions using any combination of optional filters
    @Query("""
        SELECT t FROM Transaction t
        WHERE t.user.id = :userId
        AND (:startDate IS NULL OR t.transactionDate >= :startDate)
        AND (:endDate IS NULL OR t.transactionDate <= :endDate)
        AND (:categoryId IS NULL OR t.category.id = :categoryId)
        AND (:minAmount IS NULL OR t.amount >= :minAmount)
        AND (:maxAmount IS NULL OR t.amount <= :maxAmount)
        ORDER BY t.transactionDate DESC
        """)
    List<Transaction> findFilteredTransactions(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("categoryId") Long categoryId,
            @Param("minAmount") BigDecimal minAmount,
            @Param("maxAmount") BigDecimal maxAmount);

    // calculates total expenses for a user's category within a date range
    @Query("""
        SELECT COALESCE(SUM(t.amount), 0)
        FROM Transaction t
        WHERE t.user.id = :userId
        AND t.category.id = :categoryId
        AND t.type = :type
        AND t.transactionDate >= :startDate
        AND t.transactionDate <= :endDate
        """)
    BigDecimal calculateCategorySpending(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("type") TransactionType type,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}