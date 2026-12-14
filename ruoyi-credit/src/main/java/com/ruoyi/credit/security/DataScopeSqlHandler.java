package com.ruoyi.credit.security;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.StringJoiner;

/**
 * 数据范围 SQL 注入（spec/05-permission.md §2）：拦截器统一改写 WHERE，列表与单条读/写同源，
 * 越权数据在 SQL 层即不可见，不依赖各接口自行拼条件。
 *
 * <p>覆盖学生档案、申报和直接加分：
 * <ul>
 *   <li>{@code student}：学生档案（学生列表、导入归属校验）——按 user_id / class_id / college_id 直接过滤。</li>
 *   <li>{@code application}：申报记录（我的申报、三级审核队列、导出）——按 student_id 反查学生归属。</li>
 * </ul>
 */
@Component
public class DataScopeSqlHandler implements MultiDataPermissionHandler {

    private static final String STUDENT_TABLE = "student";
    private static final String APPLICATION_TABLE = "application";
    private static final String CREDIT_GRANT_TABLE = "student_credit_grant";
    /** 范围无法解析（未绑定学院的学院管理员、无班级的班主任）时的兜底：拒绝而非放行 */
    private static final String ALWAYS_FALSE = "1 = 0";
    private static final String STUDENT_ID_SUBQUERY = "SELECT id FROM student WHERE ";

    private final DataScopeResolver resolver;

    /**
     * 延迟注入：解析器依赖 Mapper，而 Mapper 依赖本 Handler 所在的 MybatisPlusInterceptor，
     * 立即注入会形成 Bean 循环。解析只在 SQL 执行时发生，代理足够。
     */
    public DataScopeSqlHandler(@Lazy DataScopeResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        // 先判表名再解析范围：未覆盖的表（user、competition…）无需触碰登录态，
        // 否则启动初始化、定时任务等非 Web 线程的查询会因无 Sa-Token 上下文而失败
        String tableName = table.getName().toLowerCase();
        if (!STUDENT_TABLE.equals(tableName) && !APPLICATION_TABLE.equals(tableName) && !CREDIT_GRANT_TABLE.equals(tableName)) {
            return null;
        }
        ScopeInfo info = resolver.current();
        if (info == null) {
            return null;
        }
        String alias = table.getAlias() == null ? null : table.getAlias().getName();
        String condition = STUDENT_TABLE.equals(tableName)
                ? studentCondition(info, alias)
                : applicationCondition(info, alias);
        return condition == null ? null : parse(condition);
    }

    /** 学生档案表：直接按本人 / 班级 / 学院过滤。返回 null 表示无需注入。 */
    private String studentCondition(ScopeInfo info, String alias) {
        return switch (info.scope()) {
            case ALL -> null;
            case SELF -> column(alias, "user_id") + " = " + info.userId();
            case CLASS -> info.classIds().isEmpty()
                    ? ALWAYS_FALSE
                    : column(alias, "class_id") + " IN (" + joinIds(info.classIds()) + ")";
            case COLLEGE -> info.collegeId() == null
                    ? ALWAYS_FALSE
                    : column(alias, "college_id") + " = " + info.collegeId();
        };
    }

    /**
     * 申报记录表：application 无学院/班级列，归属经 student_id 反查。
     * 内层 {@code student} 子查询同样会被本处理器改写，谓词冗余但结论一致。
     */
    private String applicationCondition(ScopeInfo info, String alias) {
        return switch (info.scope()) {
            case ALL -> null;
            case SELF -> column(alias, "student_id")
                    + " IN (" + STUDENT_ID_SUBQUERY + "user_id = " + info.userId() + ")";
            case CLASS -> info.classIds().isEmpty()
                    ? ALWAYS_FALSE
                    : column(alias, "student_id")
                            + " IN (" + STUDENT_ID_SUBQUERY + "class_id IN (" + joinIds(info.classIds()) + "))";
            case COLLEGE -> info.collegeId() == null
                    ? ALWAYS_FALSE
                    : column(alias, "student_id")
                            + " IN (" + STUDENT_ID_SUBQUERY + "college_id = " + info.collegeId() + ")";
        };
    }

    private String column(String alias, String name) {
        return alias == null ? name : alias + "." + name;
    }

    private String joinIds(List<Long> ids) {
        StringJoiner joiner = new StringJoiner(",");
        ids.forEach(id -> joiner.add(id.toString()));
        return joiner.toString();
    }

    private Expression parse(String condition) {
        try {
            return CCJSqlParserUtil.parseCondExpression(condition);
        } catch (JSQLParserException e) {
            throw new IllegalStateException("数据范围条件解析失败: " + condition, e);
        }
    }
}
