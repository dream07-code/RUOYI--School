package com.ruoyi.kechuang.service;

import com.ruoyi.kechuang.security.SessionPrincipal;
import com.ruoyi.kechuang.vo.MyRankingVO;
import com.ruoyi.kechuang.vo.RankingPageVO;

/** 排行榜：总榜 / 方向榜 / 我的排名。榜单只收 ACTIVE 学生，负责人不进榜。 */
public interface RankingService {

    RankingPageVO overall(int page, int size, String period, String month);

    RankingPageVO byDirection(long directionId, int page, int size, String period, String month);

    MyRankingVO myRanking(SessionPrincipal principal, String period, String month);
}
