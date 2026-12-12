package com.ruoyi.credit.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.vo.CreditGrantPreviewVO;
import com.ruoyi.credit.mapper.CreditGrantMapper;
import com.ruoyi.credit.mapper.CreditGrantMapper.Batch;
import com.ruoyi.credit.mapper.CreditGrantMapper.Line;
import com.ruoyi.credit.mapper.CreditGrantMapper.Recipient;
import com.ruoyi.credit.mapper.SemesterMapper;
import com.ruoyi.credit.security.SecurityUtils;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CreditGrantService {

    private static final String STUDENT_NUMBER = "学号";
    private static final String CREDIT = "分数";
    private static final int CHUNK_SIZE = 500;
    private static final BigDecimal MAX_CREDIT = new BigDecimal("9999999.99");
    private static final TypeReference<List<Line>> BATCH_ROWS = new TypeReference<>() { };

    private final CreditGrantMapper mapper;
    private final SemesterMapper semesterMapper;
    private final ObjectMapper objectMapper;
    private final OperationLogService operationLogService;

    public CreditGrantService(CreditGrantMapper mapper, SemesterMapper semesterMapper,
                              ObjectMapper objectMapper, OperationLogService operationLogService) {
        this.mapper = mapper;
        this.semesterMapper = semesterMapper;
        this.objectMapper = objectMapper;
        this.operationLogService = operationLogService;
    }

    public byte[] template() {
        try (var workbook = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = workbook.createSheet("学生处批量加分");
            var text = workbook.createCellStyle();
            text.setDataFormat(workbook.createDataFormat().getFormat("@"));
            sheet.setDefaultColumnStyle(0, text);
            sheet.setColumnWidth(0, 24 * 256);
            sheet.setColumnWidth(1, 16 * 256);
            var row = sheet.createRow(0);
            row.createCell(0).setCellValue(STUDENT_NUMBER);
            row.createCell(1).setCellValue(CREDIT);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("加分模板写出失败", e);
        }
    }

    @Transactional
    public CreditGrantPreviewVO preview(MultipartFile file, Long semesterId) {
        Semester semester = semesterId == null
                ? semesterMapper.selectOne(Wrappers.<Semester>lambdaQuery()
                        .orderByDesc(Semester::getStartDate, Semester::getId).last("LIMIT 1"))
                : semesterMapper.selectById(semesterId);
        if (semester == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报周期不存在");
        }
        List<ImportedRow> rows = readRows(file);
        Map<String, Integer> occurrences = new HashMap<>();
        rows.forEach(row -> occurrences.merge(row.studentNo(), 1, Integer::sum));
        Map<String, Recipient> students = recipients(List.copyOf(occurrences.keySet()));
        List<CreditGrantPreviewVO.Row> preview = new ArrayList<>(rows.size());
        List<Line> valid = new ArrayList<>(rows.size());
        for (ImportedRow row : rows) {
            Recipient student = students.get(row.studentNo());
            String error = row.error();
            if (error == null && occurrences.get(row.studentNo()) > 1) {
                error = "表格中学号重复";
            }
            if (error == null && student == null) {
                error = "系统中找不到此学号";
            }
            if (error == null) {
                valid.add(new Line(student.studentId(), student.studentNo(), row.credit()));
            }
            preview.add(new CreditGrantPreviewVO.Row(row.number(), row.studentNo(),
                    student == null ? null : student.studentName(), student == null ? null : student.collegeName(),
                    row.credit(), error));
        }
        String batchId = null;
        if (valid.size() == rows.size()) {
            batchId = UUID.randomUUID().toString();
            mapper.insertBatch(new Batch(batchId, semester.getId(), SecurityUtils.currentUserId(), serialize(valid), null));
        }
        return new CreditGrantPreviewVO(batchId, semester.getName(), preview, total(valid));
    }

    @Transactional
    public Receipt confirm(String batchId) {
        Batch batch = mapper.lockBatch(batchId, SecurityUtils.currentUserId());
        if (batch == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "加分预览不存在，请重新上传表格");
        }
        List<Line> lines = deserialize(batch.previewRows());
        BigDecimal total = total(lines);
        if (batch.confirmedAt() == null) {
            if (semesterMapper.selectById(batch.semesterId()) == null) {
                throw new BizException(ErrorCode.NOT_FOUND, "申报周期已不存在，请重新上传表格");
            }
            Map<String, Recipient> students = recipients(lines.stream().map(Line::studentNo).toList());
            for (Line line : lines) {
                Recipient current = students.get(line.studentNo());
                if (current == null || !current.studentId().equals(line.studentId())) {
                    throw new BizException(ErrorCode.ILLEGAL_STATE, "学生档案已变更，请重新上传表格");
                }
            }
            for (int start = 0; start < lines.size(); start += CHUNK_SIZE) {
                mapper.insertGrants(batch.id(), batch.semesterId(), lines.subList(start, Math.min(start + CHUNK_SIZE, lines.size())));
            }
            mapper.markConfirmed(batch.id());
            operationLogService.record("STUDENT_CREDIT_GRANT", "SEMESTER", batch.semesterId(),
                    "批量加分 " + lines.size() + " 人，共 " + total.toPlainString() + " 学分，批次 " + batch.id());
        }
        return new Receipt(lines.size(), total);
    }

    private Map<String, Recipient> recipients(List<String> numbers) {
        List<String> keys = numbers.stream().filter(number -> !number.isEmpty() && number.length() <= 32).toList();
        Map<String, Recipient> result = new HashMap<>();
        for (int start = 0; start < keys.size(); start += CHUNK_SIZE) {
            mapper.selectRecipients(keys.subList(start, Math.min(start + CHUNK_SIZE, keys.size())))
                    .forEach(student -> result.put(student.studentNo(), student));
        }
        return result;
    }

    private List<ImportedRow> readRows(MultipartFile file) {
        try (var stream = file.getInputStream(); var workbook = WorkbookFactory.create(stream)) {
            List<ImportedRow> result = new ArrayList<>();
            boolean hasTable = false;
            for (var sheet : workbook) {
                Integer studentColumn = null;
                Integer creditColumn = null;
                for (Row row : sheet) {
                    List<Cell> cells = new ArrayList<>();
                    row.forEach(cell -> {
                        if (!cellText(cell).isEmpty()) cells.add(cell);
                    });
                    if (cells.isEmpty()) continue;
                    if (studentColumn == null) {
                        if (hasTable) {
                            throw invalid("请把加分名单放在一张工作表中");
                        }
                        for (Cell cell : cells) {
                            if (STUDENT_NUMBER.equals(cellText(cell))) studentColumn = cell.getColumnIndex();
                            if (CREDIT.equals(cellText(cell))) creditColumn = cell.getColumnIndex();
                        }
                        if (cells.size() != 2 || studentColumn == null || creditColumn == null) {
                            throw invalid("表头须为「学号」「分数」两列");
                        }
                        hasTable = true;
                        continue;
                    }
                    result.add(parseRow(row, cells.size(), studentColumn, creditColumn));
                }
            }
            if (result.isEmpty()) throw invalid("表格中没有加分记录");
            return result;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw invalid("无法读取该表格，请上传 .xlsx 或 .xls 文件");
        }
    }

    private ImportedRow parseRow(Row row, int cells, int studentColumn, int creditColumn) {
        String number = cellText(row.getCell(studentColumn));
        String creditText = cellText(row.getCell(creditColumn));
        BigDecimal credit = null;
        try {
            credit = new BigDecimal(creditText).stripTrailingZeros();
        } catch (NumberFormatException ignored) {
            // 错误行保留学号和行号供预览核对。
        }
        int expectedCells = (number.isEmpty() ? 0 : 1) + (creditText.isEmpty() ? 0 : 1);
        String error = null;
        if (cells > expectedCells) {
            error = "存在学号、分数以外的内容";
        } else if (number.isEmpty() || number.length() > 32 || number.equals("公式或非文本值")) {
            error = "请填写有效学号";
        } else if (credit == null || credit.signum() <= 0 || credit.scale() > 2 || credit.compareTo(MAX_CREDIT) > 0) {
            error = "分数须为正数，最多两位小数且不超过 " + MAX_CREDIT.toPlainString();
            credit = null;
        }
        return new ImportedRow(row.getRowNum() + 1, number, credit, error);
    }

    private static String cellText(Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue().strip().replaceFirst("^\\uFEFF", "");
            case NUMERIC -> DateUtil.isCellDateFormatted(cell) ? "公式或非文本值"
                    : BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
            case BLANK, _NONE -> "";
            default -> "公式或非文本值";
        };
    }

    private static BigDecimal total(List<Line> lines) {
        return lines.stream().map(Line::credit).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String serialize(List<Line> lines) {
        try {
            return objectMapper.writeValueAsString(lines);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("加分预览保存失败", e);
        }
    }

    private List<Line> deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, BATCH_ROWS);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("加分预览读取失败", e);
        }
    }

    private static BizException invalid(String message) {
        return new BizException(ErrorCode.PARAM_INVALID, message);
    }

    private record ImportedRow(int number, String studentNo, BigDecimal credit, String error) {
    }

    public record Receipt(int studentCount, BigDecimal totalCredit) {
    }
}
