/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.exception;

/**
 *
 * @author Neo
 */
public class DuplicateCategoryException extends RuntimeException {// identifies attempts to create or rename a category to an existing name
    public DuplicateCategoryException(String message) {
        super(message);
    }
}
