package com.ruoyi.credit.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.common.result.PageResult;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.common.util.PageSupport;
import com.ruoyi.credit.common.util.TemplateImportListener;
import com.ruoyi.credit.domain.dto.CompetitionQuery;
import com.ruoyi.credit.domain.dto.CompetitionRequest;
import com.ruoyi.credit.domain.entity.Competition;
import com.ruoyi.credit.domain.enums.CompetitionLevelEnum;
import com.ruoyi.credit.domain.enums.CompetitionTypeEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.domain.excel.CompetitionImportRow;
import com.ruoyi.credit.domain.vo.CompetitionVO;
import com.ruoyi.credit.domain.vo.ImportResultVO;
import com.ruoyi.credit.mapper.CompetitionMapper;
import com.ruoyi.credit.service.CompetitionService;
import com.ruoyi.credit.service.OperationLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CompetitionServiceImpl implements CompetitionService {

    private static final Logger log = LoggerFactory.getLogger(CompetitionServiceImpl.class);

    /** 附件4 原样四列（第 1 行标题、第 2 行表头，故读取时 headRowNumber(2)）。 */
    private static final List<String> REQUIRED_HEADERS = List.of("序号", "竞赛名称", "主办单位", "级别");
    /** 附件4 无竞赛类型列，允许导入时附加该列以指定归属。 */
    private static final List<String> OPTIONAL_HEADERS = List.of("竞赛类型");
    private static final int HEAD_ROW_NUMBER = 2;
    private static final int NAME_MAX = 500;
    private static final int ORG_MAX = 200;

    private final CompetitionMapper competitionMapper;
    private final OperationLogService operationLogService;
    private final TransactionTemplate transactionTemplate;

    public CompetitionServiceImpl(CompetitionMapper competitionMapper,
                                  OperationLogService operationLogService,
                                  TransactionTemplate transactionTemplate) {
        this.competitionMapper = competitionMapper;
        this.operationLogService = operationLogService;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * 分页查询竞赛列表
     * @param query
     * @return
     */
    @Override
    public PageResult<CompetitionVO> page(CompetitionQuery query) {
        // MyBatis-Plus 分页参数从 1 开始，PageSupport 从 0 开始
        Page<Competition> page = new Page<>(PageSupport.current(query.getPage()), PageSupport.size(query.getSize()));
        String type = ExcelSupport.trimToNull(query.getType());
        String level = ExcelSupport.trimToNull(query.getLevel());
        String status = ExcelSupport.trimToNull(query.getStatus());
        String keyword = ExcelSupport.trimToNull(query.getKeyword());
        // 条件为 false 时 MyBatis-Plus 仍会求值实参，故先按需解析，避免 parseLevel(null)
        CompetitionLevelEnum levelFilter = level == null ? null : parseLevel(level);
        StatusEnum statusFilter = status == null ? null : parseStatus(status);

        // 查询条件：竞赛类型、级别、状态、名称/主办单位模糊匹配
        IPage<Competition> result = competitionMapper.selectPage(page, Wrappers.<Competition>lambdaQuery()
                .eq(type != null, Competition::getType, type)
                .eq(levelFilter != null, Competition::getLevel, levelFilter)
                .eq(statusFilter != null, Competition::getStatus, statusFilter)
                .and(keyword != null, w -> w
                        .like(Competition::getName, keyword)
                        .or()
                        .like(Competition::getOrg, keyword))
                .orderByAsc(Competition::getType)
                .orderByAsc(Competition::getId));
        return new PageResult<>(result.getRecords().stream().map(this::toVO).toList(),
                result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * 新增竞赛
     * @param request
     * @return
     */
    @Override
    @Transactional
    public CompetitionVO create(CompetitionRequest request) {
        // 竞赛名称唯一性校验（不区分大小写、前后空格），避免重复导入覆盖人工归属
        String name = request.getName().trim();
        // MyBatis-Plus exists() 仅支持大小写敏感的数据库，需在应用层 trim() 后再判断
        if (competitionMapper.exists(Wrappers.<Competition>lambdaQuery().eq(Competition::getName, name))) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "竞赛名称已存在：" + name);
        }
        // 创建新竞赛，默认状态为 ACTIVE
        Competition entity = new Competition();
        apply(entity, request);
        entity.setStatus(StatusEnum.ACTIVE);
        competitionMapper.insert(entity);
        operationLogService.record("COMPETITION_CREATE", "COMPETITION", entity.getId(), "新增竞赛：" + name);
        return toVO(entity);
    }

    /**
     * 修改竞赛
     * @param id
     * @param request
     * @return
     */
    @Override
    @Transactional
    public CompetitionVO update(Long id, CompetitionRequest request) {
        // 竞赛名称唯一性校验（不区分大小写、前后空格），避免重复导入覆盖人工归属
        Competition entity = require(id);
        String name = request.getName().trim();
        if (competitionMapper.exists(Wrappers.<Competition>lambdaQuery()
                .eq(Competition::getName, name)
                .ne(Competition::getId, id))) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "竞赛名称已存在：" + name);
        }
        // 更新竞赛信息，状态不允许修改
        apply(entity, request);
        competitionMapper.updateById(entity);
        operationLogService.record("COMPETITION_UPDATE", "COMPETITION", id, "修改竞赛：" + name);
        return toVO(entity);
    }

    /**
     * 停用竞赛
     * @param id
     * @param reason
     */
    @Override
    @Transactional
    public void disable(Long id, String reason) {
        // 停用竞赛后，仍允许查询和导入，但不允许新增或修改
        Competition entity = require(id);
        // 避免重复停用记录日志
        if (entity.getStatus() == StatusEnum.DISABLED) {
            return;
        }
        // 停用竞赛，记录操作日志
        entity.setStatus(StatusEnum.DISABLED);
        competitionMapper.updateById(entity);
        operationLogService.record("COMPETITION_DISABLE", "COMPETITION", id,
                "停用竞赛：" + entity.getName() + detailSuffix(reason));
    }

    /**
     * 启用竞赛
     * @param file
     * @return
     */
    @Override
    public ImportResultVO importExcel(MultipartFile file) {
        // 附件4 竞赛名单导入：按名称为键更新或新增，已有记录沿用其竞赛类型（未显式指定时），避免重复导入覆盖人工归属
        TemplateImportListener<CompetitionImportRow> listener =
                new TemplateImportListener<>(REQUIRED_HEADERS, OPTIONAL_HEADERS);
        // 读取 Excel 文件，按行回调 listener
        try (InputStream inputStream = file.getInputStream()) {
            EasyExcel.read(inputStream, CompetitionImportRow.class, listener)
                    .headRowNumber(HEAD_ROW_NUMBER)
                    .sheet()
                    .doRead();
        } catch (IOException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "导入文件读取失败");
        }
        List<TemplateImportListener.Row<CompetitionImportRow>> rows = listener.rows();

        // 处理每一行数据，统计导入结果
        ImportResultVO result = new ImportResultVO();
        Set<String> seenInFile = new HashSet<>();
        for (TemplateImportListener.Row<CompetitionImportRow> row : rows) {
            CompetitionImportRow data = row.data();
            // 附件4 的 * 标注「全国竞赛排行榜/绩效考核赛事」，落库时并入 is_key 并从名称剔除
            String rawName = ExcelSupport.trimToNull(data.getName());
            boolean isKey = rawName != null && rawName.endsWith("*");
            String name = isKey ? ExcelSupport.trimToNull(rawName.substring(0, rawName.length() - 1)) : rawName;
            String level = ExcelSupport.trimToNull(data.getLevel());
            String type = ExcelSupport.trimToNull(data.getType());
            String org = ExcelSupport.trimToNull(data.getOrg());

            // 附件4 末尾「备注：*表示…」等说明行：无名称也无级别，非数据行，不计入导入结果
            if (name == null && level == null) {
                continue;
            }
            result.countRow();
            // 校验每行数据，若不合法则记录错误并跳过
            String invalid = validate(name, level, type, org, seenInFile);
            if (invalid != null) {
                result.addError(row.excelRow(), name, invalid);
                continue;
            }
            seenInFile.add(name);
            // 事务内更新或新增竞赛，避免重复导入覆盖人工归属
            try {
                transactionTemplate.executeWithoutResult(status ->
                        upsert(name, type, CompetitionLevelEnum.fromValue(level), org, isKey));
                result.countSuccess();
            } catch (Exception e) {
                log.warn("竞赛导入失败：第 {} 行，名称 {}", row.excelRow(), name, e);
                result.addError(row.excelRow(), name, "导入失败：" + rootMessage(e));
            }
        }
        // 记录操作日志，统计导入结果
        operationLogService.record("COMPETITION_IMPORT", "COMPETITION", null,
                "导入竞赛名单：成功 " + result.getSuccess() + " / 失败 " + result.getFailed());
        return result;
    }

    /** @return 错误提示，通过校验返回 null */
    /**
     * 校验竞赛导入行数据
     * @param name
     * @param level
     * @param type
     * @param org
     * @param seenInFile
     * @return
     */
    private String validate(String name, String level, String type, String org, Set<String> seenInFile) {
        if (name == null || level == null) {
            return "竞赛名称与级别均不能为空";
        }
        if (name.length() > NAME_MAX) {
            return "竞赛名称长度不能超过 " + NAME_MAX;
        }
        if (org != null && org.length() > ORG_MAX) {
            return "主办单位长度不能超过 " + ORG_MAX;
        }
        if (type != null && !CompetitionTypeEnum.isValid(type)) {
            return "竞赛类型不合法：" + type;
        }
        try {
            CompetitionLevelEnum.fromValue(level);
        } catch (IllegalArgumentException e) {
            return "竞赛级别不合法：" + level;
        }
        if (seenInFile.contains(name)) {
            return "文件内竞赛名称重复：" + name;
        }
        return null;
    }


    /** 以名称为键更新或新增：已有记录沿用其竞赛类型（未显式指定时），避免重复导入覆盖人工归属。 */
    /**
     * 更新或新增竞赛记录
     * @param name
     * @param type
     * @param level
     * @param org
     * @param isKey
     */
    private void upsert(String name, String type, CompetitionLevelEnum level, String org, boolean isKey) {
        // 以名称为键更新或新增，已有记录沿用其竞赛类型（未显式指定时），避免重复导入覆盖人工归属
        Competition existing = competitionMapper.selectOne(Wrappers.<Competition>lambdaQuery()
                .eq(Competition::getName, name));
        // 若已有记录存在，则沿用其竞赛类型（未显式指定时），避免重复导入覆盖人工归属
        Competition entity = existing == null ? new Competition() : existing;
        entity.setName(name);
        if (type != null) {
            entity.setType(type);
        } else if (existing == null) {
            entity.setType(CompetitionTypeEnum.MAJOR.value());
        }
        entity.setLevel(level);
        entity.setOrg(org);
        entity.setIsKey(isKey);
        entity.setStatus(StatusEnum.ACTIVE);
        if (existing == null) {
            competitionMapper.insert(entity);
        } else {
            competitionMapper.updateById(entity);
        }
    }

    /**
     * 应用请求数据到实体
     * @param entity
     * @param request
     */
    private void apply(Competition entity, CompetitionRequest request) {
        // 竞赛类型必须合法，避免导入时附加的 type 列被误用
        String type = request.getType().trim();
        if (!CompetitionTypeEnum.isValid(type)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "竞赛类型不合法：" + type);
        }
        entity.setName(request.getName().trim());
        entity.setType(type);
        entity.setLevel(parseLevel(request.getLevel().trim()));
        entity.setOrg(ExcelSupport.trimToNull(request.getOrg()));
        entity.setIsKey(request.getIsKey() != null && request.getIsKey());
    }

    /**
     * 根据 ID 查询竞赛，若不存在则抛出异常
     * @param id
     * @return
     */
    private Competition require(Long id) {
        Competition entity = competitionMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "竞赛不存在：" + id);
        }
        return entity;
    }

    /**
     * 解析竞赛级别枚举，若不合法则抛出异常
     * @param level
     * @return
     */
    private CompetitionLevelEnum parseLevel(String level) {
        try {
            return CompetitionLevelEnum.fromValue(level);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "竞赛级别不合法：" + level);
        }
    }

    /**
     * 解析状态枚举，若不合法则抛出异常
     * @param status
     * @return
     */
    private StatusEnum parseStatus(String status) {
        try {
            return StatusEnum.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法：" + status);
        }
    }

    /**
     * 将实体转换为 VO
     * @param entity
     * @return
     */
    private CompetitionVO toVO(Competition entity) {
        return new CompetitionVO(entity.getId(), entity.getName(), entity.getType(),
                entity.getLevel() == null ? null : entity.getLevel().value(),
                entity.getOrg(), entity.getIsKey(),
                entity.getStatus() == null ? null : entity.getStatus().name());
    }

    /**
     * 生成停用竞赛操作日志的原因后缀
     * @param reason
     * @return
     */
    private String detailSuffix(String reason) {
        String trimmed = ExcelSupport.trimToNull(reason);
        return trimmed == null ? "" : "；原因：" + trimmed;
    }

    /**
     * 获取异常的根本原因消息
     * @param e
     * @return
     */
    private String rootMessage(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? e.getClass().getSimpleName() : cause.getMessage();
    }
}
