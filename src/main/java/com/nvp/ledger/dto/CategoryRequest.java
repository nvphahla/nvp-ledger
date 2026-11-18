/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;

/**
 *
 * @author Neo
 */
import com.nvp.ledger.model.CategoryType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// incoming data for creating a category, the annotations are checked when the controller uses @Valid
public class CategoryRequest {

    @NotBlank(message = "Category name is required.") // rejects null, empty and whitespace only
    @Size(max = 100, message = "Category name cannot exceed 100 characters.") // matches the column length
    private String categoryName;

    @NotNull(message = "Category type must be selected.") // INCOME or EXPENSE, anything else fails to parse
    private CategoryType categoryType;

    // getters and setters

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public CategoryType getCategoryType() {
        return categoryType;
    }

    public void setCategoryType(CategoryType categoryType) {
        this.categoryType = categoryType;
    }
}