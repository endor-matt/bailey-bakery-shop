package com.baileybakery.service;

import com.baileybakery.model.LoyaltyAccount;
import com.baileybakery.repository.LoyaltyAccountRepository;
import org.springframework.stereotype.Service;

@Service
public class LoyaltyTransferService {

    private final LoyaltyAccountRepository loyaltyAccountRepository;

    public LoyaltyTransferService(LoyaltyAccountRepository loyaltyAccountRepository) {
        this.loyaltyAccountRepository = loyaltyAccountRepository;
    }

    public void transferPoints(Long fromId, Long toId, int points) {
        LoyaltyAccount from = loyaltyAccountRepository.findById(fromId).orElseThrow();
        LoyaltyAccount to = loyaltyAccountRepository.findById(toId).orElseThrow();
        if (from.getPoints() >= points) {
            from.setPoints(from.getPoints() - points);
            to.setPoints(to.getPoints() + points);
            loyaltyAccountRepository.save(from);
            loyaltyAccountRepository.save(to);
        }
    }
}
