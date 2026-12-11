package com.ims.product.service.impl;

import org.springframework.stereotype.Component;

import com.ims.product.service.ProductActivePlanChecker;

@Component
public class NoActivePlansChecker implements ProductActivePlanChecker {

    @Override
    public boolean hasActivePlans(Long productId) {
        /*
         * IMS-309 onward will introduce the Plan entity and repository.
         * Replace this implementation with a real database check when
         * the Plan module is implemented.
         */
        return false;
    }
}