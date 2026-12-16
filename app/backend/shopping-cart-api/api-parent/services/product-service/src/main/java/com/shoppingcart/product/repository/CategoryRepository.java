package com.shoppingcart.product.repository;

import com.shoppingcart.product.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Page<Category> findByActive(Integer active, Pageable pageable);

    Optional<Category> findBySlug(String slug);
}
