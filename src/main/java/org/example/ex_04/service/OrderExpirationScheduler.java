package org.example.ex_04.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderExpirationScheduler {

    private final OrderService orderService;

    public OrderExpirationScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelay = 60000) // mỗi 60s
    public void releaseExpiredOrdersJob() {
        orderService.releaseExpiredOrders();
    }
}
