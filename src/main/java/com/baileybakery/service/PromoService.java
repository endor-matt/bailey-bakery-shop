package com.baileybakery.service;

import com.baileybakery.model.PromoCode;
import com.baileybakery.repository.OrderRepository;
import com.baileybakery.repository.PromoCodeRepository;
import org.springframework.stereotype.Service;

@Service
public class PromoService {

    private final PromoCodeRepository promoRepository;
    private final OrderRepository orderRepository;

    public PromoService(PromoCodeRepository promoRepository, OrderRepository orderRepository) {
        this.promoRepository = promoRepository;
        this.orderRepository = orderRepository;
    }

    public void redeemPromo(String code, Long orderId) {
        PromoCode promo = promoRepository.findByCode(code).orElseThrow();
        if (promo.getUsesRemaining() > 0) {
            var order = orderRepository.findById(orderId).orElseThrow();
            order.setTotal(order.getTotal() * (1 - promo.getDiscountPercent() / 100.0));
            orderRepository.save(order);
            promo.setUsesRemaining(promo.getUsesRemaining() - 1);
            promoRepository.save(promo);
        }
    }
}
