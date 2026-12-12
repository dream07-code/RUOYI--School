package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.common.util.PageSupport;
import com.ruoyi.credit.domain.entity.OperationLog;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.vo.OperationLogVO;
import com.ruoyi.credit.mapper.OperationLogMapper;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.security.SecurityUtils;
import com.ruoyi.credit.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Service
public class OperationLogServiceImpl implements OperationLogService {

    /** operation_log.detail 为 VARCHAR(1000)，超长截断而非报错（留痕不应影响主流程）。 */
    private static final int DETAIL_MAX = 1000;

    private final OperationLogMapper operationLogMapper;
    private final UserMapper userMapper;

    public OperationLogServiceImpl(OperationLogMapper operationLogMapper, UserMapper userMapper) {
        this.operationLogMapper = operationLogMapper;
        this.userMapper = userMapper;
    }

    @Override
    public void record(String action, String targetType, Long targetId, String detail) {
        OperationLog entity = new OperationLog();
        Long operatorId = SecurityUtils.currentUserIdOrNull();
        entity.setOperatorId(operatorId);
        if (operatorId != null) {
            User operator = userMapper.selectById(operatorId);
            if (operator != null) {
                entity.setOperatorAccount(operator.getAccount());
                entity.setRole(operator.getRole() == null ? null : operator.getRole().name());
            }
        }
        entity.setAction(action);
        entity.setTargetType(targetType);
        entity.setTargetId(targetId);
        entity.setDetail(truncate(ExcelSupport.trimToNull(detail)));
        entity.setIp(clientIp());
        operationLogMapper.insert(entity);
    }

    /**
     * 分页查询操作日志
     * @param current
     * @param size
     * @param action
     * @param operatorAccount
     * @return
     */
    @Override
    public PageResult<OperationLogVO> page(long current, long size, String action, String operatorAccount) {
        // 分页查询
        Page<OperationLog> page = new Page<>(PageSupport.current(current), PageSupport.size(size));
        String actionFilter = ExcelSupport.trimToNull(action);
        String accountFilter = ExcelSupport.trimToNull(operatorAccount);
        IPage<OperationLog> result = operationLogMapper.selectPage(page, Wrappers.<OperationLog>lambdaQuery()
                .eq(actionFilter != null, OperationLog::getAction, actionFilter)
                .like(accountFilter != null, OperationLog::getOperatorAccount, accountFilter)
                .orderByDesc(OperationLog::getId));
        // 转换为 VO
        List<OperationLogVO> list = result.getRecords().stream()
                .map(l -> new OperationLogVO(l.getId(), l.getOperatorId(), l.getOperatorAccount(), l.getRole(),
                        l.getAction(), l.getTargetType(), l.getTargetId(), l.getDetail(), l.getIp(), l.getCreatedAt()))
                .toList();
        return new PageResult<>(list, result.getTotal(), result.getCurrent(), result.getSize());
    }

    private String truncate(String value) {
        if (value == null || value.length() <= DETAIL_MAX) {
            return value;
        }
        return value.substring(0, DETAIL_MAX);
    }

    /** 优先取代理链首个地址（X-Forwarded-For），无代理时取直连地址。 */
    private String clientIp() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
