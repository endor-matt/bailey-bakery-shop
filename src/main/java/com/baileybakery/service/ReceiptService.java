package com.baileybakery.service;

import com.baileybakery.model.Order;
import com.baileybakery.model.Receipt;
import org.springframework.stereotype.Service;

@Service
public class ReceiptService {

    public String generateReceipt(Order order) {
        return "<receipt><customer>" + order.getCustomerName() + "</customer>"
             + "<total>" + order.getTotal() + "</total></receipt>";
    }

    public Receipt generate(String cardLast4, String email) {
        return new Receipt("ORD-" + System.currentTimeMillis(), email, cardLast4, 0.0);
    }
}
