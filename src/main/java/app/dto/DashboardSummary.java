package app.dto;

public record DashboardSummary(long products, long lowStockProducts, long suppliers,
                               long pendingRequests, long approvedRequests, long receivedRequests) {}
