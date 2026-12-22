package com.wudaifinance.news.api;

import java.util.List;

public interface News {

    /** 最近的资讯，新的在前。 */
    List<ArticleResponse> latest(int limit);

    /** 提到某只证券的最近十条资讯。证券不存在时抛出 NotFoundException。 */
    List<ArticleResponse> related(Long instrumentId);
}
