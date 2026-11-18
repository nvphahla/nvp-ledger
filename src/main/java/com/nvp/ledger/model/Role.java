/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.model;

/**
 *
 * @author Neo
 */

// access level of an account, stored as text in the Users table
public enum Role {
    USER, // normal user, manages their own financial records
    ADMIN // can see aggregate stats only, never individual transactions
}