package com.shopstack.vendor;

import java.time.Instant;

public record VendorNotification(String id, String type, String title, String message, Instant createdAt) {}
