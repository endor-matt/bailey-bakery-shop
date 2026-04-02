package com.baileybakery.controller;

import com.baileybakery.repository.LoyaltyAccountRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loyalty")
public class LoyaltyController {

    private final LoyaltyAccountRepository loyaltyAccountRepository;

    public LoyaltyController(LoyaltyAccountRepository loyaltyAccountRepository) {
        this.loyaltyAccountRepository = loyaltyAccountRepository;
    }

    @GetMapping("/{accountId}/balance")
    public int getBalance(@PathVariable Long accountId) {
        return loyaltyAccountRepository.findById(accountId).orElseThrow().getPoints();
    }
}
