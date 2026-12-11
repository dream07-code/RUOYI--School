package com.ruoyi.kechuang.judge.adapter;

import com.ruoyi.kechuang.judge.OjJudgeResult;
import com.ruoyi.kechuang.judge.OjSubmission;

public interface OjAdapter {
    OjJudgeResult judge(OjSubmission submission);
}
