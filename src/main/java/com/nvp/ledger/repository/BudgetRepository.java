/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.nvp.ledger.repository;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.Budget;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// data access for budgets, queries are scoped to the owning user
 public interface BudgetRepository extends JpaRepository<Budget, Long> {

   List<Budget> findByUser_Id(Long userId); // all budgets for one user

   List<Budget> findByUser_IdAndBudgetMonthAndBudgetYear( // budgets for one user in a given month and year
            Long userId,
            Integer budgetMonth,
            Integer budgetYear);

   Optional<Budget> findByIdAndUser_Id(Long budgetId, Long userId); // only returns it if the user owns it

   boolean existsByUser_IdAndCategory_IdAndBudgetMonthAndBudgetYear( // used to block a second budget for the same category and month
            Long userId,
            Long categoryId,
            Integer budgetMonth,
            Integer budgetYear);
   
   boolean existsByUser_IdAndCategory_Id(Long userId, Long categoryId); // checks whether this user's budgets are using a specific category
 }