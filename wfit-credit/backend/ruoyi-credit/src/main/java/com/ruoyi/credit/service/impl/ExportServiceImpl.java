package com.ruoyi.credit.service.impl;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.entity.AcademicYear;
import com.ruoyi.credit.domain.entity.College;
import com.ruoyi.credit.domain.vo.ExportRowVO;
import com.ruoyi.credit.domain.vo.ExportSummaryVO;
import com.ruoyi.credit.mapper.ExportMapper;
import com.ruoyi.credit.mapper.CollegeMapper;
import com.ruoyi.credit.mapper.SemesterMapper;
import com.ruoyi.credit.service.ExportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据导出实现（SPEC.md 5.9；spec/03-api.md §2.6）。
 *
 * <p>用 EasyExcel 的**动态表头**（{@code head(List<List<String>>)} + {@code data(List<List<Object>>)}）
 * 而不是给每种导出各建一个带 {@code @ExcelProperty} 的 POJO：学院端与学生处端的列集只差一列，
 * 且列顺序就是 SPEC 5.9 里写死的顺序，建两个几乎一样的 POJO 只会多出一层「字段顺序必须和注解一致」
 * 的隐式约束。取数仍走 {@link ExportMapper} 的类型化 VO，动态的只是最后一层写出。
 *
 * <p>表头文案与列顺序逐字对应 SPEC 5.9.1 / 5.9.2，验收即按此核对。
 */
@Service
public class ExportServiceImpl implements ExportService {

    private static final String XLSX_SUFFIX = ".xlsx";

    private final ExportMapper exportMapper;
    private final SemesterMapper semesterMapper;
    private final CollegeMapper collegeMapper;

    public ExportServiceImpl(ExportMapper exportMapper, SemesterMapper semesterMapper,
                             CollegeMapper collegeMapper) {
        this.exportMapper = exportMapper;
        this.semesterMapper = semesterMapper;
        this.collegeMapper = collegeMapper;
    }

    @Override
    public ExportedFile collegeExport(Long semesterId) {
        String term = termLabel(semesterId);
        List<ExportRowVO> rows = exportMapper.selectExportRows(semesterId);

        List<List<String>> head = List.of(
                List.of("学号"), List.of("班级"), List.of("姓名"),
                List.of("提交记录数"), List.of("个人总学分"));

        List<List<Object>> data = new ArrayList<>(rows.size());
        for (ExportRowVO row : rows) {
            data.add(List.of(
                    text(row.getStudentNo()), text(row.getClassName()), text(row.getStudentName()),
                    row.getRecordCount(), credit(row.getTotalCredit())));
        }
        return new ExportedFile("学院学分认定明细" + term + XLSX_SUFFIX, write("学院导出", head, data));
    }

    @Override
    public ExportedFile affairsExport(Long semesterId) {
        String term = termLabel(semesterId);
        List<ExportRowVO> rows = exportMapper.selectExportRows(semesterId);

        // 学院列在最前：学生处要按学院切分下发，SPEC 5.9.2「在学院导出字段基础上新增学院字段」
        List<List<String>> head = List.of(
                List.of("学院"), List.of("学号"), List.of("班级"), List.of("姓名"),
                List.of("提交记录数"), List.of("个人总学分"));

        List<List<Object>> data = new ArrayList<>(rows.size());
        for (ExportRowVO row : rows) {
            data.add(List.of(
                    text(row.getCollegeName()), text(row.getStudentNo()),
                    text(row.getClassName()), text(row.getStudentName()),
                    row.getRecordCount(), credit(row.getTotalCredit())));
        }
        return new ExportedFile("全校学分认定明细" + term + XLSX_SUFFIX, write("全校导出", head, data));
    }

    @Override
    public ExportedFile affairsSummary(Long semesterId) {
        String term = termLabel(semesterId);
        List<ExportSummaryVO> rows = exportMapper.selectExportSummary(semesterId);

        List<List<String>> head = List.of(
                List.of("学院名称"), List.of("提交学生数"),
                List.of("总提交记录数"), List.of("总学分"));

        List<List<Object>> data = new ArrayList<>(rows.size());
        for (ExportSummaryVO row : rows) {
            data.add(List.of(
                    text(row.getCollegeName()), row.getStudentCount(),
                    row.getRecordCount(), credit(row.getTotalCredit())));
        }
        return new ExportedFile("全校学院汇总" + term + XLSX_SUFFIX, write("学院汇总", head, data));
    }

    @Override
    @Transactional(readOnly = true)
    public ExportedFile affairsAcademicSummary(Long semesterId) {
        Semester semester = semesterId == null
                ? semesterMapper.selectOne(Wrappers.<Semester>lambdaQuery()
                        .orderByDesc(Semester::getStartDate, Semester::getId).last("LIMIT 1"))
                : semesterMapper.selectById(semesterId);
        if (semester == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报周期不存在");
        }
        AcademicYear academicYear = semester.previousAcademicYear();
        List<College> colleges = collegeMapper.selectList(Wrappers.<College>lambdaQuery().orderByAsc(College::getId));
        if (colleges.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "系统尚未设置学院");
        }
        var submissionStart = academicYear.startDate().plusYears(1);
        var rows = exportMapper.selectAcademicCreditRows(academicYear.startDate(), academicYear.endDate(),
                submissionStart, submissionStart.plusYears(1).minusDays(1));
        String title = "潍坊理工学院" + academicYear.startDate().getYear() + "--" + academicYear.endDate().getYear()
                + "学年《大学生创新创业工程》学分认定信息汇总表";
        return new ExportedFile(title + XLSX_SUFFIX, AcademicCreditWorkbook.write(title, colleges, rows));
    }

    private byte[] write(String sheetName, List<List<String>> head, List<List<Object>> data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out).head(head).sheet(sheetName).doWrite(data);
        return out.toByteArray();
    }

    /**
     * 学期名用于文件名；同时承担学期存在性校验——传了 id 却查不到就是 40401，
     * 而不是导出一份全 0 的空表（那会被误读为「本学期没人申报」）。
     *
     * <p>省略学期是合法的「不限学期」导出，此时文件名退化为「全部学期」。
     */
    private String termLabel(Long semesterId) {
        if (semesterId == null) {
            return "（全部学期）";
        }
        Semester semester = semesterMapper.selectById(semesterId);
        if (semester == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "学期不存在");
        }
        return "（" + semester.getName() + "）";
    }

    /** EasyExcel 对 null 单元格会留空；统一转空串，避免导出表里出现字面量 "null"。 */
    private String text(String value) {
        return value == null ? "" : value;
    }

    /** 学分固定两位小数，与库内 DECIMAL(5,2) 及前端展示口径一致。 */
    private BigDecimal credit(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value.setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
