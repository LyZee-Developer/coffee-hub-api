package com.coffeehub.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.coffeehub.util.PaginationUtils.SortParam;
import org.junit.jupiter.api.Test;

class PaginationUtilsTest {

    @Test
    void parseSort_fieldOnly_isAscending() {
        assertThat(PaginationUtils.parseSort("email")).isEqualTo(new SortParam("email", false));
    }

    @Test
    void parseSort_withAsc_isAscending() {
        assertThat(PaginationUtils.parseSort("fullName,asc")).isEqualTo(new SortParam("fullName", false));
    }

    @Test
    void parseSort_withDesc_isDescending() {
        assertThat(PaginationUtils.parseSort("createdAt,desc")).isEqualTo(new SortParam("createdAt", true));
    }
}
