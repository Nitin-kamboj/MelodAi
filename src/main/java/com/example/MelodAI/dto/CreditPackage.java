package com.example.MelodAI.dto;

import java.util.Map;

public record CreditPackage(String id, long priceCents, int credits) {
    public static final Map<String, CreditPackage> ALL = Map.of(
            "STARTER", new CreditPackage("STARTER", 1000, 10),
            "PRO",     new CreditPackage("PRO", 2000, 250)
    );
}
