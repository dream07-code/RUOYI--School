package com.ruoyi.credit.domain.vo;

import java.math.BigDecimal;
import java.util.List;

public record CreditGrantPreviewVO(String batchId, String semesterName, List<Row> rows, BigDecimal totalCredit) {
    public record Row(int rowNumber, String studentNo, String studentName, String collegeName,
                      BigDecimal credit, String error) {
    }
}
