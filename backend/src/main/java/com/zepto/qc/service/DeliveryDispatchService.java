package com.zepto.qc.service;

import com.zepto.qc.model.DeliveryPartner;
import com.zepto.qc.model.Order;
import com.zepto.qc.repository.DeliveryPartnerRepository;
import com.zepto.qc.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryDispatchService {

    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final OrderRepository orderRepository;

    @Transactional
    public void assignDeliveryPartner(long orderId, long darkStoreId) {
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("assignDeliveryPartner: order {} not found", orderId);
            return;
        }
        // Idempotent: already assigned (e.g. duplicate Kafka delivery) -> no-op.
        if (!order.getDeliveryPartnerIds().isEmpty()) {
            return;
        }

        List<DeliveryPartner> available = deliveryPartnerRepository
                .findByCurrentDarkStoreIdAndStatus(darkStoreId, DeliveryPartner.Status.AVAILABLE);

        if (available.isEmpty()) {
            log.warn("No available delivery partner at darkStoreId={} for order={}", darkStoreId, orderId);
            return;
        }

        DeliveryPartner chosen = available.get(0);
        chosen.setStatus(DeliveryPartner.Status.ON_DELIVERY);
        deliveryPartnerRepository.save(chosen);

        order.getDeliveryPartnerIds().add(chosen.getId());
        orderRepository.save(order);

        log.info("Assigned deliveryPartner={} to order={}", chosen.getId(), orderId);
    }
}
