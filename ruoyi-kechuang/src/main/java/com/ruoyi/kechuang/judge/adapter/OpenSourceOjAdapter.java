package com.ruoyi.kechuang.judge.adapter;

import com.ruoyi.kechuang.judge.OjJudgeResult;
import com.ruoyi.kechuang.judge.OjSubmission;

public class OpenSourceOjAdapter implements OjAdapter {
    @Override
    public OjJudgeResult judge(OjSubmission submission) {
        throw new UnsupportedOperationException("Open-source OJ adapter selected during implementation");
    }
}
