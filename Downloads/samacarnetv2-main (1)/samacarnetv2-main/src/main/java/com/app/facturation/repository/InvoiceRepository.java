package com.app.facturation.repository;

import com.app.facturation.model.Invoice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    
    @EntityGraph(attributePaths = {"items", "createdBy"})
    @org.springframework.data.jpa.repository.Query("SELECT i FROM Invoice i WHERE i.store.id = :storeId " +
            "AND i.createdAt BETWEEN :start AND :end " +
            "AND (:search IS NULL OR i.invoiceNumber LIKE %:search% OR i.clientName LIKE %:search%) " +
            "AND (:vendeur IS NULL OR i.createdBy.phoneNumber LIKE %:vendeur%)")
    List<Invoice> findDashboardInvoices(@org.springframework.data.repository.query.Param("storeId") Long storeId, 
                                        @org.springframework.data.repository.query.Param("start") LocalDateTime start, 
                                        @org.springframework.data.repository.query.Param("end") LocalDateTime end, 
                                        @org.springframework.data.repository.query.Param("search") String search, 
                                        @org.springframework.data.repository.query.Param("vendeur") String vendeur);

    @EntityGraph(attributePaths = {"store", "items"})
    @org.springframework.data.jpa.repository.Query("SELECT i FROM Invoice i WHERE i.id = :id")
    Optional<Invoice> findByIdWithDetails(@org.springframework.data.repository.query.Param("id") Long id);
}
