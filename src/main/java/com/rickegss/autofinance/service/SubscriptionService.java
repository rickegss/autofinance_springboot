package com.rickegss.autofinance.service;

import com.rickegss.autofinance.dto.SubscriptionDTO;

import java.util.List;

public interface SubscriptionService {
    List<SubscriptionDTO> findAllByUser(String userEmail);
    SubscriptionDTO create(String userEmail, SubscriptionDTO dto);
    SubscriptionDTO update(Long id, String userEmail, SubscriptionDTO dto);
    SubscriptionDTO toggleActive(Long id, String userEmail);
    void delete(Long id, String userEmail);
}