package com.ruoyi.credit.common.util;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.metadata.data.ReadCellData;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;

import java.io.ByteArrayOutputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Excel 导入与导出通用处理：表头校验、单元格文本规整、单/多 Sheet 导出（若依 3.9.3）。 */
public final class ExcelSupport {

    /** 多 Sheet 导出单元定义 */
    public record SheetData(String sheetName, List<List<String>> head, List<? extends List<?>> data) {
    }

    private ExcelSupport() {
    }

    /** 通用单 Sheet 动态表头导出 */
    public static byte[] writeSingleSheet(String sheetName, List<List<String>> head, List<? extends List<?>> data) {
        return writeMultiSheet(List.of(new SheetData(sheetName, head, data)));
    }

    /** 若依 3.9.3 多 Sheet 导出封装 */
    public static byte[] writeMultiSheet(List<SheetData> sheets) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ExcelWriter writer = EasyExcel.write(out).build()) {
            for (int i = 0; i < sheets.size(); i++) {
                SheetData sheet = sheets.get(i);
                WriteSheet writeSheet = EasyExcel.writerSheet(i, sheet.sheetName())
                        .head(sheet.head())
                        .build();
                writer.write(sheet.data(), writeSheet);
            }
        }
        return out.toByteArray();
    }

    /** 表头列名集合：忽略空单元格，去重保序。 */
    public static Set<String> headerNames(Map<Integer, ReadCellData<?>> headMap) {
        Set<String> names = new LinkedHashSet<>();
        headMap.values().forEach(cell -> {
            String text = trimToNull(cell.getStringValue());
            if (text != null) {
                names.add(text);
            }
        });
        return names;
    }

    /**
     * 表头是否匹配模板：{@code required} 必须齐备，且不得出现 {@code required ∪ optional} 之外的列。
     * 列顺序不限；模板带标题行等多行表头时逐行调用，命中任意一行即为匹配。
     */
    public static boolean headerMatches(Set<String> actual, List<String> required, List<String> optional) {
        if (!actual.containsAll(required)) {
            return false;
        }
        Set<String> allowed = new LinkedHashSet<>(required);
        allowed.addAll(optional);
        return allowed.containsAll(actual);
    }

    /** 表头不匹配的统一报错文案；多行表头时 {@code actual} 应传列数最多的那一行。 */
    public static BizException headerMismatch(List<String> required, List<String> optional, Set<String> actual) {
        String expect = String.join("、", required);
        if (!optional.isEmpty()) {
            expect += "（可选列：" + String.join("、", optional) + "）";
        }
        return new BizException(ErrorCode.PARAM_INVALID,
                "导入模板不匹配：应包含「" + expect + "」，实际为「" + String.join("、", actual) + "」");
    }

    /** 去除首尾空白；数字单元格读出的 "20230001.0" 还原为 "20230001"。 */
    public static String normalizeCode(String value) {
        String text = trimToNull(value);
        if (text != null && text.matches("\\d+\\.0+")) {
            return text.substring(0, text.indexOf('.'));
        }
        return text;
    }

    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
