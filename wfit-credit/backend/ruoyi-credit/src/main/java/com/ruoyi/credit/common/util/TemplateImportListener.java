package com.ruoyi.credit.common.util;

import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.excel.metadata.data.ReadCellData;
import com.ruoyi.credit.common.exception.BizException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 模板导入行收集器：先整体校验表头，模板不符则不收集任何行。
 * <p>表头异常延后到 {@link #rows()} 抛出，避免在 EasyExcel 回调内抛异常被包装。
 * <p>EasyExcel 的 {@code invokeHead} 每遇到一行表头都会回调一次（附件4 即「标题行 + 表头行」两行），
 * 故此处逐行试探，任一行命中模板即视为通过。
 */
public class TemplateImportListener<T> extends AnalysisEventListener<T> {

    private final List<String> requiredHeaders;
    private final List<String> optionalHeaders;
    private final List<Row<T>> rows = new ArrayList<>();
    private boolean headerMatched;
    /** 未命中时列数最多的一行，仅用于报错文案 */
    private Set<String> widestHeader = Set.of();

    public TemplateImportListener(List<String> requiredHeaders) {
        this(requiredHeaders, List.of());
    }

    public TemplateImportListener(List<String> requiredHeaders, List<String> optionalHeaders) {
        this.requiredHeaders = requiredHeaders;
        this.optionalHeaders = optionalHeaders;
    }

    @Override
    public void invokeHead(Map<Integer, ReadCellData<?>> headMap, AnalysisContext context) {
        Set<String> actual = ExcelSupport.headerNames(headMap);
        if (ExcelSupport.headerMatches(actual, requiredHeaders, optionalHeaders)) {
            headerMatched = true;
        } else if (actual.size() >= widestHeader.size()) {
            widestHeader = actual;
        }
    }

    @Override
    public void invoke(T data, AnalysisContext context) {
        if (headerMatched) {
            rows.add(new Row<>(context.readRowHolder().getRowIndex() + 1, data));
        }
    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        // 结果由调用方统一处理
    }

    /** @throws BizException 表头与模板不一致 */
    public List<Row<T>> rows() {
        if (!headerMatched) {
            throw ExcelSupport.headerMismatch(requiredHeaders, optionalHeaders, widestHeader);
        }
        return rows;
    }

    /**
     * @param excelRow Excel 行号（含表头，从 1 起），用于错误定位
     */
    public record Row<T>(int excelRow, T data) {
    }
}
