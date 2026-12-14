package com.shopora.catalog.repository;

import com.shopora.catalog.product.Comment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {

  List<Comment> findByProductId(Long productId);
}
