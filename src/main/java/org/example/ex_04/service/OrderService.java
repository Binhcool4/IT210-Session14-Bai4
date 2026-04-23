package org.example.ex_04.service;

import org.example.ex_04.model.Order;
import org.example.ex_04.model.Product;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {

    private final SessionFactory sessionFactory;

    public OrderService(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Transactional
    public String checkout(Long productId, Long userId, int quantity) {
        if (quantity <= 0) return "Số lượng không hợp lệ";
        Session session = sessionFactory.getCurrentSession();
        Product product = session.find(Product.class, productId);
        if (product == null) return "Sản phẩm không tồn tại";
        if (product.getStock() < quantity) return "Không đủ hàng";
        product.setStock(product.getStock() - quantity);
        Order order = new Order();
        order.setProductId(productId);
        order.setUserId(userId);
        order.setQuantity(quantity);
        order.setStatus("PENDING");
        order.setExpiredTime(LocalDateTime.now().plusMinutes(15));
        session.persist(order);
        return "Đã giữ hàng trong 15 phút";
    }

    @Transactional
    public String payOrder(Long orderId, Long userId) {
        Session session = sessionFactory.getCurrentSession();
        Order order = session.find(Order.class, orderId);
        if (order == null) return "Đơn không tồn tại";
        if (!order.getUserId().equals(userId)) return "Không có quyền thanh toán đơn này";
        if (!"PENDING".equals(order.getStatus())) return "Đơn không ở trạng thái chờ thanh toán";
        if (order.getExpiredTime().isBefore(LocalDateTime.now())) {
            releaseOneOrder(session, order);
            return "Đơn đã hết hạn, kho đã được hoàn";
        }
        order.setStatus("PAID");
        return "Thanh toán thành công";
    }
    @Transactional
    public String cancelOrder(Long orderId, Long userId) {
        Session session = sessionFactory.getCurrentSession();
        Order order = session.find(Order.class, orderId);
        if (order == null) return "Đơn không tồn tại";
        if (!order.getUserId().equals(userId)) return "Không có quyền hủy đơn này";
        if (!"PENDING".equals(order.getStatus())) return "Đơn không thể hủy";
        releaseOneOrder(session, order);
        return "Đã hủy đơn và hoàn kho";
    }
    @Transactional
    public int releaseExpiredOrders() {
        Session session = sessionFactory.getCurrentSession();
        List<Order> expiredOrders = session.createQuery(
                        "from Order o where o.status = :status and o.expiredTime <= :now",
                        Order.class)
                .setParameter("status", "PENDING")
                .setParameter("now", LocalDateTime.now())
                .getResultList();
        int released = 0;
        for (Order order : expiredOrders) {
            releaseOneOrder(session, order);
            released++;
        }
        return released;
    }
    private void releaseOneOrder(Session session, Order order) {
        Product product = session.find(Product.class, order.getProductId());
        if (product != null) {
            product.setStock(product.getStock() + order.getQuantity());
        }

        order.setStatus("CANCELLED");
    }
}
