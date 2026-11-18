/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.model;

/**
 *
 * @author Neo
 */

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// a category that groups income or expenses, each one belongs to a single User
@Entity
@Table(
        name = "Categories",
        uniqueConstraints = {
            // pairs CategoryID with UserID so other tables can reference both together (composite foreign key)
            @UniqueConstraint(
                    name = "UQ_Categories_CategoryID_UserID",
                    columnNames = {"CategoryID", "UserID"})
        })
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // sql server generates the id
    @Column(name = "CategoryID")
    private Long id;

    @ManyToOne(optional = false) // many categories, one owner
    @JoinColumn(name = "UserID", nullable = false)
    private User user;

    @Column(name = "CategoryName", nullable = false, length = 100) // e.g. Groceries or Salary
    private String categoryName;

    @Enumerated(EnumType.STRING) // saved as text (INCOME or EXPENSE) instead of a number
    @Column(name = "CategoryType", nullable = false, length = 20)
    private CategoryType categoryType;

    public Category() { // jpa needs a no-args constructor
    }

    // getters and setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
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