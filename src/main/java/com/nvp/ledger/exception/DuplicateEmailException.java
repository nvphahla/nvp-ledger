/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.exception;

/**
 *
 * @author Neo
 */
public class DuplicateEmailException extends RuntimeException {

    // Passes a readable message up to the parent exception class.
    public DuplicateEmailException(String message) {
        super(message);
    }
}
