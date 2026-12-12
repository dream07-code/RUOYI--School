package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.credit.ai.AiModels.JudgeInput;
import com.ruoyi.credit.ai.AiModels.JudgeOutcome;
import com.ruoyi.credit.ai.AiModels.OcrText;
import com.ruoyi.credit.ai.AiModels.RuleCheck;
import com.ruoyi.credit.ai.AiModels.StructuredFields;
import com.ruoyi.credit.ai.CompetitionLevelEvidence;
import com.ruoyi.credit.ai.LlmClient;
import com.ruoyi.credit.ai.OcrClient;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.common.util.ExcelSupport;
import com.ruoyi.credit.config.AppProperties;
import com.ruoyi.credit.domain.entity.AiAuditResult;
import com.ruoyi.credit.domain.entity.Application;
import com.ruoyi.credit.domain.enums.ApplicationCategory;
import com.ruoyi.credit.domain.entity.Competition;
import com.ruoyi.credit.domain.entity.Semester;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.enums.ApplicationStateEnum;
import com.ruoyi.credit.domain.enums.PositionEnum;
import com.ruoyi.credit.domain.enums.SemesterStatusEnum;
import com.ruoyi.credit.domain.enums.StatusEnum;
import com.ruoyi.credit.domain.vo.AiResultVO;
import com.ruoyi.credit.mapper.AiAuditResultMapper;
import com.ruoyi.credit.mapper.ApplicationMapper;
import com.ruoyi.credit.mapper.CompetitionMapper;
import com.ruoyi.credit.mapper.SemesterMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.service.AiAuditService;
import com.ruoyi.credit.service.ApplicationStateMachine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * AI 审核流水线实现（SPEC 5.8.1 五阶段，顺序定死不可调换）。
 *
 * <p><b>降级是数据而不是分支</b>：① 与 ② 的实现在无凭据环境下返回「不可用」，本类不因此
 * 提前返回，而是把不可用如实写进 {@code dimensions} 后继续走 ③ ④ —— ③ 是确定性的、不依赖
 * OCR，④ 由 {@link LlmClient} 决定降级形态。这样无论哪一档 provider，五阶段产物齐备，
 * 「哪一阶段因何降级」永远可在 {@code dimensions} 里查到（TASK-006 验收 1）。
 *
 * <p><b>不写 audit_record、不通过任何申报</b>：流水线终点是 {@code TEACHER_PENDING}，
 * 只把记录送进人工队列（SPEC 5.8 职责边界）。
 */
@Service
public class AiAuditServiceImpl implements AiAuditService {

    private static final Logger log = LoggerFactory.getLogger(AiAuditServiceImpl.class);
    /** reasons 列上限（spec/02-database.md §11），超长截断而非报错 */
    private static final int REASONS_MAX = 2000;

    /**
     * 自身代理：批次里逐条调用 {@link #audit(Long)} 需要走代理才能让「一条一事务」生效
     * （自调用会绕过 {@code @Transactional}，整批退化成一个大事务）。
     */
    private final AiAuditService self;
    private final ApplicationMapper applicationMapper;
    private final AiAuditResultMapper aiAuditResultMapper;
    private final SemesterMapper semesterMapper;
    private final CompetitionMapper competitionMapper;
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;
    private final OcrClient ocrClient;
    private final LlmClient llmClient;
    private final ApplicationStateMachine stateMachine;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public AiAuditServiceImpl(@Lazy AiAuditService self,
                              ApplicationMapper applicationMapper,
                              AiAuditResultMapper aiAuditResultMapper,
                              SemesterMapper semesterMapper,
                              CompetitionMapper competitionMapper,
                              StudentMapper studentMapper,
                              UserMapper userMapper,
                              OcrClient ocrClient,
                              LlmClient llmClient,
                              ApplicationStateMachine stateMachine,
                              AppProperties properties,
                              ObjectMapper objectMapper) {
        this.self = self;
        this.applicationMapper = applicationMapper;
        this.aiAuditResultMapper = aiAuditResultMapper;
        this.semesterMapper = semesterMapper;
        this.competitionMapper = competitionMapper;
        this.studentMapper = studentMapper;
        this.userMapper = userMapper;
        this.ocrClient = ocrClient;
        this.llmClient = llmClient;
        this.stateMachine = stateMachine;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    // ============================================================
    // 读
    // ============================================================

    @Override
    public AiResultVO resultOf(Long applicationId) {
        // 先读 application：该表受 DataScope 收口，越权记录在此即 404，不依赖 ai_audit_result 自带范围
        if (applicationMapper.selectById(applicationId) == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报记录不存在");
        }
        AiAuditResult result = findByApplication(applicationId);
        return result == null ? null : toVO(result);
    }

    // ============================================================
    // 跑流水线
    // ============================================================

    @Override
    @Transactional
    public AiResultVO audit(Long applicationId) {
        Application application = applicationMapper.selectById(applicationId);
        if (application == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "申报记录不存在");
        }
        Semester semester = semesterMapper.selectById(application.getSemesterId());
        if (semester == null || semester.getStatus() != SemesterStatusEnum.ACTIVE
                || !application.getState().studentEditable()) {
            throw new BizException(ErrorCode.RECORD_LOCKED, "当前申报已进入后续审核，无法重新运行 AI 审核");
        }

        List<OcrText> texts = ocr(application);
        StructuredFields structured = llmClient.structure(texts);
        CompetitionLevelCheck levelCheck = null;
        boolean competition = application.getProjectCategory() == ApplicationCategory.COMPETITION;
        boolean needsImageFields = !structured.available();
        if (competition || needsImageFields) {
            var visual = llmClient.readImages(application.getAttachmentUrls(), needsImageFields);
            if (needsImageFields) {
                structured = visual.structured().available() ? visual.structured() : StructuredFields.unavailable(
                        visual.structured().provider(), "文字提取：" + structured.note() + "；原图识别：" + visual.structured().note());
            }
            if (competition) {
                levelCheck = new CompetitionLevelCheck(visual.level(), CompetitionLevelEvidence.fromOcr(texts));
                structured = confirmedCompetitionLevel(structured, levelCheck);
            }
        }
        String applicant = studentName(application.getStudentId());
        RuleCheck rules = checkRules(application, semester, structured, applicant, levelCheck);
        JudgeOutcome outcome = judge(application, semester, structured, rules, applicant);
        Application current = applicationMapper.selectForUpdate(applicationId);
        if (current == null || !auditSnapshot(application).equals(auditSnapshot(current))) {
            throw new BizException(ErrorCode.ILLEGAL_STATE, "申报已变更，本轮 AI 审核结果已丢弃");
        }
        fillCertificateNo(current, structured, texts);
        AiAuditResult saved = persist(current, semester, texts, structured, rules, outcome, levelCheck);
        advance(current);
        return toVO(saved);
    }

    /** 外部识别完成后比较审核所用的申报内容，兼顾同一秒内的多次修改。 */
    private List<?> auditSnapshot(Application application) {
        return Arrays.asList(application.getState(), application.getUpdatedAt(), application.getCreditRuleGroup(),
                application.getCompetitionType(), application.getCompetitionName(), application.getCompetitionEdition(),
                application.getCompetitionLevel(), application.getAwardLevel(), application.getPosition(),
                application.getAwardTime(), application.getCertificateNo(), application.getAttachmentUrls());
    }

    @Async
    @Override
    public void auditAsync(Long applicationId) {
        try {
            self.audit(applicationId);
        } catch (RuntimeException e) {
            // 能到这里的都是意外（可预期的降级已在 ④ 归类 SYSTEM_ERROR）。
            // 记录后放行 —— 提交路径不因 AI 失败而失败（SPEC 5.8.3）
            log.warn("AI 审核流水线异常，applicationId={}，记录滞留待补跑：{}", applicationId, e.toString());
        }
    }

    @Override
    public int runBatch(Long semesterId) {
        List<Application> pending = applicationMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getState, ApplicationStateEnum.SUBMITTED)
                .eq(semesterId != null, Application::getSemesterId, semesterId)
                .orderByAsc(Application::getId));
        int done = 0;
        for (Application application : pending) {
            // 逐条隔离：单条 AI 异常不应中断整批（异常在 ④ 已归类 SYSTEM_ERROR，此处只防意外）
            try {
                self.audit(application.getId());
                done++;
            } catch (RuntimeException e) {
                log.warn("AI 审核失败 applicationId={}: {}", application.getId(), e.getMessage());
            }
        }
        return done;
    }

    // ============================================================
    // ① OCR / 文本提取
    // ============================================================

    private List<OcrText> ocr(Application application) {
        List<String> urls = application.getAttachmentUrls();
        if (urls == null || urls.isEmpty()) {
            return List.of();
        }
        List<OcrText> texts = new ArrayList<>(urls.size());
        for (String url : urls) {
            texts.add(ocrClient.extract(url, filenameOf(url)));
        }
        return texts;
    }

    private String filenameOf(String url) {
        int slash = url.lastIndexOf('/');
        return slash < 0 ? url : url.substring(slash + 1);
    }

    // ============================================================
    // ③ 规则校验（确定性，不依赖 ② 是否可用）
    // ============================================================

    private RuleCheck checkRules(Application application, Semester semester, StructuredFields structured,
                                 String applicant, CompetitionLevelCheck levelCheck) {
        List<String> checked = new ArrayList<>();
        List<String> violations = new ArrayList<>();

        checked.add("获奖或结项时间 ∈ 上一学年");
        if (semester == null) {
            violations.add("未找到申报所属学期，无法核验获奖时间");
        } else {
            LocalDate time = application.getAwardTime();
            var awardYear = semester.previousAcademicYear();
            if (time == null) {
                violations.add("未填写获奖或结项时间");
            } else if (!awardYear.contains(time)) {
                violations.add("获奖或结项时间 " + time + " 不在上一学年 "
                        + awardYear.startDate() + " ~ " + awardYear.endDate() + " 内");
            }
        }

        checked.add("证书编号格式合规");
        String certificateNo = ExcelSupport.trimToNull(application.getCertificateNo());
        if (certificateNo != null && !certificateNoPattern().matcher(certificateNo).matches()) {
            violations.add("证书编号格式不合规：「" + certificateNo + "」");
        }

        checked.add("附件数量 ≥ 1");
        int attachmentCount = application.getAttachmentUrls() == null ? 0 : application.getAttachmentUrls().size();
        if (attachmentCount == 0) {
            violations.add("未上传证明材料");
        }

        if (application.getProjectCategory() == ApplicationCategory.COMPETITION) {
            checked.add("竞赛名称 ∈ 启用目录且类型一致");
            Competition competition = competitionMapper.selectOne(Wrappers.<Competition>lambdaQuery()
                    .eq(Competition::getName, application.getCompetitionName())
                    .last("limit 1"));
            if (competition == null) {
                violations.add("竞赛名称不在竞赛目录中：「" + application.getCompetitionName() + "」");
            } else if (competition.getStatus() != StatusEnum.ACTIVE) {
                violations.add("竞赛「" + competition.getName() + "」已停用");
            } else if (!Objects.equals(competition.getType(), application.getCompetitionType())) {
                violations.add("竞赛类型与目录不一致：申报为「" + application.getCompetitionType()
                        + "」，目录为「" + competition.getType() + "」");
            }
            checked.add("视觉与 OCR 核对获奖赛段");
            checkCompetitionLevel(application.getCompetitionLevel(), levelCheck, violations);
        }

        // ② 不可用时这里无据可比，如实记在 note 里而不是假装通过
        String note;
        if (structured.available()) {
            checked.add("结构化字段 vs 申报字段一致性");
            compareStructured(application, structured, violations);
            compareRecipients(structured.fields().get("awardRecipients"), applicant, application.getPosition(), violations);
            note = "结构化字段可用，一致性核验已执行";
        } else {
            note = "结构化字段不可用（" + structured.provider() + "），一致性核验未执行：" + structured.note();
        }

        return new RuleCheck(violations.isEmpty(), List.copyOf(checked), List.copyOf(violations), note);
    }

    /**
     * ② 产物与申报字段逐项比对（SPEC 5.8.2 #3）。只比对材料中**确实提取到**的字段：
     * 未提取到不等于不一致，那是 ④ 的「关键信息缺失」维度。
     *
     * <p>各字段的比对口径按其性质分化，不都是「逐字相等」：
     * <ul>
     *   <li><b>竞赛名称</b>：同一比赛在各年证书上的全称常变（冠名、组别、后缀），只有主名稳定，
     *       故用相似度而非相等（{@link #competitionNameMatches}）。</li>
     *   <li><b>获奖等级</b>：证书写「山东赛区二等奖」、申报填「一等奖」，两边都是「等奖」体系但
     *       前缀不同，故归一成序数再比（{@link #awardOrdinal}）。</li>
     *   <li><b>证书编号</b>：是唯一标识，必须逐字相等。</li>
     *   <li><b>竞赛级别</b>：由视觉和 OCR 获奖赛段独立核对。</li>
     *   <li><b>获奖时间</b>：**刻意不比对**。填报时间与材料时间本就允许不同（补录、赛区时间差），
     *       且比对完全依赖 OCR 识别日期，误读即误判；时间只保留「获奖或结项时间 ∈ 上一学年」这一条
     *       不依赖 OCR 的确定性校验（见 {@link #checkRules}）。</li>
     * </ul>
     */
    private void compareStructured(Application application, StructuredFields structured, List<String> violations) {
        Map<String, Object> fields = structured.fields();
        compareCompetitionName(fields, application.getCompetitionName(), violations);
        if (application.getProjectCategory() == ApplicationCategory.TRAINING) {
            compare(fields, "competitionLevel", application.getCompetitionLevel(), "项目级别", violations);
            compare(fields, "awardLevel", application.getAwardLevel(), "结项结果", violations);
        } else {
            compareAwardLevel(fields, application.getAwardLevel(), violations);
        }
        compareCertificateNo(fields, application.getCertificateNo(), violations);
    }

    private record CompetitionLevelCheck(CompetitionLevelEvidence visual, CompetitionLevelEvidence ocr) {

        CompetitionLevelEvidence selected() {
            return visual != null ? visual : ocr;
        }

        boolean conflict() {
            return visual != null && ocr != null && !visual.level().equals(ocr.level());
        }

        Map<String, Object> details() {
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("visual", visual);
            details.put("ocr", ocr);
            details.put("selected", selected());
            details.put("conflict", conflict());
            return details;
        }
    }

    private StructuredFields confirmedCompetitionLevel(StructuredFields structured, CompetitionLevelCheck check) {
        Map<String, Object> fields = new LinkedHashMap<>(structured.fields());
        fields.remove("competitionLevel");
        if (check.selected() != null) {
            fields.put("competitionLevel", check.selected().level());
        }
        return new StructuredFields(structured.provider(), structured.available(), fields, structured.note());
    }

    private void checkCompetitionLevel(String declared, CompetitionLevelCheck check, List<String> violations) {
        CompetitionLevelEvidence selected = check.selected();
        if (selected == null) {
            violations.add("材料中未能确认获奖赛段，请人工核对比赛级别");
            return;
        }
        if (check.conflict()) {
            violations.add("赛段识别结果需复核：视觉为「" + check.visual().level() + "」（" + check.visual().evidence()
                    + "），OCR 为「" + check.ocr().level() + "」（" + check.ocr().evidence() + "）");
        }
        if (!selected.level().equals(declared)) {
            violations.add("比赛级别与材料不一致：申报为「" + declared + "」，按「" + selected.evidence()
                    + "」识别为「" + selected.level() + "」");
        }
    }

    private void compareCompetitionName(Map<String, Object> fields, String declared, List<String> violations) {
        Object extracted = fields.get("competitionName");
        if (extracted == null) {
            return;
        }
        if (!competitionNameMatches(declared, String.valueOf(extracted))) {
            violations.add("项目名称与材料不一致：申报为「" + declared + "」，材料为「" + extracted + "」");
        }
    }

    private void compareRecipients(Object recipients, String applicant, String position, List<String> violations) {
        if (!(recipients instanceof List<?> people) || people.isEmpty() || applicant == null || applicant.isBlank()) {
            return;
        }
        String name = applicant.strip();
        if (!people.contains(name)) {
            violations.add("申报人「" + name + "」不在材料的获奖名单中（" + String.join("、",
                    people.stream().map(String::valueOf).toList()) + "）");
            return;
        }
        var declared = PositionEnum.ofLabel(position).orElse(null);
        var certified = name.equals(people.getFirst()) ? PositionEnum.LEADER : PositionEnum.MEMBER;
        if (declared != null && declared != certified) {
            violations.add("本人角色与获奖名单不一致：申报为「" + declared.label() + "」，材料对应「" + certified.label() + "」");
        }
    }

    /**
     * 竞赛名称相似判定：去空白标点后，**任一方包含另一方**即算一致，否则取最长公共子序列，
     * 与较长一方之比 ≥ 50% 算一致。
     *
     * <p>用子序列而非编辑距离，是因为中文比赛名改写以「增删字」为主（插「大学生」、改后缀），
     * 子序列天然容忍插入删除；阈值取较长一方做分母，是为了让「材料附加了组别」这种
     * 单侧变长不至于拉低比值。实测「蓝桥杯全国软件和信息技术专业人才大赛」(18) 与
     * 「蓝桥杯全国大学生软件和信息技术大赛」(17) 公共子序列 14，比值 0.78 通过。
     */
    static boolean competitionNameMatches(String declared, String extracted) {
        String a = normalizeCompetitionName(declared);
        String b = normalizeCompetitionName(extracted);
        if (a.isEmpty() || b.isEmpty()) {
            return true; // 没得比，不算不一致
        }
        if (a.contains(b) || b.contains(a)) {
            return true;
        }
        if (a.contains("蓝桥杯") && b.contains("蓝桥杯")) {
            return true;
        }
        return longestCommonSubsequence(a, b) * 2 >= Math.max(a.length(), b.length());
    }

    private static String normalizeCompetitionName(String value) {
        return normalizeName(value).replaceFirst("^第[0-9一二三四五六七八九十百零〇]+届", "");
    }

    /** 去掉空白与常见连接标点，避免「（A 类）」这类排版差异污染相似度 */
    private static String normalizeName(String text) {
        return text == null ? "" : text.replaceAll("[\\s\\-_·、,，.。()（）《》<>【】\\[\\]]", "");
    }

    private static int longestCommonSubsequence(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                current[j] = a.charAt(i - 1) == b.charAt(j - 1)
                        ? previous[j - 1] + 1
                        : Math.max(previous[j], current[j - 1]);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
            Arrays.fill(current, 0);
        }
        return previous[b.length()];
    }

    private void compareAwardLevel(Map<String, Object> fields, String declared, List<String> violations) {
        Object extracted = fields.get("awardLevel");
        if (extracted == null) {
            return;
        }
        Integer declaredRank = awardOrdinal(declared);
        Integer extractedRank = awardOrdinal(String.valueOf(extracted));
        // 任一方认不出等第（如「优秀奖」或无「等奖」字样）就不比 —— 没有依据时不判不一致
        if (declaredRank == null || extractedRank == null || declaredRank.equals(extractedRank)) {
            return;
        }
        violations.add("获奖等级与材料不一致：申报为「" + declared + "」（" + awardLabel(declaredRank)
                + "），材料为「" + extracted + "」（" + awardLabel(extractedRank) + "）");
    }

    /**
     * 把各种奖项写法归一成序数，用于跨体系比对（SPEC 5.8.2 #3 的「获奖等级一致」）。
     *
     * <p>覆盖：{@code 特等奖}→0、{@code 一等奖/第一名/金奖/1等}→1、{@code 二等奖/第二名/银奖}→2、
     * {@code 三等奖/第三名/铜奖}→3、{@code 优秀奖/参与奖/入围奖/鼓励奖}→4（无等第档）。
     * 取文本中**最先出现**的那个写法，故「山东赛区二等奖」→2、「国家级一等奖」→1。
     * 认不出返回 {@code null}，调用方据此跳过比对。
     */
    private static Integer awardOrdinal(String text) {
        String value = normalizeName(text);
        if (value.isEmpty()) {
            return null;
        }
        Integer best = null;
        int bestIndex = Integer.MAX_VALUE;
        String[][] table = {
                {"特等", "0"}, {"一等奖", "1"}, {"第一名", "1"}, {"1等奖", "1"}, {"第1名", "1"},
                {"金奖", "1"}, {"金牌", "1"}, {"一等", "1"}, {"二等", "2"}, {"二等奖", "2"},
                {"第二名", "2"}, {"2等奖", "2"}, {"第2名", "2"}, {"银奖", "2"}, {"银牌", "2"},
                {"三等", "3"}, {"三等奖", "3"}, {"第三名", "3"}, {"3等奖", "3"}, {"第3名", "3"},
                {"铜奖", "3"}, {"铜牌", "3"}, {"优秀", "4"}, {"参与", "4"},
                {"入围", "4"}, {"鼓励", "4"},
        };
        for (String[] entry : table) {
            int index = value.indexOf(entry[0]);
            if (index >= 0 && index < bestIndex) {
                bestIndex = index;
                best = Integer.valueOf(entry[1]);
            }
        }
        return best;
    }

    private static String awardLabel(int rank) {
        return rank == 0 ? "特等奖" : rank <= 3 ? "第" + rank + "等" : "无等第";
    }

    /** 双方均有证书编号时核对一致性。 */
    private void compareCertificateNo(Map<String, Object> fields, String declared, List<String> violations) {
        Object extracted = fields.get("certificateNo");
        String declaredNo = ExcelSupport.trimToNull(declared);
        if (extracted == null || declaredNo == null) {
            return;
        }
        if (!String.valueOf(extracted).trim().equals(declaredNo)) {
            violations.add("证书编号与材料不一致：申报为「" + declaredNo + "」，材料为「" + extracted + "」");
        }
    }

    private void compare(Map<String, Object> fields, String key, String declared, String label,
                         List<String> violations) {
        Object extracted = fields.get(key);
        if (extracted == null) {
            return;
        }
        if (!String.valueOf(extracted).trim().equals(ExcelSupport.trimToNull(declared))) {
            violations.add(label + "与材料不一致：申报为「" + declared + "」，材料为「" + extracted + "」");
        }
    }

    private Pattern certificateNoPattern() {
        return Pattern.compile(properties.getAi().getCertificateNoPattern());
    }

    private void fillCertificateNo(Application application, StructuredFields structured, List<OcrText> texts) {
        if (ExcelSupport.trimToNull(application.getCertificateNo()) != null || !structured.available()) {
            return;
        }
        Object extracted = structured.fields().get("certificateNo");
        if (!(extracted instanceof String number) || !certificateNoPattern().matcher(number).matches()) {
            return;
        }
        Pattern literal = Pattern.compile("(?<![A-Za-z0-9])" + Pattern.quote(number) + "(?![A-Za-z0-9])");
        if (texts.stream().noneMatch(text -> text.available() && text.text() != null && literal.matcher(text.text()).find())) {
            return;
        }
        try {
            int updated = applicationMapper.update(null, Wrappers.<Application>lambdaUpdate()
                    .eq(Application::getId, application.getId())
                    .eq(Application::getState, application.getState())
                    .eq(Application::getUpdatedAt, application.getUpdatedAt())
                    .and(query -> query.isNull(Application::getCertificateNo).or().eq(Application::getCertificateNo, ""))
                    .set(Application::getCertificateNo, number));
            if (updated == 1) {
                application.setCertificateNo(number);
            }
        } catch (DuplicateKeyException e) {
            log.info("证书编号补录跳过，已有同一学生的申报占用该编号，applicationId={}", application.getId());
        }
    }

    // ============================================================
    // ④ AI 判断
    // ============================================================

    private JudgeOutcome judge(Application application, Semester semester, StructuredFields structured,
                               RuleCheck rules, String applicant) {
        int attachmentCount = application.getAttachmentUrls() == null ? 0 : application.getAttachmentUrls().size();
        var awardYear = semester == null ? null : semester.previousAcademicYear();
        JudgeInput input = new JudgeInput(
                applicant,
                application.getCompetitionType(),
                application.getCompetitionName(),
                application.getCompetitionLevel(),
                application.getAwardLevel(),
                PositionEnum.displayLabel(application.getPosition()),
                ExcelSupport.trimToNull(application.getCertificateNo()),
                application.getAwardTime(),
                awardYear == null ? null : awardYear.startDate(),
                awardYear == null ? null : awardYear.endDate(),
                attachmentCount,
                sameTypeInSemester(application),
                properties.getAi().getSameTypeLimit(),
                List.of(), // 文本已在 ① 落进 dimensions，判定入参只需统计口径，避免把整段 OCR 文本再传一遍
                structured,
                rules);
        return llmClient.judge(input);
    }

    /** 同一学期内、同一竞赛类型下该生已申报的条数（不含本条），供 ④ 判断是否疑似重复申报。 */
    private int sameTypeInSemester(Application application) {
        Long count = applicationMapper.selectCount(Wrappers.<Application>lambdaQuery()
                .eq(Application::getStudentId, application.getStudentId())
                .eq(Application::getSemesterId, application.getSemesterId())
                .eq(Application::getCompetitionType, application.getCompetitionType())
                .ne(Application::getId, application.getId()));
        return count == null ? 0 : count.intValue();
    }

    private String studentName(Long studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            return null;
        }
        User user = userMapper.selectById(student.getUserId());
        return user == null ? null : user.getName();
    }

    // ============================================================
    // ⑤ 落库
    // ============================================================

    /** 持有申报行锁时读取并写入该条申报的最新结果。 */
    private AiAuditResult persist(Application application, Semester semester, List<OcrText> texts,
                                  StructuredFields structured, RuleCheck rules, JudgeOutcome outcome,
                                  CompetitionLevelCheck levelCheck) {
        AiAuditResult entity = aiAuditResultMapper.selectOne(Wrappers.<AiAuditResult>lambdaQuery()
                .eq(AiAuditResult::getApplicationId, application.getId())
                .last("FOR UPDATE"));
        boolean creating = entity == null;
        if (creating) {
            entity = new AiAuditResult();
            entity.setApplicationId(application.getId());
        }
        entity.setOverall(outcome.overall());
        entity.setReasons(truncate(outcome.reasons()));
        var dimensions = dimensions(application, semester, texts, structured, rules, outcome);
        if (levelCheck != null) {
            dimensions.put("competitionLevelCheck", levelCheck.details());
        }
        entity.setDimensions(dimensions);
        entity.setRawPayload(rawPayload(application, texts, structured, rules, outcome));
        if (creating) {
            aiAuditResultMapper.insert(entity);
        } else {
            aiAuditResultMapper.updateById(entity);
        }
        return entity;
    }

    private AiAuditResult findByApplication(Long applicationId) {
        return aiAuditResultMapper.selectOne(Wrappers.<AiAuditResult>lambdaQuery()
                .eq(AiAuditResult::getApplicationId, applicationId)
                .last("limit 1"));
    }

    /** dimensions：①②③④ 四阶段产物 + 本轮跑的 provider 与降级标记（第 ⑤ 阶段即本行自身）。 */
    private Map<String, Object> dimensions(Application application, Semester semester, List<OcrText> texts,
                                           StructuredFields structured, RuleCheck rules, JudgeOutcome outcome) {
        Map<String, Object> dimensions = new LinkedHashMap<>();
        Map<String, Object> rulePayload = new LinkedHashMap<>();
        rulePayload.put("passed", rules.passed());
        rulePayload.put("checked", rules.checked());
        rulePayload.put("violations", rules.violations());

        dimensions.put("provider", Map.of("ocr", ocrClient.name(), "llm", llmClient.name()));
        dimensions.put("degraded", Boolean.TRUE.equals(outcome.degraded()));
        dimensions.put("ocr", ocrStage(texts));
        dimensions.put("structured", stageOf(structured.available(), structured.provider(), structured.note(),
                structured.fields()));
        dimensions.put("rules", stageOf(true, "deterministic", rules.note(), rulePayload));
        dimensions.put("judge", stageOf(true, outcome.provider(), outcome.reasons(),
                outcome.detail() == null ? Map.of() : outcome.detail()));
        dimensions.put("declared", Map.of(
                "competitionName", nullToDash(application.getCompetitionName()),
                "competitionType", nullToDash(application.getCompetitionType()),
                "competitionLevel", nullToDash(application.getCompetitionLevel()),
                "awardLevel", nullToDash(application.getAwardLevel()),
                "position", nullToDash(PositionEnum.displayLabel(application.getPosition())),
                "awardTime", nullToDash(application.getAwardTime()),
                "certificateNo", nullToDash(application.getCertificateNo()),
                "semester", semester == null ? "—" : semester.getName()));
        return dimensions;
    }

    private List<Map<String, Object>> ocrStage(List<OcrText> texts) {
        List<Map<String, Object>> stage = new ArrayList<>(texts.size());
        for (OcrText text : texts) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fileUrl", text.fileUrl());
            item.put("provider", text.provider());
            item.put("available", text.available());
            item.put("textLength", text.text() == null ? 0 : text.text().length());
            item.put("text", text.text());
            item.put("note", text.note());
            stage.add(item);
        }
        return stage;
    }

    private Map<String, Object> stageOf(boolean available, String provider, String note, Object payload) {
        Map<String, Object> stage = new LinkedHashMap<>();
        stage.put("available", available);
        stage.put("provider", provider);
        stage.put("note", note);
        stage.put("payload", payload);
        return stage;
    }

    private String nullToDash(Object value) {
        return value == null ? "—" : String.valueOf(value);
    }

    /** raw_payload：本轮各阶段原始产物，用 JSON 文本落库（列为 JSON 类型）。 */
    private String rawPayload(Application application, List<OcrText> texts, StructuredFields structured,
                              RuleCheck rules, JudgeOutcome outcome) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("applicationId", application.getId());
        payload.put("ocr", texts);
        payload.put("structured", structured);
        payload.put("rules", rules);
        payload.put("judge", outcome);
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            // 留痕失败不应让审核结果丢失：raw_payload 可空（spec/02-database.md §11）
            return null;
        }
    }

    private String truncate(String value) {
        if (value == null || value.length() <= REASONS_MAX) {
            return value;
        }
        return value.substring(0, REASONS_MAX);
    }

    // ============================================================
    // 状态联动 T2 / T3
    // ============================================================

    /**
     * {@code SUBMITTED → AI_DONE → TEACHER_PENDING}（spec/04-state-machine.md T2/T3）。
     *
     * <p>只推进处于 {@code SUBMITTED} 的记录：人工队列中的记录被重跑流水线时只刷新 AI 结果，
     * 不得把它们从审核链上拽回来（那样会绕过状态机对 T4 以后的约束）。
     */
    private void advance(Application application) {
        if (application.getState() != ApplicationStateEnum.SUBMITTED) {
            return;
        }
        // 流水线可能被重复触发（提交时自动跑 + 管理员手动补跑）。并发下只有一次能完成
        // SUBMITTED → AI_DONE 的 CAS，输掉的那次安静退出——状态已经到位，不是错误。
        if (!stateMachine.compareAndSet(application, ApplicationStateEnum.AI_DONE)) {
            return;
        }
        stateMachine.transit(application, ApplicationStateEnum.TEACHER_PENDING);
    }

    private AiResultVO toVO(AiAuditResult result) {
        return new AiResultVO(result.getOverall().name(), result.getOverall().label(),
                result.getReasons(), result.getDimensions(), result.getCreatedAt());
    }
}
