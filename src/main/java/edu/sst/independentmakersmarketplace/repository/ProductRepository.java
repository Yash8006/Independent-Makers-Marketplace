package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Page<Product> findByOwner_Id(Long ownerId, Pageable pageable);

    @Query(value = "select distinct item from Product item join item.tags tag where lower(tag) = lower(:tag)",
            countQuery = "select count(distinct item.id) from Product item join item.tags tag where lower(tag) = lower(:tag)")
    Page<Product> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
