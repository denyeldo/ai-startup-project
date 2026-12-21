package com.example.demo.util;

import com.example.demo.dto.MetadataFilter;

import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;

import java.util.ArrayList;
import java.util.List;

public final class MetadataFilterUtil {

    private MetadataFilterUtil() {
    }

    public static Filter.Expression build(
            MetadataFilter filters) {

        if (filters == null) {
            return null;
        }

        FilterExpressionBuilder builder =
                new FilterExpressionBuilder();

        List<FilterExpressionBuilder.Op> conditions =
                new ArrayList<>();

        if (hasValue(filters.tenantId())) {
            conditions.add(
                    builder.eq(
                            "tenantId",
                            filters.tenantId()
                    )
            );
        }

        if (hasValue(filters.category())) {
            conditions.add(
                    builder.eq(
                            "category",
                            filters.category()
                    )
            );
        }

        if (hasValue(filters.country())) {
            conditions.add(
                    builder.eq(
                            "country",
                            filters.country()
                    )
            );
        }

        if (hasValue(filters.department())) {
            conditions.add(
                    builder.eq(
                            "department",
                            filters.department()
                    )
            );
        }

        if (filters.version() != null) {
            conditions.add(
                    builder.eq(
                            "version",
                            filters.version()
                    )
            );
        }

        if (hasValue(filters.status())) {
            conditions.add(
                    builder.eq(
                            "status",
                            filters.status()
                    )
            );
        }

        if (hasValue(filters.classification())) {
            conditions.add(
                    builder.eq(
                            "classification",
                            filters.classification()
                    )
            );
        }

        if (conditions.isEmpty()) {
            return null;
        }

        FilterExpressionBuilder.Op expression =
                conditions.getFirst();

        for (int i = 1; i < conditions.size(); i++) {

            expression = builder.and(
                    expression,
                    conditions.get(i)
            );
        }

        return expression.build();
    }

    private static boolean hasValue(String value) {

        return value != null && !value.isBlank();
    }
}