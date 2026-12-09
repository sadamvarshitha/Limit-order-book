package com.nexus.lob.engine;
/** Prices are in paise (1 rupee = 100) so we never use floating point for money. */
public record Trade(long id, String symbol, long price, long quantity,
                    long buyOrderId, long sellOrderId, long timestampNanos) {}
