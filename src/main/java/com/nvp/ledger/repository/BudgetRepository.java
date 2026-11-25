/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.repository;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.Budget;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// data access for budgets, queries are scoped to the owning user
public interface BudgetRepository extends JpaRepository<Budget, Long> {

    // Return all budgets for a user
    List<Budget> findByUser_Id(Long userId); // all budgets for one user

    // Return budgets for one user in a selected month and year
    List<Budget> findByUser_IdAndBudgetMonthAndBudgetYear(
            Long userId,
            Integer budgetMonth,
            Integer budgetYear);

    // Return a budget only when the user owns it
    Optional<Budget> findByIdAndUser_Id(Long budgetId, Long userId); // only returns it if the user owns it

    // Check whether this category already has a budget for the period
    boolean existsByUser_IdAndCategory_IdAndBudgetMonthAndBudgetYear(
            Long userId,
            Long categoryId,
            Integer budgetMonth,
            Integer budgetYear);

    // Check whether this user's budgets use the category
    boolean existsByUser_IdAndCategory_Id(Long userId, Long categoryId);

    // Lock the matching budget while its alert status is updated
   @Lock(LockModeType.PESSIMISTIC_WRITE)
   @Query("SELECT b FROM Budget b JOIN FETCH b.category WHERE b.user.id = :userId AND b.category.id = :categoryId AND b.budgetMonth = :month AND b.budgetYear = :year")
    Optional<Budget> findForAlertProcessing(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("month") Integer month,
            @Param("year") Integer year);
}
