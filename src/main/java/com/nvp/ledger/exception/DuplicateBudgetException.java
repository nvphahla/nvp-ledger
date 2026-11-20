/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.exception;

/**
 *
 * @author Neo
 */
// thrown when a budget already exists for the same category, month and year
public class DuplicateBudgetException extends RuntimeException {
    public DuplicateBudgetException(String message) { // message is what the client sees in the error response
       super(message);
    }
}
