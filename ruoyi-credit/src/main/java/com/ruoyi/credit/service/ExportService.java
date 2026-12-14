package com.ruoyi.credit.service;

/**
 * 数据导出（SPEC.md 5.9；spec/03-api.md §2.6）。
 *
 * <p>学院导出与学生处明细导出共用**同一段 SQL** 的两种列集，靠数据范围区分
 * （COLLEGE 收本院 / ALL 全校），因此不存在「学生处看到的和学院看到的不一致」的可能。
 */
public interface ExportService {

    /**
     * 导出产物：文件名（不含路径）+ 文件内容。
     *
     * <p>一次性生成整份字节而非流式写出：导出是学校规模的汇总表（一个学期几百行），
     * 内存占用可忽略；换来的是文件名与内容在同一次调用里确定，调用方不必先算文件名再写流。
     */
    record ExportedFile(String fileName, byte[] content) {
    }

    /** 学院导出（SPEC 5.9.1）：学号、班级、姓名、提交记录数、个人总学分。仅本院学生。 */
    ExportedFile collegeExport(Long semesterId);

    /** 学生处导出（SPEC 5.9.2）：学院 + 学院导出的全部列，全校数据。 */
    ExportedFile affairsExport(Long semesterId);

    /** 学生处全校汇总（SPEC 5.9.2）：学院名称、提交学生数、总提交记录数、总学分。 */
    ExportedFile affairsSummary(Long semesterId);

    /** 学生处学年汇总，按学院和学生列出各认定项目学分。 */
    ExportedFile affairsAcademicSummary(Long semesterId);
}
