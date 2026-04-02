package com.baileybakery.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;

@Service
public class SearchService {

    private static final Logger logger = LogManager.getLogger(SearchService.class);

    public void logSearch(String userInput) {
        logger.info("User searched for: " + userInput);
    }

    public void logOrderEvent(String orderId, String event) {
        logger.info("Order " + orderId + " event: " + event);
    }
}
