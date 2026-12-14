package com.ruoyi.credit.security;

import com.ruoyi.credit.domain.enums.RoleEnum;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.schema.Table;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DataScopeSqlHandlerTest {

    @Test
    void filtersStudentTableBySelfClassCollegeAndAll() {
        DataScopeResolver resolver = mock(DataScopeResolver.class);
        DataScopeSqlHandler handler = new DataScopeSqlHandler(resolver);
        Table student = new Table("student");

        when(resolver.current()).thenReturn(new ScopeInfo(100L, RoleEnum.STUDENT, DataScope.SELF, List.of(), null));
        Expression selfExpr = handler.getSqlSegment(student, null, "list");
        assertThat(selfExpr.toString()).isEqualTo("user_id = 100");

        when(resolver.current()).thenReturn(new ScopeInfo(200L, RoleEnum.TEACHER, DataScope.CLASS, List.of(1L, 2L), null));
        Expression classExpr = handler.getSqlSegment(student, null, "list");
        assertThat(classExpr.toString()).isEqualTo("class_id IN (1, 2)");

        when(resolver.current()).thenReturn(new ScopeInfo(200L, RoleEnum.TEACHER, DataScope.CLASS, List.of(), null));
        Expression emptyClassExpr = handler.getSqlSegment(student, null, "list");
        assertThat(emptyClassExpr.toString()).isEqualTo("1 = 0");

        when(resolver.current()).thenReturn(new ScopeInfo(300L, RoleEnum.COLLEGE_ADMIN, DataScope.COLLEGE, List.of(), 7L));
        Expression collegeExpr = handler.getSqlSegment(student, null, "list");
        assertThat(collegeExpr.toString()).isEqualTo("college_id = 7");

        when(resolver.current()).thenReturn(new ScopeInfo(1L, RoleEnum.SYSTEM_ADMIN, DataScope.ALL, List.of(), null));
        assertThat(handler.getSqlSegment(student, null, "list")).isNull();
    }

    @Test
    void skipsUnscopedTables() {
        DataScopeResolver resolver = mock(DataScopeResolver.class);
        DataScopeSqlHandler handler = new DataScopeSqlHandler(resolver);
        assertThat(handler.getSqlSegment(new Table("competition"), null, "list")).isNull();
    }
}
