package com.wudaifinance.news.repository;

import com.wudaifinance.news.entity.FeedSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedSourceRepository extends JpaRepository<FeedSource, Long> {
    List<FeedSource> findByEnabledTrue();

    List<FeedSource> findAllByOrderById();

    boolean existsByUrl(String url);
}
