package com.shoppingcart.product.repository;

import com.shoppingcart.product.entity.Product;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.stream.Stream;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Override
    @EntityGraph(attributePaths = "category")
    @NonNull
    Page<Product> findAll(@NonNull Specification<Product> specification, @NonNull Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @NonNull
    @Query("select product from Product product")
    Stream<Product> findAllStream(Pageable pageable);

    Optional<Product> findByName(String name);
}
