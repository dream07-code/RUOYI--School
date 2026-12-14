package com.ruoyi.credit.domain.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量导入结果（TASK-002 备注：成功 N / 失败 M + 行级错误明细）。
 */
public class ImportResultVO {

    private int total;
    private int success;
    private int failed;
    private List<RowError> errors = new ArrayList<>();

    public void countRow() {
        total++;
    }

    public void countSuccess() {
        success++;
    }

    public void addError(int row, String key, String message) {
        addError(row, key, null, message);
    }

    /** @param code 契约错误码，如 40303 越权数据范围；模板/业务校验错误传 null */
    public void addError(int row, String key, Integer code, String message) {
        failed++;
        errors.add(new RowError(row, key, message, code));
    }

    public int getTotal() {
        return total;
    }

    public int getSuccess() {
        return success;
    }

    public int getFailed() {
        return failed;
    }

    public List<RowError> getErrors() {
        return errors;
    }

    /** @param row Excel 行号（含表头，从 1 起） */
    public static class RowError {

        private int row;
        private String key;
        private String message;
        private Integer code;

        public RowError(int row, String key, String message, Integer code) {
            this.row = row;
            this.key = key;
            this.message = message;
            this.code = code;
        }

        public int getRow() {
            return row;
        }

        public String getKey() {
            return key;
        }

        public String getMessage() {
            return message;
        }

        public Integer getCode() {
            return code;
        }
    }
}
