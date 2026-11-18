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

// outgoing category data, a safe copy for the client that leaves out the owning user
public class CategoryResponse {

    private Long id;
    private String categoryName;
    private CategoryType categoryType; // INCOME or EXPENSE, sent to the client as text

    public CategoryResponse() { // keeps the class easy to create and serialise
    }

    // builds a response from the values CategoryService reads off the entity
    public CategoryResponse(Long id, String categoryName, CategoryType categoryType) {
        this.id = id;
        this.categoryName = categoryName;
        this.categoryType = categoryType;
    }

    // getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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