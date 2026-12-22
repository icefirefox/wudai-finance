package com.wudaifinance.repository;

import com.wudaifinance.entity.FeedSource;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedSourceRepository extends JpaRepository<FeedSource, Long> {
    List<FeedSource> findByEnabledTrue();

    List<FeedSource> findAllByOrderById();

    boolean existsByUrl(String url);
}
