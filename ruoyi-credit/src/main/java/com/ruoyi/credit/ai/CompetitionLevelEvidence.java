package com.ruoyi.credit.ai;

import com.ruoyi.credit.ai.AiModels.OcrText;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** 从获奖赛段原文归类，赛事标题里的「全国」或「中国」不参与级别判断。 */
public record CompetitionLevelEvidence(String level, String evidence) {

    private static final Pattern AWARD_CLAUSE = Pattern.compile(
            "(?:荣获|获得|荣膺)[^。；]{0,240}?(?:[一二三四特]等奖|[金银铜][奖牌]|优胜奖|优秀奖)");
    private static final Map<String, Pattern> STAGES = Map.of(
            "国家级", Pattern.compile("国家级|(?<!全)国赛(?!道|区)|全国(?:总决赛|决赛|赛(?!道|区|事))"),
            "省部级", Pattern.compile("省部级|省级|省赛|省(?:级)?[总决]赛|省级赛区|"
                    + "(?:北京|天津|上海|重庆|河北|山西|辽宁|吉林|黑龙江|江苏|浙江|安徽|福建|江西|"
                    + "山东|河南|湖北|湖南|广东|海南|四川|贵州|云南|陕西|甘肃|青海|台湾|内蒙古|"
                    + "广西|西藏|宁夏|新疆|香港|澳门)(?:省|市|壮族自治区|回族自治区|维吾尔自治区|自治区|特别行政区)?赛区"),
            "市厅级", Pattern.compile("市厅级|市级|市赛"),
            "校级", Pattern.compile("校级|校赛|校内赛"));

    public static CompetitionLevelEvidence fromOcr(List<OcrText> texts) {
        Map<String, String> evidence = new LinkedHashMap<>();
        Map<String, String> awardEvidence = new LinkedHashMap<>();
        for (OcrText document : texts) {
            if (!document.available() || document.text() == null) {
                continue;
            }
            String text = document.text().replaceAll("\\s+", "");
            var clauses = AWARD_CLAUSE.matcher(text);
            while (clauses.find()) {
                awardEvidence.putAll(find(clauses.group()));
            }
            evidence.putAll(find(text));
        }
        return unique(awardEvidence.isEmpty() ? evidence : awardEvidence);
    }

    public static CompetitionLevelEvidence fromVisualText(List<String> citations) {
        Map<String, String> evidence = new LinkedHashMap<>();
        for (String citation : citations) {
            evidence.putAll(find(citation.replaceAll("\\s+", "")));
        }
        return unique(evidence);
    }

    private static Map<String, String> find(String text) {
        Map<String, String> evidence = new LinkedHashMap<>();
        STAGES.forEach((level, pattern) -> {
            var match = pattern.matcher(text);
            if (match.find()) {
                evidence.put(level, match.group());
            }
        });
        return evidence;
    }

    private static CompetitionLevelEvidence unique(Map<String, String> evidence) {
        if (evidence.size() != 1) {
            return null;
        }
        var entry = evidence.entrySet().iterator().next();
        return new CompetitionLevelEvidence(entry.getKey(), entry.getValue());
    }
}
