/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.exception;

/**
 *
 * @author Neo
 */
// identifies a requested resource that does not exist or is not accessible
public class ResourceNotFoundException extends RuntimeException {

    // passes the explanation to the parent exception
    public ResourceNotFoundException(String message) {
        super(message);
    }
}