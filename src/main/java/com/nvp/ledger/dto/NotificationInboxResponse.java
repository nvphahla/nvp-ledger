/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.nvp.ledger.dto;
/**
 *
 * @author Neo
 */

import java.util.List;

public record NotificationInboxResponse(long unreadCount, List<NotificationResponse> notifications) { }
