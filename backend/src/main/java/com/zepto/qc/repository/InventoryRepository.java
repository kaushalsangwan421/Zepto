package com.zepto.qc.repository;

import com.zepto.qc.model.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByDarkStoreIdAndSku(Long darkStoreId, Integer sku);

    List<Inventory> findByDarkStoreId(Long darkStoreId);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inventory i where i.darkStoreId = :darkStoreId and i.sku = :sku")
    Optional<Inventory> findForUpdate(@Param("darkStoreId") Long darkStoreId, @Param("sku") Integer sku);

    List<Inventory> findByDarkStoreIdAndQuantityLessThanEqual(Long darkStoreId, int threshold);
}
