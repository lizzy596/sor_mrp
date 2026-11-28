package org.example.sor_mrp.shared.configuration.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcPaginationHelper {

  private static final int DEFAULT_PAGE_SIZE = 10;
  private static final int MAX_PAGE_SIZE = 100;

  public static <T> PaginatedResult<T> paginate(
          NamedParameterJdbcTemplate jdbcTemplate,
          String tableName,
          Map<String, String> filters,
          String search,
          List<String> searchableColumns,
          List<String> allowedColumns,
          int page,
          int size,
          String sortBy,
          String sortDir,
          RowMapper<T> rowMapper) {

    int safePage = Math.max(0, page);
    int safeSize = (size <= 0) ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

    StringBuilder whereClause = new StringBuilder(" WHERE 1=1");
    MapSqlParameterSource params = new MapSqlParameterSource();

    // 1. Dynamic equality filters on allow-listed columns
    if (filters != null && allowedColumns != null) {
      int filterIdx = 0;
      for (Map.Entry<String, String> entry : filters.entrySet()) {
        String field = entry.getKey();
        String value = entry.getValue();
        if (field != null
                && value != null
                && !value.isBlank()
                && allowedColumns.contains(field)) {
          String paramName = "filter_" + filterIdx++;
          whereClause.append(" AND ").append(field).append(" = :").append(paramName);
          params.addValue(paramName, value);
        }
      }
    }

    // 2. Global case-insensitive search across allow-listed searchable columns
    if (search != null
            && !search.isBlank()
            && searchableColumns != null
            && !searchableColumns.isEmpty()
            && allowedColumns != null) {
      List<String> searchClauses = new ArrayList<>();
      String searchPattern = "%" + search.trim().toLowerCase() + "%";

      int searchIdx = 0;
      for (String col : searchableColumns) {
        if (col != null && allowedColumns.contains(col)) {
          String paramName = "search_" + searchIdx++;
          searchClauses.add("LOWER(" + col + ") LIKE :" + paramName);
          params.addValue(paramName, searchPattern);
        }
      }

      if (!searchClauses.isEmpty()) {
        whereClause.append(" AND (").append(String.join(" OR ", searchClauses)).append(")");
      }
    }

    // 3. Total matching count
    String countSql = "SELECT COUNT(*) FROM " + tableName + whereClause;
    Long totalCount = jdbcTemplate.queryForObject(countSql, params, Long.class);
    long totalResults = totalCount != null ? totalCount : 0L;

    // 4. Deterministic sorting + pagination
    StringBuilder dataSql = new StringBuilder("SELECT * FROM " + tableName + whereClause);
    if (sortBy != null && allowedColumns != null && allowedColumns.contains(sortBy)) {
      String direction = "DESC".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
      dataSql.append(" ORDER BY ").append(sortBy).append(" ").append(direction);
      if (!"id".equals(sortBy) && allowedColumns.contains("id")) {
        dataSql.append(", id ASC");
      }
    } else {
      dataSql.append(" ORDER BY id ASC");
    }

    dataSql.append(" LIMIT :limit OFFSET :offset");
    params.addValue("limit", safeSize);
    params.addValue("offset", safePage * safeSize);

    // 5. Execute query
    List<T> results = jdbcTemplate.query(dataSql.toString(), params, rowMapper);
    int totalPages = totalResults == 0 ? 0 : (int) Math.ceil((double) totalResults / safeSize);

    return new PaginatedResult<>(results, totalResults, totalPages, safePage + 1, safeSize);
  }

  public record PaginatedResult<T>(
          List<T> results, long totalResults, int totalPages, int page, int limit) {}
}

//package org.example.sor_mrp.shared.configuration.utils;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Map;
//import org.springframework.jdbc.core.RowMapper;
//import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
//import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
//import org.springframework.stereotype.Component;
//
//@Component
//public class JdbcPaginationHelper {
//
//  public static <T> PaginatedResult<T> paginate(
//      NamedParameterJdbcTemplate jdbcTemplate,
//      String tableName,
//      Map<String, String> filters,
//      String search,
//      List<String> searchableColumns,
//      List<String> allowedColumns,
//      int page,
//      int size,
//      String sortBy,
//      String sortDir,
//      RowMapper<T> rowMapper) {
//    StringBuilder sql = new StringBuilder("SELECT * FROM " + tableName + " WHERE 1=1");
//    StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM " + tableName + " WHERE 1=1");
//    MapSqlParameterSource params = new MapSqlParameterSource();
//
//    // 1. Dynamic property filters (e.g., role = 'user')
//    if (filters != null) {
//      int i = 0;
//      for (Map.Entry<String, String> entry : filters.entrySet()) {
//        String field = entry.getKey();
//        String value = entry.getValue();
//        if (value != null && !value.isBlank() && allowedColumns.contains(field)) {
//          String paramName = "filter_" + i;
//          sql.append(" AND ").append(field).append(" = :").append(paramName);
//          countSql.append(" AND ").append(field).append(" = :").append(paramName);
//          params.addValue(paramName, value);
//          i++;
//        }
//      }
//    }
//
//    // 2. Global search across searchable columns
//    if (search != null
//        && !search.isBlank()
//        && searchableColumns != null
//        && !searchableColumns.isEmpty()) {
//      sql.append(" AND (");
//      countSql.append(" AND (");
//      List<String> searchClauses = new ArrayList<>();
//      String searchPattern = "%" + search.toLowerCase() + "%";
//
//      int j = 0;
//      for (String col : searchableColumns) {
//        if (allowedColumns.contains(col)) {
//          String paramName = "search_" + j;
//          searchClauses.add("LOWER(" + col + ") LIKE :" + paramName);
//          params.addValue(paramName, searchPattern);
//          j++;
//        }
//      }
//
//      sql.append(String.join(" OR ", searchClauses));
//      countSql.append(String.join(" OR ", searchClauses));
//      sql.append(")");
//      countSql.append(")");
//    }
//
//    // 3. Get total count
//    Long totalResults = jdbcTemplate.queryForObject(countSql.toString(), params, Long.class);
//    if (totalResults == null) totalResults = 0L;
//
//    // 4. Sorting & Pagination (LIMIT / OFFSET)
//    if (sortBy != null && allowedColumns.contains(sortBy)) {
//      String direction = "DESC".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
//      sql.append(" ORDER BY ").append(sortBy).append(" ").append(direction);
//    } else {
//      sql.append(" ORDER BY id ASC"); // Fallback default sorting
//    }
//
//    sql.append(" LIMIT :limit OFFSET :offset");
//    params.addValue("limit", size);
//    params.addValue("offset", page * size);
//
//    // 5. Execute query
//    List<T> results = jdbcTemplate.query(sql.toString(), params, rowMapper);
//
//    int totalPages = (int) Math.ceil((double) totalResults / size);
//
//    return new PaginatedResult<>(results, totalResults, totalPages, page + 1, size);
//  }
//
//  public record PaginatedResult<T>(
//      List<T> results, long totalResults, int totalPages, int page, int limit) {}
//}
