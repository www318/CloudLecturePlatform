package com.cloudlecture.platform.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TermQuery;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class UserSearchService {

    private final ElasticsearchClient elasticsearchClient;
    private final ObjectMapper objectMapper;

    private static final String INDEX_NAME = "users";

    @Autowired
    public UserSearchService(ElasticsearchClient elasticsearchClient, ObjectMapper objectMapper) {
        this.elasticsearchClient = elasticsearchClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 根据用户名搜索用户（支持前缀匹配）
     */
    public List<Map<String, Object>> searchByUsername(String keyword) {
        try {
            // 构建查询 - 搜索 username 字段前缀匹配
            String normalizedKeyword = keyword.toLowerCase().trim();

            BoolQuery.Builder boolBuilder = new BoolQuery.Builder();

            // 使用 prefix 查询实现前缀匹配
            boolBuilder.must(Query.of(q -> q
                .prefix(p -> p
                    .field("username")
                    .value(normalizedKeyword)
                )
            ));

            SearchRequest searchRequest = SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .query(boolBuilder.build()._toQuery())
                .size(20)
            );

            SearchResponse<Map> response = elasticsearchClient.search(searchRequest, Map.class);

            List<Map<String, Object>> results = new ArrayList<>();
            for (Hit<Map> hit : response.hits().hits()) {
                if (hit.source() != null) {
                    results.add(hit.source());
                }
            }

            System.out.println("[UserSearchService] Found " + results.size() + " results for keyword: " + normalizedKeyword);
            return results;
        } catch (Exception e) {
            System.err.println("Elastic Search error: " + e.getMessage());
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * 检查 Elastic Search 是否可用
     */
    public boolean isAvailable() {
        try {
            elasticsearchClient.ping();
            return true;
        } catch (Exception e) {
            System.err.println("Elastic Search not available: " + e.getMessage());
            return false;
        }
    }
}
