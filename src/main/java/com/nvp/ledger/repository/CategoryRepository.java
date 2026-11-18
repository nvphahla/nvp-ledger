/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.nvp.ledger.repository;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

// data access for categories, queries are scoped to the owning user
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUser_Id(Long userId); // all categories for one user

    Optional<Category> findByIdAndUser_Id(Long categoryId, Long userId); // only returns it if the user owns it
    
boolean existsByUser_IdAndCategoryName(Long userId, String categoryName); // checks whether this user already has a category with the same name

boolean existsByUser_IdAndCategoryNameAndIdNot(// checks for duplicate names during updates, excluding the current category
        Long userId, String categoryName,
        Long categoryId);
}
