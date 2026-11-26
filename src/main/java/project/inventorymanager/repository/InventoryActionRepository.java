package project.inventorymanager.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import project.inventorymanager.forecasting.DemandPoint;
import project.inventorymanager.model.inventoryaction.InventoryAction;
import project.inventorymanager.model.inventoryaction.InventoryActionType;

public interface InventoryActionRepository extends JpaRepository<InventoryAction, Long> {
    @EntityGraph(attributePaths = {
            "product", "product.categories",
            "warehouse", "inventoryActionType"})
    Page<InventoryAction> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {
            "product", "product.categories",
            "warehouse", "inventoryActionType"})
    Optional<InventoryAction> findById(Long id);

    @EntityGraph(attributePaths = {"product", "warehouse", "inventoryActionType"})
    @Query("SELECT ia FROM InventoryAction ia "
            + "WHERE DATE(ia.createdAt) >= :fromDate "
            + "AND DATE(ia.createdAt) <= :toDate")
    List<InventoryAction> findAllByDates(
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("SELECT new project.inventorymanager.forecasting.DemandPoint("
            + "ia.product.id, ia.createdAt, ia.quantity) "
            + "FROM InventoryAction ia "
            + "WHERE ia.inventoryActionType.name = :typeName "
            + "AND ia.createdAt >= :fromDate AND ia.createdAt < :toDate")
    List<DemandPoint> findDemandPoints(
            @Param("typeName") InventoryActionType.InventoryActionTypeName typeName,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);

    @Query("SELECT new project.inventorymanager.forecasting.DemandPoint("
            + "ia.product.id, ia.createdAt, ia.quantity) "
            + "FROM InventoryAction ia "
            + "WHERE ia.inventoryActionType.name = :typeName "
            + "AND ia.product.id = :productId "
            + "AND ia.createdAt >= :fromDate AND ia.createdAt < :toDate")
    List<DemandPoint> findDemandPointsByProductId(
            @Param("typeName") InventoryActionType.InventoryActionTypeName typeName,
            @Param("productId") Long productId,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate);
}
