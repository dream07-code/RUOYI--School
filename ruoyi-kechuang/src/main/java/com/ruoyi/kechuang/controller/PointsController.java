package com.ruoyi.kechuang.controller;

import com.ruoyi.kechuang.common.api.ApiResponse;
import com.ruoyi.kechuang.common.api.PageResult;
import com.ruoyi.kechuang.common.exception.ApiException;
import com.ruoyi.kechuang.common.api.ErrorCode;
import com.ruoyi.kechuang.security.CurrentUser;
import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.service.PointLedgerService;
import com.ruoyi.kechuang.service.RankingService;
import com.ruoyi.kechuang.vo.MyRankingVO;
import com.ruoyi.kechuang.vo.PointEntryVO;
import com.ruoyi.kechuang.vo.PointsSummaryVO;
import com.ruoyi.kechuang.vo.RankingPageVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 积分查询与排行榜。/points/me 只对学生开放；ledger 由服务层做范围授权。 */
@RestController
@RequestMapping("/kechuang")
public class PointsController {

    private final PointLedgerService points;
    private final RankingService rankings;

    public PointsController(PointLedgerService points, RankingService rankings) {
        this.points = points;
        this.rankings = rankings;
    }

    @GetMapping("/points/me")
    public ApiResponse<PointsSummaryVO> myPoints(
            @RequestParam(required = false) String month, @CurrentUser SessionPrincipal actor) {
        if (actor.memberId() == null) {
            throw new ApiException(403, ErrorCode.FORBIDDEN);
        }
        return ApiResponse.success(points.summary(actor.memberId(), month));
    }

    @GetMapping("/points/ledger")
    public ApiResponse<PageResult<PointEntryVO>> ledger(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) String month,
            @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(points.ledger(actor, memberId, month, page, size));
    }

    @GetMapping("/rankings/overall")
    public ApiResponse<RankingPageVO> overall(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL_TIME") String period,
            @RequestParam(required = false) String month) {
        return ApiResponse.success(rankings.overall(page, size, period, month));
    }

    @GetMapping("/rankings/directions/{directionId}")
    public ApiResponse<RankingPageVO> byDirection(
            @PathVariable long directionId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "ALL_TIME") String period,
            @RequestParam(required = false) String month) {
        return ApiResponse.success(rankings.byDirection(directionId, page, size, period, month));
    }

    @GetMapping("/rankings/me")
    public ApiResponse<MyRankingVO> myRanking(
            @RequestParam(defaultValue = "ALL_TIME") String period,
            @RequestParam(required = false) String month,
            @CurrentUser SessionPrincipal actor) {
        return ApiResponse.success(rankings.myRanking(actor, period, month));
    }
}
