package com.ruoyi.credit.service.impl;

import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.entity.College;
import com.ruoyi.credit.domain.enums.CreditRuleGroup;
import com.ruoyi.credit.domain.vo.AcademicCreditRow;
import com.ruoyi.credit.mapper.CreditGrantMapper;
import com.ruoyi.credit.service.ApplicationScoringService;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FontScheme;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class AcademicCreditWorkbook {

    // 模板从 D 到 P 的十三个项目列。显式换行与原表一致。
    private static final List<String> CREDIT_HEADERS = List.of(
            "创新创\n业训练\n计划", "创新创\n业竞赛", "专业学\n科竞赛",
            "创业\n实践", "自主\n创业", "创业荣誉\n及帮扶", "发表论文\n和作品",
            "科研\n探索", "科技\n成果", "学术\n报告", "参加学科\n前沿讲座", "技术\n研发",
            "创新创\n业类竞\n赛辅导");
    private static final List<String> CREDIT_TYPES = CREDIT_HEADERS.stream().map(text -> text.replace("\n", "")).toList();
    private static final int FIRST_CREDIT_COLUMN = 3;
    private static final int TOTAL_COLUMN = FIRST_CREDIT_COLUMN + CREDIT_HEADERS.size();
    private static final int HEADER_ROWS = 4;
    private static final int FIRST_PAGE_STUDENTS = 18;
    private static final int FOLLOWING_PAGE_STUDENTS = 26;
    // PDF 中提取的列宽、行高和页边距，单位为磅。
    private static final double[] COLUMN_WIDTHS = {
            30.84, 88.56, 58.92, 39.48, 39.48, 39.48, 39.48, 39.48, 42.96,
            43.68, 39.48, 39.48, 39.48, 42.60, 39.48, 39.48, 53.16
    };
    private static final float STUDENT_ROW_HEIGHT = 18.48f;

    private AcademicCreditWorkbook() {
    }

    static byte[] write(String title, List<College> colleges, List<AcademicCreditRow> rows) {
        Map<Long, Map<Long, StudentCredits>> creditsByCollege = new LinkedHashMap<>();
        for (AcademicCreditRow row : rows) {
            var student = creditsByCollege.computeIfAbsent(row.collegeId(), id -> new LinkedHashMap<>())
                    .computeIfAbsent(row.studentId(), id -> new StudentCredits(row.studentNo(), row.studentName()));
            if (CreditGrantMapper.DIRECT_CREDIT_LABEL.equals(row.competitionType())) {
                student.directCredit = student.directCredit.add(row.credit());
            } else if (row.credit().signum() != 0) {
                int index = categoryIndex(row);
                student.credits[index] = student.credits[index].add(row.credit());
            }
        }
        try (var workbook = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var defaultFont = workbook.getFontAt(0);
            defaultFont.setFontName("Arial");
            defaultFont.setFontHeight((short) 189);
            defaultFont.setScheme(FontScheme.NONE);
            var styles = Styles.create(workbook);
            for (College college : colleges) {
                var sheet = workbook.createSheet(sheetName(workbook, college.getName()));
                writeSheet(sheet, styles, title, college.getName(),
                        creditsByCollege.getOrDefault(college.getId(), Map.of()).values());
            }
            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("学年学分汇总表写出失败", e);
        }
    }

    private static int categoryIndex(AcademicCreditRow row) {
        if (CreditRuleGroup.TRAINING.name().equals(row.creditRuleGroup())
                || ApplicationScoringService.TRAINING_LABEL.equals(row.competitionType())) {
            return 0;
        }
        int index = CREDIT_TYPES.indexOf(row.competitionType());
        if (index < 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "认定类型「" + row.competitionType() + "」没有对应的汇总表栏目");
        }
        return index;
    }

    private static void writeSheet(Sheet sheet, Styles styles, String title, String collegeName,
                                   Iterable<StudentCredits> students) {
        setPrintLayout(sheet);
        var titleRow = sheet.createRow(0);
        setRowHeight(titleRow, 42.24f);
        text(titleRow, 0, title, styles.title());
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, TOTAL_COLUMN));

        var collegeRow = sheet.createRow(1);
        setRowHeight(collegeRow, 20.28f);
        text(collegeRow, 0, "学院：" + collegeName, styles.college());
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, TOTAL_COLUMN));

        Row upper = createTableRow(sheet, 2, 21.72f, styles.header());
        Row lower = createTableRow(sheet, 3, 46.68f, styles.header());
        mergeHeader(sheet, upper, 0, "序号");
        mergeHeader(sheet, upper, 1, "学号");
        mergeHeader(sheet, upper, 2, "学生姓名");
        upper.getCell(FIRST_CREDIT_COLUMN).setCellValue("认定项目内容");
        sheet.addMergedRegion(new CellRangeAddress(2, 2, FIRST_CREDIT_COLUMN, TOTAL_COLUMN - 1));
        mergeHeader(sheet, upper, TOTAL_COLUMN, "总分");
        upper.getCell(TOTAL_COLUMN).setCellStyle(styles.totalHeader());
        for (int index = 0; index < CREDIT_HEADERS.size(); index++) {
            lower.getCell(FIRST_CREDIT_COLUMN + index).setCellValue(CREDIT_HEADERS.get(index));
        }

        int index = HEADER_ROWS;
        int nextBreak = HEADER_ROWS + FIRST_PAGE_STUDENTS;
        for (StudentCredits student : students) {
            if (index == nextBreak) {
                sheet.setRowBreak(index - 1);
                nextBreak += FOLLOWING_PAGE_STUDENTS;
            }
            Row row = createTableRow(sheet, index++, STUDENT_ROW_HEIGHT, styles.body());
            row.getCell(0).setCellValue(index - HEADER_ROWS);
            row.getCell(1).setCellValue(student.studentNo);
            row.getCell(2).setCellValue(student.name);
            for (int category = 0; category < CREDIT_HEADERS.size(); category++) {
                BigDecimal credit = student.credits[category];
                if (credit.signum() != 0) {
                    row.getCell(FIRST_CREDIT_COLUMN + category).setCellValue(credit.doubleValue());
                }
            }
            var total = row.getCell(TOTAL_COLUMN);
            String formula = "SUM(D" + index + ":P" + index + ")";
            if (student.directCredit.signum() != 0) {
                String amount = student.directCredit.stripTrailingZeros().toPlainString();
                formula += "+" + amount;
                var helper = sheet.getWorkbook().getCreationHelper();
                var anchor = helper.createClientAnchor();
                anchor.setCol1(TOTAL_COLUMN);
                anchor.setCol2(TOTAL_COLUMN + 3);
                anchor.setRow1(row.getRowNum());
                anchor.setRow2(row.getRowNum() + 3);
                var comment = sheet.createDrawingPatriarch().createCellComment(anchor);
                comment.setAuthor("学生处");
                comment.setString(helper.createRichTextString("含学生处直接加分 " + amount + " 学分"));
                total.setCellComment(comment);
            }
            total.setCellFormula(formula);
        }
        if (index == HEADER_ROWS) {
            createTableRow(sheet, index++, STUDENT_ROW_HEIGHT, styles.body());
        }
        sheet.getWorkbook().setPrintArea(sheet.getWorkbook().getSheetIndex(sheet), 0, TOTAL_COLUMN, 0, index - 1);
    }

    private static void setPrintLayout(Sheet sheet) {
        sheet.setDisplayGridlines(false);
        sheet.setPrintGridlines(false);
        sheet.setFitToPage(false);
        sheet.setMargin(PageMargin.LEFT, 42.24 / 72);
        sheet.setMargin(PageMargin.RIGHT, (841.85 - 798.48) / 72);
        sheet.setMargin(PageMargin.TOP, 56.4 / 72);
        sheet.setMargin(PageMargin.BOTTOM, 56.4 / 72);
        PrintSetup print = sheet.getPrintSetup();
        print.setPaperSize(PrintSetup.A4_PAPERSIZE);
        print.setLandscape(true);
        print.setScale((short) 100);
        for (int column = 0; column < COLUMN_WIDTHS.length; column++) {
            // Excel 以默认字体数字宽度计量列宽。Arial 9.45 磅取整为 7 像素，即 5.25 磅。
            sheet.setColumnWidth(column, (int) Math.round(COLUMN_WIDTHS[column] / 5.25 * 256));
        }
    }

    private static Row createTableRow(Sheet sheet, int index, float height, CellStyle style) {
        var row = sheet.createRow(index);
        setRowHeight(row, height);
        for (int column = 0; column <= TOTAL_COLUMN; column++) {
            row.createCell(column).setCellStyle(style);
        }
        return row;
    }

    private static void setRowHeight(Row row, float points) {
        row.setHeight((short) Math.round(points * 20));
    }

    private static void mergeHeader(Sheet sheet, Row upper, int column, String value) {
        upper.getCell(column).setCellValue(value);
        sheet.addMergedRegion(new CellRangeAddress(2, 3, column, column));
    }

    private static void text(Row row, int column, String value, CellStyle style) {
        var cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static String sheetName(XSSFWorkbook workbook, String college) {
        String base = WorkbookUtil.createSafeSheetName(college);
        String name = base;
        for (int number = 2; workbook.getSheetIndex(name) >= 0; number++) {
            String suffix = " (" + number + ")";
            name = base.substring(0, Math.min(base.length(), 31 - suffix.length())) + suffix;
        }
        return name;
    }

    private static final class StudentCredits {
        private final String studentNo;
        private final String name;
        private final BigDecimal[] credits = new BigDecimal[CREDIT_HEADERS.size()];
        private BigDecimal directCredit = BigDecimal.ZERO;

        private StudentCredits(String studentNo, String name) {
            this.studentNo = studentNo;
            this.name = name;
            Arrays.fill(credits, BigDecimal.ZERO);
        }
    }

    private record Styles(CellStyle title, CellStyle college, CellStyle header, CellStyle totalHeader, CellStyle body) {
        private static Styles create(XSSFWorkbook workbook) {
            var title = createStyle(workbook, 13.7, true, HorizontalAlignment.CENTER, false);
            var college = createStyle(workbook, 9.1, true, HorizontalAlignment.LEFT, false);
            var header = createStyle(workbook, 9.1, true, HorizontalAlignment.CENTER, true);
            var totalHeader = createStyle(workbook, 7.5, false, HorizontalAlignment.CENTER, true);
            var body = createStyle(workbook, 9.1, false, HorizontalAlignment.CENTER, true);
            return new Styles(title, college, header, totalHeader, body);
        }

        private static CellStyle createStyle(XSSFWorkbook workbook, double size, boolean bold,
                                             HorizontalAlignment horizontal, boolean borders) {
            var font = workbook.createFont();
            font.setFontName("SimSun");
            font.setFontHeight((short) Math.round(size * 20));
            font.setCharSet(134);
            font.setBold(bold);
            var style = workbook.createCellStyle();
            style.setFont(font);
            style.setAlignment(horizontal);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            if (borders) {
                style.setBorderTop(BorderStyle.THIN);
                style.setBorderBottom(BorderStyle.THIN);
                style.setBorderLeft(BorderStyle.THIN);
                style.setBorderRight(BorderStyle.THIN);
            }
            style.setWrapText(bold && borders);
            return style;
        }
    }
}
