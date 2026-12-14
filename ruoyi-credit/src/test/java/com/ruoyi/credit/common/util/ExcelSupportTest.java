package com.ruoyi.credit.common.util;

import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelSupportTest {

    @Test
    void writesSingleSheetReadableByPoi() throws Exception {
        byte[] bytes = ExcelSupport.writeSingleSheet(
                "学院汇总",
                List.of(List.of("学院"), List.of("总学分")),
                List.of(List.of("信息工程学院", "12.50"))
        );

        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(1);
            assertThat(wb.getSheetName(0)).isEqualTo("学院汇总");
            assertThat(wb.getSheetAt(0).getRow(0).getCell(0).getStringCellValue()).isEqualTo("学院");
            assertThat(wb.getSheetAt(0).getRow(1).getCell(0).getStringCellValue()).isEqualTo("信息工程学院");
        }
    }

    @Test
    void writesMultiSheetWorkbookForRuoYi393() throws Exception {
        byte[] bytes = ExcelSupport.writeMultiSheet(List.of(
                new ExcelSupport.SheetData(
                        "汇总",
                        List.of(List.of("学院"), List.of("人数")),
                        List.of(List.of("计算机学院", 30))
                ),
                new ExcelSupport.SheetData(
                        "明细",
                        List.of(List.of("学号"), List.of("姓名")),
                        List.of(List.of("20240001", "张三"), List.of("20240002", "李四"))
                )
        ));

        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            assertThat(wb.getNumberOfSheets()).isEqualTo(2);
            assertThat(wb.getSheetName(0)).isEqualTo("汇总");
            assertThat(wb.getSheetName(1)).isEqualTo("明细");
            assertThat(wb.getSheetAt(1).getLastRowNum()).isEqualTo(2);
            assertThat(wb.getSheetAt(1).getRow(2).getCell(1).getStringCellValue()).isEqualTo("李四");
        }
    }

    @Test
    void normalizesNumericCodeAndMatchesHeaders() {
        assertThat(ExcelSupport.normalizeCode("20240001.0")).isEqualTo("20240001");
        assertThat(ExcelSupport.headerMatches(Set.of("学号", "姓名"), List.of("学号", "姓名"), List.of("备注"))).isTrue();
        assertThat(ExcelSupport.headerMatches(Set.of("学号", "未知列"), List.of("学号", "姓名"), List.of())).isFalse();
    }
}
