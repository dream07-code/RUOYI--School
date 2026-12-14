package com.ruoyi.credit.domain.vo;

/**
 * 下拉选项（spec/03-api.md §1.3）。{@code value} 为提交值，{@code label} 为展示文案；
 * 两者相同表示取值即字面量（如竞赛名称、比赛级别）。
 */
public record OptionVO(String value, String label) {

    public static OptionVO of(String value) {
        return new OptionVO(value, value);
    }
}
