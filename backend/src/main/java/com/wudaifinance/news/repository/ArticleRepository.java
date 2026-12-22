package com.wudaifinance.news.repository;

import com.wudaifinance.news.api.ArticleCategory;
import com.wudaifinance.news.entity.Article;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ArticleRepository extends JpaRepository<Article, Long> {
    boolean existsByUrlHash(String hash);

    @Query("""
            select a from Article a where a.category in :categories
              and (:q = '' or locate(:q, lower(a.title)) > 0 or locate(:q, lower(a.aiSummary)) > 0 or locate(:q, lower(a.excerpt)) > 0)
            order by a.publishedAt desc, a.id desc""")
    Page<Article> search(List<ArticleCategory> categories, String q, Pageable page);

    /** 提到某只证券的资讯：AI 标注的代码，或标题中出现公司名。 */
    @Query("""
            select a from Article a where locate(:symbolKey, a.symbols) > 0 or locate(lower(:name), lower(a.title)) > 0
            order by a.publishedAt desc, a.id desc""")
    List<Article> related(String symbolKey, String name, Pageable page);

    List<Article> findByAiStatusOrderByPublishedAtDesc(Article.AiStatus status, Pageable page);
}
