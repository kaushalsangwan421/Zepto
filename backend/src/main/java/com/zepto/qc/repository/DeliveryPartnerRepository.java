package com.zepto.qc.repository;

import com.zepto.qc.model.DeliveryPartner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryPartnerRepository extends JpaRepository<DeliveryPartner, Long> {
    List<DeliveryPartner> findByCurrentDarkStoreIdAndStatus(Long darkStoreId, DeliveryPartner.Status status);
}
