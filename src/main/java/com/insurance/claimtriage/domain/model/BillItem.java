package com.insurance.claimtriage.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BillItem(String providerName, String billNumber, LocalDate billDate, BigDecimal totalAmount,
                       List<LineItem> lineItems) {

    public List<LineItem> lineItemsOrEmpty() {
        return lineItems == null ? List.of() : lineItems;
    }
}
